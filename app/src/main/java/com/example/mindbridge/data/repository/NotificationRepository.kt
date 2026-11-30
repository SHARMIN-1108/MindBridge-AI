package com.example.mindbridge.data.repository

import android.content.Context
import android.os.Build
import android.util.Log
import com.example.mindbridge.data.local.MindBridgePrefs
import com.example.mindbridge.data.network.ApiClient
import com.example.mindbridge.data.network.ApiService
import com.example.mindbridge.data.network.model.*
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/**
 * Repository managing FCM push notification registration, notification history retrieval,
 * and read/delete state with the PHP backend.
 */
object NotificationRepository {

    private val apiService: ApiService
        get() = ApiClient.apiService

    suspend fun registerCurrentDeviceToken(context: Context? = null): Result<Boolean> {
        return withContext(Dispatchers.IO) {
            try {
                if (!MindBridgePrefs.isLoggedIn()) {
                    return@withContext Result.success(false)
                }

                var token = MindBridgePrefs.getFcmToken()
                if (token.isNullOrBlank()) {
                    try {
                        token = FirebaseMessaging.getInstance().token.await()
                        if (!token.isNullOrBlank()) {
                            MindBridgePrefs.saveFcmToken(token)
                        }
                    } catch (e: Exception) {
                        Log.w("NotificationRepository", "Failed to retrieve FCM token: ${e.message}")
                    }
                }

                if (token.isNullOrBlank()) {
                    return@withContext Result.failure(Exception("FCM token not available"))
                }

                val deviceName = "${Build.MANUFACTURER} ${Build.MODEL}".trim()
                val request = RegisterTokenRequest(
                    fcmToken = token,
                    deviceType = "android",
                    deviceName = deviceName
                )

                val response = apiService.registerDeviceToken(request)
                if (response.isSuccessful && response.body()?.success == true) {
                    Log.i("NotificationRepository", "FCM token registered successfully on backend")
                    Result.success(true)
                } else {
                    val msg = response.body()?.message ?: "Failed to register FCM token"
                    Log.w("NotificationRepository", "Register token response error: $msg")
                    Result.failure(Exception(msg))
                }
            } catch (e: Exception) {
                Log.e("NotificationRepository", "Register token exception: ${e.message}", e)
                Result.failure(e)
            }
        }
    }

    suspend fun unregisterCurrentDeviceToken(): Result<Boolean> {
        return withContext(Dispatchers.IO) {
            try {
                val token = MindBridgePrefs.getFcmToken()
                if (token.isNullOrBlank()) {
                    return@withContext Result.success(true)
                }

                val request = UnregisterTokenRequest(fcmToken = token)
                val response = apiService.unregisterDeviceToken(request)
                if (response.isSuccessful && response.body()?.success == true) {
                    Log.i("NotificationRepository", "FCM token deactivated on backend")
                    Result.success(true)
                } else {
                    Result.success(true) // Non-fatal on logout
                }
            } catch (e: Exception) {
                Log.w("NotificationRepository", "Unregister token error (ignoring): ${e.message}")
                Result.success(true)
            }
        }
    }

    suspend fun getNotifications(): Result<GetNotificationsResponse> {
        return withContext(Dispatchers.IO) {
            try {
                val response = apiService.getNotifications()
                if (response.isSuccessful && response.body() != null) {
                    Result.success(response.body()!!)
                } else {
                    val errorMsg = response.errorBody()?.string() ?: "Failed to fetch notifications"
                    Result.failure(Exception(errorMsg))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    suspend fun getDueAlarms(): Result<GetNotificationsResponse> {
        return withContext(Dispatchers.IO) {
            try {
                val response = apiService.getDueAlarms()
                if (response.isSuccessful && response.body() != null) {
                    Result.success(response.body()!!)
                } else {
                    val errorMsg = response.errorBody()?.string() ?: "Failed to fetch due alarms"
                    Result.failure(Exception(errorMsg))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    suspend fun markAsRead(notificationId: Int? = null, markAll: Boolean = false): Result<Boolean> {
        return withContext(Dispatchers.IO) {
            try {
                val request = MarkReadRequest(id = notificationId, markAll = markAll)
                val response = apiService.markNotificationRead(request)
                if (response.isSuccessful && response.body()?.success == true) {
                    Result.success(true)
                } else {
                    Result.failure(Exception(response.body()?.message ?: "Failed to mark as read"))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    suspend fun deleteNotification(notificationId: Int): Result<Boolean> {
        return withContext(Dispatchers.IO) {
            try {
                val request = DeleteNotificationRequest(id = notificationId)
                val response = apiService.deleteNotification(request)
                if (response.isSuccessful && response.body()?.success == true) {
                    Result.success(true)
                } else {
                    Result.failure(Exception(response.body()?.message ?: "Failed to delete notification"))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }
}

