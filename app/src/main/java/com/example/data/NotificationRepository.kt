package com.example.data

import com.example.domain.model.RetentionPolicy
import com.example.domain.model.SyncStatus
import kotlinx.coroutines.flow.Flow
import java.io.File

class NotificationRepository(
    private val notificationDao: NotificationDao,
    private val mediaDao: MediaDao,
    private val authorizedAppDao: AuthorizedAppDao,
    private val logDao: LogDao,
) {
    val allNotifications: Flow<List<SavedNotification>> = notificationDao.observeAll()
    val allMedia: Flow<List<MediaAttachment>> = mediaDao.observeAll()
    val appStats: Flow<List<AppStat>> = notificationDao.observeAppStats()
    val authorizedApps: Flow<List<AuthorizedApp>> = authorizedAppDao.observeAll()
    val syncLogs: Flow<List<SyncLog>> = logDao.observeSyncLogs()
    val cleanupLogs: Flow<List<CleanupLog>> = logDao.observeCleanupLogs()
    val totalLocalMediaSizeBytes: Flow<Long> = mediaDao.observeTotalLocalSize()
    val pendingMediaSizeBytes: Flow<Long> = mediaDao.observePendingSize()

    fun observeMediaForNotification(notificationId: String): Flow<List<MediaAttachment>> =
        mediaDao.observeForNotification(notificationId)

    suspend fun getMediaForNotification(notificationId: String): List<MediaAttachment> =
        mediaDao.getForNotification(notificationId)

    suspend fun isPackageAuthorized(packageName: String): Boolean {
        return authorizedAppDao.isPackageEnabled(packageName) == true
    }

    suspend fun upsertAuthorizedApp(app: AuthorizedApp) {
        authorizedAppDao.upsert(app)
    }

    suspend fun setAppEnabled(packageName: String, appName: String, enabled: Boolean) {
        val existing = authorizedAppDao.getApp(packageName)
        if (existing == null) {
            authorizedAppDao.upsert(
                AuthorizedApp(
                    packageName = packageName,
                    appName = appName,
                    isEnabled = enabled,
                )
            )
        } else {
            authorizedAppDao.setEnabled(packageName, enabled)
        }
    }

    suspend fun setAllAppsEnabled(enabled: Boolean, knownApps: List<Pair<String, String>>) {
        knownApps.forEach { (pkg, name) ->
            setAppEnabled(pkg, name, enabled)
        }
    }

    suspend fun saveOrUpdateNotification(
        notification: SavedNotification,
        suppressDuplicates: Boolean,
    ): SavedNotification? {
        // Update in-place if same notificationKey arrived recently (avoids duplicate records on edits)
        if (notification.notificationKey.isNotBlank()) {
            val recentSameKey = notificationDao.getRecentByKey(
                key = notification.notificationKey,
                since = notification.timestamp - UPDATE_WINDOW_MS,
            )
            if (recentSameKey != null && recentSameKey.title == notification.title && recentSameKey.text == notification.text) {
                return null
            }
            if (recentSameKey != null && recentSameKey.packageName == notification.packageName) {
                val updated = recentSameKey.copy(
                    title = notification.title,
                    text = notification.text,
                    bigText = notification.bigText.ifBlank { recentSameKey.bigText },
                    subText = notification.subText.ifBlank { recentSameKey.subText },
                    summaryText = notification.summaryText.ifBlank { recentSameKey.summaryText },
                    conversationData = notification.conversationData.ifBlank { recentSameKey.conversationData },
                    updatedAt = notification.timestamp,
                    syncStatus = SyncStatus.PENDING.value,
                )
                notificationDao.update(updated)
                return updated
            }
        }

        if (suppressDuplicates) {
            val count = notificationDao.countRecentDuplicate(
                packageName = notification.packageName,
                title = notification.title,
                text = notification.text,
                sinceTimestamp = notification.timestamp - DUPLICATE_WINDOW_MS,
            )
            if (count > 0) return null
        }

        val id = notificationDao.insert(notification)
        authorizedAppDao.recordNotification(
            packageName = notification.packageName,
            appName = notification.appName,
            timestamp = notification.timestamp,
        )
        return notification.copy(id = id)
    }

    suspend fun insertMediaAttachments(
        notificationId: String,
        attachments: List<MediaAttachment>,
    ) {
        if (attachments.isEmpty()) return
        attachments.forEach { mediaDao.insert(it) }
        val totalCount = mediaDao.getForNotification(notificationId).size
        notificationDao.updateMediaCount(notificationId, totalCount)
    }

    suspend fun getPendingNotifications(limit: Int = 50): List<SavedNotification> =
        notificationDao.getPendingSync(limit)

    suspend fun getPendingMediaUploads(limit: Int = 25): List<MediaAttachment> =
        mediaDao.getPendingUploads(limit)

    suspend fun markNotificationSyncStatus(notificationId: String, status: SyncStatus) {
        notificationDao.updateSyncStatus(notificationId, status.value)
    }

    suspend fun updateMediaAttachment(media: MediaAttachment) {
        mediaDao.update(media)
    }

    suspend fun logSync(notificationId: String, operation: String, status: String, error: String = "") {
        logDao.insertSyncLog(
            SyncLog(
                notificationId = notificationId,
                operation = operation,
                status = status,
                errorMessage = error,
            )
        )
    }

    suspend fun logCleanup(deletedNotifs: Int, deletedMedia: Int, status: String, error: String = "") {
        logDao.insertCleanupLog(
            CleanupLog(
                deletedNotificationCount = deletedNotifs,
                deletedMediaCount = deletedMedia,
                status = status,
                errorMessage = error,
            )
        )
    }

    suspend fun recalculateRetention(policy: RetentionPolicy) {
        val now = System.currentTimeMillis()
        val nonExpired = notificationDao.getNonExpired(now)
        nonExpired.forEach { item ->
            val newDeleteAt = policy.calculateDeleteAt(item.timestamp)
            notificationDao.updateDeleteAt(item.id, newDeleteAt)
            mediaDao.updateDeleteAtForNotification(item.notificationId, newDeleteAt)
        }
    }

    suspend fun getExpiredNotifications(now: Long): List<SavedNotification> =
        notificationDao.getExpired(now)

    suspend fun getExpiredMedia(now: Long): List<MediaAttachment> =
        mediaDao.getExpired(now)

    suspend fun toggleStar(id: Long, currentStarred: Boolean) {
        notificationDao.setStarred(id, !currentStarred)
    }

    suspend fun toggleArchive(id: Long, currentArchived: Boolean) {
        notificationDao.setArchived(id, !currentArchived)
    }

    suspend fun deleteById(id: Long, notificationId: String) {
        val media = mediaDao.getForNotification(notificationId)
        deleteLocalFiles(media)
        mediaDao.deleteForNotification(notificationId)
        notificationDao.deleteById(id)
    }

    suspend fun deleteBulk(items: List<SavedNotification>) {
        if (items.isEmpty()) return
        val notifIds = items.map { it.notificationId }.filter { it.isNotBlank() }
        notifIds.forEach { nId ->
            deleteLocalFiles(mediaDao.getForNotification(nId))
        }
        if (notifIds.isNotEmpty()) {
            mediaDao.deleteForNotifications(notifIds)
        }
        notificationDao.deleteByIds(items.map { it.id })
    }

    suspend fun archiveBulk(ids: List<Long>, archived: Boolean) {
        ids.forEach { notificationDao.setArchived(it, archived) }
    }

    suspend fun deleteExpiredLocalRecords(
        expiredNotificationIds: List<String>,
        expiredMedia: List<MediaAttachment>,
    ) {
        deleteLocalFiles(expiredMedia)
        expiredMedia.forEach { mediaDao.deleteById(it.mediaId) }
        if (expiredNotificationIds.isNotEmpty()) {
            notificationDao.deleteByNotificationIds(expiredNotificationIds)
        }
        logDao.pruneSyncLogs(System.currentTimeMillis() - 30L * 86_400_000L)
    }

    suspend fun deleteAll(mediaRootDir: File) {
        if (mediaRootDir.exists()) {
            mediaRootDir.listFiles()?.forEach { runCatching { it.deleteRecursively() } }
        }
        mediaDao.deleteAll()
        notificationDao.deleteAll()
    }

    private fun deleteLocalFiles(attachments: List<MediaAttachment>) {
        attachments.forEach { media ->
            if (media.localPath.isNotBlank()) {
                runCatching {
                    val file = File(media.localPath)
                    if (file.exists()) file.delete()
                }
            }
        }
    }

    companion object {
        private const val DUPLICATE_WINDOW_MS = 30_000L
        private const val UPDATE_WINDOW_MS = 600_000L // 10 min update window for same key
    }
}
