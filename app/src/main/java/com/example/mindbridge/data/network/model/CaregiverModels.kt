package com.example.mindbridge.data.network.model

import com.google.gson.annotations.SerializedName

data class CaregiverPatientDto(
    @SerializedName("patientId") val patientId: Int,
    @SerializedName("patientName") val patientName: String,
    @SerializedName("patientEmail") val patientEmail: String,
    @SerializedName("relationship") val relationship: String? = null,
    @SerializedName("role") val role: String? = "Patient"
)

data class CaregiverMetricsDto(
    @SerializedName("routinesTotal") val routinesTotal: Int = 0,
    @SerializedName("routinesCompleted") val routinesCompleted: Int = 0,
    @SerializedName("routinesPending") val routinesPending: Int = 0,
    @SerializedName("routinesOverdue") val routinesOverdue: Int = 0,
    @SerializedName("remindersTotal") val remindersTotal: Int = 0,
    @SerializedName("remindersCompleted") val remindersCompleted: Int = 0,
    @SerializedName("remindersPending") val remindersPending: Int = 0,
    @SerializedName("remindersOverdue") val remindersOverdue: Int = 0,
    @SerializedName("medicationsCount") val medicationsCount: Int = 0,
    @SerializedName("medicationsTaken") val medicationsTaken: Int = 0,
    @SerializedName("medicationsMissed") val medicationsMissed: Int = 0,
    @SerializedName("appointmentsCount") val appointmentsCount: Int = 0,
    @SerializedName("appointmentsUpcoming") val appointmentsUpcoming: Int = 0,
    @SerializedName("appointmentsCompleted") val appointmentsCompleted: Int = 0,
    @SerializedName("checkinStatus") val checkinStatus: String? = null,
    @SerializedName("checkinTime") val checkinTime: String? = null
)

data class CaregiverOverviewResponse(
    val success: Boolean,
    val hasApprovedPatient: Boolean = false,
    @SerializedName(value = "patientId", alternate = ["activePatientId"]) val patientId: Int? = null,
    val approvedPatients: List<CaregiverPatientDto> = emptyList(),
    val overview: CaregiverOverviewDto? = null
)

data class CaregiverOverviewDto(
    val memberName: String,
    val memberRole: String,
    val footerText: String,
    val recentUpdates: String,
    val recentMoments: List<String>? = null,
    val metrics: CaregiverMetricsDto? = null
)

data class CaregiverMedicationsResponse(
    val success: Boolean,
    val patientId: Int? = null,
    val canEditPrescription: Boolean = false,
    val count: Int = 0,
    val medications: List<CaregiverMedicationItem> = emptyList()
)

data class CaregiverMedicationItem(
    @SerializedName(value = "id") val id: String = "",
    @SerializedName(value = "name", alternate = ["medicineName", "title"]) val name: String = "",
    val dosage: String? = null,
    @SerializedName(value = "instructions", alternate = ["notes"]) val instructions: String? = null,
    @SerializedName(value = "scheduleTime", alternate = ["time", "medicineTime"]) val scheduleTime: String? = null,
    @SerializedName(value = "status", alternate = ["doseStatus"]) val status: String = "Not Confirmed",
    val doseStatus: String? = null,
    @SerializedName(value = "lastTakenAt", alternate = ["takenAt"]) val lastTakenAt: String? = null,
    val isTakenToday: Boolean = false,
    val isOverdue: Boolean = false
)

data class CaregiverAppointmentsResponse(
    val success: Boolean,
    val patientId: Int? = null,
    val count: Int = 0,
    val appointments: List<CaregiverAppointmentItem> = emptyList()
)

data class CaregiverAppointmentItem(
    val id: String,
    val title: String,
    val description: String? = null,
    @SerializedName(value = "appointmentDate", alternate = ["date"]) val appointmentDate: String? = null,
    @SerializedName(value = "appointmentTime", alternate = ["time"]) val appointmentTime: String? = null,
    val timeOrDate: String? = null,
    val status: String? = null,
    val isCompleted: Boolean = false,
    val completedAt: String? = null
)

data class CaregiverConnectionsResponse(
    val success: Boolean,
    val connections: List<CaregiverConnectionDto> = emptyList()
)

data class CaregiverConnectionDto(
    val id: String,
    val caregiverId: Int? = null,
    val patientId: Int? = null,
    val name: String,
    val email: String,
    val relationship: String,
    val status: String,
    val isApproved: Boolean
)

data class RequestCaregiverLinkRequest(
    val patientEmail: String,
    val relationship: String = "Caregiver"
)

data class UpdateConnectionStatusRequest(
    @SerializedName("connectionId") val connectionId: String? = null,
    @SerializedName("caregiverId") val caregiverId: Int? = null,
    val status: String // Approved, Rejected, Revoked
)

data class PrivacySettingsResponse(
    val success: Boolean,
    val caregiverName: String,
    val relationship: String,
    val status: String,
    val isApproved: Boolean,
    val summary: String
)

data class AddMedicationRequest(
    val name: String,
    val dosage: String,
    val time: String,
    val frequency: String,
    val instructions: String? = null,
    val patientId: Int? = null
)

data class AddMedicationResponse(
    val success: Boolean,
    val message: String? = null,
    val id: String? = null,
    val medication: CaregiverMedicationItem? = null
)

data class DeleteMedicationRequest(
    @SerializedName(value = "id", alternate = ["medicationId", "medication_id"]) val id: String,
    @SerializedName(value = "patientId", alternate = ["patient_id"]) val patientId: Int? = null
)

data class RecordDoseRequest(
    val id: String,
    val action: String = "take",
    val patientId: Int? = null
)
