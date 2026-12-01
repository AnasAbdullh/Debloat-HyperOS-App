package com.debloat.hyperos.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "debloat_sessions")
data class DebloatSessionEntity(
    @PrimaryKey(autoGenerate = true) val sessionId: Long = 0,
    val title: String,
    val timestamp: Long,
    val totalCount: Int,
    val successCount: Int,
    val isRolledBack: Boolean = false
)
