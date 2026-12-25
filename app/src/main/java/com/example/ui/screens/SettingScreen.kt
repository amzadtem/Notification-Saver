package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoDelete
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.FilterNone
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsPaused
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ThemeMode
import com.example.domain.model.LockType
import com.example.ui.MainUiState
import com.example.ui.SettingSubScreen
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.appString
import com.example.ui.theme.elevatedCardColor
import com.example.ui.theme.statusSuccessColor
import com.example.ui.theme.statusWarningColor
import com.example.ui.theme.subtleCardBorder
import com.example.util.SystemHelpers

@Composable
fun SettingScreen(
    state: MainUiState,
    onOpenPermissionSettings: () -> Unit,
    onOpenSubScreen: (SettingSubScreen) -> Unit,
    onToggleAutoSave: (Boolean) -> Unit,
    onToggleIgnoreOngoing: (Boolean) -> Unit,
    onToggleSuppressDuplicates: (Boolean) -> Unit,
    onToggleAutoSync: (Boolean) -> Unit,
    onToggleWifiOnly: (Boolean) -> Unit,
    onToggleAutoDelete: (Boolean) -> Unit,
    onToggleAutoDownloadMedia: (Boolean) -> Unit,
    onToggleAutoExportGallery: (Boolean) -> Unit,
    onToggleAutoDownloadWifi: (Boolean) -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onClearAllConfirmed: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val (versionName, versionCode) = remember(context) { SystemHelpers.getVersionInfo(context) }
    var showClearDialog by remember { mutableStateOf(false) }
    val prefs = state.preferences
    val successColor = statusSuccessColor()
    val warningColor = statusWarningColor()

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .testTag("setting_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(key = "title") {
                Text(
                    text = appString(R.string.setting_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }

            // 1. App Permissions
            item(key = "s1_permissions") {
                SectionLabel(appString(R.string.setting_sec_1_permissions))
                Spacer(modifier = Modifier.height(6.dp))
                SettingsGroupCard {
                    SettingNavRow(
                        icon = Icons.Rounded.Security,
                        iconTint = if (state.hasNotificationAccess) successColor else warningColor,
                        title = appString(R.string.setting_access_title),
                        subtitle = if (state.hasNotificationAccess) appString(R.string.setting_access_granted) else appString(R.string.setting_access_denied),
                        trailingIcon = if (state.hasNotificationAccess) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                        trailingTint = if (state.hasNotificationAccess) successColor else warningColor,
                        onClick = onOpenPermissionSettings,
                        testTag = "setting_notification_access_row",
                    )
                    RowDivider()
                    SettingNavRow(
                        icon = Icons.Rounded.Apps,
                        iconTint = MaterialTheme.colorScheme.primary,
                        title = appString(R.string.setting_authorized_apps_title),
                        subtitle = appString(R.string.setting_authorized_apps_desc_format, state.dashboardSummary.authorizedAppsCount),
                        onClick = { onOpenSubScreen(SettingSubScreen.APP_PERMISSIONS) },
                        testTag = "setting_app_permissions_row",
                    )
                    RowDivider()
                    SettingSwitchRow(
                        icon = if (prefs.autoSaveEnabled) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsPaused,
                        title = appString(R.string.setting_auto_save_title),
                        subtitle = appString(R.string.setting_auto_save_desc),
                        checked = prefs.autoSaveEnabled,
                        onCheckedChange = onToggleAutoSave,
                        testTag = "setting_auto_save_switch",
                    )
                    RowDivider()
                    SettingSwitchRow(
                        icon = Icons.Rounded.NotificationsPaused,
                        title = appString(R.string.setting_ignore_ongoing_title),
                        subtitle = appString(R.string.setting_ignore_ongoing_desc),
                        checked = prefs.ignoreOngoing,
                        onCheckedChange = onToggleIgnoreOngoing,
                        testTag = "setting_ignore_ongoing_switch",
                    )
                    RowDivider()
                    SettingSwitchRow(
                        icon = Icons.Rounded.FilterNone,
                        title = appString(R.string.setting_dedupe_title),
                        subtitle = appString(R.string.setting_dedupe_desc),
                        checked = prefs.suppressDuplicates,
                        onCheckedChange = onToggleSuppressDuplicates,
                        testTag = "setting_dedupe_switch",
                    )
                }
            }

            // 2. Google Sheets Configuration
            item(key = "s2_cloud") {
                SectionLabel(appString(R.string.setting_sec_2_sheets))
                Spacer(modifier = Modifier.height(6.dp))
                SettingsGroupCard {
                    SettingNavRow(
                        icon = Icons.Rounded.TableChart,
                        iconTint = if (prefs.sheetsConnected) successColor else MaterialTheme.colorScheme.primary,
                        title = appString(R.string.setting_sheets_config_title),
                        subtitle = if (prefs.sheetsConnected) appString(R.string.setting_sheets_connected_desc) else appString(R.string.setting_sheets_setup_desc),
                        trailingBadge = if (prefs.sheetsConnected) "ON" else null,
                        onClick = { onOpenSubScreen(SettingSubScreen.GOOGLE_SHEETS) },
                        testTag = "setting_sheets_row",
                    )
                }
            }

            // 3, 4, 5. Data Retention, Auto Sync & Auto Delete
            item(key = "s345_lifecycle") {
                SectionLabel(appString(R.string.setting_sec_345_lifecycle))
                Spacer(modifier = Modifier.height(6.dp))
                SettingsGroupCard {
                    SettingNavRow(
                        icon = Icons.Rounded.AutoDelete,
                        iconTint = MaterialTheme.colorScheme.primary,
                        title = appString(R.string.retention_title),
                        subtitle = appString(R.string.setting_retention_active_format, prefs.retentionPolicy.key.uppercase()),
                        onClick = { onOpenSubScreen(SettingSubScreen.DATA_RETENTION) },
                        testTag = "setting_retention_row",
                    )
                    RowDivider()
                    SettingSwitchRow(
                        icon = Icons.Rounded.CloudSync,
                        title = appString(R.string.setting_auto_sync_title),
                        subtitle = appString(R.string.setting_auto_sync_desc),
                        checked = prefs.autoSyncEnabled,
                        onCheckedChange = onToggleAutoSync,
                        testTag = "setting_auto_sync_switch",
                    )
                    RowDivider()
                    SettingSwitchRow(
                        icon = Icons.Rounded.Wifi,
                        title = appString(R.string.setting_wifi_only_title),
                        subtitle = appString(R.string.setting_wifi_only_desc),
                        checked = prefs.wifiOnlySync,
                        onCheckedChange = onToggleWifiOnly,
                        testTag = "setting_wifi_only_switch",
                    )
                    RowDivider()
                    SettingSwitchRow(
                        icon = Icons.Rounded.AutoDelete,
                        title = appString(R.string.setting_auto_delete_title),
                        subtitle = appString(R.string.setting_auto_delete_desc),
                        checked = prefs.autoDeleteEnabled,
                        onCheckedChange = onToggleAutoDelete,
                        testTag = "setting_auto_delete_switch",
                    )
                }
            }

            // 6. Storage Settings
            item(key = "s6_storage") {
                SectionLabel(appString(R.string.setting_sec_6_storage))
                Spacer(modifier = Modifier.height(6.dp))
                SettingsGroupCard {
                    SettingSwitchRow(
                        icon = Icons.Rounded.DownloadForOffline,
                        title = appString(R.string.setting_auto_download_media_title),
                        subtitle = appString(R.string.setting_auto_download_media_desc),
                        checked = prefs.autoDownloadMedia,
                        onCheckedChange = onToggleAutoDownloadMedia,
                        testTag = "setting_auto_download_media_switch",
                    )
                    RowDivider()
                    SettingSwitchRow(
                        icon = Icons.Rounded.PhotoLibrary,
                        title = appString(R.string.setting_auto_export_gallery_title),
                        subtitle = appString(R.string.setting_auto_export_gallery_desc),
                        checked = prefs.autoExportToGallery,
                        onCheckedChange = onToggleAutoExportGallery,
                        testTag = "setting_auto_export_gallery_switch",
                    )
                    RowDivider()
                    SettingSwitchRow(
                        icon = Icons.Rounded.Wifi,
                        title = appString(R.string.setting_auto_download_wifi_title),
                        subtitle = appString(R.string.setting_auto_download_wifi_desc),
                        checked = prefs.autoDownloadWifiOnly,
                        onCheckedChange = onToggleAutoDownloadWifi,
                        testTag = "setting_auto_download_wifi_switch",
                    )
                    RowDivider()
                    SettingNavRow(
                        icon = Icons.Rounded.Storage,
                        iconTint = MaterialTheme.colorScheme.tertiary,
                        title = appString(R.string.setting_storage_logs_title),
                        subtitle = appString(
                            R.string.setting_storage_logs_desc_format,
                            state.allNotifications.size,
                            SystemHelpers.formatBytes(state.localMediaSizeBytes),
                        ),
                        onClick = { onOpenSubScreen(SettingSubScreen.STORAGE_SYNC) },
                        testTag = "setting_storage_sync_row",
                    )
                    RowDivider()
                    SettingNavRow(
                        icon = Icons.Rounded.DeleteSweep,
                        iconTint = MaterialTheme.colorScheme.error,
                        title = appString(R.string.setting_clear_all_title),
                        subtitle = appString(R.string.setting_clear_all_desc),
                        onClick = { showClearDialog = true },
                        testTag = "setting_clear_all_row",
                    )
                }
            }

            // 7 & 8. Language & Theme
            item(key = "s78_appearance") {
                SectionLabel(appString(R.string.setting_sec_78_appearance))
                Spacer(modifier = Modifier.height(6.dp))
                SettingsGroupCard {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SettingIconBox(Icons.Rounded.Language, MaterialTheme.colorScheme.secondary)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(appString(R.string.setting_language_title), style = MaterialTheme.typography.titleSmall)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        val langs = listOf(
                            AppLanguage.ENGLISH to appString(R.string.setting_language_en),
                            AppLanguage.BANGLA to appString(R.string.setting_language_bn),
                        )
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            langs.forEachIndexed { idx, (lang, label) ->
                                SegmentedButton(
                                    selected = prefs.language == lang,
                                    onClick = { onSelectLanguage(lang) },
                                    shape = SegmentedButtonDefaults.itemShape(idx, langs.size),
                                    modifier = Modifier.testTag("lang_option_${lang.code}"),
                                ) { Text(label, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                            }
                        }
                    }
                    RowDivider()
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SettingIconBox(Icons.Rounded.DarkMode, MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(appString(R.string.setting_theme_title), style = MaterialTheme.typography.titleSmall)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        val themes = listOf(
                            ThemeMode.SYSTEM to appString(R.string.setting_theme_system),
                            ThemeMode.LIGHT to appString(R.string.setting_theme_light),
                            ThemeMode.DARK to appString(R.string.setting_theme_dark),
                        )
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            themes.forEachIndexed { idx, (mode, label) ->
                                SegmentedButton(
                                    selected = prefs.themeMode == mode,
                                    onClick = { onSelectThemeMode(mode) },
                                    shape = SegmentedButtonDefaults.itemShape(idx, themes.size),
                                    modifier = Modifier.testTag("theme_option_${mode.key}"),
                                ) { Text(label, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                            }
                        }
                    }
                }
            }

            // 9. App Security
            item(key = "s9_security") {
                SectionLabel(appString(R.string.setting_sec_9_security))
                Spacer(modifier = Modifier.height(6.dp))
                SettingsGroupCard {
                    SettingNavRow(
                        icon = Icons.Rounded.Lock,
                        iconTint = if (prefs.lockType != LockType.NONE) successColor else MaterialTheme.colorScheme.primary,
                        title = appString(R.string.setting_app_lock_title),
                        subtitle = if (prefs.lockType == LockType.NONE) {
                            appString(R.string.setting_app_lock_off)
                        } else {
                            appString(R.string.setting_app_lock_active_format, prefs.lockType.name)
                        },
                        onClick = { onOpenSubScreen(SettingSubScreen.APP_SECURITY) },
                        testTag = "setting_security_row",
                    )
                }
            }

            // 10. About Application (NOT a 4th bottom navigation tab)
            item(key = "s10_about") {
                SectionLabel(appString(R.string.setting_sec_10_about))
                Spacer(modifier = Modifier.height(6.dp))
                SettingsGroupCard {
                    SettingNavRow(
                        icon = Icons.Rounded.Info,
                        iconTint = MaterialTheme.colorScheme.primary,
                        title = appString(R.string.setting_about_row_title),
                        subtitle = appString(R.string.setting_about_row_desc),
                        trailingBadge = "v$versionName ($versionCode)",
                        onClick = { onOpenSubScreen(SettingSubScreen.ABOUT) },
                        testTag = "setting_about_row",
                    )
                }
            }

            item(key = "bottom_space") { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text(appString(R.string.setting_clear_dialog_title)) },
            text = { Text(appString(R.string.setting_clear_dialog_desc)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearDialog = false
                        onClearAllConfirmed()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) {
                    Text(appString(R.string.action_clear))
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text(appString(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 4.dp),
    )
}

@Composable
private fun SettingsGroupCard(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = elevatedCardColor(),
        border = subtleCardBorder(),
        tonalElevation = 1.dp,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) { content() }
    }
}

@Composable
private fun RowDivider() {
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
        modifier = Modifier.padding(horizontal = 16.dp),
    )
}

@Composable
private fun SettingIconBox(icon: ImageVector, tint: Color) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(tint.copy(alpha = 0.13f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun SettingSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SettingIconBox(icon, MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(modifier = Modifier.width(10.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingNavRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String,
    trailingIcon: ImageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
    trailingTint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    trailingBadge: String? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SettingIconBox(icon, iconTint)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (trailingBadge != null) {
            Spacer(modifier = Modifier.width(8.dp))
            Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.primaryContainer) {
                Text(
                    text = trailingBadge,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
        Spacer(modifier = Modifier.width(4.dp))
        Icon(trailingIcon, contentDescription = null, tint = trailingTint, modifier = Modifier.size(22.dp))
    }
}
