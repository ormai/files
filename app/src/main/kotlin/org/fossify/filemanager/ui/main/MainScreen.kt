package org.fossify.filemanager.ui.main

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import org.fossify.commons.compose.menus.ActionItem
import org.fossify.commons.compose.menus.ActionMenu
import org.fossify.commons.compose.theme.SimpleTheme
import org.fossify.commons.R as CommonsR

private val SearchBarHeight = 56.dp
private val SearchBarHorizontalPadding = 16.dp
private val SearchBarVerticalPadding = 8.dp
private val SearchBarCornerRadius = 28.dp
private val SearchBarTextSize = 18.sp
private val BottomTabIconSize = 28.dp
private val BottomTabLabelSize = 10.sp
private val BottomTabTopMargin = 12.dp
private val BottomTabLabelTopPadding = 4.dp
private val BottomTabLabelBottomPadding = 8.dp
private const val SEARCH_HINT_DEFAULT_ALPHA = 0.6f
private const val MAX_TOOLBAR_ICONS = 2

@Composable
fun MainScreen(
    state: MainUiState,
    onSearchQueryChange: (String) -> Unit,
    onSearchOpenChange: (Boolean) -> Unit,
    onMenuActionClick: (MainMenuActionId) -> Unit,
    onMenuOverflowToggle: (Boolean) -> Unit,
    onTabSelected: (Int) -> Unit,
    onPageSelected: (Int) -> Unit,
    pageContent: @Composable (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val pageCount = state.tabs.size.coerceAtLeast(1)
    val initialPage = state.currentTabIndex.coerceIn(0, pageCount - 1)
    val pagerState = rememberPagerState(initialPage = initialPage) { state.tabs.size }
    val coroutineScope = rememberCoroutineScope()

    SyncPagerState(
        pagerState = pagerState,
        currentTabIndex = state.currentTabIndex,
        tabCount = state.tabs.size,
        onPageSelected = onPageSelected
    )

    val containerBackground = if (state.backgroundColor != Color.Unspecified) {
        state.backgroundColor
    } else {
        SimpleTheme.colorScheme.background
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = containerBackground,
        contentWindowInsets = WindowInsets.safeDrawing
            .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
            .union(WindowInsets.ime),
        topBar = {
            MainTopSearchBar(
                state = state,
                onSearchQueryChange = onSearchQueryChange,
                onSearchOpenChange = onSearchOpenChange,
                onMenuActionClick = onMenuActionClick,
                onMenuOverflowToggle = onMenuOverflowToggle,
                modifier = Modifier
                    .background(containerBackground)
                    .statusBarsPadding()
            )
        },
        bottomBar = {
            if (state.showBottomTabs) {
                MainBottomTabBar(
                    tabs = state.tabs,
                    selectedTabIndex = state.currentTabIndex,
                    primaryColor = state.primaryColor,
                    textColor = state.textColor,
                    bottomBarColor = state.bottomBarColor,
                    onTabSelected = { index ->
                        if (index == state.currentTabIndex && pagerState.isScrollInProgress) {
                            coroutineScope.launch {
                                pagerState.animateScrollToPage(index)
                            }
                        }
                        onTabSelected(index)
                    }
                )
            }
        }
    ) { innerPadding ->
        if (state.tabs.isNotEmpty()) {
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 2,
                key = { index -> state.tabs[index].id },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) { pageIndex ->
                pageContent(state.tabs[pageIndex])
            }
        }
    }
}

@Composable
private fun SyncPagerState(
    pagerState: PagerState,
    currentTabIndex: Int,
    tabCount: Int,
    onPageSelected: (Int) -> Unit
) {
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }
            .distinctUntilChanged()
            .collect { page ->
                onPageSelected(page)
            }
    }

    LaunchedEffect(currentTabIndex, tabCount) {
        if (tabCount > 0 && currentTabIndex in 0 until tabCount && pagerState.currentPage != currentTabIndex) {
            pagerState.animateScrollToPage(currentTabIndex)
        }
    }
}

