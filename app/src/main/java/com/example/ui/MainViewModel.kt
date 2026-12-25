package com.example.ui

import android.app.Application
import android.net.Uri
import android.text.format.DateUtils
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.data.AppStat
import com.example.data.AuthorizedApp
import com.example.data.CleanupLog
import com.example.data.MediaAttachment
import com.example.data.SavedNotification
import com.example.data.SyncLog
import com.example.data.ThemeMode
import com.example.data.UserPreferences
import com.example.domain.model.DailyStat
import com.example.domain.model.InstalledAppInfo
import com.example.domain.model.LockType
import com.example.domain.model.MediaType
import com.example.domain.model.RetentionPolicy
import com.example.domain.model.SyncStatus
import com.example.media.MediaExtractor
import com.example.R
import com.example.security.SecurityManager
import com.example.sync.SyncProgress
import com.example.ui.i18n.AppLanguage
import com.example.util.SystemHelpers
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

enum class MainTab {
    DASHBOARD,
    MESSAGE,
    SETTING,
}

enum class SettingSubScreen {
    NONE,
    APP_PERMISSIONS,
    GOOGLE_SHEETS,
    DATA_RETENTION,
    STORAGE_SYNC,
    APP_SECURITY,
    ABOUT,
}

enum class MessageFilter {
    ALL,
    TODAY,
    MEDIA,
    STARRED,
    ARCHIVED,
}

data class LocalMediaCategoryStat(
    val type: MediaType,
    val count: Int,
    val totalBytes: Long,
)

enum class SortOrder {
    NEWEST_FIRST,
    OLDEST_FIRST,
}

data class DashboardSummary(
    val totalCount: Int = 0,
    val todayCount: Int = 0,
    val last7DaysCount: Int = 0,
    val starredCount: Int = 0,
    val authorizedAppsCount: Int = 0,
    val pendingSyncCount: Int = 0,
    val syncedCount: Int = 0,
    val failedSyncCount: Int = 0,
    val topApps: List<AppStat> = emptyList(),
    val dailyStats: List<DailyStat> = emptyList(),
    val recentNotifications: List<SavedNotification> = emptyList(),
)

data class MainUiState(
    val isReady: Boolean = false,
    val isLocked: Boolean = false,
    val hasNotificationAccess: Boolean = false,
    val preferences: UserPreferences = UserPreferences(),
    val allNotifications: List<SavedNotification> = emptyList(),
    val allMedia: List<MediaAttachment> = emptyList(),
    val appStats: List<AppStat> = emptyList(),
    val authorizedApps: List<AuthorizedApp> = emptyList(),
    val installedApps: List<InstalledAppInfo> = emptyList(),
    val syncLogs: List<SyncLog> = emptyList(),
    val cleanupLogs: List<CleanupLog> = emptyList(),
    val localMediaSizeBytes: Long = 0L,
    val pendingMediaSizeBytes: Long = 0L,
    val dashboardSummary: DashboardSummary = DashboardSummary(),
    val selectedTab: MainTab = MainTab.DASHBOARD,
    val settingSubScreen: SettingSubScreen = SettingSubScreen.NONE,
    val searchQuery: String = "",
    val activeFilter: MessageFilter = MessageFilter.ALL,
    val selectedAppPackage: String? = null,
    val sortOrder: SortOrder = SortOrder.NEWEST_FIRST,
    val selectedIdsForBulk: Set<Long> = emptySet(),
    val selectedNotification: SavedNotification? = null,
    val isTestingConnection: Boolean = false,
    val syncProgress: SyncProgress = SyncProgress(),
    val showSyncLoadingScreen: Boolean = false,
    val feedbackBanner: String? = null,
) {
    val showAboutScreen: Boolean
        get() = settingSubScreen == SettingSubScreen.ABOUT

    val localMediaBreakdown: List<LocalMediaCategoryStat>
        get() = MediaType.entries.map { type ->
            val matching = allMedia.filter { it.mediaType == type.name }
            LocalMediaCategoryStat(
                type = type,
                count = matching.size,
                totalBytes = matching.sumOf { it.fileSize },
            )
        }

    val filteredNotifications: List<SavedNotification>
        get() {
            val q = searchQuery.trim().lowercase()
            val list = allNotifications.filter { item ->
                val matchesFilter = when (activeFilter) {
                    MessageFilter.ALL -> !item.isArchived
                    MessageFilter.TODAY -> DateUtils.isToday(item.timestamp) && !item.isArchived
                    MessageFilter.MEDIA -> item.mediaAvailable && !item.isArchived
                    MessageFilter.STARRED -> item.isStarred
                    MessageFilter.ARCHIVED -> item.isArchived
                }
                val matchesApp = selectedAppPackage == null || item.packageName == selectedAppPackage
                val matchesQuery = q.isEmpty() ||
                    item.title.lowercase().contains(q) ||
                    item.text.lowercase().contains(q) ||
                    item.appName.lowercase().contains(q)
                matchesFilter && matchesApp && matchesQuery
            }
            return when (sortOrder) {
                SortOrder.NEWEST_FIRST -> list.sortedByDescending { it.timestamp }
                SortOrder.OLDEST_FIRST -> list.sortedBy { it.timestamp }
            }
        }

    fun mediaFor(notificationId: String): List<MediaAttachment> =
        allMedia.filter { it.notificationId == notificationId }
}

