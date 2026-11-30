package com.example.mindbridge.data.network.model

import com.google.gson.annotations.SerializedName

data class ScheduleResponse(
    val success: Boolean,
    val dateText: String? = null,
    val subtitleText: String? = null,
    val items: List<ScheduleItemDto> = emptyList()
)

data class ScheduleItemDto(
    val id: String,
    val time: String,
    val title: String,
    val period: String, // MORNING, AFTERNOON, EVENING
    val isCompleted: Boolean,
    val subtitle: String? = null
)

data class AddScheduleRequest(
    val title: String,
    val time: String = "8:00 AM",
    val period: String = "MORNING",
    val subtitle: String? = null,
    @SerializedName("patient_id") val patientId: Int? = null
)

data class AddScheduleResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String? = null,
    @SerializedName("id") val id: String? = null
)

data class ToggleScheduleRequest(
    val id: String,
    @SerializedName("patient_id") val patientId: Int? = null
)

data class DeleteScheduleRequest(
    val id: String,
    @SerializedName("patient_id") val patientId: Int? = null
)

