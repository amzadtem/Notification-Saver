package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        SavedNotification::class,
        MediaAttachment::class,
        AuthorizedApp::class,
        SyncLog::class,
        CleanupLog::class,
    ],
    version = 3,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun notificationDao(): NotificationDao
    abstract fun mediaDao(): MediaDao
    abstract fun authorizedAppDao(): AuthorizedAppDao
    abstract fun logDao(): LogDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE saved_notifications ADD COLUMN notificationId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE saved_notifications ADD COLUMN notificationKey TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE saved_notifications ADD COLUMN bigText TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE saved_notifications ADD COLUMN subText TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE saved_notifications ADD COLUMN summaryText TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE saved_notifications ADD COLUMN conversationData TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE saved_notifications ADD COLUMN mediaAvailable INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE saved_notifications ADD COLUMN mediaCount INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE saved_notifications ADD COLUMN syncStatus TEXT NOT NULL DEFAULT 'PENDING'")
                db.execSQL("ALTER TABLE saved_notifications ADD COLUMN deleteAt INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE saved_notifications ADD COLUMN deviceId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE saved_notifications ADD COLUMN isArchived INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE saved_notifications ADD COLUMN createdAt INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE saved_notifications ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE saved_notifications SET notificationId = 'legacy_' || id, createdAt = timestamp, updatedAt = timestamp WHERE notificationId = ''")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_saved_notifications_notificationId ON saved_notifications(notificationId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_saved_notifications_syncStatus ON saved_notifications(syncStatus)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_saved_notifications_deleteAt ON saved_notifications(deleteAt)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS media_attachments (
                        mediaId TEXT NOT NULL PRIMARY KEY,
                        notificationId TEXT NOT NULL,
                        packageName TEXT NOT NULL,
                        appName TEXT NOT NULL,
                        originalFileName TEXT NOT NULL,
                        mimeType TEXT NOT NULL,
                        mediaType TEXT NOT NULL,
                        fileSize INTEGER NOT NULL,
                        localPath TEXT NOT NULL,
                        driveFileId TEXT NOT NULL,
                        driveFileUrl TEXT NOT NULL,
                        uploadStatus TEXT NOT NULL,
                        uploadedAt INTEGER NOT NULL,
                        deleteAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_media_attachments_notificationId ON media_attachments(notificationId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_media_attachments_uploadStatus ON media_attachments(uploadStatus)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_media_attachments_deleteAt ON media_attachments(deleteAt)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS authorized_apps (
                        packageName TEXT NOT NULL PRIMARY KEY,
                        appName TEXT NOT NULL,
                        isEnabled INTEGER NOT NULL,
                        totalNotifications INTEGER NOT NULL,
                        firstReceivedAt INTEGER NOT NULL,
                        lastReceivedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS sync_logs (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        notificationId TEXT NOT NULL,
                        operation TEXT NOT NULL,
                        status TEXT NOT NULL,
                        errorMessage TEXT NOT NULL,
                        timestamp INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sync_logs_timestamp ON sync_logs(timestamp)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS cleanup_logs (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        deletedNotificationCount INTEGER NOT NULL,
                        deletedMediaCount INTEGER NOT NULL,
                        status TEXT NOT NULL,
                        errorMessage TEXT NOT NULL,
                        timestamp INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_cleanup_logs_timestamp ON cleanup_logs(timestamp)")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS media_attachments_new (
                        mediaId TEXT NOT NULL PRIMARY KEY,
                        notificationId TEXT NOT NULL,
                        packageName TEXT NOT NULL,
                        appName TEXT NOT NULL,
                        originalFileName TEXT NOT NULL,
                        mimeType TEXT NOT NULL,
                        mediaType TEXT NOT NULL,
                        fileSize INTEGER NOT NULL,
                        localPath TEXT NOT NULL,
                        uploadStatus TEXT NOT NULL,
                        uploadedAt INTEGER NOT NULL,
                        deleteAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO media_attachments_new (
                        mediaId, notificationId, packageName, appName, originalFileName,
                        mimeType, mediaType, fileSize, localPath, uploadStatus, uploadedAt, deleteAt
                    )
                    SELECT mediaId, notificationId, packageName, appName, originalFileName,
                           mimeType, mediaType, fileSize, localPath, 'LOCAL', uploadedAt, deleteAt
                    FROM media_attachments
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE media_attachments")
                db.execSQL("ALTER TABLE media_attachments_new RENAME TO media_attachments")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_media_attachments_notificationId ON media_attachments(notificationId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_media_attachments_uploadStatus ON media_attachments(uploadStatus)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_media_attachments_deleteAt ON media_attachments(deleteAt)")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "notification_saver.db",
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
