package com.example.mindbridge.data.network.model

import com.google.gson.annotations.SerializedName

data class HelpfulInfoResponse(
    val success: Boolean,
    val info: HelpfulInfoDto? = null
)

data class HelpfulInfoDto(
    val pleaseCallMe: String = "",
    val caregiverContact: String = "",
    val phoneNumber: String = "",
    val communicationStyle: String = "",
    val importantNotes: String = "",
    val noticeText: String = "",
    val updatedByRole: String? = null
)

data class SaveHelpfulInfoRequest(
    val pleaseCallMe: String? = null,
    val caregiverContact: String? = null,
    val phoneNumber: String? = null,
    val communicationStyle: String? = null,
    val importantNotes: String? = null,
    @SerializedName("patient_id") val patientId: Int? = null,
    val updatedByRole: String? = null
)

