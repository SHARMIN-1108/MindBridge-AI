package com.example.mindbridge.ui.addmemory

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.mindbridge.data.local.UserAccountDataStore
import com.example.mindbridge.data.repository.AlbumRepository
import com.example.mindbridge.data.repository.MemoryRepository
import com.example.mindbridge.data.repository.VoiceRepository
import com.example.mindbridge.ui.album.AlbumCategory
import com.example.mindbridge.ui.voice.VoiceMemoItem
import com.example.mindbridge.utils.AudioRecorderHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel for the Add a New Memory Screen adhering to MVVM architecture.
 * Manages real audio recording and playback through the device microphone and speaker.
 */
class AddMemoryViewModel(application: Application) : AndroidViewModel(application) {

    private val recorderHelper = AudioRecorderHelper(application)

    private val _uiState = MutableStateFlow(AddMemoryUiState())
    val uiState: StateFlow<AddMemoryUiState> = _uiState.asStateFlow()

    fun onTitleChanged(title: String) {
        _uiState.update { it.copy(title = title) }
    }

    fun onDateChanged(date: String) {
        _uiState.update { it.copy(date = date) }
    }

    fun onDescriptionChanged(description: String) {
        _uiState.update { it.copy(description = description) }
    }

    fun onPeopleChanged(people: String) {
        _uiState.update { it.copy(associatedPeople = people) }
    }

    fun onPhotoSelected(uriString: String) {
        _uiState.update {
            it.copy(
                selectedPhotoUri = uriString,
                isPhotoSaved = false,
                mediaStatusText = "Photo selected from gallery. Tap 'Save Photo' to save it."
            )
        }
    }

    fun removePhoto() {
        _uiState.update {
            it.copy(
                selectedPhotoUri = null,
                isPhotoSaved = false,
                mediaStatusText = "Photo removed."
            )
        }
    }

    fun savePhoto() {
        val photoUri = _uiState.value.selectedPhotoUri ?: return
        val title = _uiState.value.title.ifBlank { "Memory Photo" }
        val date = _uiState.value.date
        val people = _uiState.value.associatedPeople.ifBlank { null }
        viewModelScope.launch {
            AlbumRepository.addPhoto(
                title = title,
                category = AlbumCategory.MY_FAMILY,
                date = date,
                personName = people,
                imageUrl = photoUri
            )
            _uiState.update {
                it.copy(
                    isPhotoSaved = true,
                    mediaStatusText = "Photo saved successfully to your Album!"
                )
            }
        }
    }

    fun startRecordingVoice() {
        recorderHelper.stopPlayback()
        val started = recorderHelper.startRecording()
        if (started) {
            _uiState.update {
                it.copy(
                    isRecording = true,
                    isPlayingVoice = false,
                    isVoiceSaved = false,
                    mediaStatusText = "Recording through microphone... Tap 'Stop Recording' when finished."
                )
            }
        } else {
            _uiState.update {
                it.copy(mediaStatusText = "Microphone access failed. Please allow recording permission.")
            }
        }
    }

    fun stopRecordingVoice() {
        val path = recorderHelper.stopRecording()
        if (!path.isNullOrBlank()) {
            _uiState.update {
                it.copy(
                    isRecording = false,
                    recordedAudioPath = path,
                    recordedVoiceDuration = "0:15",
                    isVoiceSaved = false,
                    mediaStatusText = "Voice note recorded! Tap 'Save Voice' to save it."
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    isRecording = false,
                    mediaStatusText = "Recording stopped. No audio captured."
                )
            }
        }
    }

    fun saveVoiceRecording() {
        val audioPath = _uiState.value.recordedAudioPath ?: return
        val title = _uiState.value.title.ifBlank { "Voice Memory" }
        val duration = _uiState.value.recordedVoiceDuration ?: "0:15"
        val date = _uiState.value.date
        viewModelScope.launch {
            VoiceRepository.addVoiceMemory(
                title = title,
                duration = duration,
                date = date,
                filePath = audioPath
            )
            _uiState.update {
                it.copy(
                    isVoiceSaved = true,
                    mediaStatusText = "Voice recording saved successfully to Voice Memos!"
                )
            }
        }
    }

    fun deleteVoiceRecording() {
        recorderHelper.stopPlayback()
        _uiState.update {
            it.copy(
                recordedAudioPath = null,
                recordedVoiceDuration = null,
                isPlayingVoice = false,
                isRecording = false,
                isVoiceSaved = false,
                mediaStatusText = "Voice recording deleted."
            )
        }
    }

    fun retakeVoiceRecording() {
        recorderHelper.stopPlayback()
        val started = recorderHelper.startRecording()
        if (started) {
            _uiState.update {
                it.copy(
                    recordedAudioPath = null,
                    recordedVoiceDuration = null,
                    isRecording = true,
                    isPlayingVoice = false,
                    isVoiceSaved = false,
                    mediaStatusText = "Recording new voice note... Tap 'Stop Recording' when finished."
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    recordedAudioPath = null,
                    recordedVoiceDuration = null,
                    isPlayingVoice = false,
                    isRecording = false,
                    isVoiceSaved = false,
                    mediaStatusText = "Microphone access failed. Please allow recording permission."
                )
            }
        }
    }

    fun togglePlayVoice() {
        val path = _uiState.value.recordedAudioPath
        if (path.isNullOrBlank()) return

        if (_uiState.value.isPlayingVoice) {
            recorderHelper.stopPlayback()
            _uiState.update { it.copy(isPlayingVoice = false) }
        } else {
            recorderHelper.playAudio(path) {
                _uiState.update { it.copy(isPlayingVoice = false) }
            }
            _uiState.update { it.copy(isPlayingVoice = true) }
        }
    }

    fun saveMemory() {
        val state = _uiState.value
        val title = state.title.ifBlank { "Special Memory" }
        recorderHelper.stopPlayback()

        viewModelScope.launch {
            val success = MemoryRepository.addMemory(
                title = title,
                date = state.date,
                description = state.description,
                people = state.associatedPeople.ifBlank { null },
                imageUrl = state.selectedPhotoUri,
                audioUrl = state.recordedAudioPath
            )
            if (success) {
                val audioPath = state.recordedAudioPath
                if (!audioPath.isNullOrBlank()) {
                    val duration = state.recordedVoiceDuration ?: "0:15"
                    VoiceRepository.addVoiceMemory(
                        title = title,
                        duration = duration,
                        date = state.date,
                        filePath = audioPath
                    )
                }
                _uiState.update { it.copy(isSavedSuccess = true, errorMessage = null) }
            } else {
                _uiState.update {
                    it.copy(
                        errorMessage = "Failed to save memory to server. Please check connection and try again.",
                        mediaStatusText = "Failed to save memory to server. Please try again."
                    )
                }
            }
        }
    }

    fun resetState() {
        recorderHelper.stopPlayback()
        _uiState.value = AddMemoryUiState()
    }

    override fun onCleared() {
        super.onCleared()
        recorderHelper.stopPlayback()
    }
}
