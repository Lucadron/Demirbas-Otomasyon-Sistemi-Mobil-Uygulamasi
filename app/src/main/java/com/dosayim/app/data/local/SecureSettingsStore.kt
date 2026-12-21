package com.dosayim.app.data.local

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * Hassas uygulama ayarlarını (Gemini API anahtarı vb.) şifreli olarak saklar.
 *
 * EncryptedSharedPreferences kullanır; anahtar cihazın Keystore'unda tutulur,
 * değerler diskte şifreli yazılır. Anahtar hiçbir zaman kaynak kodda tutulmaz.
 */
class SecureSettingsStore(context: Context) {

    private val prefs: SharedPreferences by lazy {
        val appContext = context.applicationContext
        val masterKey = MasterKey.Builder(appContext)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        EncryptedSharedPreferences.create(
            appContext,
            PREFS_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    var geminiApiKey: String
        get() = prefs.getString(KEY_GEMINI_API_KEY, "") ?: ""
        set(value) {
            prefs.edit().putString(KEY_GEMINI_API_KEY, value.trim()).apply()
        }

    var geminiModel: String
        get() {
            val stored = prefs.getString(KEY_GEMINI_MODEL, DEFAULT_MODEL)?.trim().orEmpty()
            // Artık kullanılamayan eski modelleri otomatik olarak güncel varsayılana taşı
            if (stored.isBlank() || stored in OUTDATED_MODELS) return DEFAULT_MODEL
            return stored
        }
        set(value) {
            val cleaned = value.trim().ifBlank { DEFAULT_MODEL }
            val normalized = if (cleaned in OUTDATED_MODELS) DEFAULT_MODEL else cleaned
            prefs.edit().putString(KEY_GEMINI_MODEL, normalized).apply()
        }

    fun hasApiKey(): Boolean = geminiApiKey.isNotBlank()

    companion object {
        private const val PREFS_NAME = "dosayim_secure_settings"
        private const val KEY_GEMINI_API_KEY = "gemini_api_key"
        private const val KEY_GEMINI_MODEL = "gemini_model"
        const val DEFAULT_MODEL = "gemini-3.8-flash"

        /** Google tarafından yeni kullanıcılara kapatılan / eskiyen modeller. */
        private val OUTDATED_MODELS = setOf("gemini-2.5-flash", "gemini-2.0-flash", "gemini-1.5-flash")
    }
}
