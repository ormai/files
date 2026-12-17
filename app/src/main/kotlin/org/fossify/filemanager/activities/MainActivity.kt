package org.fossify.filemanager.activities

import android.content.ClipData
import android.content.Intent
import android.media.RingtoneManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.viewinterop.AndroidView
import com.stericson.RootTools.RootTools
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import org.fossify.commons.compose.extensions.enableEdgeToEdgeSimple
import org.fossify.commons.compose.menus.OverflowMode
import org.fossify.commons.compose.theme.AppThemeSurface
import org.fossify.commons.dialogs.RadioGroupDialog
import org.fossify.commons.extensions.adjustAlpha
import org.fossify.commons.extensions.appLaunched
import org.fossify.commons.extensions.appLockManager
import org.fossify.commons.extensions.checkWhatsNew
import org.fossify.commons.extensions.getBottomNavigationBackgroundColor
import org.fossify.commons.extensions.getContrastColor
import org.fossify.commons.extensions.getFilePublicUri
import org.fossify.commons.extensions.getMimeType
import org.fossify.commons.extensions.getProperBackgroundColor
import org.fossify.commons.extensions.getProperPrimaryColor
import org.fossify.commons.extensions.getProperTextColor
import org.fossify.commons.extensions.getRealPathFromURI
import org.fossify.commons.extensions.getStorageDirectories
import org.fossify.commons.extensions.getTimeFormat
import org.fossify.commons.extensions.handleHiddenFolderPasswordProtection
import org.fossify.commons.extensions.hasOTGConnected
import org.fossify.commons.extensions.hasPermission
import org.fossify.commons.extensions.hideKeyboard
import org.fossify.commons.extensions.humanizePath
import org.fossify.commons.extensions.internalStoragePath
import org.fossify.commons.extensions.isPathOnOTG
import org.fossify.commons.extensions.isPathOnSD
import org.fossify.commons.extensions.launchMoreAppsFromUsIntent
import org.fossify.commons.extensions.sdCardPath
import org.fossify.commons.extensions.toast
import org.fossify.commons.helpers.LICENSE_AUTOFITTEXTVIEW
import org.fossify.commons.helpers.LICENSE_GESTURE_VIEWS
import org.fossify.commons.helpers.LICENSE_GLIDE
import org.fossify.commons.helpers.LICENSE_PATTERN
import org.fossify.commons.helpers.LICENSE_REPRINT
import org.fossify.commons.helpers.LICENSE_ZIP4J
import org.fossify.commons.helpers.LOWER_ALPHA
import org.fossify.commons.helpers.MEDIUM_ALPHA
import org.fossify.commons.helpers.PERMISSION_WRITE_STORAGE
import org.fossify.commons.helpers.TAB_FILES
import org.fossify.commons.helpers.TAB_RECENT_FILES
import org.fossify.commons.helpers.TAB_STORAGE_ANALYSIS
import org.fossify.commons.helpers.VIEW_TYPE_GRID
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.commons.models.FAQItem
import org.fossify.commons.models.RadioItem
import org.fossify.commons.models.Release
import org.fossify.filemanager.BuildConfig
import org.fossify.filemanager.R
import org.fossify.filemanager.dialogs.ChangeSortingDialog
import org.fossify.filemanager.dialogs.ChangeViewTypeDialog
import org.fossify.filemanager.dialogs.InsertFilenameDialog
import org.fossify.filemanager.extensions.config
import org.fossify.filemanager.extensions.tryOpenPathIntent
import org.fossify.filemanager.fragments.ItemsFragment
import org.fossify.filemanager.fragments.MyViewPagerFragment
import org.fossify.filemanager.fragments.RecentsFragment
import org.fossify.filemanager.fragments.StorageFragment
import org.fossify.filemanager.helpers.MAX_COLUMN_COUNT
import org.fossify.filemanager.helpers.RootHelpers
import org.fossify.filemanager.interfaces.ItemOperationsListener
import org.fossify.filemanager.ui.main.MainMenuAction
import org.fossify.filemanager.ui.main.MainMenuActionId
import org.fossify.filemanager.ui.main.MainScreen
import org.fossify.filemanager.ui.main.MainTab
import org.fossify.filemanager.ui.main.MainUiState
import java.io.File
import kotlin.system.exitProcess
import org.fossify.commons.R as CommonsR

