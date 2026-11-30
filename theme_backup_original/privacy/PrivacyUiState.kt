package com.example.mindbridge.ui.privacy

import com.example.mindbridge.data.local.UserSessionManager

data class FixedAccessItem(
    val title: String,
    val description: String,
    val iconEmoji: String
)

/**
 * UI State for Privacy and Sharing Screen adhering to MVVM architecture.
 */
data class PrivacyUiState(
    val headerTitle: String = "Your choices, clearly explained",
    val subtitle: String = "Privacy preferences for ${UserSessionManager.currentUserFullName}. Review choices before making changes.",
    val caregiverName: String = "No connected caregiver",
    val caregiverRelationship: String = "",
    val caregiverStatus: String = "No connection",
    val isApproved: Boolean = false,
    val summary: String = "Your appointed care partner helps support your daily routines, reminders, and wellness. Private AI conversations remain strictly private to you.",
    val fixedAccessItems: List<FixedAccessItem> = listOf(
        FixedAccessItem("Daily Routines & Schedules", "Helps keep your day on track with familiar routines.", "📅"),
        FixedAccessItem("Reminders & Medications", "Ensures key appointments and medications are remembered.", "⏰"),
        FixedAccessItem("Family Album & Memories", "Allows viewing and contributing photos and special moments.", "🖼️"),
        FixedAccessItem("Safe Places & Contacts", "Keeps trusted places and family emergency contacts accessible.", "🏡"),
        FixedAccessItem("Daily Mood & Activity Progress", "Monitors daily wellness check-ins and activity progress.", "✨"),
        FixedAccessItem("AI Companion Conversations", "Strictly private. Caregivers cannot access your AI chats.", "🔒")
    ),
    val showDisconnectConfirmation: Boolean = false,
    val showPermissionsDialog: Boolean = false,
    val permissionsDialogText: String = "",
    val selectedAccessItem: FixedAccessItem? = null,
    val selectedTab: Int = 3
)
