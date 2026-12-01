package com.debloat.hyperos.data.dao

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import com.debloat.hyperos.data.entity.ActionLogEntity
import com.debloat.hyperos.data.entity.DebloatSessionEntity
import kotlinx.coroutines.flow.Flow

data class SessionWithLogs(
    @Embedded val session: DebloatSessionEntity,
    @Relation(
        parentColumn = "sessionId",
        entityColumn = "sessionId"
    )
    val logs: List<ActionLogEntity>
)

@Dao
interface HistoryDao {

    @Transaction
    @Query("SELECT * FROM debloat_sessions ORDER BY timestamp DESC")
    fun observeAllSessionsWithLogs(): Flow<List<SessionWithLogs>>

    @Transaction
    @Query("SELECT * FROM debloat_sessions WHERE sessionId = :sessionId")
    suspend fun getSessionWithLogs(sessionId: Long): SessionWithLogs?

    @Insert
    suspend fun insertSession(session: DebloatSessionEntity): Long

    @Insert
    suspend fun insertActionLogs(logs: List<ActionLogEntity>)

    @Query("UPDATE debloat_sessions SET isRolledBack = :rolledBack WHERE sessionId = :sessionId")
    suspend fun markSessionRolledBack(sessionId: Long, rolledBack: Boolean = true)

    @Query("DELETE FROM debloat_sessions WHERE sessionId = :sessionId")
    suspend fun deleteSession(sessionId: Long)

    @Query("DELETE FROM debloat_sessions")
    suspend fun clearAllHistory()
}
