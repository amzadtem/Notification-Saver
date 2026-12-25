package com.example.service

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.NotificationSaverApp
import com.example.media.MediaExtractor
import com.example.notification.NotificationParser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Reliable NotificationListenerService that strictly enforces user-authorized per-app rules.
 * Only applications explicitly switched ON inside Notification Saver have their notifications
 * or accessible attachments saved and queued for synchronization.
 */
class NotificationCaptureService : NotificationListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        if (sbn == null) return

        val app = application as? NotificationSaverApp ?: return
        val container = app.container
        val pkg = sbn.packageName.orEmpty()
        if (pkg.isBlank()) return

        serviceScope.launch {
            val prefs = container.preferencesRepository.preferences.first()
            if (!prefs.autoSaveEnabled) return@launch
            if (prefs.ignoreOngoing && NotificationParser.isOngoingOrSummary(sbn)) return@launch

            // STRICT RULE: Only collect from apps explicitly enabled by the user
            val isAuthorized = container.notificationRepository.isPackageAuthorized(pkg)
            if (!isAuthorized) return@launch

            val deviceId = container.preferencesRepository.ensureDeviceId()
            val parsed = NotificationParser.parse(
                sbn = sbn,
                pm = packageManager,
                deviceId = deviceId,
                retentionPolicy = prefs.retentionPolicy,
            ) ?: return@launch

            val saved = container.notificationRepository.saveOrUpdateNotification(
                notification = parsed,
                suppressDuplicates = prefs.suppressDuplicates,
            ) ?: return@launch

            // Auto-download all accessible attachments and direct HTTPS media links
            if (prefs.autoDownloadMedia) {
                val extracted = MediaExtractor.extractAttachments(
                    context = applicationContext,
                    sbn = sbn,
                    notificationId = saved.notificationId,
                    appName = saved.appName,
                    deleteAt = saved.deleteAt,
                )
                val combinedText = listOf(saved.title, saved.text, saved.bigText, saved.conversationData)
                    .filter { it.isNotBlank() }
                    .joinToString("\n")
                val downloaded = MediaExtractor.downloadMediaFromUrls(
                    context = applicationContext,
                    text = combinedText,
                    notificationId = saved.notificationId,
                    packageName = saved.packageName,
                    appName = saved.appName,
                    deleteAt = saved.deleteAt,
                    wifiOnly = prefs.autoDownloadWifiOnly,
                )

                val allCandidates = extracted + downloaded
                if (allCandidates.isNotEmpty()) {
                    val existing = container.notificationRepository
                        .getMediaForNotification(saved.notificationId)
                        .map { it.originalFileName to it.fileSize }
                        .toMutableSet()
                    val uniqueNew = allCandidates.filter { media ->
                        val isNew = existing.add(media.originalFileName to media.fileSize)
                        if (!isNew && media.localPath.isNotBlank()) {
                            runCatching { java.io.File(media.localPath).delete() }
                        }
                        isNew
                    }
                    if (uniqueNew.isNotEmpty()) {
                        container.notificationRepository.insertMediaAttachments(saved.notificationId, uniqueNew)
                        if (prefs.autoExportToGallery) {
                            uniqueNew.forEach { media ->
                                MediaExtractor.exportToDeviceStorageSilent(applicationContext, media)
                            }
                        }
                    }
                }
            }

            // Trigger background sync if enabled
            if (prefs.autoSyncEnabled && prefs.sheetsWebAppUrl.isNotBlank()) {
                container.syncManager.enqueueImmediateSync(wifiOnly = prefs.wifiOnlySync)
            }
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        super.onNotificationRemoved(sbn)
        // Intentionally keep saved records when dismissed from shade so users don't lose history.
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }
}
