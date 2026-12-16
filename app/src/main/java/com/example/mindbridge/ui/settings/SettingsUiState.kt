package com.example.mindbridge.ui.settings

import com.example.mindbridge.data.repository.RegisteredAccount

data class SettingItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val iconEmoji: String = "",
    val icon: String = ""
)

/**
 * UI State for the App Settings Screen adhering to MVVM architecture.
 */
data class SettingsUiState(
    val settings: List<SettingItem> = listOf(
        SettingItem("3", "Notifications", "Reminders and family updates on", "🔔", "🔔"),
        SettingItem("4", "Privacy", "Review example sharing choices", "🛡️", "🛡️"),
        SettingItem("6", "Help", "Simple guides and support", "❓", "❓")
    ),
    val savedAccounts: List<RegisteredAccount> = emptyList(),
    val showTextSizeDialog: Boolean = false,
    val showSoundDialog: Boolean = false,
    val showLanguageDialog: Boolean = false,
    val showLogoutConfirmation: Boolean = true,
    val selectedTab: Int = 3,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val navigateToNotifications: Boolean = false,
    val navigateToPrivacy: Boolean = false,
    val navigateToAbout: Boolean = false,
    val isSwitchSuccess: Boolean = false,
    val pendingSwitchAccount: RegisteredAccount? = null,
    val showSwitchAuthDialog: Boolean = false,
    val switchAuthPassword: String = "",
    val switchAuthRememberDevice: Boolean = false,
    val switchAuthError: String? = null,
    val isAuthenticatingSwitch: Boolean = false,
    val canUseBiometricForSwitch: Boolean = false,
    val pendingRemoveAccount: RegisteredAccount? = null,
    val showRemoveAccountDialog: Boolean = false,
    val activeAccountClearedToWelcome: Boolean = false
)
