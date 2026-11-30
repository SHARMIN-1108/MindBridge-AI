package com.example.mindbridge.data.repository

import android.util.Log
import com.example.mindbridge.data.local.MindBridgePrefs
import com.example.mindbridge.data.local.UserAccountDataStore
import com.example.mindbridge.data.local.UserSessionManager
import com.example.mindbridge.data.network.ApiClient
import com.example.mindbridge.data.network.ApiService
import com.example.mindbridge.data.network.model.ApiResponse
import com.example.mindbridge.data.network.model.ForgotPasswordRequest
import com.example.mindbridge.data.network.model.ForgotPasswordResponse
import com.example.mindbridge.data.network.model.LoginRequest
import com.example.mindbridge.data.network.model.LoginResponse
import com.example.mindbridge.data.network.model.ResetPasswordRequest
import com.example.mindbridge.data.network.model.SignupRequest
import com.example.mindbridge.data.network.model.SignupResponse
import com.google.gson.Gson
import com.google.gson.JsonObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/**
 * Repository responsible for user Authentication operations backed strictly by the real PHP backend API.
 */
class AuthRepository(
    private val apiService: ApiService = ApiClient.apiService
) {

    suspend fun signup(
        name: String,
        email: String,
        password: String,
        role: String = "patient"
    ): Result<SignupResponse> {
        return withContext(Dispatchers.IO) {
            try {
                val cleanName = name.trim()
                val cleanEmail = email.trim()
                val cleanRole = role.trim().lowercase()

                val request = SignupRequest(
                    name = cleanName,
                    fullName = cleanName,
                    email = cleanEmail,
                    password = password,
                    role = cleanRole
                )
                val response = apiService.signup(request)

                if (response.isSuccessful && response.body() != null) {
                    val body = response.body()!!
                    if (body.success) {
                        val token = body.token ?: ""
                        val expiresAt = body.tokenExpires
                        val user = body.user
                        val assignedRole = user?.role ?: cleanRole

                        if (token.isNotBlank()) {
                            MindBridgePrefs.saveAuthToken(token, expiresAt)
                        }

                        if (user != null) {
                            MindBridgePrefs.saveUser(user.id, user.name, user.email)
                            MindBridgePrefs.saveUserRole(assignedRole)
                            UserSessionManager.saveUserSession(
                                userId = user.id,
                                fullName = user.name,
                                email = user.email,
                                token = token,
                                role = assignedRole,
                                tokenExpires = expiresAt
                            )
                        }

                        // Synchronize with local multi-account switcher with actual user ID and role
                        try {
                            AuthAccountRepository.registerAccount(
                                name = cleanName,
                                email = cleanEmail,
                                password = password,
                                userId = user?.id ?: -1,
                                role = assignedRole,
                                token = token,
                                tokenExpires = expiresAt ?: ""
                            )
                        } catch (_: Throwable) {}

                        Result.success(body)
                    } else {
                        Result.failure(Exception(body.message ?: "Account creation failed"))
                    }
                } else {
                    val errorMsg = parseErrorMessage(response.errorBody()?.string())
                    Result.failure(Exception(errorMsg))
                }
            } catch (e: Exception) {
                Log.e("AuthRepository", "Signup error: ${e.message}", e)
                val friendlyMessage = when (e) {
                    is SocketTimeoutException -> "Server connection timed out. Ensure Apache is running in XAMPP."
                    is ConnectException -> "Cannot reach backend. Connect USB and run 'start_backend.bat' (adb reverse tcp:80 tcp:80)."
                    is UnknownHostException -> "Unable to resolve server address. Check your network configuration."
                    else -> e.localizedMessage ?: "Unable to connect to backend server"
                }
                Result.failure(Exception(friendlyMessage))
            }
        }
    }

    suspend fun login(email: String, password: String): Result<LoginResponse> {
        return withContext(Dispatchers.IO) {
            try {
                val cleanEmail = email.trim()
                val request = LoginRequest(email = cleanEmail, password = password.trim())
                val response = apiService.login(request)

                if (response.isSuccessful && response.body() != null) {
                    val body = response.body()!!
                    if (body.success) {
                        val token = body.token ?: ""
                        val expiresAt = body.tokenExpires
                        val user = body.user
                        val assignedRole = user?.role ?: "patient"

                        if (token.isNotBlank()) {
                            MindBridgePrefs.saveAuthToken(token, expiresAt)
                        }

                        if (user != null) {
                            MindBridgePrefs.saveUser(user.id, user.name, user.email)
                            MindBridgePrefs.saveUserRole(assignedRole)
                            UserSessionManager.saveUserSession(
                                userId = user.id,
                                fullName = user.name,
                                email = user.email,
                                token = token,
                                role = assignedRole,
                                tokenExpires = expiresAt
                            )
                        }

                        // Synchronize with local multi-account switcher with actual user ID and role
                        try {
                            AuthAccountRepository.registerAccount(
                                name = user?.name ?: "",
                                email = user?.email ?: cleanEmail,
                                password = password,
                                userId = user?.id ?: -1,
                                role = assignedRole,
                                token = token,
                                tokenExpires = expiresAt ?: ""
                            )
                        } catch (_: Throwable) {}

                        // Ensure device push token is immediately registered/reassigned to this account
                        try {
                            NotificationRepository.registerCurrentDeviceToken()
                        } catch (_: Throwable) {}

                        Result.success(body)
                    } else {
                        Result.failure(Exception(body.message ?: "Invalid email or password"))
                    }
                } else {
                    val errorMsg = parseErrorMessage(response.errorBody()?.string())
                    Result.failure(Exception(errorMsg))
                }
            } catch (e: Exception) {
                Log.e("AuthRepository", "Login error: ${e.message}", e)
                val friendlyMessage = when (e) {
                    is SocketTimeoutException -> "Server connection timed out. Ensure Apache is running in XAMPP."
                    is ConnectException -> "Cannot reach backend. Connect USB and run 'start_backend.bat' (adb reverse tcp:80 tcp:80)."
                    is UnknownHostException -> "Unable to resolve server address. Check your network configuration."
                    else -> e.localizedMessage ?: "Unable to connect to backend server"
                }
                Result.failure(Exception(friendlyMessage))
            }
        }
    }

    suspend fun forgotPassword(email: String): Result<ForgotPasswordResponse> {
        return withContext(Dispatchers.IO) {
            try {
                val request = ForgotPasswordRequest(email = email.trim())
                val response = apiService.forgotPassword(request)
                if (response.isSuccessful && response.body() != null) {
                    Result.success(response.body()!!)
                } else {
                    val errorMsg = parseErrorMessage(response.errorBody()?.string())
                    Result.failure(Exception(errorMsg))
                }
            } catch (e: Exception) {
                Log.e("AuthRepository", "ForgotPassword error: ${e.message}", e)
                Result.failure(Exception(e.localizedMessage ?: "Unable to connect to server"))
            }
        }
    }

    suspend fun resetPassword(token: String, newPassword: String): Result<ApiResponse> {
        return withContext(Dispatchers.IO) {
            try {
                val request = ResetPasswordRequest(token = token.trim(), newPassword = newPassword)
                val response = apiService.resetPassword(request)
                if (response.isSuccessful && response.body() != null) {
                    Result.success(response.body()!!)
                } else {
                    val errorMsg = parseErrorMessage(response.errorBody()?.string())
                    Result.failure(Exception(errorMsg))
                }
            } catch (e: Exception) {
                Log.e("AuthRepository", "ResetPassword error: ${e.message}", e)
                Result.failure(Exception(e.localizedMessage ?: "Unable to connect to server"))
            }
        }
    }

    private fun parseErrorMessage(errorJson: String?): String {
        if (errorJson.isNullOrBlank()) return "Unable to connect to server"
        return try {
            val jsonObject = Gson().fromJson(errorJson, JsonObject::class.java)
            if (jsonObject != null && jsonObject.has("message")) {
                jsonObject.get("message").asString
            } else {
                "Unable to connect to server"
            }
        } catch (_: Exception) {
            "Unable to connect to server"
        }
    }
}
