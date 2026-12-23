package com.linda.assistant.data

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

class LindaPrefs(context: Context) {
    private val prefs: SharedPreferences = try {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context,
            "linda_secure_prefs",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    } catch (_: Exception) {
        context.getSharedPreferences("linda_prefs_fallback", Context.MODE_PRIVATE)
    }

    var apiKey: String
        get() = prefs.getString("gemini_api_key", "") ?: ""
        set(value) = prefs.edit().putString("gemini_api_key", value.trim()).apply()

    var modelId: String
        get() = prefs.getString("gemini_model_id", "gemini-3.5-flash-lite") ?: "gemini-3.5-flash-lite"
        set(value) = prefs.edit().putString("gemini_model_id", value.trim()).apply()

    var onboardingCompleted: Boolean
        get() = prefs.getBoolean("onboarding_completed", false)
        set(value) = prefs.edit().putBoolean("onboarding_completed", value).apply()

    var voiceRepliesEnabled: Boolean
        get() = prefs.getBoolean("voice_replies_enabled", true)
        set(value) = prefs.edit().putBoolean("voice_replies_enabled", value).apply()
}
