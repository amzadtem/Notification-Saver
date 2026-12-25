package com.example.cleanup

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.NotificationSaverApp
import kotlinx.coroutines.flow.first

class CleanupWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val container = (applicationContext as? NotificationSaverApp)?.container ?: return Result.failure()
        val prefs = container.preferencesRepository.preferences.first()
        if (!prefs.autoDeleteEnabled) return Result.success()

        val now = System.currentTimeMillis()
        val expiredNotifications = container.notificationRepository.getExpiredNotifications(now)
        val expiredMedia = container.notificationRepository.getExpiredMedia(now)

        val errors = mutableListOf<String>()

        // Trigger cloud Google Sheets cleanup when Apps Script is configured
        if (container.sheetsApiClient.isValidAppsScriptUrl(prefs.sheetsWebAppUrl)) {
            val cloudRes = container.sheetsApiClient.triggerCloudCleanup(
                webAppUrl = prefs.sheetsWebAppUrl,
            )
            if (!cloudRes.ok) {
                errors.add("Sheets:${cloudRes.error}")
            }
        }

        val expiredIds = expiredNotifications.map { it.notificationId }.filter { it.isNotBlank() }
        val localMediaCount = expiredMedia.size
        container.notificationRepository.deleteExpiredLocalRecords(expiredIds, expiredMedia)

        val status = if (errors.isEmpty()) "SUCCESS" else "PARTIAL_FAILURE"
        container.notificationRepository.logCleanup(
            deletedNotifs = expiredNotifications.size,
            deletedMedia = localMediaCount,
            status = status,
            error = errors.joinToString("; "),
        )
        container.preferencesRepository.recordCleanupTimestamp(now)

        return if (errors.isEmpty()) Result.success() else Result.retry()
    }
}
