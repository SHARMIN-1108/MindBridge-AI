package com.example.mindbridge.ui.voice

import com.example.mindbridge.data.local.UserAccountDataStore

data class VoiceMemoItem(
    val id: String,
    val title: String,
    val duration: String,
    val date: String,
    val isPlaying: Boolean = false,
    val audioFilePath: String? = null
)

/**
 * UI State for the Voice Memories Screen adhering to MVVM architecture.
 */
data class VoiceUiState(
    val subtitle: String = "Familiar voices and cherished stories.",
    val isRecording: Boolean = false,
    val recordingDuration: String = "0:00",
    val voiceMemos: List<VoiceMemoItem> = UserAccountDataStore.getVoiceMemos(),
    val selectedTab: Int = 1
)
