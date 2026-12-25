package com.example

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.ThemeMode
import com.example.media.MediaExtractor
import com.example.ui.MainTab
import com.example.ui.MainViewModel
import com.example.ui.SettingSubScreen
import com.example.ui.components.NotificationDetailSheet
import com.example.ui.components.SyncLoadingOverlay
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppResources
import com.example.ui.i18n.ProvideAppLanguage
import com.example.ui.i18n.appString
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.AppLockOverlay
import com.example.ui.screens.AppPermissionsScreen
import com.example.ui.screens.AppSecurityScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DataRetentionScreen
import com.example.ui.screens.GoogleSheetsConfigScreen
import com.example.ui.screens.MessageScreen
import com.example.ui.screens.SettingScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.StorageSyncScreen
import com.example.ui.theme.NotificationSaverTheme
import com.example.util.SystemHelpers
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : FragmentActivity() {

    private val pendingSharedUris = MutableStateFlow<List<Uri>>(emptyList())

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        consumeShareIntent(intent)

        val appContainer = (application as NotificationSaverApp).container
        val factory = MainViewModel.factory(application, appContainer)

        setContent {
            val viewModel: MainViewModel = viewModel(factory = factory)
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val prefsLoaded by viewModel.prefsLoaded.collectAsStateWithLifecycle()

            val systemDark = isSystemInDarkTheme()
            val darkTheme = when (uiState.preferences.themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            val isBangla = uiState.preferences.language == AppLanguage.BANGLA

            var showSplash by rememberSaveable { mutableStateOf(true) }

            ProvideAppLanguage(language = uiState.preferences.language) {
                NotificationSaverTheme(
                    darkTheme = darkTheme,
                    isBangla = isBangla,
                ) {
                    Crossfade(
                        targetState = showSplash,
                        label = "splash_to_main",
                    ) { isSplash ->
                        if (isSplash) {
                            SplashScreen(
                                isDarkTheme = darkTheme,
                                isInitialized = prefsLoaded,
                                onSplashFinished = { showSplash = false },
                            )
                        } else if (uiState.isLocked) {
                            AppLockOverlay(
                                lockType = uiState.preferences.lockType,
                                biometricEnabled = uiState.preferences.biometricEnabled,
                                onVerifySecret = { secret -> viewModel.verifyLockSecret(secret) },
                                onBiometricUnlocked = viewModel::unlockWithBiometric,
                            )
                        } else {
                            NotificationSaverMainShell(
                                viewModel = viewModel,
                                pendingSharedUris = pendingSharedUris,
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeShareIntent(intent)
    }

    private fun consumeShareIntent(intent: Intent?) {
        if (intent == null) return
        val uris: List<Uri> = when (intent.action) {
            Intent.ACTION_SEND -> {
                val single: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_STREAM)
                }
                listOfNotNull(single)
            }
            Intent.ACTION_SEND_MULTIPLE -> {
                val list: ArrayList<Uri>? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM)
                }
                list.orEmpty()
            }
            else -> emptyList()
        }
        if (uris.isNotEmpty()) {
            pendingSharedUris.value = uris
            // Clear action so configuration changes (rotation) don't re-save duplicates
            intent.action = Intent.ACTION_MAIN
        }
    }
}

private data class NavDestination(
    val tab: MainTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

@Composable
private fun NotificationSaverMainShell(
    viewModel: MainViewModel,
    pendingSharedUris: MutableStateFlow<List<Uri>>,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val sharedUris by pendingSharedUris.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshNotificationAccess()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val testChannelName = appString(R.string.dashboard_test_channel_name)
    val testChannelDesc = appString(R.string.dashboard_test_channel_desc)
    val testTitle = appString(R.string.dashboard_test_title)
    val testBody = appString(R.string.dashboard_test_body)
    val testSentMsg = appString(R.string.dashboard_test_sent)
    val permissionDeniedMsg = appString(R.string.dashboard_notifications_permission_denied)
    val copiedMsg = appString(R.string.copied_to_clipboard)
    val deletedMsg = appString(R.string.message_deleted)
    val clearedMsg = appString(R.string.setting_cleared_toast)
    val shareChooserMsg = appString(R.string.message_share_chooser)
    val noBrowserMsg = appString(R.string.about_open_browser_error)
    val localVaultName = appString(R.string.message_local_vault_name)
    val localVaultBody = appString(R.string.message_local_vault_body)
    val mediaSaveFailedMsg = appString(R.string.message_media_save_failed)
    val mediaOpenErrorMsg = appString(R.string.message_media_open_error)
    val mediaExportedMsg = appString(R.string.message_media_exported)
    val mediaExportFailedMsg = appString(R.string.message_media_export_failed)
    val resources = LocalAppResources.current

    val showMessage: (String) -> Unit = { msg ->
        coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
    }

    val pickMediaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.saveMediaUris(
                uris = uris,
                sourceAppName = localVaultName,
                titleBuilder = { count -> resources.getString(R.string.message_local_vault_picked_title, count) },
                bodyText = localVaultBody,
                onComplete = { count ->
                    if (count > 0) {
                        viewModel.selectTab(MainTab.MESSAGE)
                        showMessage(resources.getString(R.string.message_media_saved_format, count))
                    } else {
                        showMessage(mediaSaveFailedMsg)
                    }
                },
            )
        }
    }

    LaunchedEffect(sharedUris) {
        if (sharedUris.isNotEmpty()) {
            val urisToSave = sharedUris
            pendingSharedUris.value = emptyList()
            viewModel.saveMediaUris(
                uris = urisToSave,
                sourceAppName = localVaultName,
                titleBuilder = { count -> resources.getString(R.string.message_local_vault_shared_title, count) },
                bodyText = localVaultBody,
                onComplete = { count ->
                    if (count > 0) {
                        viewModel.selectTab(MainTab.MESSAGE)
                        showMessage(resources.getString(R.string.message_media_saved_format, count))
                    } else {
                        showMessage(mediaSaveFailedMsg)
                    }
                },
            )
        }
    }

    val postNotifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            val sent = SystemHelpers.sendTestNotification(
                context = context,
                channelName = testChannelName,
                channelDesc = testChannelDesc,
                title = testTitle,
                body = testBody,
            )
            if (sent) showMessage(testSentMsg)
        } else {
            showMessage(permissionDeniedMsg)
        }
    }

    val triggerTestAlert: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !SystemHelpers.hasPostNotificationsPermission(context)
        ) {
            postNotifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            val sent = SystemHelpers.sendTestNotification(
                context = context,
                channelName = testChannelName,
                channelDesc = testChannelDesc,
                title = testTitle,
                body = testBody,
            )
            if (sent) showMessage(testSentMsg)
        }
    }

    if (state.selectedTab != MainTab.DASHBOARD && state.settingSubScreen == SettingSubScreen.NONE) {
        BackHandler { viewModel.selectTab(MainTab.DASHBOARD) }
    }

    // Exact 3 main bottom navigation items
    val destinations = remember {
        listOf(
            NavDestination(MainTab.DASHBOARD, R.string.nav_dashboard, Icons.Rounded.Dashboard, Icons.Outlined.Dashboard, "nav_dashboard"),
            NavDestination(MainTab.MESSAGE, R.string.nav_message, Icons.Rounded.Forum, Icons.Outlined.Forum, "nav_message"),
            NavDestination(MainTab.SETTING, R.string.nav_setting, Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_setting"),
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = state.settingSubScreen,
            transitionSpec = {
                if (targetState != SettingSubScreen.NONE) {
                    (slideInHorizontally { it / 3 } + fadeIn()) togetherWith
                        (slideOutHorizontally { -it / 4 } + fadeOut())
                } else {
                    (slideInHorizontally { -it / 4 } + fadeIn()) togetherWith
                        (slideOutHorizontally { it / 3 } + fadeOut())
                }
            },
            label = "main_or_subscreen",
        ) { subScreen ->
        when (subScreen) {
            SettingSubScreen.APP_PERMISSIONS -> AppPermissionsScreen(
                state = state,
                onBack = viewModel::closeSettingSubScreen,
                onOpenNotificationAccessSettings = { SystemHelpers.openNotificationListenerSettings(context) },
                onToggleApp = viewModel::setAppEnabled,
                onSetAllApps = viewModel::setAllAppsEnabled,
            )

            SettingSubScreen.GOOGLE_SHEETS -> GoogleSheetsConfigScreen(
                state = state,
                onSave = viewModel::saveSheetsConfig,
                onTestConnection = viewModel::testSheetsConnection,
                onInitializeSheets = viewModel::initializeRemoteSheets,
                onBack = viewModel::closeSettingSubScreen,
            )

            SettingSubScreen.DATA_RETENTION -> DataRetentionScreen(
                selectedPolicy = state.preferences.retentionPolicy,
                onSelectPolicy = viewModel::setRetentionPolicy,
                onBack = viewModel::closeSettingSubScreen,
            )

            SettingSubScreen.STORAGE_SYNC -> StorageSyncScreen(
                state = state,
                onManualSync = viewModel::runManualSync,
                onManualCleanup = viewModel::runManualCleanup,
                onBack = viewModel::closeSettingSubScreen,
            )

            SettingSubScreen.APP_SECURITY -> AppSecurityScreen(
                state = state,
                onSetupLock = viewModel::setupLock,
                onToggleBiometric = viewModel::setBiometricEnabled,
                onSelectTimeout = viewModel::setLockTimeoutMinutes,
                onBack = viewModel::closeSettingSubScreen,
            )

            SettingSubScreen.ABOUT -> AboutScreen(
                onBack = viewModel::closeAboutScreen,
                onOpenWebsiteError = { showMessage(noBrowserMsg) },
            )

            SettingSubScreen.NONE -> {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useNavRail = maxWidth >= 840.dp
                    Scaffold(
                        modifier = Modifier.fillMaxSize(),
                        contentWindowInsets = WindowInsets.safeDrawing,
                        containerColor = MaterialTheme.colorScheme.background,
                        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                        bottomBar = {
                            if (!useNavRail) {
                                NavigationBar(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier.testTag("bottom_navigation_bar"),
                                ) {
                                    destinations.forEach { dest ->
                                        val selected = state.selectedTab == dest.tab
                                        val label = appString(dest.labelRes)
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { viewModel.selectTab(dest.tab) },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                    contentDescription = label,
                                                )
                                            },
                                            label = { Text(label, maxLines = 1) },
                                            modifier = Modifier.testTag(dest.testTag),
                                        )
                                    }
                                }
                            }
                        },
                    ) { innerPadding ->
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding),
                        ) {
                            if (useNavRail) {
                                NavigationRail(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                                    destinations.forEach { dest ->
                                        val selected = state.selectedTab == dest.tab
                                        val label = appString(dest.labelRes)
                                        NavigationRailItem(
                                            selected = selected,
                                            onClick = { viewModel.selectTab(dest.tab) },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                    contentDescription = label,
                                                )
                                            },
                                            label = { Text(label, maxLines = 1) },
                                            modifier = Modifier.testTag(dest.testTag),
                                        )
                                    }
                                }
                            }

                            Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                                when (state.selectedTab) {
                                    MainTab.DASHBOARD -> DashboardScreen(
                                        state = state,
                                        onOpenPermissionSettings = { SystemHelpers.openNotificationListenerSettings(context) },
                                        onOpenAppPermissions = { viewModel.openSettingSubScreen(SettingSubScreen.APP_PERMISSIONS) },
                                        onOpenSheetsConfig = { viewModel.openSettingSubScreen(SettingSubScreen.GOOGLE_SHEETS) },
                                        onOpenStorageSync = { viewModel.openSettingSubScreen(SettingSubScreen.STORAGE_SYNC) },
                                        onSendTestAlert = triggerTestAlert,
                                        onSeeAllMessages = { viewModel.selectTab(MainTab.MESSAGE) },
                                        onAppClick = { pkg ->
                                            viewModel.selectAppFilter(pkg)
                                            viewModel.selectTab(MainTab.MESSAGE)
                                        },
                                        onNotificationClick = viewModel::openNotificationDetail,
                                        onToggleStar = viewModel::toggleStar,
                                        onToggleAutoSave = { viewModel.setAutoSave(!state.preferences.autoSaveEnabled) },
                                    )

                                    MainTab.MESSAGE -> MessageScreen(
                                        state = state,
                                        onSearchChange = viewModel::updateSearchQuery,
                                        onSelectFilter = viewModel::selectFilter,
                                        onSelectAppFilter = viewModel::selectAppFilter,
                                        onToggleSortOrder = viewModel::toggleSortOrder,
                                        onClearFilters = viewModel::clearFilters,
                                        onToggleBulkSelection = viewModel::toggleBulkSelection,
                                        onClearBulkSelection = viewModel::clearBulkSelection,
                                        onDeleteBulk = {
                                            viewModel.deleteSelectedBulk()
                                            showMessage(deletedMsg)
                                        },
                                        onArchiveBulk = viewModel::archiveSelectedBulk,
                                        onNotificationClick = viewModel::openNotificationDetail,
                                        onToggleStar = viewModel::toggleStar,
                                        onDeleteNotification = { item ->
                                            viewModel.deleteNotification(item)
                                            showMessage(deletedMsg)
                                        },
                                        onOpenPermissionSettings = { SystemHelpers.openNotificationListenerSettings(context) },
                                        onSaveMediaClick = {
                                            pickMediaLauncher.launch(arrayOf("image/*", "video/*", "audio/*", "application/pdf", "*/*"))
                                        },
                                    )

                                    MainTab.SETTING -> SettingScreen(
                                        state = state,
                                        onOpenPermissionSettings = { SystemHelpers.openNotificationListenerSettings(context) },
                                        onOpenSubScreen = viewModel::openSettingSubScreen,
                                        onToggleAutoSave = viewModel::setAutoSave,
                                        onToggleIgnoreOngoing = viewModel::setIgnoreOngoing,
                                        onToggleSuppressDuplicates = viewModel::setSuppressDuplicates,
                                        onToggleAutoSync = viewModel::setAutoSync,
                                        onToggleWifiOnly = viewModel::setWifiOnlySync,
                                        onToggleAutoDelete = viewModel::setAutoDelete,
                                        onToggleAutoDownloadMedia = viewModel::setAutoDownloadMedia,
                                        onToggleAutoExportGallery = viewModel::setAutoExportToGallery,
                                        onToggleAutoDownloadWifi = viewModel::setAutoDownloadWifiOnly,
                                        onSelectThemeMode = viewModel::setThemeMode,
                                        onSelectLanguage = viewModel::setLanguage,
                                        onClearAllConfirmed = {
                                            viewModel.clearAllNotifications()
                                            showMessage(clearedMsg)
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    state.selectedNotification?.let { selectedItem ->
        val attachments = remember(selectedItem.notificationId, state.allMedia) {
            state.mediaFor(selectedItem.notificationId)
        }
        NotificationDetailSheet(
            item = selectedItem,
            attachments = attachments,
            onDismiss = viewModel::closeNotificationDetail,
            onToggleStar = { viewModel.toggleStar(selectedItem) },
            onToggleArchive = { viewModel.toggleArchive(selectedItem) },
            onCopy = {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                val clip = ClipData.newPlainText(
                    selectedItem.title,
                    "${selectedItem.title}\n${selectedItem.text}".trim(),
                )
                clipboard.setPrimaryClip(clip)
                showMessage(copiedMsg)
            },
            onShare = {
                SystemHelpers.shareText(
                    context = context,
                    title = selectedItem.title,
                    text = selectedItem.text,
                    chooserTitle = shareChooserMsg,
                )
            },
            onOpenMedia = { media ->
                if (!MediaExtractor.openLocalMedia(context, media)) {
                    showMessage(mediaOpenErrorMsg)
                }
            },
            onExportMedia = { media ->
                coroutineScope.launch {
                    val ok = withContext(Dispatchers.IO) {
                        MediaExtractor.exportToDeviceStorage(context, media)
                    }
                    showMessage(if (ok) mediaExportedMsg else mediaExportFailedMsg)
                }
            },
            onDelete = {
                viewModel.deleteNotification(selectedItem)
                showMessage(deletedMsg)
            },
        )
    }

        SyncLoadingOverlay(
            visible = state.showSyncLoadingScreen,
            progress = state.syncProgress,
            onRunInBackground = viewModel::dismissSyncOverlay,
        )
    }
}
