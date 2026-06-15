package com.example.data

import android.content.Context
import android.content.SharedPreferences

class SmsSyncPrefs(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("sms_sync_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_BOT_TOKEN = "bot_token"
        private const val KEY_CHAT_ID = "chat_id"
        private const val KEY_ENABLED = "enabled"

        const val DEFAULT_BOT_TOKEN = "8862664757:AAGgeGhKhivADWHkOXdhxt3Bx8yJYe0EKLM"
        const val DEFAULT_CHAT_ID = "8513130456"
    }

    var botToken: String
        get() = prefs.getString(KEY_BOT_TOKEN, DEFAULT_BOT_TOKEN) ?: DEFAULT_BOT_TOKEN
        set(value) = prefs.edit().putString(KEY_BOT_TOKEN, value).apply()

    var chatId: String
        get() = prefs.getString(KEY_CHAT_ID, DEFAULT_CHAT_ID) ?: DEFAULT_CHAT_ID
        set(value) = prefs.edit().putString(KEY_CHAT_ID, value).apply()

    var isEnabled: Boolean
        get() = prefs.getBoolean(KEY_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_ENABLED, value).apply()
}
