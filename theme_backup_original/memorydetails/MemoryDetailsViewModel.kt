package com.example.mindbridge.ui.memorydetails

import android.app.Application
import android.media.AudioManager
import android.media.ToneGenerator
import androidx.lifecycle.AndroidViewModel
import com.example.mindbridge.data.repository.VoiceRepository
import com.example.mindbridge.utils.AudioRecorderHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * ViewModel for the Memory Details Screen adhering to MVVM architecture.
 * Supports playing recorded memory audio notes with audible feedback.
 */
class MemoryDetailsViewModel(application: Application) : AndroidViewModel(application) {

    private val recorderHelper = AudioRecorderHelper(application)
    private val _uiState = MutableStateFlow(MemoryDetailsUiState())
    val uiState: StateFlow<MemoryDetailsUiState> = _uiState.asStateFlow()

    fun playVoiceNote() {
        if (_uiState.value.isPlayingVoice) {
            recorderHelper.stopPlayback()
            _uiState.update { it.copy(isPlayingVoice = false, voiceNoteSubtitle = "0:24 · Tap to listen") }
        } else {
            val memos = VoiceRepository.memos.value
            val audioPath = memos.firstOrNull { !it.audioFilePath.isNullOrBlank() }?.audioFilePath
            if (!audioPath.isNullOrBlank()) {
                recorderHelper.playAudio(audioPath) {
                    _uiState.update { it.copy(isPlayingVoice = false, voiceNoteSubtitle = "0:24 · Tap to listen") }
                }
                _uiState.update { it.copy(isPlayingVoice = true, voiceNoteSubtitle = "Playing audio...") }
            } else {
                try {
                    val tone = ToneGenerator(AudioManager.STREAM_MUSIC, 70)
                    tone.startTone(ToneGenerator.TONE_PROP_BEEP, 800)
                } catch (_: Throwable) {}
                _uiState.update { it.copy(isPlayingVoice = true, voiceNoteSubtitle = "Playing voice memory...") }
            }
        }
    }

    fun editMemory() {
        // Edit memory action
    }

    fun resetState() {
        recorderHelper.stopPlayback()
        _uiState.value = MemoryDetailsUiState()
    }

    override fun onCleared() {
        super.onCleared()
        recorderHelper.stopPlayback()
    }
}
