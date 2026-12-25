package com.example.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoDelete
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsPaused
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppStat
import com.example.data.SavedNotification
import com.example.domain.model.DailyStat
import com.example.ui.MainUiState
import com.example.ui.components.AppInitialAvatar
import com.example.ui.components.BrandLogo
import com.example.ui.components.EmptyStateView
import com.example.ui.components.NotificationItemCard
import com.example.ui.i18n.appString
import com.example.ui.theme.BrandMint
import com.example.ui.theme.BrandPetrol
import com.example.ui.theme.elevatedCardColor
import com.example.ui.theme.statusDangerColor
import com.example.ui.theme.statusSuccessColor
import com.example.ui.theme.statusWarningColor
import com.example.ui.theme.subtleCardBorder
import com.example.util.SystemHelpers

@Composable
fun DashboardScreen(
    state: MainUiState,
    onOpenPermissionSettings: () -> Unit,
    onOpenAppPermissions: () -> Unit,
    onOpenSheetsConfig: () -> Unit,
    onOpenStorageSync: () -> Unit,
    onSendTestAlert: () -> Unit,
    onSeeAllMessages: () -> Unit,
    onAppClick: (String) -> Unit,
    onNotificationClick: (SavedNotification) -> Unit,
    onToggleStar: (SavedNotification) -> Unit,
    onToggleAutoSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val summary = state.dashboardSummary
    val prefs = state.preferences

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .testTag("dashboard_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(key = "hero_header") {
                DashboardHeroCard(
                    hasAccess = state.hasNotificationAccess,
                    autoSaveEnabled = prefs.autoSaveEnabled,
                    totalSaved = summary.totalCount,
                    authorizedApps = summary.authorizedAppsCount,
                    onToggleAutoSave = onToggleAutoSave,
                )
            }

            if (!state.hasNotificationAccess) {
                item(key = "permission_banner") {
                    PermissionBannerCard(onEnableClick = onOpenPermissionSettings)
                }
            }

            // 2x2 Summary KPI Grid
            item(key = "kpi_grid") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        StatTile(
                            title = appString(R.string.dashboard_stat_total),
                            value = summary.totalCount.toString(),
                            icon = Icons.Rounded.NotificationsActive,
                            accent = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f).fillMaxSize(),
                        )
                        StatTile(
                            title = appString(R.string.dashboard_stat_today),
                            value = summary.todayCount.toString(),
                            icon = Icons.Rounded.Today,
                            accent = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.weight(1f).fillMaxSize(),
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        StatTile(
                            title = appString(R.string.dashboard_stat_last_7_days),
                            value = summary.last7DaysCount.toString(),
                            icon = Icons.Rounded.DateRange,
                            accent = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.weight(1f).fillMaxSize(),
                        )
                        StatTile(
                            title = appString(R.string.dashboard_stat_authorized_apps),
                            value = summary.authorizedAppsCount.toString(),
                            icon = Icons.Rounded.Apps,
                            accent = statusSuccessColor(),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .clip(MaterialTheme.shapes.medium)
                                .clickable(onClick = onOpenAppPermissions),
                        )
                    }
                }
            }

            // Cloud Connection & Sync Status Card
            item(key = "cloud_status") {
                CloudSyncStatusCard(
                    sheetsConnected = prefs.sheetsConnected,
                    pendingCount = summary.pendingSyncCount,
                    syncedCount = summary.syncedCount,
                    failedCount = summary.failedSyncCount,
                    retentionLabel = prefs.retentionPolicy.key.uppercase(),
                    localMediaCount = state.allMedia.size,
                    localSizeText = SystemHelpers.formatBytes(state.localMediaSizeBytes),
                    onSheetsClick = onOpenSheetsConfig,
                    onStorageClick = onOpenStorageSync,
                )
            }

            // 7-Day Daily Notification Bar Chart (from actual Room data)
            if (summary.dailyStats.isNotEmpty()) {
                item(key = "daily_chart") {
                    DailyActivityChartCard(dailyStats = summary.dailyStats)
                }
            }

            if (summary.topApps.isNotEmpty()) {
                item(key = "top_apps") {
                    TopAppsCard(
                        topApps = summary.topApps,
                        totalCount = summary.totalCount.coerceAtLeast(1),
                        onAppClick = onAppClick,
                    )
                }
            }

            item(key = "quick_action") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    FilledTonalButton(
                        onClick = onOpenAppPermissions,
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("manage_apps_button"),
                    ) {
                        Icon(Icons.Rounded.Apps, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(appString(R.string.dashboard_quick_apps), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    FilledTonalButton(
                        onClick = onSendTestAlert,
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("send_test_alert_button"),
                    ) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(appString(R.string.dashboard_send_test), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            item(key = "recent_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = appString(R.string.dashboard_recent_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    if (summary.recentNotifications.isNotEmpty()) {
                        TextButton(
                            onClick = onSeeAllMessages,
                            modifier = Modifier.testTag("see_all_messages_button"),
                        ) {
                            Text(appString(R.string.action_see_all))
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }

            if (summary.recentNotifications.isEmpty()) {
                item(key = "empty_recent") {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = elevatedCardColor(),
                        border = subtleCardBorder(),
                        tonalElevation = 1.dp,
                    ) {
                        EmptyStateView(
                            title = appString(R.string.dashboard_empty_title),
                            description = if (summary.authorizedAppsCount == 0) {
                                appString(R.string.dashboard_empty_no_apps_desc)
                            } else {
                                appString(R.string.dashboard_empty_desc)
                            },
                            actionLabel = if (!state.hasNotificationAccess) {
                                appString(R.string.action_enable)
                            } else if (summary.authorizedAppsCount == 0) {
                                appString(R.string.dashboard_select_apps)
                            } else {
                                null
                            },
                            onAction = if (!state.hasNotificationAccess) {
                                onOpenPermissionSettings
                            } else if (summary.authorizedAppsCount == 0) {
                                onOpenAppPermissions
                            } else {
                                null
                            },
                        )
                    }
                }
            } else {
                items(summary.recentNotifications, key = { it.id }) { item ->
                    NotificationItemCard(
                        item = item,
                        onClick = { onNotificationClick(item) },
                        onToggleStar = { onToggleStar(item) },
                    )
                }
            }

            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun DashboardHeroCard(
    hasAccess: Boolean,
    autoSaveEnabled: Boolean,
    totalSaved: Int,
    authorizedApps: Int,
    onToggleAutoSave: () -> Unit,
) {
    val isActive = hasAccess && autoSaveEnabled
    val statusText = when {
        !hasAccess -> appString(R.string.dashboard_status_permission_needed)
        autoSaveEnabled -> appString(R.string.dashboard_status_active)
        else -> appString(R.string.dashboard_status_paused)
    }
    val statusIcon = when {
        !hasAccess -> Icons.Rounded.WarningAmber
        autoSaveEnabled -> Icons.Rounded.CheckCircle
        else -> Icons.Rounded.NotificationsPaused
    }
    val statusTint = when {
        !hasAccess -> Color(0xFFFFD080)
        autoSaveEnabled -> BrandMint
        else -> Color(0xFFCCE2E8)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = BrandPetrol,
        shadowElevation = 4.dp,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(Color(0xFF0A4E62), Color(0xFF06323F))
                    )
                )
                .padding(20.dp),
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BrandLogo(size = 50.dp, cornerRadius = 14.dp, shadowElevation = 4.dp)
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = appString(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = appString(R.string.dashboard_hero_summary_format, authorizedApps, totalSaved),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.78f),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.14f),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 38.dp)
                        .clip(RoundedCornerShape(50))
                        .clickable(enabled = hasAccess, onClick = onToggleAutoSave)
                        .testTag("hero_status_pill"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(statusIcon, contentDescription = null, tint = statusTint, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isActive) Color.White else Color.White.copy(alpha = 0.9f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CloudSyncStatusCard(
    sheetsConnected: Boolean,
    pendingCount: Int,
    syncedCount: Int,
    failedCount: Int,
    retentionLabel: String,
    localMediaCount: Int,
    localSizeText: String,
    onSheetsClick: () -> Unit,
    onStorageClick: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = elevatedCardColor(),
        border = subtleCardBorder(),
        tonalElevation = 1.dp,
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ConnectionBadge(
                icon = Icons.Rounded.TableChart,
                title = appString(R.string.dashboard_sheets_sync_title),
                connected = sheetsConnected,
                onClick = onSheetsClick,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onStorageClick)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f))
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MiniSyncStat(Icons.Rounded.CloudQueue, appString(R.string.dashboard_sync_pending), pendingCount.toString(), statusWarningColor(), Modifier.weight(1f))
                MiniSyncStat(Icons.Rounded.CloudDone, appString(R.string.dashboard_sync_synced), syncedCount.toString(), statusSuccessColor(), Modifier.weight(1f))
                MiniSyncStat(Icons.Rounded.CloudOff, appString(R.string.dashboard_sync_failed), failedCount.toString(), statusDangerColor(), Modifier.weight(1f))
                MiniSyncStat(Icons.Rounded.AutoDelete, retentionLabel, localSizeText, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
            }
            Text(
                text = appString(R.string.dashboard_local_media_format, localMediaCount),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }
}

@Composable
private fun ConnectionBadge(
    icon: ImageVector,
    title: String,
    connected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val successColor = statusSuccessColor()
    val tint = if (connected) successColor else MaterialTheme.colorScheme.onSurfaceVariant
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (connected) successColor.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (connected) appString(R.string.dashboard_connected) else appString(R.string.dashboard_setup_needed),
                    style = MaterialTheme.typography.labelSmall,
                    color = tint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun MiniSyncStat(
    icon: ImageVector,
    label: String,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            value,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun DailyActivityChartCard(dailyStats: List<DailyStat>) {
    val maxVal = (dailyStats.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1)
    val barColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = elevatedCardColor(),
        border = subtleCardBorder(),
        tonalElevation = 1.dp,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = appString(R.string.dashboard_daily_activity_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(14.dp))
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp),
            ) {
                val count = dailyStats.size.coerceAtLeast(1)
                val slotWidth = size.width / count
                val barWidth = (slotWidth * 0.48f).coerceAtLeast(12f)
                dailyStats.forEachIndexed { idx, stat ->
                    val x = idx * slotWidth + (slotWidth - barWidth) / 2f
                    // Track
                    drawRoundRect(
                        color = trackColor,
                        topLeft = Offset(x, 0f),
                        size = Size(barWidth, size.height),
                        cornerRadius = CornerRadius(12f, 12f),
                    )
                    if (stat.count > 0) {
                        val h = ((stat.count.toFloat() / maxVal) * size.height).coerceAtLeast(14f)
                        drawRoundRect(
                            color = barColor,
                            topLeft = Offset(x, size.height - h),
                            size = Size(barWidth, h),
                            cornerRadius = CornerRadius(12f, 12f),
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                dailyStats.forEach { stat ->
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = stat.count.toString(),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (stat.count > 0) barColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                        Text(
                            text = stat.dateLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionBannerCard(onEnableClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("permission_banner_card"),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.secondaryContainer,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val warningColor = statusWarningColor()
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(warningColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Security, contentDescription = null, tint = warningColor, modifier = Modifier.size(22.dp))
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = appString(R.string.dashboard_permission_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = appString(R.string.dashboard_permission_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.82f),
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onEnableClick,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("enable_notification_access_button"),
            ) {
                Text(appString(R.string.action_open_settings))
            }
        }
    }
}

@Composable
private fun StatTile(
    title: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.heightIn(min = 76.dp),
        shape = MaterialTheme.shapes.medium,
        color = elevatedCardColor(),
        border = subtleCardBorder(),
        tonalElevation = 1.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(21.dp))
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun TopAppsCard(
    topApps: List<AppStat>,
    totalCount: Int,
    onAppClick: (String) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = elevatedCardColor(),
        border = subtleCardBorder(),
        tonalElevation = 1.dp,
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = appString(R.string.dashboard_top_apps),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            topApps.forEach { stat ->
                val ratio = (stat.count.toFloat() / totalCount.toFloat()).coerceIn(0.06f, 1f)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onAppClick(stat.packageName) }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppInitialAvatar(
                        appName = stat.appName,
                        packageName = stat.packageName,
                        modifier = Modifier.size(36.dp),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stat.appName,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stat.count.toString(),
                                style = MaterialTheme.typography.labelLarge,
                                color = statusSuccessColor(),
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { ratio },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            strokeCap = StrokeCap.Round,
                        )
                    }
                }
            }
        }
    }
}
