package com.example.domain.model

import java.util.Calendar

enum class RetentionPolicy(val key: String, val days: Int?, val months: Int?) {
    DAYS_3("3d", 3, null),
    DAYS_7("7d", 7, null),
    DAYS_15("15d", 15, null),
    MONTH_1("1m", null, 1),
    MONTH_3("3m", null, 3),
    MONTH_6("6m", null, 6),
    MONTH_12("12m", null, 12);

    fun calculateDeleteAt(receivedAtMillis: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = receivedAtMillis
            if (days != null) {
                add(Calendar.DAY_OF_YEAR, days)
            } else if (months != null) {
                add(Calendar.MONTH, months)
            }
        }
        return cal.timeInMillis
    }

    companion object {
        fun fromKey(key: String): RetentionPolicy =
            entries.firstOrNull { it.key == key } ?: DAYS_7
    }
}

enum class SyncStatus(val value: String) {
    PENDING("PENDING"),
    SYNCED("SYNCED"),
    FAILED("FAILED");

    companion object {
        fun fromValue(value: String): SyncStatus =
            entries.firstOrNull { it.value.equals(value, ignoreCase = true) } ?: PENDING
    }
}

enum class MediaType(val folderName: String) {
    IMAGE("Images"),
    VIDEO("Videos"),
    DOCUMENT("Documents"),
    OTHER("Others");

    companion object {
        fun fromMimeType(mime: String?): MediaType {
            val m = mime?.lowercase().orEmpty()
            return when {
                m.startsWith("image/") -> IMAGE
                m.startsWith("video/") -> VIDEO
                m.contains("pdf") || m.contains("document") || m.contains("msword") ||
                    m.contains("spreadsheet") || m.contains("presentation") || m.startsWith("text/") -> DOCUMENT
                else -> OTHER
            }
        }
    }
}

enum class ConnectionState {
    NOT_CONFIGURED,
    CONNECTED,
    ERROR,
}

enum class LockType(val key: String) {
    NONE("none"),
    PIN("pin"),
    PASSWORD("password");

    companion object {
        fun fromKey(key: String): LockType =
            entries.firstOrNull { it.key == key } ?: NONE
    }
}

data class DailyStat(
    val dateLabel: String,
    val dayStartMillis: Long,
    val count: Int,
)

data class InstalledAppInfo(
    val packageName: String,
    val appName: String,
    val isEnabled: Boolean,
    val notificationCount: Int,
)