class MainViewModel(
    application: Application,
    private val container: AppContainer,
) : AndroidViewModel(application) {

    private val _selectedTab = MutableStateFlow(MainTab.DASHBOARD)
    private val _settingSubScreen = MutableStateFlow(SettingSubScreen.NONE)
    private val _searchQuery = MutableStateFlow("")
    private val _activeFilter = MutableStateFlow(MessageFilter.ALL)
    private val _selectedAppPackage = MutableStateFlow<String?>(null)
    private val _sortOrder = MutableStateFlow(SortOrder.NEWEST_FIRST)
    private val _selectedIdsForBulk = MutableStateFlow<Set<Long>>(emptySet())
    private val _selectedNotificationId = MutableStateFlow<Long?>(null)
    private val _isTestingConnection = MutableStateFlow(false)
    private val _syncProgress = MutableStateFlow(SyncProgress())
    private val _manualSyncStarting = MutableStateFlow(false)
    private val _syncOverlayDismissed = MutableStateFlow(false)
    private var manualSyncTimeoutJob: Job? = null
    private val _feedbackBanner = MutableStateFlow<String?>(null)
    private val _hasNotificationAccess = MutableStateFlow(
        SystemHelpers.isNotificationAccessEnabled(application)
    )
    private val _installedRawApps = MutableStateFlow<List<Pair<String, String>>>(emptyList())
    private val _isLocked = MutableStateFlow(false)
    private val _prefsLoaded = MutableStateFlow(false)
    val prefsLoaded: StateFlow<Boolean> = _prefsLoaded.asStateFlow()

    init {
        viewModelScope.launch {
            val prefs = container.preferencesRepository.preferences.first()
            container.preferencesRepository.ensureDeviceId()
            if (prefs.lockType != LockType.NONE && prefs.lockHash.isNotBlank()) {
                _isLocked.value = true
            }
            _prefsLoaded.value = true
        }
        viewModelScope.launch {
            var wasRunning = false
            container.syncManager.observeSyncProgress().collect { progress ->
                if (progress.isRunning && !wasRunning) {
                    _manualSyncStarting.value = false
                    manualSyncTimeoutJob?.cancel()
                    _syncOverlayDismissed.value = false
                } else if (!progress.isRunning && wasRunning) {
                    _syncOverlayDismissed.value = false
                }
                wasRunning = progress.isRunning
                _syncProgress.value = progress
            }
        }
        refreshInstalledApps()
    }

    private data class NavState(
        val tab: MainTab,
        val subScreen: SettingSubScreen,
        val query: String,
        val filter: MessageFilter,
        val appPkg: String?,
        val sort: SortOrder,
        val bulkIds: Set<Long>,
        val selectedId: Long?,
    )

    private val navFlow = combine(
        combine(_selectedTab, _settingSubScreen, _searchQuery, _activeFilter) { tab, sub, q, f ->
            arrayOf<Any?>(tab, sub, q, f)
        },
        combine(_selectedAppPackage, _sortOrder, _selectedIdsForBulk, _selectedNotificationId) { pkg, sort, bulk, selId ->
            arrayOf<Any?>(pkg, sort, bulk, selId)
        },
    ) { a, b ->
        NavState(
            tab = a[0] as MainTab,
            subScreen = a[1] as SettingSubScreen,
            query = a[2] as String,
            filter = a[3] as MessageFilter,
            appPkg = b[0] as String?,
            sort = b[1] as SortOrder,
            bulkIds = @Suppress("UNCHECKED_CAST") (b[2] as Set<Long>),
            selectedId = b[3] as Long?,
        )
    }

    private val dataFlow = combine(
        container.notificationRepository.allNotifications,
        container.notificationRepository.allMedia,
        container.notificationRepository.appStats,
        container.notificationRepository.authorizedApps,
        _installedRawApps,
    ) { notifications, media, stats, authApps, rawInstalled ->
        DataSnapshot(notifications, media, stats, authApps, rawInstalled)
    }

    private val syncUiFlow = combine(
        _syncProgress,
        _manualSyncStarting,
        _syncOverlayDismissed,
    ) { progress, starting, dismissed ->
        Triple(progress, starting, dismissed)
    }

    private val metaFlow = combine(
        container.notificationRepository.syncLogs,
        container.notificationRepository.cleanupLogs,
        container.notificationRepository.totalLocalMediaSizeBytes,
        container.notificationRepository.pendingMediaSizeBytes,
        combine(_isTestingConnection, _feedbackBanner, syncUiFlow) { testing, fb, syncUi ->
            Triple(testing, fb, syncUi)
        },
    ) { sLogs, cLogs, localBytes, pendingBytes, uiTriple ->
        MetaSnapshot(
            syncLogs = sLogs,
            cleanupLogs = cLogs,
            localBytes = localBytes,
            pendingBytes = pendingBytes,
            isTesting = uiTriple.first,
            feedback = uiTriple.second,
            syncProgress = uiTriple.third.first,
            manualSyncStarting = uiTriple.third.second,
            syncOverlayDismissed = uiTriple.third.third,
        )
    }

    private data class DataSnapshot(
        val notifications: List<SavedNotification>,
        val media: List<MediaAttachment>,
        val stats: List<AppStat>,
        val authorizedApps: List<AuthorizedApp>,
        val rawInstalled: List<Pair<String, String>>,
    )

    private data class MetaSnapshot(
        val syncLogs: List<SyncLog>,
        val cleanupLogs: List<CleanupLog>,
        val localBytes: Long,
        val pendingBytes: Long,
        val isTesting: Boolean,
        val feedback: String?,
        val syncProgress: SyncProgress,
        val manualSyncStarting: Boolean,
        val syncOverlayDismissed: Boolean,
    )

    val uiState: StateFlow<MainUiState> = combine(
        container.preferencesRepository.preferences,
        dataFlow,
        metaFlow,
        navFlow,
        combine(_hasNotificationAccess, _isLocked, _prefsLoaded) { access, locked, ready ->
            Triple(access, locked, ready)
        },
    ) { prefs, data, meta, nav, flags ->
        val (access, locked, ready) = flags
        val authMap = data.authorizedApps.associateBy { it.packageName }
        val statMap = data.stats.associateBy { it.packageName }

        val mergedInstalled = data.rawInstalled.map { (pkg, name) ->
            val auth = authMap[pkg]
            InstalledAppInfo(
                packageName = pkg,
                appName = name,
                isEnabled = auth?.isEnabled ?: false,
                notificationCount = statMap[pkg]?.count ?: auth?.totalNotifications ?: 0,
            )
        }

        val sevenDaysAgo = System.currentTimeMillis() - 7L * 86_400_000L
        val dailyStats = buildLast7DayStats(data.notifications, prefs.language)
        val summary = DashboardSummary(
            totalCount = data.notifications.size,
            todayCount = data.notifications.count { DateUtils.isToday(it.timestamp) },
            last7DaysCount = data.notifications.count { it.timestamp >= sevenDaysAgo },
            starredCount = data.notifications.count { it.isStarred },
            authorizedAppsCount = data.authorizedApps.count { it.isEnabled },
            pendingSyncCount = data.notifications.count { it.syncStatus == SyncStatus.PENDING.value },
            syncedCount = data.notifications.count { it.syncStatus == SyncStatus.SYNCED.value },
            failedSyncCount = data.notifications.count { it.syncStatus == SyncStatus.FAILED.value },
            topApps = data.stats.take(5),
            dailyStats = dailyStats,
            recentNotifications = data.notifications.take(5),
        )

        MainUiState(
            isReady = ready,
            isLocked = locked,
            hasNotificationAccess = access,
            preferences = prefs,
            allNotifications = data.notifications,
            allMedia = data.media,
            appStats = data.stats,
            authorizedApps = data.authorizedApps,
            installedApps = mergedInstalled,
            syncLogs = meta.syncLogs,
            cleanupLogs = meta.cleanupLogs,
            localMediaSizeBytes = meta.localBytes,
            pendingMediaSizeBytes = meta.pendingBytes,
            dashboardSummary = summary,
            selectedTab = nav.tab,
            settingSubScreen = nav.subScreen,
            searchQuery = nav.query,
            activeFilter = nav.filter,
            selectedAppPackage = nav.appPkg,
            sortOrder = nav.sort,
            selectedIdsForBulk = nav.bulkIds,
            selectedNotification = nav.selectedId?.let { id -> data.notifications.firstOrNull { it.id == id } },
            isTestingConnection = meta.isTesting,
            syncProgress = if (meta.syncProgress.isRunning) {
                meta.syncProgress
            } else {
                SyncProgress(isRunning = meta.manualSyncStarting)
            },
            showSyncLoadingScreen = (meta.syncProgress.isRunning || meta.manualSyncStarting) && !meta.syncOverlayDismissed,
            feedbackBanner = meta.feedback,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MainUiState(
            hasNotificationAccess = SystemHelpers.isNotificationAccessEnabled(application),
        ),
    )

    private fun buildLast7DayStats(
        notifications: List<SavedNotification>,
        language: AppLanguage,
    ): List<DailyStat> {
        val locale = Locale.forLanguageTag(language.code)
        val labelFmt = SimpleDateFormat("EEE", locale)
        val todayCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return (6 downTo 0).map { offset ->
            val dayStart = (todayCal.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, -offset)
            }.timeInMillis
            val dayEnd = dayStart + 86_400_000L
            DailyStat(
                dateLabel = labelFmt.format(Date(dayStart)),
                dayStartMillis = dayStart,
                count = notifications.count { it.timestamp in dayStart until dayEnd },
            )
        }
    }

    fun refreshNotificationAccess() {
        _hasNotificationAccess.value = SystemHelpers.isNotificationAccessEnabled(getApplication())
    }

    fun refreshInstalledApps() {
        viewModelScope.launch(Dispatchers.IO) {
            val apps = SystemHelpers.listLaunchableApps(getApplication())
            _installedRawApps.value = apps
        }
    }

    fun clearFeedback() {
        _feedbackBanner.value = null
    }

    // Navigation
    fun selectTab(tab: MainTab) {
        _selectedTab.value = tab
        if (tab != MainTab.SETTING) {
            _settingSubScreen.value = SettingSubScreen.NONE
        }
    }

    fun openSettingSubScreen(screen: SettingSubScreen) {
        _settingSubScreen.value = screen
        if (screen == SettingSubScreen.APP_PERMISSIONS) {
            refreshInstalledApps()
        }
    }

    fun closeSettingSubScreen() {
        _settingSubScreen.value = SettingSubScreen.NONE
        _feedbackBanner.value = null
    }

    fun openAboutScreen() = openSettingSubScreen(SettingSubScreen.ABOUT)
    fun closeAboutScreen() = closeSettingSubScreen()

    // Message Search/Filter/Bulk
    fun updateSearchQuery(query: String) { _searchQuery.value = query }
    fun selectFilter(filter: MessageFilter) { _activeFilter.value = filter }
    fun selectAppFilter(packageName: String?) {
        _selectedAppPackage.value = if (_selectedAppPackage.value == packageName) null else packageName
    }
    fun toggleSortOrder() {
        _sortOrder.value = if (_sortOrder.value == SortOrder.NEWEST_FIRST) SortOrder.OLDEST_FIRST else SortOrder.NEWEST_FIRST
    }
    fun clearFilters() {
        _searchQuery.value = ""
        _activeFilter.value = MessageFilter.ALL
        _selectedAppPackage.value = null
    }
    fun toggleBulkSelection(id: Long) {
        val current = _selectedIdsForBulk.value.toMutableSet()
        if (!current.add(id)) current.remove(id)
        _selectedIdsForBulk.value = current
    }
    fun clearBulkSelection() { _selectedIdsForBulk.value = emptySet() }

    fun deleteSelectedBulk() {
        val ids = _selectedIdsForBulk.value
        val targets = uiState.value.allNotifications.filter { it.id in ids }
        viewModelScope.launch {
            container.notificationRepository.deleteBulk(targets)
            _selectedIdsForBulk.value = emptySet()
        }
    }

    fun archiveSelectedBulk(archived: Boolean) {
        val ids = _selectedIdsForBulk.value.toList()
        viewModelScope.launch {
            container.notificationRepository.archiveBulk(ids, archived)
            _selectedIdsForBulk.value = emptySet()
        }
    }

    fun openNotificationDetail(notification: SavedNotification) {
        _selectedNotificationId.value = notification.id
    }
    fun closeNotificationDetail() { _selectedNotificationId.value = null }

    fun toggleStar(notification: SavedNotification) {
        viewModelScope.launch {
            container.notificationRepository.toggleStar(notification.id, notification.isStarred)
        }
    }

    fun toggleArchive(notification: SavedNotification) {
        viewModelScope.launch {
            container.notificationRepository.toggleArchive(notification.id, notification.isArchived)
        }
    }

    fun deleteNotification(notification: SavedNotification) {
        viewModelScope.launch {
            if (_selectedNotificationId.value == notification.id) {
                _selectedNotificationId.value = null
            }
            container.notificationRepository.deleteById(notification.id, notification.notificationId)
        }
    }

    fun clearAllNotifications() {
        viewModelScope.launch {
            _selectedNotificationId.value = null
            _selectedIdsForBulk.value = emptySet()
            container.notificationRepository.deleteAll(MediaExtractor.getMediaRootDir(getApplication()))
        }
    }

    /**
     * Saves user-picked or shared media files into app-private local storage
     * (filesDir/notification_media/{Images,Videos,Documents,Others}/) and links
     * them to a Local Vault entry so they appear immediately in Messages and Media filter.
     */
    fun saveMediaUris(
        uris: List<Uri>,
        sourceAppName: String,
        titleBuilder: (Int) -> String,
        bodyText: String,
        onComplete: (Int) -> Unit,
    ) {
        if (uris.isEmpty()) {
            onComplete(0)
            return
        }
        viewModelScope.launch {
            val savedCount = withContext(Dispatchers.IO) {
                val app = getApplication<Application>()
                val prefs = container.preferencesRepository.preferences.first()
                val now = System.currentTimeMillis()
                val deleteAt = prefs.retentionPolicy.calculateDeleteAt(now)
                val notifId = "vault_${UUID.randomUUID().toString().replace("-", "").take(14)}"
                val attachments = uris.mapNotNull { uri ->
                    MediaExtractor.saveFromUri(
                        context = app,
                        uri = uri,
                        notificationId = notifId,
                        packageName = app.packageName,
                        appName = sourceAppName,
                        deleteAt = deleteAt,
                    )
                }
                if (attachments.isEmpty()) return@withContext 0

                val entry = SavedNotification(
                    notificationId = notifId,
                    notificationKey = notifId,
                    packageName = app.packageName,
                    appName = sourceAppName,
                    title = titleBuilder(attachments.size),
                    text = bodyText,
                    category = "media_vault",
                    timestamp = now,
                    mediaAvailable = true,
                    mediaCount = attachments.size,
                    syncStatus = SyncStatus.PENDING.value,
                    deleteAt = deleteAt,
                    deviceId = prefs.deviceId,
                    createdAt = now,
                    updatedAt = now,
                )
                container.notificationRepository.saveOrUpdateNotification(entry, suppressDuplicates = false)
                container.notificationRepository.insertMediaAttachments(notifId, attachments)
                if (prefs.autoExportToGallery) {
                    attachments.forEach { media ->
                        MediaExtractor.exportToDeviceStorageSilent(app, media)
                    }
                }
                attachments.size
            }
            onComplete(savedCount)
        }
    }

    // Per-app authorization
    fun setAppEnabled(packageName: String, appName: String, enabled: Boolean) {
        viewModelScope.launch {
            container.notificationRepository.setAppEnabled(packageName, appName, enabled)
        }
    }

    fun setAllAppsEnabled(enabled: Boolean) {
        val apps = _installedRawApps.value
        viewModelScope.launch {
            container.notificationRepository.setAllAppsEnabled(enabled, apps)
        }
    }

    // Settings
    fun setAutoSave(enabled: Boolean) {
        viewModelScope.launch { container.preferencesRepository.setAutoSaveEnabled(enabled) }
    }
    fun setIgnoreOngoing(ignore: Boolean) {
        viewModelScope.launch { container.preferencesRepository.setIgnoreOngoing(ignore) }
    }
    fun setSuppressDuplicates(suppress: Boolean) {
        viewModelScope.launch { container.preferencesRepository.setSuppressDuplicates(suppress) }
    }
    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { container.preferencesRepository.setThemeMode(mode) }
    }
    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { container.preferencesRepository.setLanguage(language) }
    }
    fun setAutoSync(enabled: Boolean) {
        viewModelScope.launch { container.preferencesRepository.setAutoSyncEnabled(enabled) }
    }
    fun setWifiOnlySync(wifiOnly: Boolean) {
        viewModelScope.launch {
            container.preferencesRepository.setWifiOnlySync(wifiOnly)
            container.syncManager.schedulePeriodicTasks(wifiOnly)
        }
    }
    fun setAutoDelete(enabled: Boolean) {
        viewModelScope.launch { container.preferencesRepository.setAutoDeleteEnabled(enabled) }
    }
    fun setAutoDownloadMedia(enabled: Boolean) {
        viewModelScope.launch { container.preferencesRepository.setAutoDownloadMedia(enabled) }
    }
    fun setAutoExportToGallery(enabled: Boolean) {
        viewModelScope.launch { container.preferencesRepository.setAutoExportToGallery(enabled) }
    }
    fun setAutoDownloadWifiOnly(enabled: Boolean) {
        viewModelScope.launch { container.preferencesRepository.setAutoDownloadWifiOnly(enabled) }
    }

    fun setRetentionPolicy(policy: RetentionPolicy) {
        viewModelScope.launch {
            container.preferencesRepository.setRetentionPolicy(policy)
            container.notificationRepository.recalculateRetention(policy)
            val prefs = container.preferencesRepository.preferences.first()
            if (container.sheetsApiClient.isValidAppsScriptUrl(prefs.sheetsWebAppUrl)) {
                container.sheetsApiClient.syncRetentionSetting(
                    prefs.sheetsWebAppUrl,
                    policy.key,
                )
            }
        }
    }

    // Google Sheets config & actions (Apps Script URL only)
    fun saveSheetsConfig(url: String) {
        viewModelScope.launch {
            if (!container.sheetsApiClient.isValidAppsScriptUrl(url)) {
                _feedbackBanner.value = "Invalid Apps Script HTTPS URL. Use https://script.google.com/macros/s/.../exec"
                return@launch
            }
            container.preferencesRepository.saveSheetsConfig(url)
            _feedbackBanner.value = "Google Sheets configuration saved."
        }
    }

    fun testSheetsConnection(url: String) {
        viewModelScope.launch {
            _isTestingConnection.value = true
            val res = container.sheetsApiClient.healthCheck(url)
            container.preferencesRepository.updateSheetsStatus(res.ok, res.error)
            _feedbackBanner.value = if (res.ok) "Connected to Google Sheets backend!" else res.error
            _isTestingConnection.value = false
        }
    }

    fun initializeRemoteSheets(url: String) {
        viewModelScope.launch {
            _isTestingConnection.value = true
            val res = container.sheetsApiClient.initializeSheets(url)
            container.preferencesRepository.updateSheetsStatus(res.ok, res.error)
            _feedbackBanner.value = if (res.ok) (res.data ?: "All 5 Sheets initialized!") else res.error
            _isTestingConnection.value = false
        }
    }

    // Manual Sync & Cleanup
    private suspend fun localizedString(resId: Int): String {
        val app = getApplication<Application>()
        val lang = container.preferencesRepository.preferences.first().language
        val config = android.content.res.Configuration(app.resources.configuration).apply {
            setLocale(Locale.forLanguageTag(lang.code))
        }
        return app.createConfigurationContext(config).getString(resId)
    }

    fun runManualSync() {
        viewModelScope.launch {
            val prefs = container.preferencesRepository.preferences.first()
            if (!container.sheetsApiClient.isValidAppsScriptUrl(prefs.sheetsWebAppUrl)) {
                _feedbackBanner.value = localizedString(R.string.sync_feedback_configure_url)
                return@launch
            }
            _syncOverlayDismissed.value = false
            _manualSyncStarting.value = true
            _feedbackBanner.value = localizedString(R.string.sync_feedback_started)
            container.syncManager.enqueueImmediateSync(wifiOnly = false)

            manualSyncTimeoutJob?.cancel()
            manualSyncTimeoutJob = viewModelScope.launch {
                delay(3_000L)
                if (_manualSyncStarting.value && !_syncProgress.value.isRunning) {
                    _manualSyncStarting.value = false
                    _feedbackBanner.value = localizedString(R.string.sync_feedback_queued_offline)
                }
            }
        }
    }

    fun dismissSyncOverlay() {
        _syncOverlayDismissed.value = true
    }

    fun runManualCleanup() {
        container.syncManager.enqueueImmediateCleanup()
        _feedbackBanner.value = "Cleanup task started."
    }

    // App Security Lock
    fun setupLock(type: LockType, secret: String) {
        viewModelScope.launch(Dispatchers.Default) {
            if (type == LockType.NONE || secret.isBlank()) {
                container.preferencesRepository.setSecurityLock(LockType.NONE, "", "")
                _isLocked.value = false
                return@launch
            }
            val (salt, hash) = SecurityManager.hashSecret(secret)
            container.preferencesRepository.setSecurityLock(type, salt, hash)
            _feedbackBanner.value = "App lock updated."
        }
    }

    fun setBiometricEnabled(enabled: Boolean) {
        viewModelScope.launch { container.preferencesRepository.setBiometricEnabled(enabled) }
    }

    fun setLockTimeoutMinutes(minutes: Int) {
        viewModelScope.launch { container.preferencesRepository.setLockTimeoutMinutes(minutes) }
    }

    suspend fun verifyLockSecret(secret: String): Boolean = withContext(Dispatchers.Default) {
        val prefs = container.preferencesRepository.preferences.first()
        val ok = SecurityManager.verifySecret(secret, prefs.lockSalt, prefs.lockHash)
        if (ok) _isLocked.value = false
        ok
    }

    fun unlockWithBiometric() {
        _isLocked.value = false
    }

    companion object {
        fun factory(application: Application, container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                    return MainViewModel(application, container) as T
                }
            }
    }
}
