package me.ormai.files.activities

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.collections.immutable.toImmutableList
import org.fossify.commons.compose.extensions.enableEdgeToEdgeSimple
import org.fossify.commons.compose.theme.AppThemeSurface
import org.fossify.commons.dialogs.FilePickerDialog
import me.ormai.files.extensions.config
import me.ormai.files.ui.favorites.FavoritesScreen
import me.ormai.files.ui.favorites.FavoritesUiState

class FavoritesActivity : SimpleActivity() {

    private var uiState by mutableStateOf(FavoritesUiState())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdgeSimple()
        setContent {
            AppThemeSurface {
                FavoritesScreen(
                    state = uiState,
                    onGoBack = { finish() },
                    onAddFavoriteClick = ::addFavorite,
                    onRemoveFavoriteClick = ::removeFavorite,
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        updateFavorites()
    }

    private fun updateFavorites() {
        val favoritesList = config.favorites.map { it }.toImmutableList()
        uiState = FavoritesUiState(favorites = favoritesList)
    }

    private fun addFavorite() {
        FilePickerDialog(this, pickFile = false, showHidden = config.shouldShowHidden(), canAddShowHiddenButton = true) {
            config.addFavorite(it)
            updateFavorites()
        }
    }

    private fun removeFavorite(favorite: String) {
        config.removeFavorite(favorite)
        updateFavorites()
    }
}
