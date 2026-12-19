package me.ormai.files.ui.items

import androidx.compose.runtime.Immutable
import me.ormai.files.models.ListItem

@Immutable
data class ItemsUiState(
    val currentPath: String = "",
    val items: List<ListItem> = emptyList(),
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val isSwipeRefreshEnabled: Boolean = true,
    val isPlaceholderVisible: Boolean = false,
    val isPlaceholder2Visible: Boolean = false,
    val isFabVisible: Boolean = true,
    val isCreateDocumentIntent: Boolean = false,
)
