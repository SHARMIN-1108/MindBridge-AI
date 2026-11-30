package com.example.mindbridge.ui.helpfulinformation

import com.example.mindbridge.data.local.MindBridgePrefs

/**
 * UI State for the Helpful Information Screen adhering to MVVM architecture.
 */
data class HelpfulInformationUiState(
    val pleaseCallMe: String = MindBridgePrefs.getUserName().ifBlank { "" },
    val caregiverContact: String = "",
    val phoneNumber: String = "",
    val communicationStyle: String = "",
    val importantNotes: String = "",
    val noticeText: String = "Sharing is controlled by you or an authorized caregiver. Review the information before choosing to share it.",
    val showEditDialog: Boolean = false,
    val editPleaseCallMe: String = "",
    val editCaregiverContact: String = "",
    val editPhoneNumber: String = "",
    val editCommunicationStyle: String = "",
    val editImportantNotes: String = "",
    val isSaving: Boolean = false,
    val selectedTab: Int = 3
)
