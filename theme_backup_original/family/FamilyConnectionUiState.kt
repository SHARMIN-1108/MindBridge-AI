package com.example.mindbridge.ui.family

import com.example.mindbridge.data.local.UserAccountDataStore
import com.example.mindbridge.data.network.model.CaregiverConnectionDto

data class FamilyMemberItem(
    val id: String,
    val name: String,
    val relation: String,
    val status: String,
    val sharePhotos: Boolean,
    val shareReminders: Boolean
)

/**
 * UI State for the Family Connection Screen adhering to MVVM architecture.
 * Supports universal role-based workflows for both Patients and Caregivers.
 */
data class FamilyConnectionUiState(
    val isCaregiverRole: Boolean = false,
    val familyMembers: List<FamilyMemberItem> = UserAccountDataStore.getFamilyMembers(),
    val rawConnections: List<CaregiverConnectionDto> = emptyList(),
    val approvedConnections: List<CaregiverConnectionDto> = emptyList(),
    val pendingConnections: List<CaregiverConnectionDto> = emptyList(),
    val otherConnections: List<CaregiverConnectionDto> = emptyList(),
    val activePatientId: Int? = null,
    val showConnectDialog: Boolean = false,
    val targetEmailInput: String = "",
    val relationshipInput: String = "Family Caregiver",
    val statusMessage: String? = null,
    val isStatusSuccess: Boolean = true,
    val isLoading: Boolean = false,
    val selectedTab: Int = 3
)
