package com.example.mindbridge.ui.support

data class EmergencyContact(
    val name: String = "",
    val phone: String = "",
    val note: String = ""
)

/**
 * UI State for the Emergency Support Screen adhering to MVVM architecture.
 */
data class SupportUiState(
    val headerTitle: String = "A helping hand, when you need one.",
    val subtitle: String = "Choose the kind of help you need. You don't have to manage everything alone.",
    val emergencyContact: EmergencyContact = EmergencyContact(),
    val noticeTitle: String = "Emergency Support",
    val noticeText: String = "Ensure trusted contacts are up to date. Direct dial connects to your designated contact or local services.",
    val selectedTab: Int = 0
)
