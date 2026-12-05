package com.notifybridge.app.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "notifications",
    indices = [
        Index(value = ["status"]),
        Index(value = ["receivedAt"]),
        Index(value = ["dedupHash", "receivedAt"])
    ]
)
data class NotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val packageName: String,
    val appName: String,
    val encryptedTitle: String,
    val encryptedMessage: String,
    val receivedAt: Long,
    val forwardedAt: Long? = null,
    val status: String,
    val filterReason: String? = null,
    val errorReason: String? = null,
    val retryCount: Int = 0,
    val dedupHash: String
)
