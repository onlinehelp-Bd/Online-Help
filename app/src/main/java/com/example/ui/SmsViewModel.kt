package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.SmsLog
import com.example.data.SmsLogRepository
import com.example.data.SmsSyncPrefs
import com.example.network.TelegramHelper
import com.example.service.SmsForwardingService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SmsViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val repository = SmsLogRepository(db.smsLogDao())
    private val prefs = SmsSyncPrefs(application)

    private val _botTokenState = MutableStateFlow(prefs.botToken)
    val botTokenState: StateFlow<String> = _botTokenState.asStateFlow()

    private val _chatIdState = MutableStateFlow(prefs.chatId)
    val chatIdState: StateFlow<String> = _chatIdState.asStateFlow()

    private val _isServiceActive = MutableStateFlow(prefs.isEnabled)
    val isServiceActive: StateFlow<Boolean> = _isServiceActive.asStateFlow()

    val allLogs: StateFlow<List<SmsLog>> = repository.allLogs
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _testSendStatus = MutableStateFlow<TestSendStatus>(TestSendStatus.Idle)
    val testSendStatus: StateFlow<TestSendStatus> = _testSendStatus.asStateFlow()

    init {
        // If enabled and service not running, start it
        if (_isServiceActive.value) {
            SmsForwardingService.startService(application)
        }
    }

    fun updateBotToken(token: String) {
        _botTokenState.value = token
        prefs.botToken = token
    }

    fun updateChatId(chatId: String) {
        _chatIdState.value = chatId
        prefs.chatId = chatId
    }

    fun toggleService(active: Boolean) {
        _isServiceActive.value = active
        prefs.isEnabled = active
        if (active) {
            SmsForwardingService.startService(getApplication())
        } else {
            SmsForwardingService.stopService(getApplication())
        }
    }

    fun sendTestMessage(messageText: String) = viewModelScope.launch {
        _testSendStatus.value = TestSendStatus.Sending
        val result = TelegramHelper.sendMessage(
            token = _botTokenState.value,
            chatId = _chatIdState.value,
            text = "🧪 *SMS Sync Live Test*\n\n$messageText"
        )

        if (result.isSuccess) {
            _testSendStatus.value = TestSendStatus.Success
            repository.insertLog(
                SmsLog(
                    sender = "TEST SENDER",
                    message = "[Test Message] $messageText",
                    status = "SUCCESS"
                )
            )
        } else {
            val errorMsg = result.exceptionOrNull()?.message ?: "Unknown error"
            _testSendStatus.value = TestSendStatus.Error(errorMsg)
            repository.insertLog(
                SmsLog(
                    sender = "TEST SENDER",
                    message = "[Test Message] $messageText",
                    status = "FAILED",
                    errorMessage = errorMsg
                )
            )
        }
    }

    fun resetTestStatus() {
        _testSendStatus.value = TestSendStatus.Idle
    }

    fun clearLogHistory() = viewModelScope.launch {
        repository.clearLogs()
    }
}

sealed class TestSendStatus {
    object Idle : TestSendStatus()
    object Sending : TestSendStatus()
    object Success : TestSendStatus()
    data class Error(val message: String) : TestSendStatus()
}
