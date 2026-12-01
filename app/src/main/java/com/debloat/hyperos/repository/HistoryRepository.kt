package com.debloat.hyperos.repository

import com.debloat.hyperos.data.dao.HistoryDao
import com.debloat.hyperos.data.dao.SessionWithLogs
import com.debloat.hyperos.data.entity.ActionLogEntity
import com.debloat.hyperos.data.entity.DebloatSessionEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

object ActionInverter {
    fun invertAction(actionType: String): String = when (actionType) {
        "UNINSTALL_USER_0" -> "RESTORE_EXISTING"
        "DISABLE_USER_0" -> "ENABLE"
        "RESTORE_EXISTING" -> "UNINSTALL_USER_0"
        "ENABLE" -> "DISABLE_USER_0"
        else -> actionType
    }
}

class HistoryRepository(
    private val historyDao: HistoryDao
) {
    fun observeHistory(): Flow<List<SessionWithLogs>> = historyDao.observeAllSessionsWithLogs()

    suspend fun recordSession(
        title: String,
        logs: List<ActionLogEntity>
    ): Long = withContext(Dispatchers.IO) {
        if (logs.isEmpty()) return@withContext 0L
        val successCount = logs.count { it.isSuccess }
        val session = DebloatSessionEntity(
            title = title,
            timestamp = System.currentTimeMillis(),
            totalCount = logs.size,
            successCount = successCount,
            isRolledBack = false
        )
        val sessionId = historyDao.insertSession(session)
        val logsWithSession = logs.map { it.copy(sessionId = sessionId) }
        historyDao.insertActionLogs(logsWithSession)
        sessionId
    }

    suspend fun getSessionWithLogs(sessionId: Long): SessionWithLogs? = withContext(Dispatchers.IO) {
        historyDao.getSessionWithLogs(sessionId)
    }

    suspend fun markSessionRolledBack(sessionId: Long) = withContext(Dispatchers.IO) {
        historyDao.markSessionRolledBack(sessionId, true)
    }

    suspend fun deleteSession(sessionId: Long) = withContext(Dispatchers.IO) {
        historyDao.deleteSession(sessionId)
    }

    suspend fun clearHistory() = withContext(Dispatchers.IO) {
        historyDao.clearAllHistory()
    }
}
