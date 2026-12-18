package org.fossify.filemanager.activities

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.fossify.commons.compose.extensions.enableEdgeToEdgeSimple
import org.fossify.commons.compose.theme.AppThemeSurface
import org.fossify.commons.dialogs.ChangeDateTimeFormatDialog
import org.fossify.commons.dialogs.ConfirmationDialog
import org.fossify.commons.dialogs.RadioGroupDialog
import org.fossify.commons.dialogs.SecurityDialog
import org.fossify.commons.extensions.getFontSizeText
import org.fossify.commons.extensions.handleHiddenFolderPasswordProtection
import org.fossify.commons.helpers.FONT_SIZE_EXTRA_LARGE
import org.fossify.commons.helpers.FONT_SIZE_LARGE
import org.fossify.commons.helpers.FONT_SIZE_MEDIUM
import org.fossify.commons.helpers.FONT_SIZE_SMALL
import org.fossify.commons.helpers.PROTECTION_FINGERPRINT
import org.fossify.commons.helpers.SHOW_ALL_TABS
import org.fossify.commons.helpers.isTiramisuPlus
import org.fossify.commons.models.RadioItem
import org.fossify.filemanager.R
import org.fossify.filemanager.dialogs.ManageVisibleTabsDialog
import org.fossify.filemanager.extensions.config
import org.fossify.filemanager.helpers.RootHelpers
import org.fossify.filemanager.ui.settings.SettingsScreen
import org.fossify.filemanager.ui.settings.SettingsUiState
import java.util.Locale
import kotlin.system.exitProcess

class SettingsActivity : SimpleActivity() {

    private var uiState by mutableStateOf(SettingsUiState())

