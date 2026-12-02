package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.DocumentCategory
import com.example.data.model.DocumentField
import com.example.data.model.VaultDocument
import com.example.data.preferences.AutoLockTimeout
import com.example.data.preferences.VaultPreferencesRepository
import com.example.data.preferences.VaultSettings
import com.example.data.repository.VaultDocumentRepository
import com.example.data.repository.VaultLoadState
import com.example.security.PinHasher
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class VaultUiState(
    val loadState: VaultLoadState = VaultLoadState.Loading,
    val settings: VaultSettings = VaultSettings(),
    val isInitialized: Boolean = false,
    val isLocked: Boolean = false,
    val searchQuery: String = "",
    val selectedCategory: DocumentCategory? = null,
    val storageSizeBytes: Long = 0L,
    val pinError: String? = null,
    val lockoutRemainingSeconds: Int = 0,
    val isSavingDocument: Boolean = false,
    val statusMessage: String? = null,
) {
    val allDocuments: List<VaultDocument>
        get() = if (isLocked) emptyList() else (loadState as? VaultLoadState.Success)?.documents.orEmpty()

    val totalCount: Int
        get() = allDocuments.size

    val pinnedDocuments: List<VaultDocument>
        get() = allDocuments.filter { it.isPinned }.sortedByDescending { it.lastAccessedAt }

    val recentDocuments: List<VaultDocument>
        get() = allDocuments.sortedByDescending { it.lastAccessedAt }.take(4)

    val categoryCounts: Map<DocumentCategory, Int>
        get() = allDocuments.groupingBy { it.category }.eachCount()

    val filteredDocuments: List<VaultDocument>
        get() = allDocuments.filter { doc ->
            val matchesCategory = selectedCategory == null || doc.category == selectedCategory
            val matchesSearch = doc.matchesQuery(searchQuery)
            matchesCategory && matchesSearch
        }
}

