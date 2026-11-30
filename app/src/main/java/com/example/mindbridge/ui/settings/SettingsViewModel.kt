package com.example.mindbridge.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.mindbridge.data.local.MindBridgePrefs
import com.example.mindbridge.data.local.UserAccountDataStore
import com.example.mindbridge.data.repository.AuthAccountRepository
import com.example.mindbridge.data.repository.AuthRepository
import com.example.mindbridge.data.repository.NotificationRepository
import com.example.mindbridge.data.repository.RegisteredAccount
import com.example.mindbridge.utils.AudioVolumeManager
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * ViewModel for the App Settings Screen adhering to MVVM architecture.
 */
class SettingsViewModel @JvmOverloads constructor(
    application: Application,
    private val authRepository: AuthRepository = AuthRepository()
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        refreshState()
    }

    private fun getCombinedAccounts(): List<RegisteredAccount> {
        val accounts = AuthAccountRepository.getRegisteredAccounts().toMutableList()
        val currentEmail = MindBridgePrefs.getUserEmail()
        if (currentEmail.isNotBlank() && accounts.none { it.email.equals(currentEmail, ignoreCase = true) }) {
            accounts.add(
                0,
                RegisteredAccount(
                    name = MindBridgePrefs.getUserName().ifBlank { "User" },
                    email = currentEmail,
                    userId = MindBridgePrefs.getUserId(),
                    role = MindBridgePrefs.getUserRole(),
                    token = MindBridgePrefs.getAuthToken() ?: "",
                    tokenExpires = MindBridgePrefs.getAuthTokenExpires() ?: ""
                )
            )
        }
        return accounts
    }

    fun refreshState() {
        val soundPref = MindBridgePrefs.getSoundPreference()
        val accounts = getCombinedAccounts()
        _uiState.update { state ->
            val updated = state.settings.map { 
                when (it.id) {
                    "2" -> it.copy(subtitle = soundPref)
                    else -> it
                }
            }
            state.copy(settings = updated, savedAccounts = accounts)
        }
    }

    fun openSetting(id: String) {
        when (id) {
            "1" -> _uiState.update { it.copy(showTextSizeDialog = true) }
            "2" -> _uiState.update { it.copy(showSoundDialog = true) }
            "3" -> _uiState.update { it.copy(navigateToNotifications = true) }
            "4" -> _uiState.update { it.copy(navigateToPrivacy = true) }
            "5" -> _uiState.update { it.copy(showLanguageDialog = true) }
            "6" -> _uiState.update { it.copy(navigateToAbout = true) }
        }
    }

    fun onSettingClick(settingId: String) {
        openSetting(settingId)
    }

    fun closeDialogs() {
        _uiState.update { it.copy(showTextSizeDialog = false, showSoundDialog = false, showLanguageDialog = false) }
    }

    fun setTextSize(size: String) {
        MindBridgePrefs.saveTextSizePreference(size)
        _uiState.update { state ->
            val updated = state.settings.map { if (it.id == "1") it.copy(subtitle = size) else it }
            state.copy(settings = updated, showTextSizeDialog = false)
        }
    }

    fun setSoundPreference(pref: String) {
        MindBridgePrefs.saveSoundPreference(pref)
        AudioVolumeManager.applySoundPreference(getApplication(), pref)
        _uiState.update { state ->
            val updated = state.settings.map { if (it.id == "2") it.copy(subtitle = pref) else it }
            state.copy(settings = updated, showSoundDialog = false)
        }
    }

    fun setLanguage(lang: String) {
        _uiState.update { state ->
            val updated = state.settings.map { if (it.id == "5") it.copy(subtitle = lang) else it }
            state.copy(settings = updated, showLanguageDialog = false)
        }
    }

    fun switchToAccount(email: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                try {
                    NotificationRepository.unregisterCurrentDeviceToken()
                } catch (_: Throwable) {}

                val acc = AuthAccountRepository.switchToAccount(email)
                if (acc != null) {
                    var switched = false

                    // 1. If account has stored password, perform backend login to refresh token & details
                    if (acc.password.isNotBlank()) {
                        try {
                            val loginRes = authRepository.login(acc.email, acc.password)
                            if (loginRes.isSuccess) {
                                switched = true
                            }
                        } catch (_: Throwable) {}
                    }

                    // 2. If backend login didn't run or offline, restore cached user session safely
                    if (!switched && acc.userId > 0) {
                        MindBridgePrefs.saveUser(acc.userId, acc.name, acc.email)
                        MindBridgePrefs.saveUserRole(acc.role)
                        if (acc.token.isNotBlank()) {
                            MindBridgePrefs.saveAuthToken(acc.token, acc.tokenExpires)
                        }
                        com.example.mindbridge.data.local.UserSessionManager.saveUserSession(
                            userId = acc.userId,
                            fullName = acc.name,
                            email = acc.email,
                            token = acc.token,
                            role = acc.role,
                            tokenExpires = acc.tokenExpires
                        )
                        switched = true
                    }

                    if (switched) {
                        // Reset any active caregiver-selected patient to ensure a fresh state
                        MindBridgePrefs.saveActivePatientId(null)

                        _uiState.update {
                            it.copy(
                                savedAccounts = getCombinedAccounts(),
                                isSwitchSuccess = true,
                                isLoading = false
                            )
                        }

                        try {
                            NotificationRepository.registerCurrentDeviceToken(getApplication())
                        } catch (_: Throwable) {}
                    } else {
                        _uiState.update { it.copy(isLoading = false, errorMessage = "Could not switch to account.") }
                    }
                } else {
                    _uiState.update { it.copy(isLoading = false, errorMessage = "Account not found.") }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, errorMessage = e.message ?: "Failed to switch account.") }
            }
        }
    }

    fun resetNavigation() {
        _uiState.update { it.copy(navigateToNotifications = false, navigateToPrivacy = false, navigateToAbout = false, isSwitchSuccess = false) }
    }

    fun logout() {
        viewModelScope.launch {
            try {
                NotificationRepository.unregisterCurrentDeviceToken()
            } catch (_: Throwable) {}
        }
        MindBridgePrefs.clear()
    }

    fun stayHere() {
        _uiState.update { it.copy(showLogoutConfirmation = false) }
    }

    fun showLogoutConfirmation() {
        _uiState.update { it.copy(showLogoutConfirmation = true) }
    }

    fun resetState() {
        _uiState.value = SettingsUiState(
            savedAccounts = getCombinedAccounts(),
            showLogoutConfirmation = true,
            isLoading = false,
            errorMessage = null
        )
        refreshState()
    }
}