class MainActivity : SimpleActivity() {
    override var isSearchBarEnabled = true

    companion object {
        private const val BACK_PRESS_TIMEOUT = 5000L
        private const val PICKED_PATH = "picked_path"
    }

    private var wasBackJustPressed = false
    private var mTabsToShow = ArrayList<Int>()
    private val tabViews = LinkedHashMap<Int, MyViewPagerFragment<*>>()

    private var mStoredFontSize = 0
    private var mStoredDateFormat = ""
    private var mStoredTimeFormat = ""
    private var mStoredShowTabs = 0

    private var uiState by mutableStateOf(MainUiState())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdgeSimple()
        appLaunched(BuildConfig.APPLICATION_ID)
        mTabsToShow = getTabsList()

        if (!config.wasStorageAnalysisTabAdded) {
            config.wasStorageAnalysisTabAdded = true
            if (config.showTabs and TAB_STORAGE_ANALYSIS == 0) {
                config.showTabs += TAB_STORAGE_ANALYSIS
            }
        }

        storeStateVariables()
        val activeTabs = buildActiveTabs()
        val initialTabIndex = config.lastUsedViewPagerPage.coerceIn(0, (activeTabs.size - 1).coerceAtLeast(0))
        initTabViews(activeTabs)

        uiState = createInitialUiState(activeTabs, initialTabIndex)

