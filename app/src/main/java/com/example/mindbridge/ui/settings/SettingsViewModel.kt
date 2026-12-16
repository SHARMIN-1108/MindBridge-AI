package com.example.mindbridge.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.mindbridge.data.local.MindBridgePrefs
import com.example.mindbridge.data.local.SecureAccountVault
import com.example.mindbridge.data.local.UserAccountDataStore
import com.example.mindbridge.data.local.UserSessionManager
import com.example.mindbridge.data.network.ApiClient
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

    internal var sessionVerifier: suspend (String) -> Boolean = { token ->
        try {
            val check = ApiClient.apiService.fetchProfile("Bearer $token", null)
            check.code() != 401 && check.code() != 403
        } catch (_: Throwable) {
            true // Offline: non-expired vault token remains valid locally
        }
    }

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
                    role = MindBridgePrefs.getUserRole()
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

    fun selectTheme(preset: com.example.mindbridge.ui.theme.ThemePreset) {
        MindBridgePrefs.saveThemePreset(preset)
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

    /**
     * Initiates an account switch request.
     * - Never switches automatically unless the account explicitly opted in to
     *   "Remember this account on this device" AND has a valid, non-expired vault token.
     * - Otherwise opens the authentication prompt (password + optional biometric/device credential).
     */
    fun switchToAccount(email: String) {
        requestSwitchToAccount(email)
    }

    fun requestSwitchToAccount(email: String) {
        val currentEmail = MindBridgePrefs.getUserEmail()
        if (currentEmail.equals(email.trim(), ignoreCase = true)) return

        val acc = AuthAccountRepository.switchToAccount(email)
        if (acc == null) {
            _uiState.update { it.copy(errorMessage = "Account not found on this device.") }
            return
        }

        val vaultEntry = SecureAccountVault.getAccountToken(acc.email)
        val hasUsableToken = vaultEntry != null &&
            vaultEntry.token.isNotBlank() &&
            !SecureAccountVault.isTokenExpired(vaultEntry.tokenExpires)

        if (acc.isTrustedDevice && hasUsableToken) {
            // Trusted-device path: validate server session (or allow offline if token not expired)
            viewModelScope.launch {
                performTrustedSwitch(acc, vaultEntry!!)
            }
            return
        }

        val expiredNote = if (vaultEntry != null && SecureAccountVault.isTokenExpired(vaultEntry.tokenExpires)) {
            "Your saved session expired. Please enter your password to sign in again."
        } else null

        _uiState.update {
            it.copy(
                pendingSwitchAccount = acc,
                showSwitchAuthDialog = true,
                switchAuthPassword = "",
                switchAuthRememberDevice = acc.isTrustedDevice,
                canUseBiometricForSwitch = hasUsableToken,
                switchAuthError = expiredNote,
                errorMessage = null
            )
        }
    }

    internal suspend fun performTrustedSwitch(
        acc: RegisteredAccount,
        vaultEntry: com.example.mindbridge.data.local.VaultTokenEntry
    ) {
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        val sessionValid = sessionVerifier(vaultEntry.token)

        if (!sessionValid) {
            SecureAccountVault.removeAccountToken(acc.email)
            AuthAccountRepository.setTrustedDevice(acc.email, false)
            _uiState.update {
                it.copy(
                    isLoading = false,
                    savedAccounts = getCombinedAccounts(),
                    pendingSwitchAccount = acc,
                    showSwitchAuthDialog = true,
                    switchAuthPassword = "",
                    switchAuthRememberDevice = false,
                    canUseBiometricForSwitch = false,
                    switchAuthError = "Your saved session expired or was revoked. Please enter your password to sign in again."
                )
            }
        } else {
            activateSwitchedAccount(
                account = acc,
                token = vaultEntry.token,
                tokenExpires = vaultEntry.tokenExpires
            )
        }
    }

    fun onSwitchPasswordChanged(password: String) {
        _uiState.update { it.copy(switchAuthPassword = password, switchAuthError = null) }
    }

    fun onSwitchRememberDeviceChanged(remember: Boolean) {
        _uiState.update { it.copy(switchAuthRememberDevice = remember) }
    }

    fun dismissSwitchAuthDialog() {
        _uiState.update {
            it.copy(
                showSwitchAuthDialog = false,
                pendingSwitchAccount = null,
                switchAuthPassword = "",
                switchAuthError = null,
                isAuthenticatingSwitch = false
            )
        }
    }

    fun authenticateSwitchWithPassword() {
        viewModelScope.launch {
            performSwitchPasswordAuth()
        }
    }

    internal suspend fun performSwitchPasswordAuth() {
        val state = _uiState.value
        val acc = state.pendingSwitchAccount ?: return
        val pwd = state.switchAuthPassword
        if (pwd.isBlank()) {
            _uiState.update { it.copy(switchAuthError = "Please enter the password for ${acc.name}.") }
            return
        }

        _uiState.update { it.copy(isAuthenticatingSwitch = true, switchAuthError = null) }
        val currentToken = MindBridgePrefs.getAuthToken()
        try {
            NotificationRepository.unregisterCurrentDeviceToken()
        } catch (_: Throwable) {}

        val loginRes = authRepository.login(acc.email, pwd)
        loginRes.onSuccess { resp ->
            AuthAccountRepository.setTrustedDevice(acc.email, state.switchAuthRememberDevice)
            val updatedAcc = AuthAccountRepository.switchToAccount(acc.email) ?: acc
            val tok = resp.token ?: SecureAccountVault.getAccountToken(acc.email)?.token ?: ""
            val exp = resp.tokenExpires ?: SecureAccountVault.getAccountToken(acc.email)?.tokenExpires ?: ""
            activateSwitchedAccount(
                account = updatedAcc,
                token = tok,
                tokenExpires = exp,
                alreadyLoggedInViaAuthRepo = true
            )
        }.onFailure { err ->
            if (!currentToken.isNullOrBlank()) {
                MindBridgePrefs.saveAuthToken(currentToken, MindBridgePrefs.getAuthTokenExpires())
            }
            _uiState.update {
                it.copy(
                    isAuthenticatingSwitch = false,
                    switchAuthError = err.message ?: "Incorrect password. Account was not switched."
                )
            }
        }
    }

    fun onBiometricSwitchSuccess() {
        viewModelScope.launch {
            performBiometricSwitch()
        }
    }

    internal suspend fun performBiometricSwitch() {
        val state = _uiState.value
        val acc = state.pendingSwitchAccount ?: return
        val vaultEntry = SecureAccountVault.getAccountToken(acc.email)
        if (vaultEntry == null || vaultEntry.token.isBlank() || SecureAccountVault.isTokenExpired(vaultEntry.tokenExpires)) {
            _uiState.update {
                it.copy(
                    canUseBiometricForSwitch = false,
                    switchAuthError = "Your saved session expired. Please enter your password to sign in again."
                )
            }
            return
        }

        _uiState.update { it.copy(isAuthenticatingSwitch = true, switchAuthError = null) }
        val sessionValid = sessionVerifier(vaultEntry.token)

        if (!sessionValid) {
            SecureAccountVault.removeAccountToken(acc.email)
            AuthAccountRepository.setTrustedDevice(acc.email, false)
            _uiState.update {
                it.copy(
                    isAuthenticatingSwitch = false,
                    canUseBiometricForSwitch = false,
                    switchAuthError = "Your session was revoked on the server. Please enter your password."
                )
            }
        } else {
            AuthAccountRepository.setTrustedDevice(acc.email, state.switchAuthRememberDevice)
            val updatedAcc = AuthAccountRepository.switchToAccount(acc.email) ?: acc
            activateSwitchedAccount(updatedAcc, vaultEntry.token, vaultEntry.tokenExpires)
        }
    }

    fun onBiometricSwitchCancelled() {
        _uiState.update {
            it.copy(
                isAuthenticatingSwitch = false,
                switchAuthError = "Biometric verification cancelled. Enter your password to switch."
            )
        }
    }

    fun onBiometricSwitchError(message: String) {
        _uiState.update {
            it.copy(
                isAuthenticatingSwitch = false,
                switchAuthError = message
            )
        }
    }

    private suspend fun activateSwitchedAccount(
        account: RegisteredAccount,
        token: String,
        tokenExpires: String,
        alreadyLoggedInViaAuthRepo: Boolean = false
    ) {
        com.example.mindbridge.data.repository.ScheduleRepository.resetState()
        com.example.mindbridge.data.repository.MemoryRepository.resetState()
        com.example.mindbridge.data.repository.AlbumRepository.resetState()
        com.example.mindbridge.data.repository.VoiceRepository.resetState()
        com.example.mindbridge.data.repository.PlacesRepository.resetState()
        com.example.mindbridge.data.repository.DailyCheckInRepository.resetState()
        com.example.mindbridge.data.repository.HelpfulInfoRepository.resetState()
        com.example.mindbridge.data.repository.ImportantPeopleRepository.resetState()
        com.example.mindbridge.data.repository.CaregiverRepository.resetState()
        com.example.mindbridge.data.repository.SupportRepository.resetState()
        com.example.mindbridge.data.repository.ProgressRepository.resetState()
        com.example.mindbridge.data.repository.PreferencesRepository.resetState()

        MindBridgePrefs.saveActivePatientId(null)
        MindBridgePrefs.saveActivePatientName(null)
        MindBridgePrefs.saveActivePatientRole(null)

        if (!alreadyLoggedInViaAuthRepo) {
            UserSessionManager.saveUserSession(
                userId = account.userId,
                fullName = account.name,
                email = account.email,
                token = token,
                role = account.role,
                tokenExpires = tokenExpires.ifBlank { null }
            )
            SecureAccountVault.saveAccountToken(account.email, token, tokenExpires)
        }

        try {
            NotificationRepository.registerCurrentDeviceToken(getApplication())
        } catch (_: Throwable) {}

        _uiState.update {
            it.copy(
                savedAccounts = getCombinedAccounts(),
                isSwitchSuccess = true,
                isLoading = false,
                isAuthenticatingSwitch = false,
                showSwitchAuthDialog = false,
                pendingSwitchAccount = null,
                switchAuthPassword = "",
                switchAuthError = null
            )
        }
    }

    fun toggleTrustedDevice(email: String, trusted: Boolean) {
        AuthAccountRepository.setTrustedDevice(email, trusted)
        _uiState.update { it.copy(savedAccounts = getCombinedAccounts()) }
    }

    fun requestRemoveAccount(account: RegisteredAccount) {
        _uiState.update {
            it.copy(
                pendingRemoveAccount = account,
                showRemoveAccountDialog = true,
                errorMessage = null
            )
        }
    }

    fun cancelRemoveAccount() {
        _uiState.update {
            it.copy(
                pendingRemoveAccount = null,
                showRemoveAccountDialog = false
            )
        }
    }

    fun confirmRemoveAccount() {
        val target = _uiState.value.pendingRemoveAccount ?: return
        val currentEmail = MindBridgePrefs.getUserEmail()
        val isRemovingActive = target.email.equals(currentEmail, ignoreCase = true)
        val storedToken = SecureAccountVault.getAccountToken(target.email)?.token
            ?: if (isRemovingActive) MindBridgePrefs.getAuthToken() else null

        AuthAccountRepository.removeAccount(target.email)
        if (isRemovingActive) {
            UserSessionManager.clearSession()
        }

        _uiState.update {
            it.copy(
                savedAccounts = getCombinedAccounts(),
                pendingRemoveAccount = null,
                showRemoveAccountDialog = false,
                activeAccountClearedToWelcome = isRemovingActive
            )
        }

        if (!storedToken.isNullOrBlank()) {
            kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                try {
                    ApiClient.apiService.logout("Bearer $storedToken")
                } catch (_: Throwable) {}
            }
        }
    }

    fun resetNavigation() {
        _uiState.update {
            it.copy(
                navigateToNotifications = false,
                navigateToPrivacy = false,
                navigateToAbout = false,
                isSwitchSuccess = false,
                activeAccountClearedToWelcome = false
            )
        }
    }

    fun logout() {
        val currentToken = MindBridgePrefs.getAuthToken()
        UserSessionManager.clearSession()
        viewModelScope.launch {
            try {
                NotificationRepository.unregisterCurrentDeviceToken()
            } catch (_: Throwable) {}
            if (!currentToken.isNullOrBlank()) {
                try {
                    ApiClient.apiService.logout("Bearer $currentToken")
                } catch (_: Throwable) {}
            }
        }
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
