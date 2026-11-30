package com.example.mindbridge.ui.dailycheckin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mindbridge.data.repository.DailyCheckInRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel for the Daily Check-In Screen adhering to MVVM architecture.
 */
class DailyCheckInViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(DailyCheckInUiState())
    val uiState: StateFlow<DailyCheckInUiState> = _uiState.asStateFlow()

    init {
        loadCheckIn()
    }

    fun loadCheckIn() {
        viewModelScope.launch {
            val response = DailyCheckInRepository.getDailyCheckIn()
            if (response != null && response.success) {
                _uiState.update { st ->
                    st.copy(
                        selectedMoodId = response.selectedMoodId ?: st.selectedMoodId ?: "2",
                        noteText = response.noteText ?: "",
                        hasCheckedInToday = response.hasCheckInToday
                    )
                }
            }
        }
    }

    fun selectMood(id: String) {
        _uiState.update { it.copy(selectedMoodId = id) }
    }

    fun onNoteChanged(note: String) {
        _uiState.update { it.copy(noteText = note) }
    }

    fun saveCheckIn(onComplete: () -> Unit = {}) {
        val currentMood = _uiState.value.selectedMoodId ?: "2"
        val currentNote = _uiState.value.noteText.trim()
        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val success = DailyCheckInRepository.saveDailyCheckIn(currentMood, currentNote)
            _uiState.update {
                it.copy(
                    isSaving = false,
                    hasCheckedInToday = success,
                    saveSuccessMessage = if (success) "Check-in saved successfully!" else null
                )
            }
            if (success) {
                delay(600)
                onComplete()
            }
        }
    }

    fun skipForNow(onComplete: () -> Unit = {}) {
        onComplete()
    }

    fun resetState() {
        _uiState.value = DailyCheckInUiState()
        DailyCheckInRepository.resetState()
        loadCheckIn()
    }
}
