package com.example.mindbridge.ui.reminders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mindbridge.data.local.MindBridgePrefs
import com.example.mindbridge.data.local.UserAccountDataStore
import com.example.mindbridge.data.repository.ReminderRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel for the Reminder Center Screen adhering to MVVM architecture.
 */
class RemindersViewModel(
    private val reminderRepository: ReminderRepository = ReminderRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(RemindersUiState())
    val uiState: StateFlow<RemindersUiState> = _uiState.asStateFlow()

    private fun getActivePatientId(): Int? {
        return if (MindBridgePrefs.isCaregiverRole()) {
            MindBridgePrefs.getActivePatientId()
        } else null
    }

    fun setMedicationFilter(enabled: Boolean) {
        _uiState.update { it.copy(medicationOnlyFilter = enabled, selectedTab = 0) }
    }

    init {
        refreshReminders()
    }

    fun selectTab(tabIndex: Int) {
        _uiState.update { it.copy(selectedTab = tabIndex) }
    }

    fun refreshReminders() {
        val currentLocal = UserAccountDataStore.getReminders()
        _uiState.update {
            it.copy(
                dateText = com.example.mindbridge.utils.GreetingUtils.formatShortDate(),
                reminders = currentLocal,
                isLoading = true,
                errorMessage = null
            )
        }
        val patientId = getActivePatientId()
        viewModelScope.launch {
            val result = reminderRepository.getReminders(patientId)
            result.onSuccess { remoteList ->
                _uiState.update { it.copy(reminders = remoteList, isLoading = false, errorMessage = null) }
                try {
                    com.example.mindbridge.utils.AlarmScheduler.syncAllTaskAlarms(com.example.mindbridge.MindBridgeApp.context)
                } catch (_: Throwable) {}
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = if (currentLocal.isNotEmpty()) null else "Unable to load reminders: ${error.message ?: "Server unavailable"}"
                    )
                }
            }
        }
    }

    fun openAddDialog() {
        _uiState.update {
            it.copy(
                showAddDialog = true,
                newTitle = "",
                newTime = "3:00 PM",
                newIsToday = true,
                newRepeatType = "None"
            )
        }
    }

    fun closeAddDialog() {
        _uiState.update { it.copy(showAddDialog = false) }
    }

    fun onNewTitleChanged(title: String) {
        _uiState.update { it.copy(newTitle = title) }
    }

    fun onNewTimeChanged(time: String) {
        _uiState.update { it.copy(newTime = time) }
    }

    fun onNewIsTodayChanged(isToday: Boolean) {
        _uiState.update { it.copy(newIsToday = isToday) }
    }

    fun onNewDateNoteChanged(note: String) {
        _uiState.update { it.copy(newDateNote = note) }
    }

    fun onNewRepeatTypeChanged(repeatType: String) {
        _uiState.update { it.copy(newRepeatType = repeatType) }
    }

    fun saveNewReminder() {
        val state = _uiState.value
        val title = state.newTitle.trim()
        if (title.isNotEmpty()) {
            val time = normalizeUserTimeInput(state.newTime)
            val isToday = state.newIsToday
            val repeatType = state.newRepeatType
            val dateLabel = if (isToday) "Today" else state.newDateNote.ifBlank { "Upcoming" }
            val patientId = getActivePatientId()
            android.util.Log.i("ReminderTrace", "saveNewReminder() clicked titleLen=${title.length} isToday=$isToday repeat=$repeatType patientId=$patientId")
            viewModelScope.launch {
                val result = reminderRepository.addReminder(
                    title = title,
                    time = time,
                    date = dateLabel,
                    isToday = isToday,
                    repeatType = repeatType,
                    patientId = patientId
                )
                result.onSuccess { newReminder ->
                    android.util.Log.i("ReminderTrace", "saveNewReminder() server confirmed id=${newReminder.id}")
                    _uiState.update {
                        val currentReminders = it.reminders.filter { r -> r.id != newReminder.id }
                        val updatedList = listOf(newReminder) + currentReminders
                        it.copy(
                            reminders = updatedList,
                            showAddDialog = false,
                            newTitle = "",
                            errorMessage = null
                        )
                    }
                    refreshReminders()
                    try {
                        com.example.mindbridge.utils.AlarmScheduler.syncAllTaskAlarms(com.example.mindbridge.MindBridgeApp.context)
                    } catch (_: Throwable) {}
                }.onFailure { err ->
                    _uiState.update {
                        it.copy(errorMessage = err.message ?: "Failed to save reminder on server")
                    }
                }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun toggleReminder(id: String) {
        val state = _uiState.value
        var targetCompleted: Boolean? = null
        val updated = state.reminders.map { rem ->
            if (rem.id == id) {
                val toggled = !rem.isCompleted
                targetCompleted = toggled
                rem.copy(
                    isCompleted = toggled,
                    status = if (toggled) "Completed" else "To do",
                    detailedStatus = if (toggled) "Completed" else "To do"
                )
            } else rem
        }
        _uiState.update { it.copy(reminders = updated) }
        UserAccountDataStore.saveReminders(updated)
        if (targetCompleted == true) {
            try {
                com.example.mindbridge.utils.AlarmScheduler.cancelTaskAlarm(com.example.mindbridge.MindBridgeApp.context, id, "reminder")
                com.example.mindbridge.utils.AlarmScheduler.cancelTaskAlarm(com.example.mindbridge.MindBridgeApp.context, id, "appointment")
            } catch (_: Throwable) {}
        }
        val patientId = getActivePatientId()
        viewModelScope.launch {
            reminderRepository.toggleReminder(id, patientId, desiredCompleted = targetCompleted)
            try {
                com.example.mindbridge.utils.AlarmScheduler.syncAllTaskAlarms(com.example.mindbridge.MindBridgeApp.context)
            } catch (_: Throwable) {}
        }
    }

    fun startEditing(id: String) {
        val item = _uiState.value.reminders.find { it.id == id }
        if (item != null) {
            val cleanTime = normalizeUserTimeInput(item.timeOrDate)
            _uiState.update {
                it.copy(
                    editingReminderId = id,
                    editingReminderTitle = item.title,
                    editingReminderTime = cleanTime,
                    editingReminderIsToday = item.isToday,
                    editingReminderIsCompleted = item.isCompleted,
                    editingReminderRepeatType = item.repeatType
                )
            }
        }
    }

    fun setNewTimeAmPm(ampm: String) {
        val current = _uiState.value.newTime
        val normalized = normalizeUserTimeInput(current)
        val regex = Regex("""(\d{1,2}:\d{2})\s*(?:AM|PM)?""", RegexOption.IGNORE_CASE)
        val match = regex.find(normalized)
        if (match != null) {
            val baseTime = match.groupValues[1]
            _uiState.update { it.copy(newTime = "$baseTime $ampm") }
        } else {
            _uiState.update { it.copy(newTime = "$current $ampm") }
        }
    }

    fun setEditingTimeAmPm(ampm: String) {
        val current = _uiState.value.editingReminderTime
        val normalized = normalizeUserTimeInput(current)
        val regex = Regex("""(\d{1,2}:\d{2})\s*(?:AM|PM)?""", RegexOption.IGNORE_CASE)
        val match = regex.find(normalized)
        if (match != null) {
            val baseTime = match.groupValues[1]
            _uiState.update { it.copy(editingReminderTime = "$baseTime $ampm") }
        } else {
            _uiState.update { it.copy(editingReminderTime = "$current $ampm") }
        }
    }

    fun onEditingTitleChanged(title: String) {
        _uiState.update { it.copy(editingReminderTitle = title) }
    }

    fun onEditingTimeChanged(time: String) {
        _uiState.update { it.copy(editingReminderTime = time) }
    }

    fun onEditingIsTodayChanged(isToday: Boolean) {
        _uiState.update { it.copy(editingReminderIsToday = isToday) }
    }

    fun onEditingCompletedChanged(isCompleted: Boolean) {
        _uiState.update { it.copy(editingReminderIsCompleted = isCompleted) }
    }

    fun onEditingRepeatTypeChanged(repeatType: String) {
        _uiState.update { it.copy(editingReminderRepeatType = repeatType) }
    }

    fun saveEditedReminder() {
        val state = _uiState.value
        val id = state.editingReminderId
        if (id != null) {
            val newTitle = state.editingReminderTitle.ifBlank { "Reminder" }
            val newTime = normalizeUserTimeInput(state.editingReminderTime.ifBlank { "10:00 AM" })
            val isToday = state.editingReminderIsToday
            val isCompleted = state.editingReminderIsCompleted
            val repeatType = state.editingReminderRepeatType
            val newStatus = if (isCompleted) "Completed" else "To do"
            val patientId = getActivePatientId()

            val updated = state.reminders.map { item ->
                if (item.id == id) {
                    item.copy(
                        title = newTitle,
                        timeOrDate = newTime,
                        isToday = isToday,
                        isCompleted = isCompleted,
                        status = newStatus,
                        repeatType = repeatType
                    )
                } else {
                    item
                }
            }
            UserAccountDataStore.saveReminders(updated)
            _uiState.update {
                it.copy(
                    reminders = updated,
                    editingReminderId = null,
                    editingReminderTitle = "",
                    editingReminderTime = "",
                    editingReminderIsToday = true,
                    editingReminderIsCompleted = false
                )
            }

            viewModelScope.launch {
                reminderRepository.editReminder(
                    id = id,
                    title = newTitle,
                    time = newTime,
                    date = if (isToday) "Today" else "Upcoming",
                    repeatType = repeatType,
                    status = newStatus,
                    patientId = patientId
                )
                refreshReminders()
                try {
                    com.example.mindbridge.utils.AlarmScheduler.cancelTaskAlarm(com.example.mindbridge.MindBridgeApp.context, id, "reminder")
                    com.example.mindbridge.utils.AlarmScheduler.cancelTaskAlarm(com.example.mindbridge.MindBridgeApp.context, id, "appointment")
                    com.example.mindbridge.utils.AlarmScheduler.syncAllTaskAlarms(com.example.mindbridge.MindBridgeApp.context)
                } catch (_: Throwable) {}
            }
        }
    }

    fun cancelEditing() {
        _uiState.update {
            it.copy(
                editingReminderId = null,
                editingReminderTitle = "",
                editingReminderTime = "",
                editingReminderIsToday = true,
                editingReminderIsCompleted = false
            )
        }
    }

    fun deleteReminder(id: String) {
        val updated = _uiState.value.reminders.filter { id != it.id }
        UserAccountDataStore.saveReminders(updated)
        _uiState.update {
            it.copy(
                reminders = updated,
                editingReminderId = null
            )
        }
        try {
            com.example.mindbridge.utils.AlarmScheduler.cancelTaskAlarm(com.example.mindbridge.MindBridgeApp.context, id, "reminder")
            com.example.mindbridge.utils.AlarmScheduler.cancelTaskAlarm(com.example.mindbridge.MindBridgeApp.context, id, "appointment")
        } catch (_: Throwable) {}
        val patientId = getActivePatientId()
        viewModelScope.launch {
            reminderRepository.deleteReminder(id, patientId)
        }
    }

    fun resetState() {
        val currentLocal = UserAccountDataStore.getReminders()
        _uiState.value = RemindersUiState(reminders = currentLocal)
        refreshReminders()
    }

    companion object {
        /**
         * Cleans, extracts, and normalizes user time input or existing composite strings (e.g. "5:30", "1.30 pm", "5:30 AM - Overdue")
         * into clean 12-hour format e.g. "5:30 PM", "1:30 PM", "10:00 AM".
         */
        fun normalizeUserTimeInput(input: String): String {
            val clean = input.trim()
            if (clean.isBlank()) return "10:00 AM"

            val regex = Regex("""(\d{1,2})\s*[:.]\s*(\d{2})(?:\s*[:.]\s*\d{2})?\s*(AM|PM|am|pm)?""")
            val match = regex.find(clean)
            if (match != null) {
                val rawHour = match.groupValues[1].toIntOrNull() ?: 10
                val minute = match.groupValues[2].toIntOrNull() ?: 0
                val rawAmpm = match.groupValues[3].uppercase(java.util.Locale.getDefault())

                val ampm = if (rawAmpm.isNotEmpty()) {
                    rawAmpm
                } else {
                    // Default afternoon/evening (1..6) to PM
                    if (rawHour in 1..6) "PM" else if (rawHour in 7..11) "AM" else if (rawHour >= 12) "PM" else "AM"
                }

                val displayHour = when {
                    rawHour > 12 -> rawHour - 12
                    rawHour == 0 -> 12
                    else -> rawHour
                }
                return String.format(java.util.Locale.getDefault(), "%d:%02d %s", displayHour, minute, ampm)
            }
            return clean
        }
    }
}
