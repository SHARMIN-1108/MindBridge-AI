package com.example.mindbridge.ui.addmemory

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * UI State for the Add a New Memory Screen adhering to MVVM architecture.
 */
data class AddMemoryUiState(
    val title: String = "",
    val date: String = SimpleDateFormat("d MMMM yyyy", Locale.getDefault()).format(Date()),
    val description: String = "",
    val associatedPeople: String = "",
    val mediaStatusText: String = "Tap 'Record Voice Note' to capture a voice memory with your microphone.",
    val selectedPhotoUri: String? = null,
    val isPhotoSaved: Boolean = false,
    val isRecording: Boolean = false,
    val recordedVoiceDuration: String? = null,
    val recordedAudioPath: String? = null,
    val isVoiceSaved: Boolean = false,
    val isPlayingVoice: Boolean = false,
    val isSavedSuccess: Boolean = false,
    val selectedTab: Int = 1,
    val errorMessage: String? = null
)
