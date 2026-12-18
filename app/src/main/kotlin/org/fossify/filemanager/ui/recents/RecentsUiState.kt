package org.fossify.filemanager.ui.recents

import androidx.compose.runtime.Immutable
import org.fossify.filemanager.models.ListItem

@Immutable
data class RecentsUiState(
    val items: List<ListItem> = emptyList(),
    val isRefreshing: Boolean = false,
    val isSwipeRefreshEnabled: Boolean = true,
    val viewType: Int = 0,
    val columnCount: Int = 3,
)
