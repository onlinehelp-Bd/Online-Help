package com.example.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import android.util.Log
import com.example.data.AppDatabase
import com.example.data.SmsLog
import com.example.data.SmsSyncPrefs
import com.example.network.TelegramHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class SmsReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return

        val prefs = SmsSyncPrefs(context)
        if (!prefs.isEnabled) {
            Log.d("SmsReceiver", "Sms Sync is disabled in preferences.")
            return
        }

        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent) ?: return
        if (messages.isEmpty()) return

        val sender = messages[0].displayOriginatingAddress ?: "Unknown"
        val messageBody = messages.joinToString(separator = "") { it.displayMessageBody ?: "" }
        val timestamp = System.currentTimeMillis()

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
                val formattedTime = dateFormat.format(Date(timestamp))

                val telegramMessage = """
                    📱 *Incoming SMS Received*
                    *Sender:* `$sender`
                    *Time:* `$formattedTime`

                    *Message:*
                    $messageBody
                """.trimIndent()

                val result = TelegramHelper.sendMessage(
                    token = prefs.botToken,
                    chatId = prefs.chatId,
                    text = telegramMessage
                )

                val db = AppDatabase.getDatabase(context)
                val status = if (result.isSuccess) "SUCCESS" else "FAILED"
                val errorMsg = result.exceptionOrNull()?.message

                val log = SmsLog(
                    sender = sender,
                    message = messageBody,
                    timestamp = timestamp,
                    status = status,
                    errorMessage = errorMsg
                )
                db.smsLogDao().insertLog(log)

            } catch (e: Exception) {
                Log.e("SmsReceiver", "Error processing received SMS", e)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
