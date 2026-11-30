package com.example.mindbridge.data.network.model

import com.google.gson.annotations.SerializedName

data class MemoriesResponse(
    val success: Boolean,
    val subtitle: String? = null,
    val memories: List<MemoryDto> = emptyList()
)

data class MemoryDto(
    val id: String,
    val date: String,
    val title: String,
    val description: String,
    val duration: String? = null,
    val imageUrl: String? = null,
    val audioUrl: String? = null,
    @SerializedName("createdBy") val createdBy: Int? = null
)

data class MemoryDetailResponse(
    val success: Boolean,
    val memory: MemoryDetailDto? = null
)

data class MemoryDetailDto(
    val id: String,
    val title: String,
    val date: String,
    val subtitle: String? = null,
    val description: String,
    val associatedPeople: String? = null,
    val voiceNoteTitle: String? = null,
    val voiceNoteSubtitle: String? = null,
    val voiceDuration: String? = null,
    val imageUrl: String? = null,
    val audioUrl: String? = null,
    val createdBy: Int? = null
)

data class AddMemoryRequest(
    val title: String,
    val date: String? = null,
    val description: String,
    @SerializedName("associatedPeople") val associatedPeople: String? = null,
    val imageUrl: String? = null,
    val audioUrl: String? = null,
    val voiceDuration: String? = null,
    @SerializedName("patient_id") val patientId: Int? = null
)

data class DeleteMemoryRequest(
    val id: String,
    @SerializedName("patient_id") val patientId: Int? = null
)

