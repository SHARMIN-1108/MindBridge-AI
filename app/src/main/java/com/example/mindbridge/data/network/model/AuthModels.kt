package com.example.mindbridge.data.network.model

import com.google.gson.annotations.SerializedName

/**
 * Common API Response wrapper from PHP backend
 */
data class ApiResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String? = null
)

/**
 * Signup Models
 */
data class SignupRequest(
    @SerializedName("name") val name: String,
    @SerializedName("full_name") val fullName: String = name,
    @SerializedName("email") val email: String,
    @SerializedName("password") val password: String,
    @SerializedName("role") val role: String = "patient"
)

data class SignupResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String? = null,
    @SerializedName("token") val token: String? = null,
    @SerializedName("token_expires") val tokenExpires: String? = null,
    @SerializedName("user") val user: UserDto? = null
)

/**
 * Login Models
 */
data class LoginRequest(
    @SerializedName("email") val email: String,
    @SerializedName("password") val password: String
)

data class UserDto(
    @SerializedName("id") val id: Int,
    @SerializedName("name") val name: String,
    @SerializedName("email") val email: String,
    @SerializedName("role") val role: String? = null
)

data class LoginResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String? = null,
    @SerializedName("token") val token: String? = null,
    @SerializedName("token_expires") val tokenExpires: String? = null,
    @SerializedName("user") val user: UserDto? = null
)

/**
 * Forgot & Reset Password Models
 */
data class ForgotPasswordRequest(
    @SerializedName("email") val email: String
)

data class ForgotPasswordResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String? = null,
    @SerializedName("debug_reset_token") val debugResetToken: String? = null
)

data class ResetPasswordRequest(
    @SerializedName("token") val token: String,
    @SerializedName("new_password") val newPassword: String
)
