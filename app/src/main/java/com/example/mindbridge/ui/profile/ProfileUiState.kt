package com.example.mindbridge.ui.profile

import com.example.mindbridge.data.local.MindBridgePrefs

/**
 * UI State for the Profile Screen adhering to MVVM architecture.
 */
data class ProfileUiState(
    val fullName: String = "",
    val profileName: String = "",
    val preferredName: String = "",
    val email: String = "",
    val phoneNumber: String = "",
    val age: String = "",
    val userRole: String = "",
    val isCaregiverAccount: Boolean = false,
    val assignedPatientName: String = "",
    val assignedPatientRelationship: String = "",
    val textSizePreference: String = MindBridgePrefs.getTextSizePreference(),
    val soundPreference: String = MindBridgePrefs.getSoundPreference(),
    val profilePicture: String? = null,
    val isEditingProfile: Boolean = false,
    val selectedTab: Int = 3,
    val navigateToSettings: Boolean = false,
    val showTextSizeDialog: Boolean = false,
    val showSoundDialog: Boolean = false,
    val isLoading: Boolean = false,
    val isSavingName: Boolean = false,
    val isSavingAge: Boolean = false,
    val nameSavedMessage: String? = null,
    val ageSavedMessage: String? = null,
    val successMessage: String? = null,
    val errorMessage: String? = null,
    val isPatientProfile: Boolean = false,
    val patientId: Int? = null,
    val relationshipTitle: String? = null,
    val screenTitle: String = "My Profile"
)
