package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.LockType
import com.example.domain.model.RetentionPolicy
import com.example.ui.i18n.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.UUID

enum class ThemeMode(val key: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromKey(key: String): ThemeMode =
            entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

data class UserPreferences(
    val autoSaveEnabled: Boolean = true,
    val ignoreOngoing: Boolean = true,
    val suppressDuplicates: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val language: AppLanguage = AppLanguage.ENGLISH,
    val retentionPolicy: RetentionPolicy = RetentionPolicy.DAYS_7,
    val autoSyncEnabled: Boolean = true,
    val wifiOnlySync: Boolean = false,
    val autoDeleteEnabled: Boolean = true,
    // Automatic Media Download & Local Storage
    val autoDownloadMedia: Boolean = true,
    val autoExportToGallery: Boolean = true,
    val autoDownloadWifiOnly: Boolean = false,
    // Google Sheets / Apps Script config
    val sheetsWebAppUrl: String = "",
    val sheetsConnected: Boolean = false,
    val sheetsLastError: String = "",
    // Sync & Cleanup timestamps
    val lastSyncTimestamp: Long = 0L,
    val lastSyncStatus: String = "",
    val lastCleanupTimestamp: Long = 0L,
    // App Security (salted PBKDF2 hash only — never plaintext)
    val lockType: LockType = LockType.NONE,
    val lockSalt: String = "",
    val lockHash: String = "",
    val biometricEnabled: Boolean = false,
    val lockTimeoutMinutes: Int = 1,
    val deviceId: String = "",
)

private val Context.userPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "notification_saver_prefs"
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val AUTO_SAVE = booleanPreferencesKey("auto_save_enabled")
        val IGNORE_ONGOING = booleanPreferencesKey("ignore_ongoing")
        val SUPPRESS_DUPLICATES = booleanPreferencesKey("suppress_duplicates")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE = stringPreferencesKey("language_code")
        val RETENTION_POLICY = stringPreferencesKey("retention_policy")
        val AUTO_SYNC = booleanPreferencesKey("auto_sync_enabled")
        val WIFI_ONLY_SYNC = booleanPreferencesKey("wifi_only_sync")
        val AUTO_DELETE = booleanPreferencesKey("auto_delete_enabled")
        val AUTO_DOWNLOAD_MEDIA = booleanPreferencesKey("auto_download_media")
        val AUTO_EXPORT_GALLERY = booleanPreferencesKey("auto_export_to_gallery")
        val AUTO_DOWNLOAD_WIFI_ONLY = booleanPreferencesKey("auto_download_wifi_only")
        val SHEETS_URL = stringPreferencesKey("sheets_webapp_url")
        val SHEETS_CONNECTED = booleanPreferencesKey("sheets_connected")
        val SHEETS_ERROR = stringPreferencesKey("sheets_last_error")
        val LAST_SYNC_TS = longPreferencesKey("last_sync_ts")
        val LAST_SYNC_STATUS = stringPreferencesKey("last_sync_status")
        val LAST_CLEANUP_TS = longPreferencesKey("last_cleanup_ts")
        val LOCK_TYPE = stringPreferencesKey("lock_type")
        val LOCK_SALT = stringPreferencesKey("lock_salt")
        val LOCK_HASH = stringPreferencesKey("lock_hash")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val LOCK_TIMEOUT = intPreferencesKey("lock_timeout_minutes")
        val DEVICE_ID = stringPreferencesKey("app_device_id")
    }

    val preferences: Flow<UserPreferences> = context.userPrefsDataStore.data.map { prefs ->
        UserPreferences(
            autoSaveEnabled = prefs[Keys.AUTO_SAVE] ?: true,
            ignoreOngoing = prefs[Keys.IGNORE_ONGOING] ?: true,
            suppressDuplicates = prefs[Keys.SUPPRESS_DUPLICATES] ?: true,
            themeMode = ThemeMode.fromKey(prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.key),
            language = AppLanguage.fromCode(prefs[Keys.LANGUAGE] ?: AppLanguage.ENGLISH.code),
            retentionPolicy = RetentionPolicy.fromKey(prefs[Keys.RETENTION_POLICY] ?: RetentionPolicy.DAYS_7.key),
            autoSyncEnabled = prefs[Keys.AUTO_SYNC] ?: true,
            wifiOnlySync = prefs[Keys.WIFI_ONLY_SYNC] ?: false,
            autoDeleteEnabled = prefs[Keys.AUTO_DELETE] ?: true,
            autoDownloadMedia = prefs[Keys.AUTO_DOWNLOAD_MEDIA] ?: true,
            autoExportToGallery = prefs[Keys.AUTO_EXPORT_GALLERY] ?: true,
            autoDownloadWifiOnly = prefs[Keys.AUTO_DOWNLOAD_WIFI_ONLY] ?: false,
            sheetsWebAppUrl = prefs[Keys.SHEETS_URL].orEmpty(),
            sheetsConnected = prefs[Keys.SHEETS_CONNECTED] ?: false,
            sheetsLastError = prefs[Keys.SHEETS_ERROR].orEmpty(),
            lastSyncTimestamp = prefs[Keys.LAST_SYNC_TS] ?: 0L,
            lastSyncStatus = prefs[Keys.LAST_SYNC_STATUS].orEmpty(),
            lastCleanupTimestamp = prefs[Keys.LAST_CLEANUP_TS] ?: 0L,
            lockType = LockType.fromKey(prefs[Keys.LOCK_TYPE] ?: LockType.NONE.key),
            lockSalt = prefs[Keys.LOCK_SALT].orEmpty(),
            lockHash = prefs[Keys.LOCK_HASH].orEmpty(),
            biometricEnabled = prefs[Keys.BIOMETRIC_ENABLED] ?: false,
            lockTimeoutMinutes = prefs[Keys.LOCK_TIMEOUT] ?: 1,
            deviceId = prefs[Keys.DEVICE_ID].orEmpty(),
        )
    }

    suspend fun ensureDeviceId(): String {
        val current = context.userPrefsDataStore.data.first()[Keys.DEVICE_ID].orEmpty()
        if (current.isNotBlank()) return current
        val newId = "dev_${UUID.randomUUID().toString().take(12)}"
        context.userPrefsDataStore.edit { it[Keys.DEVICE_ID] = newId }
        return newId
    }

    suspend fun setAutoSaveEnabled(enabled: Boolean) {
        context.userPrefsDataStore.edit { it[Keys.AUTO_SAVE] = enabled }
    }

    suspend fun setIgnoreOngoing(ignore: Boolean) {
        context.userPrefsDataStore.edit { it[Keys.IGNORE_ONGOING] = ignore }
    }

    suspend fun setSuppressDuplicates(suppress: Boolean) {
        context.userPrefsDataStore.edit { it[Keys.SUPPRESS_DUPLICATES] = suppress }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.userPrefsDataStore.edit { it[Keys.THEME_MODE] = mode.key }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.userPrefsDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setRetentionPolicy(policy: RetentionPolicy) {
        context.userPrefsDataStore.edit { it[Keys.RETENTION_POLICY] = policy.key }
    }

    suspend fun setAutoSyncEnabled(enabled: Boolean) {
        context.userPrefsDataStore.edit { it[Keys.AUTO_SYNC] = enabled }
    }

    suspend fun setWifiOnlySync(enabled: Boolean) {
        context.userPrefsDataStore.edit { it[Keys.WIFI_ONLY_SYNC] = enabled }
    }

    suspend fun setAutoDeleteEnabled(enabled: Boolean) {
        context.userPrefsDataStore.edit { it[Keys.AUTO_DELETE] = enabled }
    }

    suspend fun setAutoDownloadMedia(enabled: Boolean) {
        context.userPrefsDataStore.edit { it[Keys.AUTO_DOWNLOAD_MEDIA] = enabled }
    }

    suspend fun setAutoExportToGallery(enabled: Boolean) {
        context.userPrefsDataStore.edit { it[Keys.AUTO_EXPORT_GALLERY] = enabled }
    }

    suspend fun setAutoDownloadWifiOnly(enabled: Boolean) {
        context.userPrefsDataStore.edit { it[Keys.AUTO_DOWNLOAD_WIFI_ONLY] = enabled }
    }

    suspend fun saveSheetsConfig(url: String) {
        context.userPrefsDataStore.edit {
            it[Keys.SHEETS_URL] = url.trim()
            it[Keys.SHEETS_CONNECTED] = false
            it[Keys.SHEETS_ERROR] = ""
        }
    }

    suspend fun updateSheetsStatus(connected: Boolean, error: String = "") {
        context.userPrefsDataStore.edit {
            it[Keys.SHEETS_CONNECTED] = connected
            it[Keys.SHEETS_ERROR] = error
        }
    }

    suspend fun recordSyncResult(timestamp: Long, status: String) {
        context.userPrefsDataStore.edit {
            it[Keys.LAST_SYNC_TS] = timestamp
            it[Keys.LAST_SYNC_STATUS] = status
        }
    }

    suspend fun recordCleanupTimestamp(timestamp: Long) {
        context.userPrefsDataStore.edit {
            it[Keys.LAST_CLEANUP_TS] = timestamp
        }
    }

    suspend fun setSecurityLock(type: LockType, salt: String, hash: String) {
        context.userPrefsDataStore.edit {
            it[Keys.LOCK_TYPE] = type.key
            it[Keys.LOCK_SALT] = salt
            it[Keys.LOCK_HASH] = hash
            if (type == LockType.NONE) {
                it[Keys.BIOMETRIC_ENABLED] = false
            }
        }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.userPrefsDataStore.edit { it[Keys.BIOMETRIC_ENABLED] = enabled }
    }

    suspend fun setLockTimeoutMinutes(minutes: Int) {
        context.userPrefsDataStore.edit { it[Keys.LOCK_TIMEOUT] = minutes }
    }
}
