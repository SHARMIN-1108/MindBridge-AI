package com.example.mindbridge.ui.schedule

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mindbridge.data.local.MindBridgePrefs
import com.example.mindbridge.data.repository.ScheduleRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * ViewModel for the Daily Schedule Screen adhering to MVVM architecture.
 */
class ScheduleViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(ScheduleUiState())
    val uiState: StateFlow<ScheduleUiState> = _uiState.asStateFlow()

    private fun getActivePatientId(): Int? {
        return if (MindBridgePrefs.getUserRole().equals("CAREGIVER", ignoreCase = true)) {
            MindBridgePrefs.getActivePatientId()
        } else null
    }

    init {
        refreshDateAndRoutines()
    }

    fun refreshDateAndRoutines() {
        val liveDate = SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault()).format(Date())
        _uiState.update {
            it.copy(
                dateText = liveDate,
                items = ScheduleRepository.routines.value,
                isLoading = true
            )
        }
        val patientId = getActivePatientId()
        val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        viewModelScope.launch {
            val list = ScheduleRepository.getSchedule(patientId, todayStr)
            _uiState.update { it.copy(items = list, isLoading = false) }
            try {
                com.example.mindbridge.utils.AlarmScheduler.syncAllTaskAlarms(com.example.mindbridge.MindBridgeApp.context)
            } catch (_: Throwable) {}
        }
    }

    fun toggleItem(id: String) {
        val patientId = getActivePatientId()
        viewModelScope.launch {
            ScheduleRepository.toggleRoutine(id, patientId)
            _uiState.update { it.copy(items = ScheduleRepository.routines.value) }
            try {
                com.example.mindbridge.utils.AlarmScheduler.syncAllTaskAlarms(com.example.mindbridge.MindBridgeApp.context)
            } catch (_: Throwable) {}
        }
    }

    fun openCalendarDialog() {
        refreshDateAndRoutines()
        _uiState.update { it.copy(showCalendarDialog = true) }
    }

    fun closeCalendarDialog() {
        _uiState.update { it.copy(showCalendarDialog = false) }
    }

    fun openAddRoutineDialog() {
        _uiState.update { it.copy(showAddRoutineDialog = true, newRoutineTitle = "", newRoutineTime = "9:00 AM") }
    }

    fun closeAddRoutineDialog() {
        _uiState.update { it.copy(showAddRoutineDialog = false) }
    }

    fun onNewTitleChanged(title: String) {
        _uiState.update { it.copy(newRoutineTitle = title) }
    }

    fun onNewTimeChanged(time: String) {
        _uiState.update { it.copy(newRoutineTime = time) }
    }

    fun onNewPeriodSelected(period: RoutinePeriod) {
        _uiState.update { it.copy(newRoutinePeriod = period) }
    }

    fun saveNewRoutine() {
        val state = _uiState.value
        val title = state.newRoutineTitle.trim()
        android.util.Log.d("ScheduleDiag", "ScheduleViewModel.saveNewRoutine() invoked: title='$title', time='${state.newRoutineTime}', period=${state.newRoutinePeriod}")
        if (title.isNotEmpty()) {
            val time = state.newRoutineTime.ifBlank { "9:00 AM" }
            val period = state.newRoutinePeriod
            val patientId = getActivePatientId()
            android.util.Log.d("ScheduleDiag", "Calling ScheduleRepository.addRoutine: patientId=$patientId")
            viewModelScope.launch {
                val result = ScheduleRepository.addRoutine(title = title, time = time, period = period, patientId = patientId)
                result.onSuccess {
                    android.util.Log.d("ScheduleDiag", "ScheduleViewModel: addRoutine succeeded, dismissing dialog and refreshing items from server")
                    _uiState.update {
                        it.copy(
                            showAddRoutineDialog = false,
                            newRoutineTitle = "",
                            errorMessage = null,
                            items = ScheduleRepository.routines.value
                        )
                    }
                    try {
                        com.example.mindbridge.utils.AlarmScheduler.syncAllTaskAlarms(com.example.mindbridge.MindBridgeApp.context)
                    } catch (_: Throwable) {}
                }.onFailure { err ->
                    val errorMsg = err.message ?: "Failed to save routine on server. Please check connection."
                    android.util.Log.e("ScheduleDiag", "ScheduleViewModel: addRoutine failed: $errorMsg", err)
                    _uiState.update {
                        it.copy(errorMessage = errorMsg)
                    }
                }
            }
        } else {
            _uiState.update { it.copy(errorMessage = "Please enter a routine title.") }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun deleteRoutine(id: String) {
        val patientId = getActivePatientId()
        try {
            com.example.mindbridge.utils.AlarmScheduler.cancelTaskAlarm(com.example.mindbridge.MindBridgeApp.context, id, "routine")
        } catch (_: Throwable) {}
        viewModelScope.launch {
            ScheduleRepository.deleteRoutine(id, patientId)
            _uiState.update { it.copy(items = ScheduleRepository.routines.value) }
        }
    }

    fun addReminder() {
        _uiState.update { it.copy(navigateToReminders = true) }
    }

    fun resetNavigation() {
        _uiState.update { it.copy(navigateToReminders = false) }
    }

    fun resetState() {
        ScheduleRepository.resetState()
        refreshDateAndRoutines()
        _uiState.update { it.copy(navigateToReminders = false, showCalendarDialog = false, showAddRoutineDialog = false) }
    }
}
