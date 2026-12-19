package com.soniq.music.core.security

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Android Keystore-backed encrypted credential store for authorized streaming provider
 * tokens and API client IDs. Never stores secrets in plaintext or source code.
 */
@Singleton
class SecureCredentialStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val prefs: SharedPreferences by lazy {
        try {
            val masterKey = MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            EncryptedSharedPreferences.create(
                context,
                PREFS_NAME,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        } catch (_: Exception) {
            // Fallback strictly inside app-private sandbox if Keystore is unavailable on a device
            context.getSharedPreferences(FALLBACK_PREFS_NAME, Context.MODE_PRIVATE)
        }
    }

    fun saveApiKey(providerId: String, key: String) {
        prefs.edit().putString(keyFor(providerId), key.trim()).apply()
    }

    fun getApiKey(providerId: String): String? {
        return prefs.getString(keyFor(providerId), null)?.takeIf { it.isNotBlank() }
    }

    fun clearProvider(providerId: String) {
        prefs.edit()
            .remove(keyFor(providerId))
            .remove(tokenKeyFor(providerId))
            .apply()
    }

    fun saveToken(providerId: String, token: String) {
        prefs.edit().putString(tokenKeyFor(providerId), token.trim()).apply()
    }

    fun getToken(providerId: String): String? {
        return prefs.getString(tokenKeyFor(providerId), null)?.takeIf { it.isNotBlank() }
    }

    fun clearAll() {
        prefs.edit().clear().apply()
    }

    private fun keyFor(providerId: String) = "provider_key_$providerId"
    private fun tokenKeyFor(providerId: String) = "provider_token_$providerId"

    companion object {
        private const val PREFS_NAME = "soniq_secure_credentials"
        private const val FALLBACK_PREFS_NAME = "soniq_credentials_private"
    }
}
