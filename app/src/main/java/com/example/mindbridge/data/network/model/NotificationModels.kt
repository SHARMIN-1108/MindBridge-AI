package com.example.mindbridge.data.network.model

import com.google.gson.annotations.SerializedName

data class RegisterTokenRequest(
    @SerializedName("fcm_token")
    val fcmToken: String,
    @SerializedName("device_type")
    val deviceType: String = "android",
    @SerializedName("device_name")
    val deviceName: String? = null
)

data class UnregisterTokenRequest(
    @SerializedName("fcm_token")
    val fcmToken: String
)

data class NotificationItem(
    @SerializedName("id")
    val id: Int,
    @SerializedName("user_id")
    val userId: Int,
    @SerializedName("title")
    val title: String,
    @SerializedName("message")
    val message: String,
    @SerializedName("type")
    val type: String,
    @SerializedName("reference_id")
    val referenceId: Int? = null,
    @SerializedName("reference_type")
    val referenceType: String? = null,
    @SerializedName("scheduled_at")
    val scheduledAt: String? = null,
    @SerializedName("is_read")
    val isRead: Boolean = false,
    @SerializedName("created_at")
    val createdAt: String
)

data class GetNotificationsResponse(
    @SerializedName("success")
    val success: Boolean,
    @SerializedName("message")
    val message: String? = null,
    @SerializedName("unread_count")
    val unreadCount: Int = 0,
    @SerializedName("notifications")
    val notifications: List<NotificationItem> = emptyList()
)

data class MarkReadRequest(
    @SerializedName("id")
    val id: Int? = null,
    @SerializedName("mark_all")
    val markAll: Boolean = false
)

data class DeleteNotificationRequest(
    @SerializedName("id")
    val id: Int
)

