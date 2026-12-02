package com.example.security

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.sessionDataStore: DataStore<Preferences> by preferencesDataStore(name = "apexvault_session")

data class SessionState(
    val userId: String? = null,
    val isAdminSessionActive: Boolean = false
)

class SessionManager(private val context: Context) {
    private object Keys {
        val ENCRYPTED_UID = stringPreferencesKey("enc_uid")
        val ADMIN_SESSION = booleanPreferencesKey("admin_session_active")
        val ADMIN_PIN_HASH = stringPreferencesKey("admin_pin_hash")
        val ADMIN_PIN_SALT = stringPreferencesKey("admin_pin_salt")
    }

    val sessionFlow: Flow<SessionState> = context.sessionDataStore.data.map { prefs ->
        val encryptedUid = prefs[Keys.ENCRYPTED_UID]
        val decryptedUid = encryptedUid?.let { CryptoVault.decrypt(it) }?.takeIf { it.isNotBlank() }
        val hasPin = !prefs[Keys.ADMIN_PIN_HASH].isNullOrBlank() && !prefs[Keys.ADMIN_PIN_SALT].isNullOrBlank()
        SessionState(
            userId = decryptedUid,
            isAdminSessionActive = decryptedUid != null && hasPin && (prefs[Keys.ADMIN_SESSION] == true)
        )
    }

    val hasAdminPinFlow: Flow<Boolean> = context.sessionDataStore.data.map { prefs ->
        !prefs[Keys.ADMIN_PIN_HASH].isNullOrBlank() && !prefs[Keys.ADMIN_PIN_SALT].isNullOrBlank()
    }

    suspend fun hasAdminPin(): Boolean = hasAdminPinFlow.first()

    suspend fun setAdminPin(pinOrPassword: String) {
        val clean = pinOrPassword.trim()
        require(clean.length >= 6) { "Admin PIN / Password must be at least 6 characters." }
        val salt = CryptoVault.generateSaltBase64()
        val hash = CryptoVault.hashPassword(clean, salt)
        context.sessionDataStore.edit { prefs ->
            prefs[Keys.ADMIN_PIN_SALT] = salt
            prefs[Keys.ADMIN_PIN_HASH] = hash
        }
    }

    suspend fun verifyAdminPin(pinOrPassword: String): Boolean {
        val prefs = context.sessionDataStore.data.first()
        val salt = prefs[Keys.ADMIN_PIN_SALT] ?: return false
        val hash = prefs[Keys.ADMIN_PIN_HASH] ?: return false
        return CryptoVault.verifyPassword(pinOrPassword.trim(), salt, hash)
    }

    suspend fun verifyAndUnlockAdmin(pinOrPassword: String): Boolean {
        val ok = verifyAdminPin(pinOrPassword)
        if (ok) {
            context.sessionDataStore.edit { prefs ->
                prefs[Keys.ADMIN_SESSION] = true
            }
        }
        return ok
    }

    suspend fun saveUserSession(userId: String, isAdminSession: Boolean = false) {
        val encrypted = CryptoVault.encrypt(userId)
        context.sessionDataStore.edit { prefs ->
            prefs[Keys.ENCRYPTED_UID] = encrypted
            prefs[Keys.ADMIN_SESSION] = isAdminSession
        }
    }

    suspend fun setAdminSessionActive(active: Boolean) {
        context.sessionDataStore.edit { prefs ->
            prefs[Keys.ADMIN_SESSION] = active
        }
    }

    suspend fun clearSession() {
        context.sessionDataStore.edit { prefs ->
            prefs.remove(Keys.ENCRYPTED_UID)
            prefs.remove(Keys.ADMIN_SESSION)
        }
    }
}
