package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.security.PinHasher
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.vaultPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "sonnet_vault_settings",
)

enum class AutoLockTimeout(val seconds: Int, val label: String) {
    IMMEDIATE(0, "Immediately"),
    THIRTY_SECONDS(30, "30 seconds"),
    ONE_MINUTE(60, "1 minute"),
    FIVE_MINUTES(300, "5 minutes"),
    NEVER(-1, "Never while running");

    companion object {
        fun fromSeconds(seconds: Int): AutoLockTimeout {
            return entries.firstOrNull { it.seconds == seconds } ?: ONE_MINUTE
        }
    }
}

data class VaultSettings(
    val isAppLockEnabled: Boolean = false,
    val hasConfiguredPin: Boolean = false,
    val pinLength: Int = 4,
    val isBiometricEnabled: Boolean = false,
    val autoLockTimeout: AutoLockTimeout = AutoLockTimeout.ONE_MINUTE,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val displayName: String = "",
    val failedPinAttempts: Int = 0,
    val pinLockoutUntilMs: Long = 0L,
)

class VaultPreferencesRepository(private val dataStore: DataStore<Preferences>) {

    constructor(context: Context) : this(context.applicationContext.vaultPreferencesDataStore)

    val settingsFlow: Flow<VaultSettings> = dataStore.data.map { prefs ->
        val pinHash = prefs[KEY_PIN_HASH]
        VaultSettings(
            isAppLockEnabled = prefs[KEY_APP_LOCK_ENABLED] == true && !pinHash.isNullOrBlank(),
            hasConfiguredPin = !pinHash.isNullOrBlank(),
            pinLength = prefs[KEY_PIN_LENGTH] ?: 4,
            isBiometricEnabled = prefs[KEY_BIOMETRIC_ENABLED] == true,
            autoLockTimeout = AutoLockTimeout.fromSeconds(prefs[KEY_AUTO_LOCK_SECONDS] ?: 60),
            themeMode = ThemeMode.entries.firstOrNull { it.name == prefs[KEY_THEME_MODE] }
                ?: ThemeMode.SYSTEM,
            displayName = prefs[KEY_DISPLAY_NAME].orEmpty(),
            failedPinAttempts = prefs[KEY_FAILED_ATTEMPTS] ?: 0,
            pinLockoutUntilMs = prefs[KEY_LOCKOUT_UNTIL_MS] ?: 0L,
        )
    }

    suspend fun enableAppLockWithPin(pin: String) {
        val hash = PinHasher.hashPin(pin)
        dataStore.edit { prefs ->
            prefs[KEY_PIN_HASH] = hash
            prefs[KEY_PIN_LENGTH] = pin.length
            prefs[KEY_APP_LOCK_ENABLED] = true
            prefs[KEY_FAILED_ATTEMPTS] = 0
            prefs[KEY_LOCKOUT_UNTIL_MS] = 0L
        }
    }

    suspend fun changePin(currentPin: String, newPin: String): Boolean {
        if (!verifyPin(currentPin)) return false
        val newHash = PinHasher.hashPin(newPin)
        dataStore.edit { prefs ->
            prefs[KEY_PIN_HASH] = newHash
            prefs[KEY_PIN_LENGTH] = newPin.length
            prefs[KEY_FAILED_ATTEMPTS] = 0
            prefs[KEY_LOCKOUT_UNTIL_MS] = 0L
        }
        return true
    }

    suspend fun disableAppLock(currentPin: String): Boolean {
        if (!verifyPin(currentPin)) return false
        dataStore.edit { prefs ->
            prefs[KEY_APP_LOCK_ENABLED] = false
            prefs[KEY_BIOMETRIC_ENABLED] = false
            prefs.remove(KEY_PIN_HASH)
            prefs.remove(KEY_PIN_LENGTH)
            prefs[KEY_FAILED_ATTEMPTS] = 0
            prefs[KEY_LOCKOUT_UNTIL_MS] = 0L
        }
        return true
    }

    suspend fun verifyPin(pin: String, nowMs: Long = System.currentTimeMillis()): Boolean {
        val prefs = dataStore.data.first()
        val lockoutUntil = prefs[KEY_LOCKOUT_UNTIL_MS] ?: 0L
        if (nowMs < lockoutUntil) return false

        val storedHash = prefs[KEY_PIN_HASH] ?: return false
        val matched = PinHasher.verifyPin(pin, storedHash)
        dataStore.edit { mutable ->
            if (matched) {
                mutable[KEY_FAILED_ATTEMPTS] = 0
                mutable[KEY_LOCKOUT_UNTIL_MS] = 0L
            } else {
                val nextAttempts = (mutable[KEY_FAILED_ATTEMPTS] ?: 0) + 1
                mutable[KEY_FAILED_ATTEMPTS] = nextAttempts
                if (nextAttempts >= MAX_FAILED_ATTEMPTS) {
                    mutable[KEY_LOCKOUT_UNTIL_MS] = nowMs + LOCKOUT_DURATION_MS
                    mutable[KEY_FAILED_ATTEMPTS] = 0
                }
            }
        }
        return matched
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_BIOMETRIC_ENABLED] = enabled
        }
    }

    suspend fun setAutoLockTimeout(timeout: AutoLockTimeout) {
        dataStore.edit { prefs ->
            prefs[KEY_AUTO_LOCK_SECONDS] = timeout.seconds
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { prefs ->
            prefs[KEY_THEME_MODE] = mode.name
        }
    }

    suspend fun setDisplayName(name: String) {
        dataStore.edit { prefs ->
            val trimmed = name.trim().take(36)
            if (trimmed.isEmpty()) {
                prefs.remove(KEY_DISPLAY_NAME)
            } else {
                prefs[KEY_DISPLAY_NAME] = trimmed
            }
        }
    }

    suspend fun recordBackgroundTimestamp(timestampMs: Long) {
        dataStore.edit { prefs ->
            prefs[KEY_LAST_BACKGROUND_MS] = timestampMs
        }
    }

    suspend fun getLastBackgroundTimestamp(): Long {
        return dataStore.data.first()[KEY_LAST_BACKGROUND_MS] ?: 0L
    }

    suspend fun wipeAllPreferences() {
        dataStore.edit { prefs -> prefs.clear() }
    }

    companion object {
        const val MAX_FAILED_ATTEMPTS = 5
        const val LOCKOUT_DURATION_MS = 30_000L

        private val KEY_APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        private val KEY_PIN_HASH = stringPreferencesKey("pin_hash")
        private val KEY_PIN_LENGTH = intPreferencesKey("pin_length")
        private val KEY_BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        private val KEY_AUTO_LOCK_SECONDS = intPreferencesKey("auto_lock_seconds")
        private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        private val KEY_DISPLAY_NAME = stringPreferencesKey("display_name")
        private val KEY_LAST_BACKGROUND_MS = longPreferencesKey("last_background_ms")
        private val KEY_FAILED_ATTEMPTS = intPreferencesKey("failed_pin_attempts")
        private val KEY_LOCKOUT_UNTIL_MS = longPreferencesKey("pin_lockout_until_ms")
    }
}