        setContent {
            AppThemeSurface {
                MainScreen(
                    state = uiState,
                    onSearchQueryChange = ::onSearchQueryChanged,
                    onSearchOpenChange = ::onSearchOpenChanged,
                    onMenuActionClick = ::handleMenuAction,
                    onMenuOverflowToggle = { visible ->
                        uiState = uiState.copy(isMenuOverflowOpen = visible)
                    },
                    onTabSelected = ::onTabSelected,
                    onPageSelected = ::onPageSelected,
                    pageContent = { tab ->
                        AndroidView(
                            factory = {
                                val view = getOrCreateTabView(tab.id)
                                (view.parent as? ViewGroup)?.removeView(view)
                                view
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                )
            }
        }

        refreshMenuItems()

        if (savedInstanceState == null) {
            config.temporarilyShowHidden = false
            tryInitFileManager()
            checkWhatsNewDialog()
            checkIfRootAvailable()
            checkInvalidFavorites()
        }
    }

    override fun onResume() {
        super.onResume()
        if (mStoredShowTabs != config.showTabs) {
            config.lastUsedViewPagerPage = 0
            exitProcess(0)
        }

        if (tabViews.isEmpty()) {
            initTabViews(uiState.tabs)
        }

        updateThemeColors()
        refreshMenuItems()

        getAllFragments().forEach {
            it?.onResume(getProperTextColor())
        }

        if (mStoredFontSize != config.fontSize) {
            getAllFragments().forEach {
                (it as? ItemOperationsListener)?.setupFontSize()
            }
        }

        if (mStoredDateFormat != config.dateFormat || mStoredTimeFormat != getTimeFormat()) {
            getAllFragments().forEach {
                (it as? ItemOperationsListener)?.setupDateTimeFormat()
            }
        }
    }

    override fun onPause() {
        super.onPause()
        storeStateVariables()
        config.lastUsedViewPagerPage = uiState.currentTabIndex
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(PICKED_PATH, getItemsFragment()?.currentPath ?: "")
    }

    override fun onRestoreInstanceState(savedInstanceState: Bundle) {
        super.onRestoreInstanceState(savedInstanceState)
        val path = savedInstanceState.getString(PICKED_PATH) ?: internalStoragePath
        if (tabViews.isEmpty()) {
            initTabViews(uiState.tabs)
        }
        openPath(path, true)
    }

    override fun onBackPressedCompat(): Boolean {
        val currentFragment = getCurrentFragment()
        if (uiState.isSearchOpen) {
            closeSearch()
            return true
        } else if (currentFragment is RecentsFragment || currentFragment is StorageFragment) {
            return false
        } else if (currentFragment is ItemsFragment && currentFragment.getBreadcrumbs().getItemCount() <= 1) {
            if (!wasBackJustPressed && config.pressBackTwice) {
                wasBackJustPressed = true
                toast(R.string.press_back_again)
                Handler(Looper.getMainLooper()).postDelayed({
                    wasBackJustPressed = false
                }, BACK_PRESS_TIMEOUT)
                return true
            } else {
                appLockManager.lock()
                finish()
                return true
            }
        } else if (currentFragment is ItemsFragment) {
            currentFragment.getBreadcrumbs().removeBreadcrumb()
            openPath(currentFragment.getBreadcrumbs().getLastItem().path)
            return true
        }
        return false
    }

    fun refreshMenuItems() {
        val currentFragment = getCurrentFragment() ?: return
        val isCreateDocumentIntent = intent.action == Intent.ACTION_CREATE_DOCUMENT
        val currentViewType = config.getFolderViewType(currentFragment.currentPath)
        val favorites = config.favorites

        val actions = ArrayList<MainMenuAction>()
        if (currentFragment is ItemsFragment && currentFragment.currentPath != config.homeFolder) {
            actions.add(
                MainMenuAction(
                    id = MainMenuActionId.GO_HOME,
                    nameRes = R.string.go_to_home_folder,
                    iconRes = R.drawable.ic_home_vector,
                    overflowMode = OverflowMode.NEVER_OVERFLOW
                )
            )
        }
        if (currentFragment is ItemsFragment && favorites.isNotEmpty()) {
            actions.add(
                MainMenuAction(
                    id = MainMenuActionId.GO_TO_FAVORITE,
                    nameRes = R.string.go_to_favorite,
                    iconRes = CommonsR.drawable.ic_folder_open_vector,
                    overflowMode = OverflowMode.NEVER_OVERFLOW
                )
            )
        }
        if (currentFragment is ItemsFragment) {
            actions.add(
                MainMenuAction(
                    id = MainMenuActionId.SORT,
                    nameRes = R.string.sort_by,
                    iconRes = CommonsR.drawable.ic_sort_vector,
                    overflowMode = OverflowMode.IF_NECESSARY
                )
            )
        }
        if (currentFragment is ItemsFragment && !favorites.contains(currentFragment.currentPath)) {
            actions.add(
                MainMenuAction(
                    id = MainMenuActionId.ADD_FAVORITE,
                    nameRes = R.string.add_to_favorites,
                    iconRes = CommonsR.drawable.ic_star_outline_vector,
                    overflowMode = OverflowMode.IF_NECESSARY
                )
            )
        }
        if (currentFragment is ItemsFragment && favorites.contains(currentFragment.currentPath)) {
            actions.add(
                MainMenuAction(
                    id = MainMenuActionId.REMOVE_FAVORITE,
                    nameRes = R.string.remove_from_favorites,
                    iconRes = CommonsR.drawable.ic_star_vector,
                    overflowMode = OverflowMode.IF_NECESSARY
                )
            )
        }
        if (currentViewType == VIEW_TYPE_GRID && currentFragment !is StorageFragment) {
            actions.add(
                MainMenuAction(
                    id = MainMenuActionId.TOGGLE_FILENAME,
                    nameRes = R.string.toggle_filename,
                    iconRes = CommonsR.drawable.ic_label_vector,
                    overflowMode = OverflowMode.IF_NECESSARY
                )
            )
        }
        if (currentFragment !is StorageFragment) {
            actions.add(
                MainMenuAction(
                    id = MainMenuActionId.CHANGE_VIEW_TYPE,
                    nameRes = R.string.change_view_type,
                    iconRes = CommonsR.drawable.ic_change_view_vector,
                    overflowMode = OverflowMode.IF_NECESSARY
                )
            )
        }
        if (currentFragment is ItemsFragment && currentFragment.currentPath != config.homeFolder) {
            actions.add(
                MainMenuAction(
                    id = MainMenuActionId.SET_AS_HOME,
                    nameRes = R.string.set_as_home_folder,
                    iconRes = null,
                    overflowMode = OverflowMode.ALWAYS_OVERFLOW
                )
            )
        }
        if (!config.shouldShowHidden() && currentFragment !is StorageFragment) {
            actions.add(
                MainMenuAction(
                    id = MainMenuActionId.TEMPORARILY_SHOW_HIDDEN,
                    nameRes = R.string.temporarily_show_hidden,
                    iconRes = null,
                    overflowMode = OverflowMode.ALWAYS_OVERFLOW
                )
            )
        }
        if (config.temporarilyShowHidden && currentFragment !is StorageFragment) {
            actions.add(
                MainMenuAction(
                    id = MainMenuActionId.STOP_SHOWING_HIDDEN,
                    nameRes = R.string.stop_showing_hidden,
                    iconRes = null,
                    overflowMode = OverflowMode.ALWAYS_OVERFLOW
                )
            )
        }
        if (currentViewType == VIEW_TYPE_GRID && currentFragment !is StorageFragment) {
            actions.add(
                MainMenuAction(
                    id = MainMenuActionId.COLUMN_COUNT,
                    nameRes = R.string.column_count,
                    iconRes = null,
                    overflowMode = OverflowMode.ALWAYS_OVERFLOW
                )
            )
        }
        if (!isCreateDocumentIntent) {
            actions.add(
                MainMenuAction(
                    id = MainMenuActionId.SETTINGS,
                    nameRes = R.string.settings,
                    iconRes = CommonsR.drawable.ic_settings_cog_vector,
                    overflowMode = OverflowMode.ALWAYS_OVERFLOW
                )
            )
            actions.add(
                MainMenuAction(
                    id = MainMenuActionId.ABOUT,
                    nameRes = R.string.about,
                    iconRes = CommonsR.drawable.ic_info_vector,
                    overflowMode = OverflowMode.ALWAYS_OVERFLOW
                )
            )
        }
        if (resources.getBoolean(R.bool.is_google_play_build)) {
            actions.add(
                MainMenuAction(
                    id = MainMenuActionId.MORE_APPS_FROM_US,
                    nameRes = R.string.more_fossify_apps,
                    iconRes = null,
                    overflowMode = OverflowMode.ALWAYS_OVERFLOW
                )
            )
        }

        uiState = uiState.copy(menuActions = actions.toImmutableList())
    }

    private fun handleMenuAction(actionId: MainMenuActionId) {
        uiState = uiState.copy(isMenuOverflowOpen = false)
        if (getCurrentFragment() == null) {
            return
        }

        when (actionId) {
            MainMenuActionId.GO_HOME -> goHome()
            MainMenuActionId.GO_TO_FAVORITE -> goToFavorite()
            MainMenuActionId.SORT -> showSortingDialog()
            MainMenuActionId.ADD_FAVORITE -> addFavorite()
            MainMenuActionId.REMOVE_FAVORITE -> removeFavorite()
            MainMenuActionId.TOGGLE_FILENAME -> toggleFilenameVisibility()
            MainMenuActionId.SET_AS_HOME -> setAsHome()
            MainMenuActionId.CHANGE_VIEW_TYPE -> changeViewType()
            MainMenuActionId.TEMPORARILY_SHOW_HIDDEN -> tryToggleTemporarilyShowHidden()
            MainMenuActionId.STOP_SHOWING_HIDDEN -> tryToggleTemporarilyShowHidden()
            MainMenuActionId.COLUMN_COUNT -> changeColumnCount()
            MainMenuActionId.MORE_APPS_FROM_US -> launchMoreAppsFromUsIntent()
            MainMenuActionId.SETTINGS -> launchSettings()
            MainMenuActionId.ABOUT -> launchAbout()
        }
    }

    private fun onSearchQueryChanged(text: String) {
        uiState = uiState.copy(searchQuery = text)
        getCurrentFragment()?.searchQueryChanged(text)
    }

    private fun onSearchOpenChanged(open: Boolean) {
        if (open) {
            uiState = uiState.copy(isSearchOpen = true, isMenuOverflowOpen = false)
        } else {
            closeSearch()
        }
    }

    private fun closeSearch() {
        if (!uiState.isSearchOpen && uiState.searchQuery.isEmpty()) {
            return
        }
        uiState = uiState.copy(isSearchOpen = false, searchQuery = "")
        getAllFragments().forEach {
            it?.searchQueryChanged("")
        }
    }

    private fun onTabSelected(index: Int) {
        closeSearch()
        updateSelectedTab(index)
    }

    private fun onPageSelected(index: Int) {
        if (uiState.currentTabIndex != index) {
            updateSelectedTab(index)
        }
    }

    private fun updateSelectedTab(index: Int) {
        if (index !in uiState.tabs.indices) {
            return
        }
        uiState = uiState.copy(currentTabIndex = index)
        getAllFragments().forEach {
            (it as? ItemOperationsListener)?.finishActMode()
        }
        refreshMenuItems()
    }

    private fun createInitialUiState(tabs: ImmutableList<MainTab>, initialTabIndex: Int): MainUiState {
        val bgColor = getProperBackgroundColor()
        val primary = getProperPrimaryColor()
        val contrast = bgColor.getContrastColor()
        return MainUiState(
            currentTabIndex = initialTabIndex,
            tabs = tabs,
            primaryColor = Color(primary),
            backgroundColor = Color(bgColor),
            bottomBarColor = Color(getBottomNavigationBackgroundColor()),
            textColor = Color(getProperTextColor()),
            contrastColor = Color(contrast),
            searchContainerColor = Color(primary.adjustAlpha(LOWER_ALPHA)),
            searchHintColor = Color(contrast.adjustAlpha(MEDIUM_ALPHA))
        )
    }

    private fun updateThemeColors() {
        val bgColor = getProperBackgroundColor()
        val primary = getProperPrimaryColor()
        val contrast = bgColor.getContrastColor()
        uiState = uiState.copy(
            primaryColor = Color(primary),
            backgroundColor = Color(bgColor),
            bottomBarColor = Color(getBottomNavigationBackgroundColor()),
            textColor = Color(getProperTextColor()),
            contrastColor = Color(contrast),
            searchContainerColor = Color(primary.adjustAlpha(LOWER_ALPHA)),
            searchHintColor = Color(contrast.adjustAlpha(MEDIUM_ALPHA))
        )
    }

    private fun buildActiveTabs(): ImmutableList<MainTab> {
        val action = intent.action
        val isPickFileIntent = action == RingtoneManager.ACTION_RINGTONE_PICKER
            || action == Intent.ACTION_GET_CONTENT
            || action == Intent.ACTION_PICK
        val isCreateDocumentIntent = action == Intent.ACTION_CREATE_DOCUMENT

        if (isPickFileIntent) {
            mTabsToShow.remove(TAB_STORAGE_ANALYSIS)
            if (mTabsToShow.none { it and config.showTabs != 0 }) {
                config.showTabs = TAB_FILES
                mStoredShowTabs = TAB_FILES
                mTabsToShow = arrayListOf(TAB_FILES)
            }
        } else if (isCreateDocumentIntent) {
            mTabsToShow.clear()
            mTabsToShow = arrayListOf(TAB_FILES)
        }

        val tabs = ArrayList<MainTab>()
        mTabsToShow.forEach { tabId ->
            if (config.showTabs and tabId != 0) {
                tabs.add(createMainTab(tabId))
            }
        }
        return tabs.toImmutableList()
    }

    private fun createMainTab(tabId: Int): MainTab {
        return when (tabId) {
            TAB_FILES -> MainTab(
                id = TAB_FILES,
                labelRes = CommonsR.string.files_tab,
                selectedIconRes = CommonsR.drawable.ic_folder_vector,
                deselectedIconRes = CommonsR.drawable.ic_folder_outline_vector
            )

            TAB_RECENT_FILES -> MainTab(
                id = TAB_RECENT_FILES,
                labelRes = R.string.recents,
                selectedIconRes = CommonsR.drawable.ic_clock_filled_vector,
                deselectedIconRes = CommonsR.drawable.ic_clock_vector
            )

            else -> MainTab(
                id = TAB_STORAGE_ANALYSIS,
                labelRes = CommonsR.string.storage,
                selectedIconRes = R.drawable.ic_storage_vector,
                deselectedIconRes = R.drawable.ic_storage_vector
            )
        }
    }

    private fun initTabViews(tabs: List<MainTab>) {
        tabs.forEach { tab ->
            getOrCreateTabView(tab.id)
        }
    }

    private fun getOrCreateTabView(tabId: Int): MyViewPagerFragment<*> {
        tabViews[tabId]?.let { return it }

        val layoutId = when (tabId) {
            TAB_FILES -> R.layout.items_fragment
            TAB_RECENT_FILES -> R.layout.recents_fragment
            else -> R.layout.storage_fragment
        }
        val view = (layoutInflater.inflate(layoutId, null, false) as MyViewPagerFragment<*>).apply {
            val isPickRingtoneIntent = intent.action == RingtoneManager.ACTION_RINGTONE_PICKER
            val isGetContentIntent = intent.action == Intent.ACTION_GET_CONTENT
                || intent.action == Intent.ACTION_PICK
            val isCreateDocumentIntent = intent.action == Intent.ACTION_CREATE_DOCUMENT
            val allowPickingMultipleIntent = intent.getBooleanExtra(Intent.EXTRA_ALLOW_MULTIPLE, false)
            val getContentMimeType = if (isGetContentIntent) {
                intent.type ?: ""
            } else {
                ""
            }
            val passedExtraMimeTypes = intent.getStringArrayExtra(Intent.EXTRA_MIME_TYPES)
            val extraMimeTypes = if (isGetContentIntent && passedExtraMimeTypes != null) {
                passedExtraMimeTypes
            } else {
                null
            }

            this.isGetRingtonePicker = isPickRingtoneIntent
            this.isPickMultipleIntent = allowPickingMultipleIntent
            this.isGetContentIntent = isGetContentIntent
            wantedMimeTypes = extraMimeTypes?.toList() ?: listOf(getContentMimeType)
            updateIsCreateDocumentIntent(isCreateDocumentIntent)

            setupFragment(this@MainActivity)
            onResume(getProperTextColor())
        }
        tabViews[tabId] = view
        return view
    }

    private fun storeStateVariables() {
        config.apply {
            mStoredFontSize = fontSize
            mStoredDateFormat = dateFormat
            mStoredTimeFormat = context.getTimeFormat()
            mStoredShowTabs = showTabs
        }
    }

    private fun tryInitFileManager() {
        val hadPermission = hasStoragePermission()
        handleStoragePermission { granted ->
            checkOTGPath()
            if (granted) {
                if (tabViews.isEmpty()) {
                    initTabViews(uiState.tabs)
                }
                initFileManager(!hadPermission)
            } else {
                toast(R.string.no_storage_permissions)
                finish()
            }
        }
    }

    private fun initFileManager(refreshRecents: Boolean) {
        if (intent.action == Intent.ACTION_VIEW && intent.data != null) {
            val data = intent.data
            if (data?.scheme == "file") {
                openPath(data.path!!)
            } else {
                val path = getRealPathFromURI(data!!)
                if (path != null) {
                    openPath(path)
                } else {
                    openPath(config.homeFolder)
                }
            }

            if (!File(data.path!!).isDirectory) {
                tryOpenPathIntent(data.path!!, false, finishActivity = true)
            }

            uiState = uiState.copy(currentTabIndex = 0)
        } else {
            openPath(config.homeFolder)
        }

        if (refreshRecents) {
            getRecentsFragment()?.refreshFragment()
        }
    }

    private fun checkOTGPath() {
        ensureBackgroundThread {
            if (!config.wasOTGHandled && hasPermission(PERMISSION_WRITE_STORAGE) && hasOTGConnected() && config.OTGPath.isEmpty()) {
                getStorageDirectories().firstOrNull { it.trimEnd('/') != internalStoragePath && it.trimEnd('/') != sdCardPath }?.apply {
                    config.wasOTGHandled = true
                    config.OTGPath = trimEnd('/')
                }
            }
        }
    }

    private fun openPath(path: String, forceRefresh: Boolean = false) {
        var newPath = path
        val file = File(path)
        if (config.OTGPath.isNotEmpty() && config.OTGPath == path.trimEnd('/')) {
            newPath = path
        } else if (file.exists() && !file.isDirectory) {
            newPath = file.parent!!
        } else if (!file.exists() && !isPathOnOTG(newPath)) {
            newPath = internalStoragePath
        }

        getItemsFragment()?.openPath(newPath, forceRefresh)
    }

    private fun goHome() {
        val currentFragment = getCurrentFragment() ?: return
        if (config.homeFolder != currentFragment.currentPath) {
            openPath(config.homeFolder)
        }
    }

    private fun showSortingDialog() {
        val currentFragment = getCurrentFragment() ?: return
        ChangeSortingDialog(this, currentFragment.currentPath) {
            (getCurrentFragment() as? ItemsFragment)?.refreshFragment()
        }
    }

    private fun addFavorite() {
        val currentFragment = getCurrentFragment() ?: return
        config.addFavorite(currentFragment.currentPath)
        refreshMenuItems()
    }

    private fun removeFavorite() {
        val currentFragment = getCurrentFragment() ?: return
        config.removeFavorite(currentFragment.currentPath)
        refreshMenuItems()
    }

    private fun toggleFilenameVisibility() {
        config.displayFilenames = !config.displayFilenames
        getAllFragments().forEach {
            (it as? ItemOperationsListener)?.toggleFilenameVisibility()
        }
    }

    private fun changeColumnCount() {
        val items = ArrayList<RadioItem>()
        for (i in 1..MAX_COLUMN_COUNT) {
            items.add(RadioItem(i, resources.getQuantityString(R.plurals.column_counts, i, i)))
        }

        val currentColumnCount = config.fileColumnCnt
        RadioGroupDialog(this, items, config.fileColumnCnt) {
            val newColumnCount = it as Int
            if (currentColumnCount != newColumnCount) {
                config.fileColumnCnt = newColumnCount
                getAllFragments().forEach { fragment ->
                    (fragment as? ItemOperationsListener)?.columnCountChanged()
                }
            }
        }
    }

    fun updateFragmentColumnCounts() {
        getAllFragments().forEach {
            (it as? ItemOperationsListener)?.columnCountChanged()
        }
    }

    private fun goToFavorite() {
        val currentFragment = getCurrentFragment() ?: return
        val favorites = config.favorites
        val items = ArrayList<RadioItem>(favorites.size)
        var currFavoriteIndex = -1

        favorites.forEachIndexed { index, path ->
            val visiblePath = humanizePath(path).replace("/", " / ")
            items.add(RadioItem(index, visiblePath, path))
            if (path == currentFragment.currentPath) {
                currFavoriteIndex = index
            }
        }

        RadioGroupDialog(this, items, currFavoriteIndex, R.string.go_to_favorite) {
            openPath(it.toString())
        }
    }

    private fun setAsHome() {
        val currentFragment = getCurrentFragment() ?: return
        config.homeFolder = currentFragment.currentPath
        toast(R.string.home_folder_updated)
    }

    private fun changeViewType() {
        val currentFragment = getCurrentFragment() ?: return
        ChangeViewTypeDialog(this, currentFragment.currentPath, currentFragment is ItemsFragment) {
            getAllFragments().forEach {
                it?.refreshFragment()
            }
        }
    }

    private fun tryToggleTemporarilyShowHidden() {
        if (config.temporarilyShowHidden) {
            toggleTemporarilyShowHidden(false)
        } else {
            handleHiddenFolderPasswordProtection {
                toggleTemporarilyShowHidden(true)
            }
        }
    }

    private fun toggleTemporarilyShowHidden(show: Boolean) {
        config.temporarilyShowHidden = show
        getAllFragments().forEach {
            it?.refreshFragment()
        }
    }

    private fun launchSettings() {
        hideKeyboard()
        startActivity(Intent(applicationContext, SettingsActivity::class.java))
    }

    private fun launchAbout() {
        val licenses = LICENSE_GLIDE or LICENSE_PATTERN or LICENSE_REPRINT or LICENSE_GESTURE_VIEWS or LICENSE_AUTOFITTEXTVIEW or LICENSE_ZIP4J

        val faqItems = arrayListOf(
            FAQItem(R.string.faq_3_title_commons, R.string.faq_3_text_commons),
            FAQItem(R.string.faq_9_title_commons, R.string.faq_9_text_commons)
        )

        if (resources.getBoolean(R.bool.is_google_play_build)) {
            faqItems.add(FAQItem(R.string.faq_2_title_commons, R.string.faq_2_text_commons))
            faqItems.add(FAQItem(R.string.faq_6_title_commons, R.string.faq_6_text_commons))
            faqItems.add(FAQItem(R.string.faq_7_title_commons, R.string.faq_7_text_commons))
            faqItems.add(FAQItem(R.string.faq_10_title_commons, R.string.faq_10_text_commons))
        }

        startAboutActivity(R.string.app_name, licenses, BuildConfig.VERSION_NAME, faqItems, true)
    }

    private fun checkIfRootAvailable() {
        ensureBackgroundThread {
            config.isRootAvailable = RootTools.isRootAvailable()
            if (config.isRootAvailable && config.enableRootAccess) {
                RootHelpers(this).askRootIfNeeded {
                    config.enableRootAccess = it
                }
            }
        }
    }

    private fun checkInvalidFavorites() {
        ensureBackgroundThread {
            config.favorites.forEach {
                if (!isPathOnOTG(it) && !isPathOnSD(it) && !File(it).exists()) {
                    config.removeFavorite(it)
                }
            }
        }
    }

    fun pickedPath(path: String) {
        val resultIntent = Intent()
        val uri = getFilePublicUri(File(path), BuildConfig.APPLICATION_ID)
        val type = path.getMimeType()
        resultIntent.setDataAndType(uri, type)
        resultIntent.flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
        setResult(RESULT_OK, resultIntent)
        finish()
    }

    // used at apps that have no file access at all, but need to work with files. For example Simple Calendar uses this at exporting events into a file
    fun createDocumentConfirmed(path: String) {
        val filename = intent.getStringExtra(Intent.EXTRA_TITLE) ?: ""
        if (filename.isEmpty()) {
            InsertFilenameDialog(this, internalStoragePath) { newFilename ->
                finishCreateDocumentIntent(path, newFilename)
            }
        } else {
            finishCreateDocumentIntent(path, filename)
        }
    }

    private fun finishCreateDocumentIntent(path: String, filename: String) {
        val resultIntent = Intent()
        val uri = getFilePublicUri(File(path, filename), BuildConfig.APPLICATION_ID)
        val type = path.getMimeType()
        resultIntent.setDataAndType(uri, type)
        resultIntent.flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
        setResult(RESULT_OK, resultIntent)
        finish()
    }

    fun pickedRingtone(path: String) {
        val uri = getFilePublicUri(File(path), BuildConfig.APPLICATION_ID)
        val type = path.getMimeType()
        Intent().apply {
            setDataAndType(uri, type)
            flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
            putExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, uri)
            setResult(RESULT_OK, this)
        }
        finish()
    }

    fun pickedPaths(paths: ArrayList<String>) {
        val newPaths = paths.map { getFilePublicUri(File(it), BuildConfig.APPLICATION_ID) } as ArrayList
        val clipData = ClipData("Attachment", arrayOf(paths.getMimeType()), ClipData.Item(newPaths.removeAt(0)))

        newPaths.forEach {
            clipData.addItem(ClipData.Item(it))
        }

        Intent().apply {
            this.clipData = clipData
            flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
            setResult(RESULT_OK, this)
        }
        finish()
    }

    fun openedDirectory() {
        if (uiState.isSearchOpen) {
            closeSearch()
        }
    }

    private fun getRecentsFragment() = tabViews[TAB_RECENT_FILES] as? RecentsFragment
    private fun getItemsFragment() = tabViews[TAB_FILES] as? ItemsFragment
    private fun getStorageFragment() = tabViews[TAB_STORAGE_ANALYSIS] as? StorageFragment
    private fun getAllFragments(): ArrayList<MyViewPagerFragment<*>?> =
        arrayListOf(getItemsFragment(), getRecentsFragment(), getStorageFragment())

    private fun getCurrentFragment(): MyViewPagerFragment<*>? {
        val tabId = uiState.tabs.getOrNull(uiState.currentTabIndex)?.id ?: return null
        return tabViews[tabId]
    }

    private fun getTabsList() = arrayListOf(TAB_FILES, TAB_RECENT_FILES, TAB_STORAGE_ANALYSIS)

    private fun checkWhatsNewDialog() {
        arrayListOf<Release>().apply {
            checkWhatsNew(this, BuildConfig.VERSION_CODE)
        }
    }
}
