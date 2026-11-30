package com.example.mindbridge.data.network.model

import com.google.gson.annotations.SerializedName

data class AlbumPhotosResponse(
    val success: Boolean,
    val subtitle: String? = null,
    val selectedCategory: String? = null,
    val selectedPersonName: String? = null,
    val photos: List<AlbumPhotoDto> = emptyList()
)

data class AlbumPhotoDto(
    val id: String,
    val title: String,
    val date: String,
    val emojiThumb: String? = "👥",
    val imageUrl: String? = null,
    val isSelected: Boolean = false,
    @SerializedName("uploaded_by") val uploadedBy: Int? = null
)

data class AddPhotoRequest(
    val title: String,
    val category: String? = null,
    val date: String? = null,
    val personName: String? = null,
    val imageUrl: String? = null,
    @SerializedName("patient_id") val patientId: Int? = null
)

data class DeletePhotoRequest(
    val id: String,
    @SerializedName("patient_id") val patientId: Int? = null
)

