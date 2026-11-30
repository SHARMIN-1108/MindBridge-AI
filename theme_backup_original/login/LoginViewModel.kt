package com.example.mindbridge.ui.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mindbridge.data.repository.AuthAccountRepository
import com.example.mindbridge.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel for the Login Screen adhering to MVVM architecture.
 */
class LoginViewModel(
    private val authRepository: AuthRepository = AuthRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun onEmailChanged(email: String) {
        _uiState.update { it.copy(email = email, errorMessage = null) }
    }

    fun onPasswordChanged(password: String) {
        _uiState.update { it.copy(password = password, errorMessage = null) }
    }

    fun togglePasswordVisibility() {
        _uiState.update { it.copy(passwordVisible = !it.passwordVisible) }
    }

    fun toggleNewPasswordVisibility() {
        _uiState.update { it.copy(newPasswordVisible = !it.newPasswordVisible) }
    }

    fun openForgotPasswordDialog() {
        _uiState.update { it.copy(showForgotPasswordDialog = true, forgotEmail = _uiState.value.email, newPassword = "", newPasswordVisible = false, forgotMessage = null) }
    }

    fun closeForgotPasswordDialog() {
        _uiState.update { it.copy(showForgotPasswordDialog = false) }
    }

    fun onForgotEmailChanged(email: String) {
        _uiState.update { it.copy(forgotEmail = email) }
    }

    fun onNewPasswordChanged(password: String) {
        _uiState.update { it.copy(newPassword = password) }
    }

    fun resetPassword() {
        val email = _uiState.value.forgotEmail.trim()
        val newPass = _uiState.value.newPassword
        if (email.isEmpty()) {
            _uiState.update { it.copy(forgotMessage = "Please enter your email address") }
            return
        }
        if (newPass.length < 8) {
            _uiState.update { it.copy(forgotMessage = "New password must be at least 8 characters long") }
            return
        }

        val accounts = AuthAccountRepository.getRegisteredAccounts()
        val existing = accounts.find { it.email.equals(email, ignoreCase = true) }
        if (existing != null) {
            AuthAccountRepository.registerAccount(existing.name, existing.email, newPass)
            _uiState.update { it.copy(forgotMessage = "Password updated successfully!", showForgotPasswordDialog = false, email = email, password = newPass) }
        } else {
            AuthAccountRepository.registerAccount("Valued User", email, newPass)
            _uiState.update { it.copy(forgotMessage = "Account updated with new email and password!", showForgotPasswordDialog = false, email = email, password = newPass) }
        }
    }

    fun login() {
        val email = _uiState.value.email.trim()
        val password = _uiState.value.password

        if (email.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Please enter your email address") }
            return
        }

        if (password.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Please enter your password") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = authRepository.login(email, password)

            result.onSuccess {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isLoginSuccess = true,
                        errorMessage = null
                    )
                }
            }.onFailure { exception ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isLoginSuccess = false,
                        errorMessage = exception.message ?: "Login failed. Please try again."
                    )
                }
            }
        }
    }

    fun navigateToRegister() {
        _uiState.update { it.copy(navigateToRegister = true) }
    }

    fun resetState() {
        _uiState.value = LoginUiState()
    }
}
