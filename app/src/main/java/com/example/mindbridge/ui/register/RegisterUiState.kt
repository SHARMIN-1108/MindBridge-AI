package com.example.mindbridge.ui.register

/**
 * UI State for the Register / Create Account Screen adhering to MVVM architecture.
 */
data class RegisterUiState(
    val fullName: String = "",
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val passwordVisible: Boolean = false,
    val confirmPasswordVisible: Boolean = false,
    val role: UserRole = UserRole.PERSON_USING_APP,
    val agreedToTerms: Boolean = true,
    val isLoading: Boolean = false,
    val isRegisterSuccess: Boolean = false,
    val navigateToLogin: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null
)

enum class UserRole(val backendRole: String) {
    PERSON_USING_APP("patient"),
    FAMILY_CAREGIVER("caregiver");

    companion object {
        fun fromBackendRole(role: String?): UserRole {
            return when (role?.lowercase()?.trim()) {
                "caregiver", "family_caregiver" -> FAMILY_CAREGIVER
                else -> PERSON_USING_APP
            }
        }
    }
}
