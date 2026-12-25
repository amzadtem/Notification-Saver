package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoDelete
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.MediaType
import com.example.ui.MainUiState
import com.example.ui.i18n.LocalAppLocale
import com.example.ui.i18n.appString
import com.example.ui.theme.elevatedCardColor
import com.example.ui.theme.statusDangerColor
import com.example.ui.theme.statusSuccessColor
import com.example.ui.theme.subtleCardBorder
import com.example.util.SystemHelpers

@Composable
fun GoogleSheetsConfigScreen(
    state: MainUiState,
    onSave: (String) -> Unit,
    onTestConnection: (String) -> Unit,
    onInitializeSheets: (String) -> Unit,
    onBack: () -> Unit,
) {
    val prefs = state.preferences
    var url by remember(prefs.sheetsWebAppUrl) { mutableStateOf(prefs.sheetsWebAppUrl) }

    SubScreenScaffold(title = appString(R.string.sheets_title), onBack = onBack) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().widthIn(max = 640.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item {
                    StatusCard(
                        title = appString(R.string.sheets_backend_title),
                        connected = prefs.sheetsConnected,
                        detail = when {
                            prefs.sheetsConnected -> appString(R.string.sheets_connected_detail)
                            prefs.sheetsLastError.isNotBlank() -> prefs.sheetsLastError
                            else -> appString(R.string.sheets_setup_detail)
                        },
                        icon = Icons.Rounded.TableChart,
                    )
                }

                item {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = elevatedCardColor(),
                        border = subtleCardBorder(),
                        tonalElevation = 1.dp,
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedTextField(
                                value = url,
                                onValueChange = { url = it },
                                label = { Text(appString(R.string.sheets_url_label)) },
                                placeholder = { Text("https://script.google.com/macros/s/.../exec") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("sheets_url_input"),
                            )
                            Button(
                                onClick = { onSave(url) },
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                            ) {
                                Text(appString(R.string.sheets_save_config))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                FilledTonalButton(
                                    onClick = { onTestConnection(url) },
                                    enabled = !state.isTestingConnection,
                                    contentPadding = PaddingValues(horizontal = 10.dp),
                                    modifier = Modifier.weight(1f).height(48.dp),
                                ) {
                                    if (state.isTestingConnection) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    } else {
                                        Text(appString(R.string.sheets_test_connection), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                OutlinedButton(
                                    onClick = { onInitializeSheets(url) },
                                    enabled = !state.isTestingConnection,
                                    contentPadding = PaddingValues(horizontal = 10.dp),
                                    modifier = Modifier.weight(1f).height(48.dp),
                                ) {
                                    Text(appString(R.string.sheets_init_tabs), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            if (!state.feedbackBanner.isNullOrBlank()) {
                                Text(
                                    text = state.feedbackBanner,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }

                item {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(appString(R.string.sheets_tabs_info_title), style = MaterialTheme.typography.titleSmall)
                            }
                            Text(
                                text = appString(R.string.sheets_tabs_info_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StorageSyncScreen(
    state: MainUiState,
    onManualSync: () -> Unit,
    onManualCleanup: () -> Unit,
    onBack: () -> Unit,
) {
    val locale = LocalAppLocale.current
    val prefs = state.preferences

    val dangerColor = statusDangerColor()
    val breakdown = remember(state.allMedia) { state.localMediaBreakdown }

    SubScreenScaffold(title = appString(R.string.storage_title), onBack = onBack) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().widthIn(max = 680.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = elevatedCardColor(),
                        border = subtleCardBorder(),
                        tonalElevation = 1.dp,
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            InfoLine(appString(R.string.storage_total_records), state.allNotifications.size.toString())
                            InfoLine(appString(R.string.storage_local_media_files), state.allMedia.size.toString())
                            InfoLine(appString(R.string.storage_local_media_size), SystemHelpers.formatBytes(state.localMediaSizeBytes))
                            InfoLine(
                                appString(R.string.storage_sheets_label),
                                if (prefs.sheetsConnected) appString(R.string.dashboard_connected) else appString(R.string.storage_not_connected),
                            )
                            InfoLine(
                                appString(R.string.storage_last_sync),
                                if (prefs.lastSyncTimestamp > 0L) SystemHelpers.formatFullDateTime(prefs.lastSyncTimestamp, locale) else appString(R.string.storage_never),
                            )
                            InfoLine(
                                appString(R.string.storage_last_cleanup),
                                if (prefs.lastCleanupTimestamp > 0L) SystemHelpers.formatFullDateTime(prefs.lastCleanupTimestamp, locale) else appString(R.string.storage_never),
                            )
                        }
                    }
                }

                item {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = elevatedCardColor(),
                        border = subtleCardBorder(),
                        tonalElevation = 1.dp,
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(appString(R.string.storage_breakdown_title), style = MaterialTheme.typography.titleSmall)
                            breakdown.forEach { stat ->
                                val (icon, labelRes) = when (stat.type) {
                                    MediaType.IMAGE -> Icons.Rounded.Image to R.string.storage_cat_images
                                    MediaType.VIDEO -> Icons.Rounded.Videocam to R.string.storage_cat_videos
                                    MediaType.DOCUMENT -> Icons.Rounded.Description to R.string.storage_cat_documents
                                    MediaType.OTHER -> Icons.Rounded.Folder to R.string.storage_cat_others
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(appString(labelRes), style = MaterialTheme.typography.bodyMedium)
                                    }
                                    Text(
                                        text = "${stat.count} • ${SystemHelpers.formatBytes(stat.totalBytes)}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onManualSync,
                            enabled = !state.syncProgress.isRunning,
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("manual_sync_button"),
                        ) {
                            if (state.syncProgress.isRunning) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(appString(R.string.sync_loading_button_syncing), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            } else {
                                Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(appString(R.string.storage_sync_now), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        FilledTonalButton(
                            onClick = onManualCleanup,
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("manual_cleanup_button"),
                        ) {
                            Icon(Icons.Rounded.AutoDelete, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(appString(R.string.storage_run_cleanup), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }

                if (!state.feedbackBanner.isNullOrBlank()) {
                    item {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.CloudSync, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(state.feedbackBanner, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }

                item {
                    Text(appString(R.string.storage_sync_logs_title), style = MaterialTheme.typography.titleMedium)
                }
                if (state.syncLogs.isEmpty()) {
                    item {
                        Text(
                            appString(R.string.storage_sync_logs_empty),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    items(state.syncLogs.take(15), key = { "sync_${it.id}" }) { log ->
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = elevatedCardColor(),
                            border = subtleCardBorder(),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${log.operation} • ${log.status}", style = MaterialTheme.typography.labelLarge)
                                    if (log.errorMessage.isNotBlank()) {
                                        Text(log.errorMessage, style = MaterialTheme.typography.labelSmall, color = dangerColor)
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    SystemHelpers.formatRelativeTime(log.timestamp, locale),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }

                item {
                    Text(appString(R.string.storage_cleanup_logs_title), style = MaterialTheme.typography.titleMedium)
                }
                if (state.cleanupLogs.isEmpty()) {
                    item {
                        Text(
                            appString(R.string.storage_cleanup_logs_empty),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    items(state.cleanupLogs.take(10), key = { "clean_${it.id}" }) { log ->
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = elevatedCardColor(),
                            border = subtleCardBorder(),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        appString(
                                            R.string.storage_cleanup_log_format,
                                            log.deletedNotificationCount,
                                            log.deletedMediaCount,
                                            log.status,
                                        ),
                                        style = MaterialTheme.typography.labelLarge,
                                    )
                                    if (log.errorMessage.isNotBlank()) {
                                        Text(log.errorMessage, style = MaterialTheme.typography.labelSmall, color = dangerColor)
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    SystemHelpers.formatRelativeTime(log.timestamp, locale),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusCard(
    title: String,
    connected: Boolean,
    detail: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
) {
    val successColor = statusSuccessColor()
    val dangerColor = statusDangerColor()
    Surface(
        shape = MaterialTheme.shapes.large,
        color = if (connected) successColor.copy(alpha = 0.12f) else elevatedCardColor(),
        border = subtleCardBorder(),
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (connected) Icons.Rounded.CheckCircle else icon,
                contentDescription = null,
                tint = if (connected) successColor else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (!connected) {
                Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = dangerColor, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(0.9f),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                textAlign = TextAlign.End,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1.1f),
            )
        }
        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}
