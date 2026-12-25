package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface NotificationDao {

    @Query("SELECT * FROM saved_notifications ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<SavedNotification>>

    @Query("SELECT * FROM saved_notifications WHERE isArchived = 0 ORDER BY timestamp DESC")
    fun observeActive(): Flow<List<SavedNotification>>

    @Query("SELECT * FROM saved_notifications ORDER BY timestamp DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<SavedNotification>>

    @Query(
        """
        SELECT packageName, appName, COUNT(*) AS count
        FROM saved_notifications
        GROUP BY packageName
        ORDER BY count DESC
        """
    )
    fun observeAppStats(): Flow<List<AppStat>>

    @Query("SELECT * FROM saved_notifications WHERE notificationId = :notificationId LIMIT 1")
    suspend fun getByNotificationId(notificationId: String): SavedNotification?

    @Query("SELECT * FROM saved_notifications WHERE notificationKey = :key AND timestamp >= :since LIMIT 1")
    suspend fun getRecentByKey(key: String, since: Long): SavedNotification?

    @Query("SELECT * FROM saved_notifications WHERE syncStatus IN ('PENDING', 'FAILED') ORDER BY timestamp ASC LIMIT :limit")
    suspend fun getPendingSync(limit: Int = 50): List<SavedNotification>

    @Query("SELECT * FROM saved_notifications WHERE deleteAt > 0 AND deleteAt <= :nowMillis")
    suspend fun getExpired(nowMillis: Long): List<SavedNotification>

    @Query("SELECT * FROM saved_notifications WHERE deleteAt > :nowMillis OR deleteAt = 0")
    suspend fun getNonExpired(nowMillis: Long): List<SavedNotification>

    @Query(
        """
        SELECT COUNT(*) FROM saved_notifications
        WHERE packageName = :packageName
          AND title = :title
          AND text = :text
          AND timestamp >= :sinceTimestamp
        """
    )
    suspend fun countRecentDuplicate(
        packageName: String,
        title: String,
        text: String,
        sinceTimestamp: Long,
    ): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(notification: SavedNotification): Long

    @Update
    suspend fun update(notification: SavedNotification)

    @Query("UPDATE saved_notifications SET syncStatus = :status, updatedAt = :updatedAt WHERE notificationId = :notificationId")
    suspend fun updateSyncStatus(notificationId: String, status: String, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE saved_notifications SET deleteAt = :deleteAt WHERE id = :id")
    suspend fun updateDeleteAt(id: Long, deleteAt: Long)

    @Query("UPDATE saved_notifications SET mediaAvailable = 1, mediaCount = :count WHERE notificationId = :notificationId")
    suspend fun updateMediaCount(notificationId: String, count: Int)

    @Query("UPDATE saved_notifications SET isStarred = :starred WHERE id = :id")
    suspend fun setStarred(id: Long, starred: Boolean)

    @Query("UPDATE saved_notifications SET isArchived = :archived WHERE id = :id")
    suspend fun setArchived(id: Long, archived: Boolean)

    @Query("DELETE FROM saved_notifications WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM saved_notifications WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)

    @Query("DELETE FROM saved_notifications WHERE notificationId IN (:notificationIds)")
    suspend fun deleteByNotificationIds(notificationIds: List<String>)

    @Query("DELETE FROM saved_notifications WHERE deleteAt > 0 AND deleteAt <= :nowMillis")
    suspend fun deleteExpired(nowMillis: Long): Int

    @Query("DELETE FROM saved_notifications")
    suspend fun deleteAll()
}

@Dao
interface MediaDao {
    @Query("SELECT * FROM media_attachments ORDER BY uploadedAt DESC")
    fun observeAll(): Flow<List<MediaAttachment>>

    @Query("SELECT * FROM media_attachments WHERE notificationId = :notificationId")
    suspend fun getForNotification(notificationId: String): List<MediaAttachment>

    @Query("SELECT * FROM media_attachments WHERE uploadStatus IN ('PENDING', 'FAILED') LIMIT :limit")
    suspend fun getPendingUploads(limit: Int = 25): List<MediaAttachment>

    @Query("SELECT * FROM media_attachments WHERE deleteAt > 0 AND deleteAt <= :nowMillis")
    suspend fun getExpired(nowMillis: Long): List<MediaAttachment>

    @Query("SELECT * FROM media_attachments WHERE notificationId = :notificationId")
    fun observeForNotification(notificationId: String): Flow<List<MediaAttachment>>

    @Query("SELECT COALESCE(SUM(fileSize), 0) FROM media_attachments WHERE localPath != ''")
    fun observeTotalLocalSize(): Flow<Long>

    @Query("SELECT COALESCE(SUM(fileSize), 0) FROM media_attachments WHERE uploadStatus IN ('PENDING', 'FAILED')")
    fun observePendingSize(): Flow<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(media: MediaAttachment)

    @Update
    suspend fun update(media: MediaAttachment)

    @Query("UPDATE media_attachments SET deleteAt = :deleteAt WHERE notificationId = :notificationId")
    suspend fun updateDeleteAtForNotification(notificationId: String, deleteAt: Long)

    @Query("DELETE FROM media_attachments WHERE notificationId = :notificationId")
    suspend fun deleteForNotification(notificationId: String)

    @Query("DELETE FROM media_attachments WHERE notificationId IN (:notificationIds)")
    suspend fun deleteForNotifications(notificationIds: List<String>)

    @Query("DELETE FROM media_attachments WHERE mediaId = :mediaId")
    suspend fun deleteById(mediaId: String)

    @Query("DELETE FROM media_attachments")
    suspend fun deleteAll()
}

@Dao
interface AuthorizedAppDao {
    @Query("SELECT * FROM authorized_apps ORDER BY appName ASC")
    fun observeAll(): Flow<List<AuthorizedApp>>

    @Query("SELECT packageName FROM authorized_apps WHERE isEnabled = 1")
    fun observeEnabledPackages(): Flow<List<String>>

    @Query("SELECT * FROM authorized_apps WHERE packageName = :packageName LIMIT 1")
    suspend fun getApp(packageName: String): AuthorizedApp?

    @Query("SELECT isEnabled FROM authorized_apps WHERE packageName = :packageName LIMIT 1")
    suspend fun isPackageEnabled(packageName: String): Boolean?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(app: AuthorizedApp)

    @Query("UPDATE authorized_apps SET isEnabled = :enabled WHERE packageName = :packageName")
    suspend fun setEnabled(packageName: String, enabled: Boolean)

    @Query("UPDATE authorized_apps SET isEnabled = :enabled")
    suspend fun setAllEnabled(enabled: Boolean)

    @Query(
        """
        UPDATE authorized_apps
        SET totalNotifications = totalNotifications + 1,
            firstReceivedAt = CASE WHEN firstReceivedAt = 0 THEN :timestamp ELSE firstReceivedAt END,
            lastReceivedAt = :timestamp,
            appName = :appName
        WHERE packageName = :packageName
        """
    )
    suspend fun recordNotification(packageName: String, appName: String, timestamp: Long)
}

@Dao
interface LogDao {
    @Query("SELECT * FROM sync_logs ORDER BY timestamp DESC LIMIT 100")
    fun observeSyncLogs(): Flow<List<SyncLog>>

    @Query("SELECT * FROM cleanup_logs ORDER BY timestamp DESC LIMIT 50")
    fun observeCleanupLogs(): Flow<List<CleanupLog>>

    @Insert
    suspend fun insertSyncLog(log: SyncLog)

    @Insert
    suspend fun insertCleanupLog(log: CleanupLog)

    @Query("DELETE FROM sync_logs WHERE timestamp < :cutoff")
    suspend fun pruneSyncLogs(cutoff: Long)
}
