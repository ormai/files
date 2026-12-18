package org.fossify.filemanager.ui.settings

import androidx.compose.runtime.Immutable

@Immutable
data class SettingsUiState(
    val isUseEnglishVisible: Boolean = false,
    val useEnglish: Boolean = false,
    val isLanguageVisible: Boolean = false,
    val languageText: String = "",
    val fontSizeText: String = "",
    val pressBackTwice: Boolean = false,
    val showHidden: Boolean = false,
    val enablePullToRefresh: Boolean = false,
    val keepLastModified: Boolean = false,
    val skipDeleteConfirmation: Boolean = false,
    val isHiddenPasswordProtectionOn: Boolean = false,
    val isAppPasswordProtectionOn: Boolean = false,
    val isDeletePasswordProtectionOn: Boolean = false,
    val isEnableRootAccessVisible: Boolean = false,
    val enableRootAccess: Boolean = false,
)
