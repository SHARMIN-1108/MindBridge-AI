package com.example.mindbridge.data.network.model

import com.google.gson.annotations.SerializedName

data class SupportInfoResponse(
    val success: Boolean,
    val headerTitle: String? = null,
    val subtitle: String? = null,
    val emergencyContact: EmergencyContactDto? = null,
    val noticeTitle: String? = null,
    val noticeText: String? = null
)

data class EmergencyContactDto(
    val name: String = "",
    val phone: String = "",
    val note: String = ""
)

data class TriggerEmergencyRequest(
    @SerializedName("patient_id") val patientId: Int? = null,
    @SerializedName("message") val message: String? = null
)

data class TriggerEmergencyResponse(
    val success: Boolean,
    val message: String? = null,
    @SerializedName("patient_notification_id") val patientNotificationId: Int? = null,
    @SerializedName("caregivers_notified") val caregiversNotified: Int = 0
)