    @SuppressLint("NewApi")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdgeSimple()
        setContent {
            AppThemeSurface {
                SettingsScreen(
                    state = uiState,
                    onGoBack = { finish() },
                    onCustomizeColorsClick = ::startCustomizationActivity,
                    onUseEnglishChange = ::handleUseEnglishChange,
                    onLanguageClick = { launchChangeAppLanguageIntent() },
                    onManageFavoritesClick = { startActivity(Intent(this, FavoritesActivity::class.java)) },
                    onManageShownTabsClick = { ManageVisibleTabsDialog(this) },
                    onChangeDateTimeFormatClick = { ChangeDateTimeFormatDialog(this) {} },
                    onFontSizeClick = ::showFontSizeDialog,
                    onPressBackTwiceChange = ::handlePressBackTwiceChange,
                    onShowHiddenChange = ::handleShowHiddenChange,
                    onEnablePullToRefreshChange = ::handleEnablePullToRefreshChange,
                    onKeepLastModifiedChange = ::handleKeepLastModifiedChange,
                    onSkipDeleteConfirmationChange = ::handleSkipDeleteConfirmationChange,
                    onHiddenPasswordProtectionChange = ::handleHiddenPasswordProtectionChange,
                    onAppPasswordProtectionChange = ::handleAppPasswordProtectionChange,
                    onFileDeletionPasswordProtectionChange = ::handleFileDeletionPasswordProtectionChange,
                    onEnableRootAccessChange = ::handleEnableRootAccessChange,
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        updateState()
    }

    private fun updateState() {
        uiState = SettingsUiState(
            isUseEnglishVisible = (config.wasUseEnglishToggled || Locale.getDefault().language != "en") && !isTiramisuPlus(),
            useEnglish = config.useEnglish,
            isLanguageVisible = isTiramisuPlus(),
            languageText = Locale.getDefault().displayLanguage,
            fontSizeText = getFontSizeText(),
            pressBackTwice = config.pressBackTwice,
            showHidden = config.showHidden,
            enablePullToRefresh = config.enablePullToRefresh,
            keepLastModified = config.keepLastModified,
            skipDeleteConfirmation = config.skipDeleteConfirmation,
            isHiddenPasswordProtectionOn = config.isHiddenPasswordProtectionOn,
            isAppPasswordProtectionOn = config.isAppPasswordProtectionOn,
            isDeletePasswordProtectionOn = config.isDeletePasswordProtectionOn,
            isEnableRootAccessVisible = config.isRootAvailable,
            enableRootAccess = config.enableRootAccess,
        )
    }

    private fun handleUseEnglishChange(isChecked: Boolean) {
        config.useEnglish = isChecked
        exitProcess(0)
    }

    private fun showFontSizeDialog() {
        val items = arrayListOf(
            RadioItem(FONT_SIZE_SMALL, getString(R.string.small)),
            RadioItem(FONT_SIZE_MEDIUM, getString(R.string.medium)),
            RadioItem(FONT_SIZE_LARGE, getString(R.string.large)),
            RadioItem(FONT_SIZE_EXTRA_LARGE, getString(R.string.extra_large)),
        )

        RadioGroupDialog(this, items, config.fontSize) {
            config.fontSize = it as Int
            updateState()
        }
    }

    private fun handlePressBackTwiceChange(isChecked: Boolean) {
        config.pressBackTwice = isChecked
        updateState()
    }

    private fun handleShowHiddenChange() {
        if (config.showHidden) {
            toggleShowHidden()
        } else {
            handleHiddenFolderPasswordProtection {
                toggleShowHidden()
            }
        }
    }

    private fun toggleShowHidden() {
        config.showHidden = !config.showHidden
        updateState()
    }

    private fun handleEnablePullToRefreshChange(isChecked: Boolean) {
        config.enablePullToRefresh = isChecked
        updateState()
    }

    private fun handleKeepLastModifiedChange(isChecked: Boolean) {
        config.keepLastModified = isChecked
        updateState()
    }

    private fun handleSkipDeleteConfirmationChange(isChecked: Boolean) {
        config.skipDeleteConfirmation = isChecked
        updateState()
    }

    private fun handleHiddenPasswordProtectionChange() {
        val tabToShow = if (config.isHiddenPasswordProtectionOn) config.hiddenProtectionType else SHOW_ALL_TABS
        SecurityDialog(this, config.hiddenPasswordHash, tabToShow) { hash, type, success ->
            if (success) {
                val hasPasswordProtection = config.isHiddenPasswordProtectionOn
                config.isHiddenPasswordProtectionOn = !hasPasswordProtection
                config.hiddenPasswordHash = if (hasPasswordProtection) "" else hash
                config.hiddenProtectionType = type

                if (config.isHiddenPasswordProtectionOn) {
                    val confirmationTextId = if (config.hiddenProtectionType == PROTECTION_FINGERPRINT)
                        R.string.fingerprint_setup_successfully else R.string.protection_setup_successfully
                    ConfirmationDialog(this, "", confirmationTextId, R.string.ok, 0) { }
                }
                updateState()
            }
        }
    }

    private fun handleAppPasswordProtectionChange() {
        val tabToShow = if (config.isAppPasswordProtectionOn) config.appProtectionType else SHOW_ALL_TABS
        SecurityDialog(this, config.appPasswordHash, tabToShow) { hash, type, success ->
            if (success) {
                val hasPasswordProtection = config.isAppPasswordProtectionOn
                config.isAppPasswordProtectionOn = !hasPasswordProtection
                config.appPasswordHash = if (hasPasswordProtection) "" else hash
                config.appProtectionType = type

                if (config.isAppPasswordProtectionOn) {
                    val confirmationTextId = if (config.appProtectionType == PROTECTION_FINGERPRINT)
                        R.string.fingerprint_setup_successfully else R.string.protection_setup_successfully
                    ConfirmationDialog(this, "", confirmationTextId, R.string.ok, 0) { }
                }
                updateState()
            }
        }
    }

    private fun handleFileDeletionPasswordProtectionChange() {
        val tabToShow = if (config.isDeletePasswordProtectionOn) config.deleteProtectionType else SHOW_ALL_TABS
        SecurityDialog(this, config.deletePasswordHash, tabToShow) { hash, type, success ->
            if (success) {
                val hasPasswordProtection = config.isDeletePasswordProtectionOn
                config.isDeletePasswordProtectionOn = !hasPasswordProtection
                config.deletePasswordHash = if (hasPasswordProtection) "" else hash
                config.deleteProtectionType = type

                if (config.isDeletePasswordProtectionOn) {
                    val confirmationTextId = if (config.deleteProtectionType == PROTECTION_FINGERPRINT)
                        R.string.fingerprint_setup_successfully else R.string.protection_setup_successfully
                    ConfirmationDialog(this, "", confirmationTextId, R.string.ok, 0) { }
                }
                updateState()
            }
        }
    }

    private fun handleEnableRootAccessChange() {
        if (!config.enableRootAccess) {
            RootHelpers(this).askRootIfNeeded { enable ->
                config.enableRootAccess = enable
                updateState()
            }
        } else {
            config.enableRootAccess = false
            updateState()
        }
    }
}
