package org.fossify.filemanager.ui.main

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import org.fossify.commons.compose.menus.OverflowMode

enum class MainMenuActionId {
    GO_HOME,
    GO_TO_FAVORITE,
    SORT,
    ADD_FAVORITE,
    REMOVE_FAVORITE,
    TOGGLE_FILENAME,
    CHANGE_VIEW_TYPE,
    SET_AS_HOME,
    TEMPORARILY_SHOW_HIDDEN,
    STOP_SHOWING_HIDDEN,
    COLUMN_COUNT,
    MORE_APPS_FROM_US,
    SETTINGS,
    ABOUT
}

@Immutable
data class MainTab(
    val id: Int,
    @StringRes val labelRes: Int,
    @DrawableRes val selectedIconRes: Int,
    @DrawableRes val deselectedIconRes: Int
)

@Immutable
data class MainMenuAction(
    val id: MainMenuActionId,
    @StringRes val nameRes: Int,
    @DrawableRes val iconRes: Int?,
    val overflowMode: OverflowMode
)

@Immutable
data class MainUiState(
    val searchQuery: String = "",
    val isSearchOpen: Boolean = false,
    val currentTabIndex: Int = 0,
    val tabs: ImmutableList<MainTab> = persistentListOf(),
    val menuActions: ImmutableList<MainMenuAction> = persistentListOf(),
    val isMenuOverflowOpen: Boolean = false,
    val primaryColor: Color = Color.Unspecified,
    val backgroundColor: Color = Color.Unspecified,
    val bottomBarColor: Color = Color.Unspecified,
    val textColor: Color = Color.Unspecified,
    val contrastColor: Color = Color.Unspecified,
    val searchContainerColor: Color = Color.Unspecified,
    val searchHintColor: Color = Color.Unspecified
) {
    val showBottomTabs: Boolean
        get() = tabs.size > 1
}
