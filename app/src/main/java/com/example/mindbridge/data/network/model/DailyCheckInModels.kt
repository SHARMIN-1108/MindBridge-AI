package com.example.mindbridge.data.network.model

import com.google.gson.annotations.SerializedName

data class DailyCheckInResponse(
    val success: Boolean,
    val hasCheckInToday: Boolean = false,
    val moods: List<MoodDto> = emptyList(),
    val selectedMoodId: String? = null,
    val noteText: String? = null
)

data class MoodDto(
    val id: String,
    val title: String,
    val icon: String
)

data class SaveCheckInRequest(
    val moodId: String,
    val note: String? = null,
    @SerializedName("patient_id") val patientId: Int? = null
)

