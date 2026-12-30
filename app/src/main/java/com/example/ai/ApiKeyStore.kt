package com.example.ai

import android.content.Context

private const val PREFS_NAME = "closeread_prefs"
private const val KEY_GEMINI_API_KEY = "user_gemini_api_key"

class ApiKeyStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    fun loadKey(): String = prefs.getString(KEY_GEMINI_API_KEY, "").orEmpty().trim()

    fun saveKey(key: String) {
        val cleaned = key.trim()
        if (cleaned.isEmpty()) {
            clearKey()
        } else {
            prefs.edit().putString(KEY_GEMINI_API_KEY, cleaned).apply()
        }
    }

    fun clearKey() {
        prefs.edit().remove(KEY_GEMINI_API_KEY).apply()
    }

    fun hasKey(): Boolean = loadKey().isNotEmpty()

    fun maskedPreview(): String {
        val key = loadKey()
        if (key.isEmpty()) return ""
        return if (key.length <= 6) {
            "•".repeat(key.length)
        } else {
            "••••${key.takeLast(4)}"
        }
    }
}
