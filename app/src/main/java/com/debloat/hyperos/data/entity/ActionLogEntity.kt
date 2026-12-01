package com.debloat.hyperos.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "action_logs",
    foreignKeys = [
        ForeignKey(
            entity = DebloatSessionEntity::class,
            parentColumns = ["sessionId"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("sessionId"),
        Index("packageName")
    ]
)
data class ActionLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val packageName: String,
    val appLabel: String,
    val actionType: String,
    val previousState: String,
    val newState: String,
    val isSuccess: Boolean,
    val errorMessage: String? = null,
    val timestamp: Long
)
