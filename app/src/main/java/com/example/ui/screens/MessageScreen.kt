package com.example.ui.screens

import android.text.format.DateUtils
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PermMedia
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.SavedNotification
import com.example.ui.MainUiState
import com.example.ui.MessageFilter
import com.example.ui.SortOrder
import com.example.ui.components.EmptyStateView
import com.example.ui.components.NotificationItemCard
import com.example.ui.i18n.appString
import com.example.ui.theme.elevatedCardColor
import com.example.util.SystemHelpers

@Composable
fun MessageScreen(
    state: MainUiState,
    onSearchChange: (String) -> Unit,
    onSelectFilter: (MessageFilter) -> Unit,
    onSelectAppFilter: (String?) -> Unit,
    onToggleSortOrder: () -> Unit,
    onClearFilters: () -> Unit,
    onToggleBulkSelection: (Long) -> Unit,
    onClearBulkSelection: () -> Unit,
    onDeleteBulk: () -> Unit,
    onArchiveBulk: (Boolean) -> Unit,
    onNotificationClick: (SavedNotification) -> Unit,
    onToggleStar: (SavedNotification) -> Unit,
    onDeleteNotification: (SavedNotification) -> Unit,
    onOpenPermissionSettings: () -> Unit,
    onSaveMediaClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectionMode by remember { mutableStateOf(false) }

    val filtered = remember(
        state.allNotifications,
        state.searchQuery,
        state.activeFilter,
        state.selectedAppPackage,
        state.sortOrder,
    ) {
        state.filteredNotifications
    }

    val todayLabel = appString(R.string.message_group_today)
    val yesterdayLabel = appString(R.string.message_group_yesterday)
    val earlierLabel = appString(R.string.message_group_earlier)

    val grouped = remember(filtered, todayLabel, yesterdayLabel, earlierLabel) {
        filtered.groupBy { item ->
            when {
                DateUtils.isToday(item.timestamp) -> todayLabel
                SystemHelpers.isYesterday(item.timestamp) -> yesterdayLabel
                else -> earlierLabel
            }
        }
    }

    val hasActiveFilter = state.searchQuery.isNotBlank() ||
        state.activeFilter != MessageFilter.ALL ||
        state.selectedAppPackage != null

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
        ) {
            // Header / Bulk action bar
            if (selectionMode) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = {
                            selectionMode = false
                            onClearBulkSelection()
                        }) {
                            Icon(Icons.Rounded.Close, contentDescription = appString(R.string.message_bulk_cancel))
                        }
                        Text(
                            text = appString(R.string.message_bulk_selected_format, state.selectedIdsForBulk.size),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = {
                                onArchiveBulk(state.activeFilter != MessageFilter.ARCHIVED)
                                selectionMode = false
                            },
                            enabled = state.selectedIdsForBulk.isNotEmpty(),
                        ) {
                            Icon(
                                if (state.activeFilter == MessageFilter.ARCHIVED) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                                contentDescription = appString(R.string.message_bulk_archive),
                            )
                        }
                        IconButton(
                            onClick = {
                                onDeleteBulk()
                                selectionMode = false
                            },
                            enabled = state.selectedIdsForBulk.isNotEmpty(),
                        ) {
                            Icon(
                                Icons.Rounded.Delete,
                                contentDescription = appString(R.string.message_bulk_delete),
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = appString(R.string.message_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Text(
                            text = appString(R.string.message_count_format, filtered.size),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                    IconButton(onClick = onToggleSortOrder, modifier = Modifier.testTag("sort_order_button")) {
                        Icon(
                            Icons.Rounded.SwapVert,
                            contentDescription = if (state.sortOrder == SortOrder.NEWEST_FIRST) {
                                appString(R.string.message_sort_newest)
                            } else {
                                appString(R.string.message_sort_oldest)
                            },
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    if (filtered.isNotEmpty()) {
                        IconButton(onClick = { selectionMode = true }, modifier = Modifier.testTag("bulk_select_button")) {
                            Icon(
                                Icons.Rounded.Checklist,
                                contentDescription = appString(R.string.message_bulk_select),
                                tint = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = onSearchChange,
                placeholder = {
                    Text(appString(R.string.message_search_placeholder), style = MaterialTheme.typography.bodyMedium)
                },
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                },
                trailingIcon = {
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }, modifier = Modifier.testTag("clear_search_button")) {
                            Icon(Icons.Rounded.Close, contentDescription = appString(R.string.action_clear))
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = elevatedCardColor(),
                    unfocusedContainerColor = elevatedCardColor(),
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("message_search_input"),
            )

            Spacer(modifier = Modifier.height(10.dp))

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                item(key = "chip_all") {
                    FilterChip(
                        selected = state.activeFilter == MessageFilter.ALL && state.selectedAppPackage == null,
                        onClick = {
                            onSelectFilter(MessageFilter.ALL)
                            onSelectAppFilter(null)
                        },
                        label = { Text(appString(R.string.message_filter_all)) },
                        modifier = Modifier.testTag("filter_all_chip"),
                    )
                }
                item(key = "chip_today") {
                    FilterChip(
                        selected = state.activeFilter == MessageFilter.TODAY,
                        onClick = { onSelectFilter(MessageFilter.TODAY) },
                        label = { Text(appString(R.string.message_filter_today)) },
                        modifier = Modifier.testTag("filter_today_chip"),
                    )
                }
                item(key = "chip_media") {
                    FilterChip(
                        selected = state.activeFilter == MessageFilter.MEDIA,
                        onClick = { onSelectFilter(MessageFilter.MEDIA) },
                        label = { Text(appString(R.string.message_filter_media)) },
                        leadingIcon = {
                            Icon(Icons.Rounded.PermMedia, contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize))
                        },
                        modifier = Modifier.testTag("filter_media_chip"),
                    )
                }
                item(key = "chip_starred") {
                    FilterChip(
                        selected = state.activeFilter == MessageFilter.STARRED,
                        onClick = { onSelectFilter(MessageFilter.STARRED) },
                        label = { Text(appString(R.string.message_filter_starred)) },
                        leadingIcon = {
                            Icon(Icons.Rounded.Star, contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize))
                        },
                        modifier = Modifier.testTag("filter_starred_chip"),
                    )
                }
                item(key = "chip_archived") {
                    FilterChip(
                        selected = state.activeFilter == MessageFilter.ARCHIVED,
                        onClick = { onSelectFilter(MessageFilter.ARCHIVED) },
                        label = { Text(appString(R.string.message_filter_archived)) },
                        leadingIcon = {
                            Icon(Icons.Rounded.Archive, contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize))
                        },
                        modifier = Modifier.testTag("filter_archived_chip"),
                    )
                }
                items(state.appStats.take(6), key = { "app_${it.packageName}" }) { stat ->
                    FilterChip(
                        selected = state.selectedAppPackage == stat.packageName,
                        onClick = { onSelectAppFilter(stat.packageName) },
                        label = {
                            Text(
                                stat.appName,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 140.dp),
                            )
                        },
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (hasActiveFilter && state.allNotifications.isNotEmpty()) {
                        EmptyStateView(
                            title = appString(R.string.message_empty_search_title),
                            description = appString(R.string.message_empty_search_desc),
                            actionLabel = appString(R.string.action_clear),
                            onAction = onClearFilters,
                        )
                    } else {
                        EmptyStateView(
                            title = appString(R.string.message_empty_title),
                            description = appString(R.string.message_empty_desc),
                            actionLabel = if (!state.hasNotificationAccess) appString(R.string.action_enable) else null,
                            onAction = if (!state.hasNotificationAccess) onOpenPermissionSettings else null,
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("message_list"),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    grouped.forEach { (sectionLabel, items) ->
                        item(key = "header_$sectionLabel") {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = sectionLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (state.sortOrder == SortOrder.NEWEST_FIRST) {
                                        appString(R.string.message_sort_newest)
                                    } else {
                                        appString(R.string.message_sort_oldest)
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                        }
                        items(items, key = { it.id }) { item ->
                            NotificationItemCard(
                                item = item,
                                onClick = { onNotificationClick(item) },
                                onToggleStar = { onToggleStar(item) },
                                onDelete = { onDeleteNotification(item) },
                                isSelectionMode = selectionMode,
                                isSelected = item.id in state.selectedIdsForBulk,
                                onToggleSelect = { onToggleBulkSelection(item.id) },
                            )
                        }
                    }
                    item(key = "bottom_space") {
                        Spacer(modifier = Modifier.height(84.dp))
                    }
                }
            }
        }

        if (!selectionMode) {
            ExtendedFloatingActionButton(
                onClick = onSaveMediaClick,
                icon = { Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null) },
                text = { Text(appString(R.string.message_save_media_fab)) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .testTag("save_media_fab"),
            )
        }
    }
}
