package com.example.network

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request

object TelegramHelper {
    private val client = OkHttpClient()

    suspend fun sendMessage(token: String, chatId: String, text: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val url = "https://api.telegram.org/bot$token/sendMessage"
            val formBody = FormBody.Builder()
                .add("chat_id", chatId)
                .add("text", text)
                .add("parse_mode", "Markdown")
                .build()

            val request = Request.Builder()
                .url(url)
                .post(formBody)
                .build()

            client.newCall(request).execute().use { response ->
                val bodyString = response.body?.string() ?: ""
                if (response.isSuccessful) {
                    Result.success(bodyString)
                } else {
                    Result.failure(Exception("HTTP Error ${response.code}: $bodyString"))
                }
            }
        } catch (e: Exception) {
            Log.e("TelegramHelper", "Failed to send message", e)
            Result.failure(e)
        }
    }
}
