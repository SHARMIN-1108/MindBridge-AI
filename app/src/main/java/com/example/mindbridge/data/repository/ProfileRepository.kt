package com.example.mindbridge.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.example.mindbridge.data.local.MindBridgePrefs
import com.example.mindbridge.data.network.ApiClient
import com.example.mindbridge.data.network.ApiService
import com.example.mindbridge.data.network.model.ProfileDto
import com.google.gson.Gson
import com.google.gson.JsonObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.ByteArrayOutputStream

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

    suspend fun uploadProfilePhoto(
        context: Context,
        imageUriString: String,
        name: String? = null
    ): Result<ProfileDto> = withContext(Dispatchers.IO) {
        try {
            val token = MindBridgePrefs.getAuthToken()
            if (token.isNullOrBlank()) {
                return@withContext Result.failure(Exception("No authentication token found. Please log in again."))
            }
            val uri = Uri.parse(imageUriString)
            val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return@withContext Result.failure(Exception("Unable to read selected image"))

            // Compress/resize large camera photos to stay well under PHP's 5 MB limit
            val uploadBytes = try {
                val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size)
                if (decoded != null) {
                    val maxDim = 1024
                    val scaled = if (decoded.width > maxDim || decoded.height > maxDim) {
                        val ratio = minOf(maxDim.toFloat() / decoded.width, maxDim.toFloat() / decoded.height)
                        Bitmap.createScaledBitmap(
                            decoded,
                            (decoded.width * ratio).toInt().coerceAtLeast(1),
                            (decoded.height * ratio).toInt().coerceAtLeast(1),
                            true
                        )
                    } else {
                        decoded
                    }
                    ByteArrayOutputStream().use { baos ->
                        scaled.compress(Bitmap.CompressFormat.JPEG, 85, baos)
                        baos.toByteArray()
                    }
                } else rawBytes
            } catch (_: Throwable) {
                rawBytes
            }

            val imageReqBody = uploadBytes.toRequestBody("image/jpeg".toMediaTypeOrNull())
            val imagePart = MultipartBody.Part.createFormData("profile_image", "profile.jpg", imageReqBody)
            val nameBody = name?.trim()?.takeIf { it.isNotEmpty() }
                ?.toRequestBody("text/plain".toMediaTypeOrNull())

            val response = apiService.updateProfileWithPhoto(
                name = nameBody,
                profileImage = imagePart,
                authHeader = "Bearer $token"
            )
            if (response.isSuccessful && response.body() != null) {
                val body = response.body()!!
                if (body.success && body.profile != null) {
                    Result.success(body.profile)
                } else {
                    Result.failure(Exception(body.message ?: "Failed to upload profile photo"))
                }
            } else {
                val msg = parseErrorMessage(response.errorBody()?.string())
                Result.failure(Exception(msg))
            }
        } catch (e: Exception) {
            android.util.Log.e("ProfileRepository", "uploadProfilePhoto error: ${e.message}", e)
            Result.failure(Exception("Unable to upload photo: ${e.localizedMessage ?: "Network error"}"))
        }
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
