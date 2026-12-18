package org.fossify.filemanager.ui.settings

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.fossify.commons.compose.lists.SimpleLazyListScaffold
import org.fossify.commons.compose.settings.SettingsHorizontalDivider
import org.fossify.commons.compose.settings.SettingsPreferenceComponent
import org.fossify.commons.compose.settings.SettingsSwitchComponent
import org.fossify.commons.compose.settings.SettingsTitleTextComponent
import org.fossify.filemanager.R

@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onGoBack: () -> Unit,
    onCustomizeColorsClick: () -> Unit,
    onUseEnglishChange: (Boolean) -> Unit,
    onLanguageClick: () -> Unit,
    onManageFavoritesClick: () -> Unit,
    onManageShownTabsClick: () -> Unit,
    onChangeDateTimeFormatClick: () -> Unit,
    onFontSizeClick: () -> Unit,
    onPressBackTwiceChange: (Boolean) -> Unit,
    onShowHiddenChange: () -> Unit,
    onEnablePullToRefreshChange: (Boolean) -> Unit,
    onKeepLastModifiedChange: (Boolean) -> Unit,
    onSkipDeleteConfirmationChange: (Boolean) -> Unit,
    onHiddenPasswordProtectionChange: () -> Unit,
    onAppPasswordProtectionChange: () -> Unit,
    onFileDeletionPasswordProtectionChange: () -> Unit,
    onEnableRootAccessChange: () -> Unit,
    modifier: Modifier = Modifier
) {
    SimpleLazyListScaffold(
        title = stringResource(R.string.settings),
        goBack = onGoBack,
        modifier = modifier
    ) {
        // Color Customization Section
        item {
            SettingsTitleTextComponent(
                text = stringResource(R.string.color_customization),
                modifier = Modifier.padding(16.dp, 8.dp)
            )
        }
        item {
            SettingsPreferenceComponent(
                label = stringResource(R.string.customize_colors),
                doOnPreferenceClick = onCustomizeColorsClick
            )
        }

        item {
            SettingsHorizontalDivider()
        }

        // General Settings Section
        item {
            SettingsTitleTextComponent(
                text = stringResource(R.string.general_settings),
                modifier = Modifier.padding(16.dp, 8.dp)

            )
        }
        if (state.isUseEnglishVisible) {
            item {
                SettingsSwitchComponent(
                    label = stringResource(R.string.use_english_language),
                    initialValue = state.useEnglish,
                    showCheckmark = false,
                    onChange = onUseEnglishChange
                )
            }
        }
        if (state.isLanguageVisible) {
            item {
                SettingsPreferenceComponent(
                    label = stringResource(R.string.language),
                    value = state.languageText,
                    doOnPreferenceClick = onLanguageClick
                )
            }
        }
        item {
            SettingsPreferenceComponent(
                label = stringResource(R.string.manage_favorites),
                doOnPreferenceClick = onManageFavoritesClick
            )
        }
        item {
            SettingsPreferenceComponent(
                label = stringResource(R.string.manage_shown_tabs),
                doOnPreferenceClick = onManageShownTabsClick
            )
        }
        item {
            SettingsPreferenceComponent(
                label = stringResource(R.string.change_date_and_time_format),
                doOnPreferenceClick = onChangeDateTimeFormatClick
            )
        }
        item {
            SettingsPreferenceComponent(
                label = stringResource(R.string.font_size),
                value = state.fontSizeText,
                doOnPreferenceClick = onFontSizeClick
            )
        }
        item {
            SettingsSwitchComponent(
                label = stringResource(R.string.press_back_twice),
                initialValue = state.pressBackTwice,
                showCheckmark = false,
                onChange = onPressBackTwiceChange
            )
        }

        item {
            SettingsHorizontalDivider()
        }

        // Visibility Section
        item {
            SettingsTitleTextComponent(
                text = stringResource(R.string.visibility),
                modifier = Modifier.padding(16.dp, 8.dp)
            )
        }
        item {
            SettingsSwitchComponent(
                label = stringResource(R.string.show_hidden_items),
                initialValue = state.showHidden,
                showCheckmark = false,
                onChange = { onShowHiddenChange() }
            )
        }

        item {
            SettingsHorizontalDivider()
        }

        // Scrolling Section
        item {
            SettingsTitleTextComponent(
                text = stringResource(R.string.scrolling),
                modifier = Modifier.padding(16.dp, 8.dp)
            )
        }
        item {
            SettingsSwitchComponent(
                label = stringResource(R.string.enable_pull_to_refresh),
                initialValue = state.enablePullToRefresh,
                showCheckmark = false,
                onChange = onEnablePullToRefreshChange
            )
        }

        item {
            SettingsHorizontalDivider()
        }

        // File Operations Section
        item {
            SettingsTitleTextComponent(
                text = stringResource(R.string.file_operations),
                modifier = Modifier.padding(16.dp, 8.dp)
            )
        }
        item {
            SettingsSwitchComponent(
                label = stringResource(R.string.keep_last_modified),
                initialValue = state.keepLastModified,
                showCheckmark = false,
                onChange = onKeepLastModifiedChange
            )
        }
        item {
            SettingsSwitchComponent(
                label = stringResource(R.string.skip_delete_confirmation),
                initialValue = state.skipDeleteConfirmation,
                showCheckmark = false,
                onChange = onSkipDeleteConfirmationChange
            )
        }

        item {
            SettingsHorizontalDivider()
        }

        // Security Section
        item {
            SettingsTitleTextComponent(
                text = stringResource(R.string.security),
                modifier = Modifier.padding(16.dp, 8.dp)
            )
        }
        item {
            SettingsSwitchComponent(
                label = stringResource(R.string.password_protect_hidden_items),
                initialValue = state.isHiddenPasswordProtectionOn,
                showCheckmark = false,
                onChange = { onHiddenPasswordProtectionChange() }
            )
        }
        item {
            SettingsSwitchComponent(
                label = stringResource(R.string.password_protect_whole_app),
                initialValue = state.isAppPasswordProtectionOn,
                showCheckmark = false,
                onChange = { onAppPasswordProtectionChange() }
            )
        }
        item {
            SettingsSwitchComponent(
                label = stringResource(R.string.password_protect_file_deletion),
                initialValue = state.isDeletePasswordProtectionOn,
                showCheckmark = false,
                onChange = { onFileDeletionPasswordProtectionChange() }
            )
        }
        if (state.isEnableRootAccessVisible) {
            item {
                SettingsSwitchComponent(
                    label = stringResource(R.string.enable_root_access),
                    initialValue = state.enableRootAccess,
                    showCheckmark = false,
                    onChange = { onEnableRootAccessChange() }
                )
            }
        }
    }
}
