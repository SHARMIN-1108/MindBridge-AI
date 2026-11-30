package com.example.mindbridge.ui.voice

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.mindbridge.data.repository.VoiceRepository
import com.example.mindbridge.utils.AudioRecorderHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel for the Voice Memories Screen adhering to MVVM architecture.
 */
class VoiceViewModel(application: Application) : AndroidViewModel(application) {

    private val recorderHelper = AudioRecorderHelper(application)

    private val _uiState = MutableStateFlow(VoiceUiState(voiceMemos = VoiceRepository.memos.value))
    val uiState: StateFlow<VoiceUiState> = _uiState.asStateFlow()

    init {
        refreshMemos()
    }

    fun refreshMemos() {
        viewModelScope.launch {
            val list = VoiceRepository.getVoiceMemories()
            _uiState.update { it.copy(voiceMemos = list) }
        }
    }

    fun toggleRecording() {
        val isRec = _uiState.value.isRecording
        if (!isRec) {
            val started = recorderHelper.startRecording()
            if (started) {
                _uiState.update { it.copy(isRecording = true, recordingDuration = "Recording...") }
            }
        } else {
            val filePath = recorderHelper.stopRecording()
            viewModelScope.launch {
                VoiceRepository.addVoiceMemory(
                    title = "Voice Recording",
                    duration = "0:15",
                    date = "Today",
                    filePath = filePath
                )
                val list = VoiceRepository.getVoiceMemories()
                _uiState.update {
                    it.copy(
                        isRecording = false,
                        voiceMemos = list,
                        recordingDuration = "0:00"
                    )
                }
            }
        }
    }

    fun togglePlay(id: String) {
        val memo = _uiState.value.voiceMemos.find { it.id == id }
        if (memo != null) {
            if (memo.isPlaying) {
                recorderHelper.stopPlayback()
                _uiState.update { st ->
                    val updated = st.voiceMemos.map { if (it.id == id) it.copy(isPlaying = false) else it }
                    st.copy(voiceMemos = updated)
                }
            } else {
                if (!memo.audioFilePath.isNullOrBlank()) {
                    recorderHelper.playAudio(memo.audioFilePath) {
                        _uiState.update { st ->
                            val updated = st.voiceMemos.map { if (it.id == id) it.copy(isPlaying = false) else it }
                            st.copy(voiceMemos = updated)
                        }
                    }
                }
                _uiState.update { st ->
                    val updated = st.voiceMemos.map { if (it.id == id) it.copy(isPlaying = true) else it.copy(isPlaying = false) }
                    st.copy(voiceMemos = updated)
                }
            }
        }
    }

    fun deleteMemo(id: String) {
        recorderHelper.stopPlayback()
        viewModelScope.launch {
            VoiceRepository.deleteVoiceMemory(id)
            val list = VoiceRepository.getVoiceMemories()
            _uiState.update { it.copy(voiceMemos = list) }
        }
    }

    fun resetState() {
        recorderHelper.stopPlayback()
        VoiceRepository.resetState()
        refreshMemos()
    }
}
