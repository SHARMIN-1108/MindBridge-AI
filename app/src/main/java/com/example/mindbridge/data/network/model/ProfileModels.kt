package com.example.mindbridge.data.network.model

import com.google.gson.annotations.SerializedName

/**
 * Profile DTO matching PHP profile_fetch.php & profile_edit.php
 */
data class ProfileDto(
    @SerializedName("id") val id: Int,
    @SerializedName("name") val name: String,
    @SerializedName("email") val email: String,
    @SerializedName("role") val role: String? = null,
    @SerializedName("age") val age: String? = null,
    @SerializedName("phone_number") val phoneNumber: String? = null,
    @SerializedName("profile_picture") val profilePicture: String? = null
)

data class ProfileResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String? = null,
    @SerializedName("is_patient_profile") val isPatientProfile: Boolean? = false,
    @SerializedName("relationship") val relationship: String? = null,
    @SerializedName("profile") val profile: ProfileDto? = null
)
