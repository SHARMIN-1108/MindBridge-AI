package com.example.mindbridge.ui.memorydetails

/**
 * UI State for the Memory Details Screen adhering to MVVM architecture.
 */
data class MemoryDetailsUiState(
    val title: String = "Family Picnic",
    val date: String = "18 May 2026",
    val subtitle: String = "Time together in the garden.",
    val description: String = "We shared tea and sandwiches in the sunshine and gathered flowers for the table.",
    val associatedPeople: String = "With Family and Loved Ones",
    val voiceNoteTitle: String = "Family voice note",
    val voiceNoteSubtitle: String = "0:24 · Tap to listen",
    val isPlayingVoice: Boolean = false,
    val selectedTab: Int = 1
)
