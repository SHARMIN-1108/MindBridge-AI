package com.example.mindbridge.data.repository

import com.example.mindbridge.data.local.MindBridgePrefs
import com.example.mindbridge.data.network.ApiClient
import com.example.mindbridge.data.network.ApiService
import com.example.mindbridge.data.network.model.ProfileDto
import com.google.gson.Gson
import com.google.gson.JsonObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Repository responsible for user Profile operations.
 * Reads the saved authentication token from MindBridgePrefs and sends it
 * in the request header as 'Authorization: Bearer <token>'.
 */
class ProfileRepository(
    private val apiService: ApiService = ApiClient.apiService
) {

    suspend fun fetchProfile(patientId: Int? = null): Result<ProfileDto> {
        return withContext(Dispatchers.IO) {
            try {
                // 1. Read the saved authentication token from MindBridgePrefs
                val token = MindBridgePrefs.getAuthToken()
                if (token.isNullOrBlank()) {
                    return@withContext Result.failure(
                        Exception("No authentication token found. Please log in again.")
                    )
                }

                // 2. Format token as 'Bearer <token>'
                val authHeader = "Bearer $token"

                // 3. Call the correct profile fetch PHP API endpoint (profile/profile_fetch.php)
                val response = apiService.fetchProfile(authHeader, patientId)

                // 4. Handle HTTP responses and missing/expired tokens safely
                if (response.isSuccessful && response.body() != null) {
                    val body = response.body()!!
                    if (body.success && body.profile != null) {
                        val currentUserId = MindBridgePrefs.getUserId()
                        // Only save to local user prefs if this is the authenticated user's own profile!
                        if (patientId == null || patientId <= 0 || patientId == currentUserId) {
                            MindBridgePrefs.saveUser(
                                body.profile.id,
                                body.profile.name,
                                body.profile.email
                            )
                        }
                        Result.success(body.profile)
                    } else {
                        Result.failure(Exception(body.message ?: "Failed to fetch profile"))
                    }
                } else {
                    if (response.code() == 403) {
                        Result.failure(Exception("Access denied: You do not have approved access to this patient."))
                    } else if (response.code() == 401) {
                        Result.failure(Exception("Session expired or invalid token. Please log in again."))
                    } else {
                        val msg = parseErrorMessage(response.errorBody()?.string())
                        Result.failure(Exception(msg))
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("ProfileRepository", "fetchProfile error: ${e.message}", e)
                Result.failure(Exception("Unable to load profile: ${e.localizedMessage ?: "Network error"}"))
            }
        }
    }

    suspend fun updateProfileDetails(
        name: String? = null,
        age: String? = null,
        patientId: Int? = null
    ): Result<ProfileDto> {
        return withContext(Dispatchers.IO) {
            try {
                val token = MindBridgePrefs.getAuthToken()
                if (token.isNullOrBlank()) {
                    return@withContext Result.failure(
                        Exception("No authentication token found. Please log in again.")
                    )
                }
                val authHeader = "Bearer $token"

                val response = apiService.updateProfile(
                    name = name,
                    age = age,
                    patientId = patientId,
                    authHeader = authHeader
                )
                if (response.isSuccessful && response.body() != null) {
                    val body = response.body()!!
                    if (body.success && body.profile != null) {
                        val currentUserId = MindBridgePrefs.getUserId()
                        if (patientId == null || patientId <= 0 || patientId == currentUserId) {
                            if (!name.isNullOrBlank()) {
                                MindBridgePrefs.saveUserName(name)
                            }
                            if (!age.isNullOrBlank()) {
                                MindBridgePrefs.saveUserAge(age)
                            }
                        } else if (!name.isNullOrBlank()) {
                            MindBridgePrefs.saveActivePatientName(name)
                        }
                        Result.success(body.profile)
                    } else {
                        Result.failure(Exception(body.message ?: "Failed to update profile"))
                    }
                } else {
                    if (response.code() == 401) {
                        Result.failure(Exception("Session expired or invalid token. Please log in again."))
                    } else {
                        val msg = parseErrorMessage(response.errorBody()?.string())
                        Result.failure(Exception(msg))
                    }
                }
            } catch (e: Exception) {
                Result.failure(Exception("Unable to update profile: ${e.localizedMessage ?: "Network error"}"))
            }
        }
    }

    suspend fun updateProfileName(name: String): Result<ProfileDto> {
        return updateProfileDetails(name = name)
    }

    private fun parseErrorMessage(errorJson: String?): String {
        if (errorJson.isNullOrBlank()) return "Network request failed"
        return try {
            val jsonObject = Gson().fromJson(errorJson, JsonObject::class.java)
            if (jsonObject.has("message")) jsonObject.get("message").asString else "An error occurred"
        } catch (_: Exception) {
            "An error occurred"
        }
    }
}