class VaultViewModel(
    private val documentRepository: VaultDocumentRepository,
    private val preferencesRepository: VaultPreferencesRepository,
) : ViewModel() {

    private val saveMutex = Mutex()
    private val localState = MutableStateFlow(LocalInteractionState())

    private data class LocalInteractionState(
        val isInitialized: Boolean = false,
        val isLocked: Boolean = false,
        val searchQuery: String = "",
        val selectedCategory: DocumentCategory? = null,
        val storageSizeBytes: Long = 0L,
        val pinError: String? = null,
        val lockoutRemainingSeconds: Int = 0,
        val isSavingDocument: Boolean = false,
        val statusMessage: String? = null,
    )

    val uiState: StateFlow<VaultUiState> = combine(
        documentRepository.documentsFlow,
        preferencesRepository.settingsFlow,
        localState,
    ) { loadState, settings, local ->
        VaultUiState(
            loadState = loadState,
            settings = settings,
            isInitialized = local.isInitialized,
            isLocked = local.isLocked && settings.isAppLockEnabled,
            searchQuery = local.searchQuery,
            selectedCategory = local.selectedCategory,
            storageSizeBytes = local.storageSizeBytes,
            pinError = local.pinError,
            lockoutRemainingSeconds = local.lockoutRemainingSeconds,
            isSavingDocument = local.isSavingDocument,
            statusMessage = local.statusMessage,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = VaultUiState(),
    )

    init {
        viewModelScope.launch {
            val initialSettings = preferencesRepository.settingsFlow.first()
            val dbBytes = documentRepository.getDatabaseSizeBytes()
            localState.update {
                it.copy(
                    isInitialized = true,
                    isLocked = initialSettings.isAppLockEnabled,
                    storageSizeBytes = dbBytes,
                )
            }
            if (initialSettings.pinLockoutUntilMs > System.currentTimeMillis()) {
                startLockoutTicker(initialSettings.pinLockoutUntilMs)
            }
        }
    }

    fun updateSearchQuery(query: String) {
        localState.update { it.copy(searchQuery = query) }
    }

    fun selectCategoryFilter(category: DocumentCategory?) {
        localState.update { it.copy(selectedCategory = category) }
    }

    fun clearStatusMessage() {
        localState.update { it.copy(statusMessage = null) }
    }

    fun clearPinError() {
        localState.update { it.copy(pinError = null) }
    }

    fun refreshStorageSize() {
        viewModelScope.launch {
            val size = documentRepository.getDatabaseSizeBytes()
            localState.update { it.copy(storageSizeBytes = size) }
        }
    }

    suspend fun getDocumentById(id: String): VaultDocument? {
        if (uiState.value.isLocked) return null
        return documentRepository.getDocumentById(id)
    }

    fun markDocumentAccessed(id: String) {
        viewModelScope.launch {
            documentRepository.markAccessed(id)
        }
    }

    fun togglePinned(document: VaultDocument) {
        viewModelScope.launch {
            documentRepository.togglePinned(document.id, !document.isPinned)
        }
    }

    fun saveDocument(
        existingId: String?,
        category: DocumentCategory,
        title: String,
        fields: List<DocumentField>,
        isPinned: Boolean,
        existingCreatedAt: Long?,
        onSaved: (String) -> Unit,
        onError: (String) -> Unit,
    ) {
        viewModelScope.launch {
            if (!saveMutex.tryLock()) return@launch
            try {
                localState.update { it.copy(isSavingDocument = true) }
                val result = documentRepository.saveDocument(
                    existingId = existingId,
                    category = category,
                    title = title,
                    fields = fields,
                    isPinned = isPinned,
                    existingCreatedAt = existingCreatedAt,
                )
                val size = documentRepository.getDatabaseSizeBytes()
                localState.update { it.copy(isSavingDocument = false, storageSizeBytes = size) }
                result
                    .onSuccess { savedId ->
                        localState.update {
                            it.copy(
                                statusMessage = if (existingId == null) {
                                    "Document saved securely"
                                } else {
                                    "Document updated"
                                },
                            )
                        }
                        onSaved(savedId)
                    }
                    .onFailure { err ->
                        onError(err.message ?: "Unable to save document.")
                    }
            } finally {
                saveMutex.unlock()
            }
        }
    }

    fun deleteDocument(id: String, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            documentRepository.deleteDocument(id)
                .onSuccess {
                    val size = documentRepository.getDatabaseSizeBytes()
                    localState.update {
                        it.copy(
                            storageSizeBytes = size,
                            statusMessage = "Document permanently removed",
                        )
                    }
                    onDeleted()
                }
                .onFailure { err ->
                    localState.update {
                        it.copy(statusMessage = err.message ?: "Failed to delete document.")
                    }
                }
        }
    }

    fun submitPinUnlock(pin: String) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val settings = preferencesRepository.settingsFlow.first()
            if (now < settings.pinLockoutUntilMs) {
                startLockoutTicker(settings.pinLockoutUntilMs)
                return@launch
            }
            val matched = preferencesRepository.verifyPin(pin, now)
            if (matched) {
                localState.update {
                    it.copy(
                        isLocked = false,
                        pinError = null,
                        lockoutRemainingSeconds = 0,
                    )
                }
            } else {
                val updated = preferencesRepository.settingsFlow.first()
                if (updated.pinLockoutUntilMs > System.currentTimeMillis()) {
                    startLockoutTicker(updated.pinLockoutUntilMs)
                } else {
                    val remaining = VaultPreferencesRepository.MAX_FAILED_ATTEMPTS - updated.failedPinAttempts
                    localState.update {
                        it.copy(
                            pinError = "Incorrect PIN. $remaining attempt${if (remaining == 1) "" else "s"} left before pause.",
                        )
                    }
                }
            }
        }
    }

    fun unlockWithBiometric() {
        localState.update {
            it.copy(
                isLocked = false,
                pinError = null,
                lockoutRemainingSeconds = 0,
            )
        }
    }

    fun lockVaultNow() {
        viewModelScope.launch {
            val settings = preferencesRepository.settingsFlow.first()
            if (settings.isAppLockEnabled) {
                localState.update { it.copy(isLocked = true, pinError = null) }
            }
        }
    }

    fun onAppBackgrounded() {
        viewModelScope.launch {
            val settings = preferencesRepository.settingsFlow.first()
            if (!settings.isAppLockEnabled) return@launch
            val now = System.currentTimeMillis()
            preferencesRepository.recordBackgroundTimestamp(now)
            if (settings.autoLockTimeout == AutoLockTimeout.IMMEDIATE) {
                localState.update { it.copy(isLocked = true, pinError = null) }
            }
        }
    }

    fun onAppForegrounded() {
        viewModelScope.launch {
            val settings = preferencesRepository.settingsFlow.first()
            if (!settings.isAppLockEnabled) return@launch
            if (localState.value.isLocked) return@launch
            if (settings.autoLockTimeout == AutoLockTimeout.NEVER) return@launch
            val lastBg = preferencesRepository.getLastBackgroundTimestamp()
            if (lastBg > 0L) {
                val elapsedMs = System.currentTimeMillis() - lastBg
                val thresholdMs = settings.autoLockTimeout.seconds * 1000L
                if (elapsedMs >= thresholdMs) {
                    localState.update { it.copy(isLocked = true, pinError = null) }
                }
            }
        }
    }

    fun enableAppLock(pin: String, onDone: () -> Unit = {}) {
        if (!PinHasher.isValidPinFormat(pin)) return
        viewModelScope.launch {
            preferencesRepository.enableAppLockWithPin(pin)
            localState.update {
                it.copy(
                    isLocked = false,
                    statusMessage = "App Lock enabled",
                )
            }
            onDone()
        }
    }

    fun changePin(currentPin: String, newPin: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = preferencesRepository.changePin(currentPin, newPin)
            if (ok) {
                localState.update { it.copy(statusMessage = "App PIN updated") }
            }
            onResult(ok)
        }
    }

    fun disableAppLock(currentPin: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = preferencesRepository.disableAppLock(currentPin)
            if (ok) {
                localState.update {
                    it.copy(
                        isLocked = false,
                        statusMessage = "App Lock disabled",
                    )
                }
            }
            onResult(ok)
        }
    }

    fun setBiometricEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setBiometricEnabled(enabled)
            localState.update {
                it.copy(
                    statusMessage = if (enabled) {
                        "Biometric unlock enabled"
                    } else {
                        "Biometric unlock disabled"
                    },
                )
            }
        }
    }

    fun setAutoLockTimeout(timeout: AutoLockTimeout) {
        viewModelScope.launch {
            preferencesRepository.setAutoLockTimeout(timeout)
            localState.update { it.copy(statusMessage = "Auto-lock set to ${timeout.label}") }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            preferencesRepository.setThemeMode(mode)
        }
    }

    fun setDisplayName(name: String) {
        viewModelScope.launch {
            preferencesRepository.setDisplayName(name)
            localState.update { it.copy(statusMessage = "Greeting name saved locally") }
        }
    }

    fun wipeAllData(onComplete: () -> Unit) {
        viewModelScope.launch {
            documentRepository.wipeAllDocuments()
            preferencesRepository.wipeAllPreferences()
            val dbSize = documentRepository.getDatabaseSizeBytes()
            localState.update {
                LocalInteractionState(
                    isInitialized = true,
                    isLocked = false,
                    storageSizeBytes = dbSize,
                    statusMessage = "All vault data permanently erased",
                )
            }
            onComplete()
        }
    }

    private fun startLockoutTicker(untilMs: Long) {
        viewModelScope.launch {
            while (true) {
                val remainingMs = untilMs - System.currentTimeMillis()
                if (remainingMs <= 0L) {
                    localState.update {
                        it.copy(
                            lockoutRemainingSeconds = 0,
                            pinError = null,
                        )
                    }
                    break
                }
                val secs = ((remainingMs + 999L) / 1000L).toInt()
                localState.update {
                    it.copy(
                        lockoutRemainingSeconds = secs,
                        pinError = "Too many attempts. Try again in ${secs}s.",
                    )
                }
                delay(500L)
            }
        }
    }

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val appCtx = context.applicationContext
            return VaultViewModel(
                documentRepository = VaultDocumentRepository.create(appCtx),
                preferencesRepository = VaultPreferencesRepository(appCtx),
            ) as T
        }
    }
}
