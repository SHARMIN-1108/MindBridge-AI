package com.example.mindbridge.ui.login

/**
 * UI State for the Login Screen adhering to MVVM architecture.
 */
data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val passwordVisible: Boolean = false,
    val isLoading: Boolean = false,
    val isLoginSuccess: Boolean = false,
    val navigateToRegister: Boolean = false,
    val showForgotPasswordDialog: Boolean = false,
    val forgotEmail: String = "",
    val newPassword: String = "",
    val newPasswordVisible: Boolean = false,
    val forgotMessage: String? = null,
    val errorMessage: String? = null
)
