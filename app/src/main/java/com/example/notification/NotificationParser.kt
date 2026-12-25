package com.example.notification

import android.app.Notification
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat
import com.example.data.SavedNotification
import com.example.domain.model.RetentionPolicy
import com.example.domain.model.SyncStatus
import java.util.UUID

object NotificationParser {

    fun parse(
        sbn: StatusBarNotification,
        pm: PackageManager,
        deviceId: String,
        retentionPolicy: RetentionPolicy,
    ): SavedNotification? {
        val notification = sbn.notification ?: return null
        val extras = notification.extras ?: return null

        val pkg = sbn.packageName.orEmpty()
        if (pkg.isBlank()) return null

        val appName = resolveAppName(pm, pkg)
        val rawTitle = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim().orEmpty()
        val normalText = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        val subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()?.trim().orEmpty()
        val summaryText = extras.getCharSequence(Notification.EXTRA_SUMMARY_TEXT)?.toString()?.trim().orEmpty()
        val conversationData = extractMessagingStyleLines(notification, extras)

        val primaryBody = when {
            bigText.isNotBlank() -> bigText
            conversationData.isNotBlank() -> conversationData
            normalText.isNotBlank() -> normalText
            summaryText.isNotBlank() -> summaryText
            else -> subText
        }

        if (rawTitle.isBlank() && primaryBody.isBlank()) return null

        val timestamp = if (sbn.postTime > 0L) sbn.postTime else System.currentTimeMillis()
        val deleteAt = retentionPolicy.calculateDeleteAt(timestamp)
        val category = notification.category
            ?.replace('_', ' ')
            ?.replaceFirstChar { it.uppercase() }
            ?: "General"

        return SavedNotification(
            notificationId = "ntf_${UUID.randomUUID().toString().replace("-", "").take(16)}",
            notificationKey = sbn.key.orEmpty(),
            packageName = pkg,
            appName = appName,
            title = rawTitle.ifBlank { appName },
            text = primaryBody,
            bigText = bigText,
            subText = subText,
            summaryText = summaryText,
            conversationData = conversationData,
            category = category,
            timestamp = timestamp,
            mediaAvailable = false,
            mediaCount = 0,
            syncStatus = SyncStatus.PENDING.value,
            deleteAt = deleteAt,
            deviceId = deviceId,
            createdAt = timestamp,
            updatedAt = timestamp,
        )
    }

    fun isOngoingOrSummary(sbn: StatusBarNotification): Boolean {
        val flags = sbn.notification?.flags ?: 0
        return sbn.isOngoing ||
            (flags and Notification.FLAG_ONGOING_EVENT) != 0 ||
            (flags and Notification.FLAG_GROUP_SUMMARY) != 0
    }

    private fun extractMessagingStyleLines(notification: Notification, extras: Bundle): String {
        val lines = mutableListOf<String>()
        try {
            val style = NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(notification)
            if (style != null) {
                style.messages.takeLast(12).forEach { msg ->
                    val sender = msg.person?.name?.toString()?.trim().orEmpty()
                    val body = msg.text?.toString()?.trim().orEmpty()
                    if (body.isNotBlank()) {
                        lines.add(if (sender.isNotBlank()) "$sender: $body" else body)
                    }
                }
            }
        } catch (_: Exception) {
            // Fall back to EXTRA_TEXT_LINES
        }

        if (lines.isEmpty()) {
            val textLines = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
            } else {
                extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
            }
            textLines?.forEach { line ->
                val cleaned = line?.toString()?.trim().orEmpty()
                if (cleaned.isNotBlank()) lines.add(cleaned)
            }
        }
        return lines.joinToString("\n")
    }

    fun resolveAppName(pm: PackageManager, packageName: String): String {
        return try {
            val info = pm.getApplicationInfo(packageName, 0)
            pm.getApplicationLabel(info).toString().ifBlank { packageName }
        } catch (_: PackageManager.NameNotFoundException) {
            packageName.substringAfterLast('.').replaceFirstChar { it.uppercase() }
        }
    }
}
