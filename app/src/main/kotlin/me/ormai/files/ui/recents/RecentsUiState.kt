package me.ormai.files.ui.recents

import androidx.compose.runtime.Immutable
import me.ormai.files.models.ListItem

@Immutable
data class RecentsUiState(
    val items: List<ListItem> = emptyList(),
    val isRefreshing: Boolean = false,
    val isSwipeRefreshEnabled: Boolean = true,
    val viewType: Int = 0,
    val columnCount: Int = 3,
)