@Composable
private fun MainTopSearchBar(
    state: MainUiState,
    onSearchQueryChange: (String) -> Unit,
    onSearchOpenChange: (Boolean) -> Unit,
    onMenuActionClick: (MainMenuActionId) -> Unit,
    onMenuOverflowToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val iconTint = if (state.contrastColor != Color.Unspecified) {
        state.contrastColor
    } else {
        SimpleTheme.colorScheme.onSurface
    }
    val containerColor = if (state.searchContainerColor != Color.Unspecified) {
        state.searchContainerColor
    } else {
        SimpleTheme.colorScheme.primaryContainer
    }
    val hintColor = if (state.searchHintColor != Color.Unspecified) {
        state.searchHintColor
    } else {
        iconTint.copy(alpha = SEARCH_HINT_DEFAULT_ALPHA)
    }

    LaunchedEffect(state.isSearchOpen) {
        if (state.isSearchOpen) {
            focusRequester.requestFocus()
            keyboardController?.show()
        } else {
            focusManager.clearFocus(force = true)
            keyboardController?.hide()
        }
    }

    val actionItems = state.menuActions.map { action ->
        ActionItem(
            nameRes = action.nameRes,
            icon = action.iconRes?.let { ImageVector.vectorResource(it) },
            overflowMode = action.overflowMode,
            doAction = { onMenuActionClick(action.id) }
        )
    }.toImmutableList()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(SearchBarHeight)
            .padding(horizontal = SearchBarHorizontalPadding, vertical = SearchBarVerticalPadding)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(SearchBarCornerRadius))
                .background(containerColor),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val leadingIconRes = if (state.isSearchOpen) {
                CommonsR.drawable.ic_arrow_left_vector
            } else {
                CommonsR.drawable.ic_search_vector
            }
            val leadingDescription = if (state.isSearchOpen) {
                stringResource(CommonsR.string.back)
            } else {
                stringResource(CommonsR.string.search)
            }

            IconButton(
                onClick = { onSearchOpenChange(!state.isSearchOpen) }
            ) {
                Icon(
                    painter = painterResource(leadingIconRes),
                    contentDescription = leadingDescription,
                    tint = iconTint
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 4.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (state.searchQuery.isEmpty()) {
                    Text(
                        text = stringResource(CommonsR.string.search),
                        color = hintColor,
                        fontSize = SearchBarTextSize,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                BasicTextField(
                    value = state.searchQuery,
                    onValueChange = { newText ->
                        if (!state.isSearchOpen && newText.isNotEmpty()) {
                            onSearchOpenChange(true)
                        }
                        onSearchQueryChange(newText)
                    },
                    singleLine = true,
                    textStyle = TextStyle(
                        color = iconTint,
                        fontSize = SearchBarTextSize
                    ),
                    cursorBrush = SolidColor(iconTint),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            keyboardController?.hide()
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .onFocusChanged { focusState ->
                            if (focusState.isFocused && !state.isSearchOpen) {
                                onSearchOpenChange(true)
                            }
                        }
                )
            }

            if (state.searchQuery.isNotEmpty()) {
                IconButton(onClick = { onSearchQueryChange("") }) {
                    Icon(
                        painter = painterResource(CommonsR.drawable.ic_cross_vector),
                        contentDescription = stringResource(CommonsR.string.close),
                        tint = iconTint
                    )
                }
            }

            if (!state.isSearchOpen && actionItems.isNotEmpty()) {
                ActionMenu(
                    items = actionItems,
                    numIcons = MAX_TOOLBAR_ICONS,
                    isMenuVisible = state.isMenuOverflowOpen,
                    iconsColor = iconTint,
                    onMenuToggle = onMenuOverflowToggle
                )
            }
        }
    }
}

@Composable
private fun MainBottomTabBar(
    tabs: ImmutableList<MainTab>,
    selectedTabIndex: Int,
    primaryColor: Color,
    textColor: Color,
    bottomBarColor: Color,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val barBackground = if (bottomBarColor != Color.Unspecified) {
        bottomBarColor
    } else {
        SimpleTheme.colorScheme.surfaceContainer
    }
    val selectedColor = if (primaryColor != Color.Unspecified) {
        primaryColor
    } else {
        SimpleTheme.colorScheme.primary
    }
    val unselectedColor = if (textColor != Color.Unspecified) {
        textColor
    } else {
        SimpleTheme.colorScheme.onSurface
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = barBackground
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEachIndexed { index, tab ->
                val isSelected = index == selectedTabIndex
                val itemColor = if (isSelected) selectedColor else unselectedColor
                val iconRes = if (isSelected) tab.selectedIconRes else tab.deselectedIconRes
                val label = stringResource(tab.labelRes)

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onTabSelected(index) }
                        )
                        .padding(top = BottomTabTopMargin),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        painter = painterResource(iconRes),
                        contentDescription = label,
                        tint = itemColor,
                        modifier = Modifier.size(BottomTabIconSize)
                    )
                    Text(
                        text = label,
                        color = itemColor,
                        fontSize = BottomTabLabelSize,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(
                            top = BottomTabLabelTopPadding,
                            bottom = BottomTabLabelBottomPadding
                        )
                    )
                }
            }
        }
    }
}
