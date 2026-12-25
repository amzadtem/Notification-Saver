package com.example.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "saved_notifications",
    indices = [
        Index(value = ["notificationId"], unique = true),
        Index(value = ["timestamp"]),
        Index(value = ["packageName"]),
        Index(value = ["syncStatus"]),
        Index(value = ["deleteAt"]),
    ],
)
data class SavedNotification(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val notificationId: String = "",
    val notificationKey: String = "",
    val packageName: String,
    val appName: String,
    val title: String,
    val text: String,
    val bigText: String = "",
    val subText: String = "",
    val summaryText: String = "",
    val conversationData: String = "",
    val category: String,
    val timestamp: Long,
    val mediaAvailable: Boolean = false,
    val mediaCount: Int = 0,
    val syncStatus: String = "PENDING",
    val deleteAt: Long = 0L,
    val deviceId: String = "",
    val isStarred: Boolean = false,
    val isArchived: Boolean = false,
    val createdAt: Long = timestamp,
    val updatedAt: Long = timestamp,
)

@Entity(
    tableName = "media_attachments",
    indices = [
        Index(value = ["notificationId"]),
        Index(value = ["uploadStatus"]),
        Index(value = ["deleteAt"]),
    ],
)
data class MediaAttachment(
    @PrimaryKey val mediaId: String,
    val notificationId: String,
    val packageName: String,
    val appName: String,
    val originalFileName: String,
    val mimeType: String,
    val mediaType: String, // IMAGE, VIDEO, DOCUMENT, OTHER
    val fileSize: Long,
    val localPath: String,
    val uploadStatus: String = "LOCAL", // LOCAL, SYNCED, FAILED, UNAVAILABLE
    val uploadedAt: Long = 0L,
    val deleteAt: Long = 0L,
)

@Entity(tableName = "authorized_apps")
data class AuthorizedApp(
    @PrimaryKey val packageName: String,
    val appName: String,
    val isEnabled: Boolean = false,
    val totalNotifications: Int = 0,
    val firstReceivedAt: Long = 0L,
    val lastReceivedAt: Long = 0L,
)

@Entity(
    tableName = "sync_logs",
    indices = [Index(value = ["timestamp"])],
)
data class SyncLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val notificationId: String,
    val operation: String,
    val status: String,
    val errorMessage: String = "",
    val timestamp: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "cleanup_logs",
    indices = [Index(value = ["timestamp"])],
)
data class CleanupLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val deletedNotificationCount: Int,
    val deletedMediaCount: Int,
    val status: String,
    val errorMessage: String = "",
    val timestamp: Long = System.currentTimeMillis(),
)

data class AppStat(
    val packageName: String,
    val appName: String,
    val count: Int,
)
