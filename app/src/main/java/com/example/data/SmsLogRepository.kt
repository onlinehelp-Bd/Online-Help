package com.example.data

import kotlinx.coroutines.flow.Flow

class SmsLogRepository(private val smsLogDao: SmsLogDao) {
    val allLogs: Flow<List<SmsLog>> = smsLogDao.getAllLogs()

    suspend fun insertLog(log: SmsLog) {
        smsLogDao.insertLog(log)
    }

    suspend fun clearLogs() {
        smsLogDao.clearLogs()
    }
}
