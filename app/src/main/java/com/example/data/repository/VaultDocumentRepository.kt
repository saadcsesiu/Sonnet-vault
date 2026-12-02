package com.example.data.repository

import android.content.Context
import com.example.data.local.VaultDatabase
import com.example.data.local.VaultDocumentDao
import com.example.data.local.VaultDocumentEntity
import com.example.data.model.DocumentCategory
import com.example.data.model.DocumentField
import com.example.data.model.EncryptedDocumentPayload
import com.example.data.model.VaultDocument
import com.example.security.AesGcmVaultCrypto
import com.example.security.VaultCrypto
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

sealed interface VaultLoadState {
    data object Loading : VaultLoadState
    data class Success(val documents: List<VaultDocument>) : VaultLoadState
    data class Error(val message: String) : VaultLoadState
}

class VaultDocumentRepository(
    private val dao: VaultDocumentDao,
    private val crypto: VaultCrypto,
    private val context: Context? = null,
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    val documentsFlow: Flow<VaultLoadState> = dao.observeAll()
        .map<List<VaultDocumentEntity>, VaultLoadState> { entities ->
            val decrypted = withContext(Dispatchers.Default) {
                entities.mapNotNull { entity -> decryptEntitySafe(entity) }
            }
            VaultLoadState.Success(decrypted)
        }
        .catch { e ->
            emit(VaultLoadState.Error(e.message ?: "Unable to load encrypted vault records."))
        }

    suspend fun getDocumentById(id: String): VaultDocument? = withContext(Dispatchers.IO) {
        val entity = dao.getById(id) ?: return@withContext null
        decryptEntitySafe(entity)
    }

    suspend fun saveDocument(
        existingId: String?,
        category: DocumentCategory,
        title: String,
        fields: List<DocumentField>,
        isPinned: Boolean,
        existingCreatedAt: Long? = null,
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val now = System.currentTimeMillis()
            val documentId = existingId ?: UUID.randomUUID().toString()
            val sanitizedTitle = title.trim().ifEmpty { category.defaultDocTitle }
            val sanitizedFields = fields
                .filter { it.label.isNotBlank() }
                .map { it.copy(label = it.label.trim(), value = it.value.trim()) }

            val payload = EncryptedDocumentPayload(
                title = sanitizedTitle,
                fields = sanitizedFields,
            )
            val serialized = json.encodeToString(payload)
            val encrypted = crypto.encrypt(serialized)

            val existingEntity = existingId?.let { dao.getById(it) }
            val entity = VaultDocumentEntity(
                id = documentId,
                categoryKey = category.name,
                encryptedPayload = encrypted,
                isPinned = isPinned,
                createdAt = existingEntity?.createdAt ?: existingCreatedAt ?: now,
                updatedAt = now,
                lastAccessedAt = now,
            )
            dao.upsert(entity)
            documentId
        }
    }

    suspend fun markAccessed(id: String) = withContext(Dispatchers.IO) {
        runCatching {
            dao.updateLastAccessed(id, System.currentTimeMillis())
        }
        Unit
    }

    suspend fun togglePinned(id: String, isPinned: Boolean) = withContext(Dispatchers.IO) {
        runCatching {
            dao.updatePinned(id, isPinned, System.currentTimeMillis())
        }
        Unit
    }

    suspend fun deleteDocument(id: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            dao.deleteById(id)
        }
    }

    suspend fun wipeAllDocuments(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            dao.deleteAll()
            crypto.wipeKey()
        }
    }

    suspend fun getDatabaseSizeBytes(): Long = withContext(Dispatchers.IO) {
        val ctx = context ?: return@withContext 0L
        val dbFile = ctx.getDatabasePath(VaultDatabase.DATABASE_NAME)
        val walFile = ctx.getDatabasePath("${VaultDatabase.DATABASE_NAME}-wal")
        val shmFile = ctx.getDatabasePath("${VaultDatabase.DATABASE_NAME}-shm")
        var total = 0L
        if (dbFile.exists()) total += dbFile.length()
        if (walFile.exists()) total += walFile.length()
        if (shmFile.exists()) total += shmFile.length()
        total
    }

    private fun decryptEntitySafe(entity: VaultDocumentEntity): VaultDocument? {
        return try {
            val plaintext = crypto.decrypt(entity.encryptedPayload)
            val payload = json.decodeFromString<EncryptedDocumentPayload>(plaintext)
            VaultDocument(
                id = entity.id,
                category = DocumentCategory.fromKey(entity.categoryKey),
                title = payload.title,
                fields = payload.fields,
                isPinned = entity.isPinned,
                createdAt = entity.createdAt,
                updatedAt = entity.updatedAt,
                lastAccessedAt = entity.lastAccessedAt,
            )
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        fun create(context: Context): VaultDocumentRepository {
            val db = VaultDatabase.getInstance(context)
            return VaultDocumentRepository(
                dao = db.documentDao(),
                crypto = AesGcmVaultCrypto(),
                context = context.applicationContext,
            )
        }
    }
}
