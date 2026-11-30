package com.example.mindbridge.data.network.model

import com.google.gson.annotations.SerializedName

data class PlacesResponse(
    val success: Boolean,
    val subtitle: String? = null,
    val places: List<PlaceDto> = emptyList()
)

data class PlaceDto(
    val id: String,
    val title: String,
    val description: String,
    val address: String? = null,
    val iconEmoji: String? = "🏡"
)

data class AddPlaceRequest(
    val title: String,
    val description: String,
    val address: String? = null,
    val iconEmoji: String? = "🏡",
    @SerializedName("patient_id") val patientId: Int? = null
)

data class DeletePlaceRequest(
    val id: String,
    @SerializedName("patient_id") val patientId: Int? = null
)

