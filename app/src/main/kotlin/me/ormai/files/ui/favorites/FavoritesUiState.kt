package me.ormai.files.ui.favorites

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

@Immutable
data class FavoritesUiState(
    val favorites: ImmutableList<String> = persistentListOf(),
)
