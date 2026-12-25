package com.example.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.NotificationSaverApp
import com.example.domain.model.SyncStatus
import kotlinx.coroutines.flow.first

class SyncWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val container = (applicationContext as? NotificationSaverApp)?.container ?: return Result.failure()
        val prefs = container.preferencesRepository.preferences.first()

        val sheetsConfigured = container.sheetsApiClient.isValidAppsScriptUrl(prefs.sheetsWebAppUrl)
        if (!sheetsConfigured) {
            return Result.success()
        }

        var hadFailure = false

        // Sync pending notification text records to Google Sheets via Apps Script
        val pending = container.notificationRepository.getPendingNotifications(limit = 50)
        val total = pending.size
        setProgress(
            workDataOf(
                KEY_CURRENT to 0,
                KEY_TOTAL to total,
                KEY_APP_NAME to "",
            ),
        )

        pending.forEachIndexed { index, item ->
            setProgress(
                workDataOf(
                    KEY_CURRENT to (index + 1),
                    KEY_TOTAL to total,
                    KEY_APP_NAME to item.appName,
                ),
            )
            val result = container.sheetsApiClient.saveNotification(
                webAppUrl = prefs.sheetsWebAppUrl,
                item = item,
            )
            if (result.ok) {
                container.notificationRepository.markNotificationSyncStatus(item.notificationId, SyncStatus.SYNCED)
                container.notificationRepository.logSync(item.notificationId, "SAVE_TEXT", "SUCCESS")
            } else {
                hadFailure = true
                container.notificationRepository.markNotificationSyncStatus(item.notificationId, SyncStatus.FAILED)
                container.notificationRepository.logSync(item.notificationId, "SAVE_TEXT", "FAILED", result.error)
            }
        }

        val now = System.currentTimeMillis()
        container.preferencesRepository.recordSyncResult(
            timestamp = now,
            status = if (hadFailure) "PARTIAL_FAILURE" else "SUCCESS",
        )

        return if (hadFailure) Result.retry() else Result.success()
    }

    companion object {
        const val KEY_CURRENT = "sync_progress_current"
        const val KEY_TOTAL = "sync_progress_total"
        const val KEY_APP_NAME = "sync_progress_app_name"
    }
}
