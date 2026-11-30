package com.example.mindbridge.data.network.model

import com.google.gson.annotations.SerializedName

data class ImportantPeopleResponse(
    val success: Boolean,
    val people: List<ImportantPersonDto> = emptyList()
)

data class ImportantPersonDto(
    val id: String,
    val name: String,
    val relationship: String,
    val notes: String = "",
    val phoneNumber: String? = null,
    val email: String? = null
)

data class AddPersonRequest(
    val name: String,
    val relationship: String = "Family",
    val notes: String = "",
    val phoneNumber: String? = null,
    @SerializedName("patient_id") val patientId: Int? = null
)

data class EditPersonRequest(
    val id: String,
    val name: String,
    val relationship: String,
    val notes: String = "",
    val phoneNumber: String? = null,
    @SerializedName("patient_id") val patientId: Int? = null
)

data class DeletePersonRequest(
    val id: String,
    @SerializedName("patient_id") val patientId: Int? = null
)

