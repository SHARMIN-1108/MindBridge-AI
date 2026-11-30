package com.example.mindbridge.ui.register

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mindbridge.data.local.MindBridgePrefs
import com.example.mindbridge.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel for the Register Screen adhering to MVVM architecture.
 */
class RegisterViewModel(
    private val authRepository: AuthRepository = AuthRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(RegisterUiState())
    val uiState: StateFlow<RegisterUiState> = _uiState.asStateFlow()

    fun onFullNameChanged(name: String) {
        _uiState.update { it.copy(fullName = name, errorMessage = null) }
    }

    fun onEmailChanged(email: String) {
        _uiState.update { it.copy(email = email, errorMessage = null) }
    }

    fun onPasswordChanged(password: String) {
        _uiState.update { it.copy(password = password, errorMessage = null) }
    }

    fun onConfirmPasswordChanged(password: String) {
        _uiState.update { it.copy(confirmPassword = password, errorMessage = null) }
    }

    fun togglePasswordVisibility() {
        _uiState.update { it.copy(passwordVisible = !it.passwordVisible) }
    }

    fun toggleConfirmPasswordVisibility() {
        _uiState.update { it.copy(confirmPasswordVisible = !it.confirmPasswordVisible) }
    }

    fun onRoleSelected(role: UserRole) {
        _uiState.update { it.copy(role = role) }
    }

    fun onTermsToggled(agreed: Boolean) {
        _uiState.update { it.copy(agreedToTerms = agreed, errorMessage = null) }
    }

    fun register() {
        val name = _uiState.value.fullName.trim()
        val email = _uiState.value.email.trim()
        val password = _uiState.value.password
        val confirmPassword = _uiState.value.confirmPassword
        val agreed = _uiState.value.agreedToTerms
        val role = _uiState.value.role.backendRole

        if (name.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Please enter your full name") }
            return
        }

        if (email.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Please enter your email address") }
            return
        }

        if (password.length < 8) {
            _uiState.update { it.copy(errorMessage = "Password must be at least 8 characters long") }
            return
        }

        if (password != confirmPassword) {
            _uiState.update { it.copy(errorMessage = "Passwords do not match") }
            return
        }

        if (!agreed) {
            _uiState.update { it.copy(errorMessage = "Please agree to the privacy policy to continue") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = authRepository.signup(name, email, password, role)

            result.onSuccess { response ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRegisterSuccess = true,
                        successMessage = response.message ?: "Account created successfully",
                        errorMessage = null
                    )
                }
            }.onFailure { exception ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRegisterSuccess = false,
                        errorMessage = exception.message ?: "Unable to create account. Please try again."
                    )
                }
            }
        }
    }

    fun navigateToLogin() {
        _uiState.update { it.copy(navigateToLogin = true) }
    }

    fun resetState() {
        _uiState.value = RegisterUiState()
    }
}
