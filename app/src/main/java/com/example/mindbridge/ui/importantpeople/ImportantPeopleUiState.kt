package com.example.mindbridge.ui.importantpeople

data class PersonItem(
    val id: String,
    val name: String,
    val relationship: String,
    val notes: String,
    val phoneNumber: String? = null
)

/**
 * UI State for the Important People / People in My Life Screen adhering to MVVM architecture.
 */
data class ImportantPeopleUiState(
    val people: List<PersonItem> = emptyList(),
    val showConfirmation: Boolean = false,
    val confirmationName: String = "",
    val showAddDialog: Boolean = false,
    val newPersonName: String = "",
    val newPersonRelation: String = "Family",
    val newPersonNotes: String = "",
    val isSaving: Boolean = false,
    val selectedTab: Int = 1
)
