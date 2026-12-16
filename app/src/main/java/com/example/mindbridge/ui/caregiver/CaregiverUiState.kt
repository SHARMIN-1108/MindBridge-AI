package com.example.mindbridge.ui.caregiver

import com.example.mindbridge.data.local.MindBridgePrefs
import com.example.mindbridge.data.local.UserSessionManager
import com.example.mindbridge.data.network.model.CaregiverAppointmentItem
import com.example.mindbridge.data.network.model.CaregiverMedicationItem
import com.example.mindbridge.data.network.model.CaregiverMetricsDto
import com.example.mindbridge.data.network.model.CaregiverPatientDto

data class CaregiverContact(
    val id: String,
    val name: String,
    val relation: String,
    val phoneNumber: String
)

/**
 * UI State for the Caregiver Overview Screen adhering to MVVM architecture.
 */
data class CaregiverUiState(
    val memberName: String = MindBridgePrefs.getActivePatientName() ?: "Patient",
    val memberRole: String = MindBridgePrefs.getActivePatientRole() ?: "Patient",
    val caregiverName: String = UserSessionManager.currentUserFullName,
    val caregiverRole: String = "Caregiver",
    val footerText: String = "Summary of app activity for family care.",
    val isLoading: Boolean = false,
    val hasApprovedPatient: Boolean = true,
    val activePatientId: Int? = null,
    val approvedPatients: List<CaregiverPatientDto> = emptyList(),
    val metrics: CaregiverMetricsDto? = null,
    val recentMoments: List<String> = emptyList(),
    val upcomingItems: List<String> = emptyList(),
    val medications: List<CaregiverMedicationItem> = emptyList(),
    val appointments: List<CaregiverAppointmentItem> = emptyList(),
    val contacts: List<CaregiverContact> = emptyList(),
    val showContactDialog: Boolean = false,
    val showAddContactDialog: Boolean = false,
    val showPatientSelectDialog: Boolean = false,
    val showMedicationDialog: Boolean = false,
    val showAddMedicationDialog: Boolean = false,
    val showAppointmentDialog: Boolean = false,
    val newContactName: String = "",
    val newContactRelation: String = "Family Caregiver",
    val newContactPhone: String = "",
    val newMedicineName: String = "",
    val newDosage: String = "",
    val newMedicineTime: String = "08:00 AM",
    val newFrequency: String = "Once a Day",
    val newInstructions: String = "",
    val medicationSaveError: String? = null,
    val isSavingMedication: Boolean = false,
    val medicationToDelete: CaregiverMedicationItem? = null,
    val selectedTab: Int = 0,
    val navigateToSupport: Boolean = false,
    val navigateToMemories: Boolean = false,
    val navigateToReminders: Boolean = false,
    val navigateToSchedule: Boolean = false,
    val cognitiveGamesPlayed: Int = 0,
    val cognitiveTotalScore: Int = 0,
    val cognitiveHighestLevel: Int = 1,
    val cognitiveLastActivityDate: String? = null,
    val cognitiveSummaryText: String = "",
    val cognitiveProgressFraction: Float = 0f,
    val hasCognitiveActivity: Boolean = false
)
