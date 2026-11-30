package com.example.mindbridge.data.network.model

import com.google.gson.annotations.SerializedName

data class VoiceMemoriesResponse(
    val success: Boolean,
    val subtitle: String? = null,
    val records: List<VoiceMemoryDto> = emptyList()
)

data class VoiceMemoryDto(
    val id: String,
    val title: String,
    val author: String,
    val date: String,
    val duration: String? = null,
    val audioUrl: String? = null,
    @SerializedName("createdBy") val createdBy: Int? = null
)

data class AddVoiceMemoryRequest(
    val title: String,
    val author: String? = null,
    val date: String? = null,
    val duration: String? = null,
    val audioUrl: String? = null,
    @SerializedName("patient_id") val patientId: Int? = null
)

data class DeleteVoiceMemoryRequest(
    val id: String,
    @SerializedName("patient_id") val patientId: Int? = null
)

