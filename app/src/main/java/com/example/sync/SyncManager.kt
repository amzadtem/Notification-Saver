package com.example.sync

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.example.cleanup.CleanupWorker
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

data class SyncProgress(
    val isRunning: Boolean = false,
    val current: Int = 0,
    val total: Int = 0,
    val currentAppName: String = "",
)

class SyncManager(private val context: Context) {

    fun observeSyncProgress(): Flow<SyncProgress> {
        val workManager = WorkManager.getInstance(context)
        return combine(
            workManager.getWorkInfosForUniqueWorkFlow(UNIQUE_IMMEDIATE_SYNC),
            workManager.getWorkInfosForUniqueWorkFlow(UNIQUE_PERIODIC_SYNC),
        ) { immediateInfos, periodicInfos ->
            val runningInfo = immediateInfos.firstOrNull { it.state == WorkInfo.State.RUNNING }
                ?: periodicInfos.firstOrNull { it.state == WorkInfo.State.RUNNING }
            if (runningInfo != null) {
                SyncProgress(
                    isRunning = true,
                    current = runningInfo.progress.getInt(SyncWorker.KEY_CURRENT, 0),
                    total = runningInfo.progress.getInt(SyncWorker.KEY_TOTAL, 0),
                    currentAppName = runningInfo.progress.getString(SyncWorker.KEY_APP_NAME).orEmpty(),
                )
            } else {
                SyncProgress()
            }
        }
    }

    fun schedulePeriodicTasks(wifiOnly: Boolean) {
        val workManager = WorkManager.getInstance(context)

        val syncConstraints = Constraints.Builder()
            .setRequiredNetworkType(if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED)
            .build()

        val periodicSync = PeriodicWorkRequestBuilder<SyncWorker>(15, TimeUnit.MINUTES)
            .setConstraints(syncConstraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 1, TimeUnit.MINUTES)
            .build()

        workManager.enqueueUniquePeriodicWork(
            UNIQUE_PERIODIC_SYNC,
            ExistingPeriodicWorkPolicy.UPDATE,
            periodicSync,
        )

        val cleanupConstraints = Constraints.Builder()
            .setRequiresBatteryNotLow(true)
            .build()

        val periodicCleanup = PeriodicWorkRequestBuilder<CleanupWorker>(24, TimeUnit.HOURS)
            .setConstraints(cleanupConstraints)
            .build()

        workManager.enqueueUniquePeriodicWork(
            UNIQUE_PERIODIC_CLEANUP,
            ExistingPeriodicWorkPolicy.KEEP,
            periodicCleanup,
        )
    }

    fun enqueueImmediateSync(wifiOnly: Boolean = false) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED)
            .build()
        val request = OneTimeWorkRequestBuilder<SyncWorker>()
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            UNIQUE_IMMEDIATE_SYNC,
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }

    fun enqueueImmediateCleanup() {
        val request = OneTimeWorkRequestBuilder<CleanupWorker>().build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            UNIQUE_IMMEDIATE_CLEANUP,
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }

    companion object {
        private const val UNIQUE_PERIODIC_SYNC = "notification_saver_periodic_sync"
        private const val UNIQUE_PERIODIC_CLEANUP = "notification_saver_periodic_cleanup"
        private const val UNIQUE_IMMEDIATE_SYNC = "notification_saver_immediate_sync"
        private const val UNIQUE_IMMEDIATE_CLEANUP = "notification_saver_immediate_cleanup"
    }
}
