package org.fossify.filemanager.ui.items

import androidx.compose.runtime.Immutable
import org.fossify.filemanager.models.ListItem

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
