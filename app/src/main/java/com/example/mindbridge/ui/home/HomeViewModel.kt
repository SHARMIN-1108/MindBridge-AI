package com.example.mindbridge.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mindbridge.data.local.MindBridgePrefs
import com.example.mindbridge.data.local.UserAccountDataStore
import com.example.mindbridge.data.repository.ReminderRepository
import com.example.mindbridge.utils.GreetingUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel for the Home Dashboard Screen adhering to MVVM architecture.
 */
class HomeViewModel(
    private val reminderRepository: ReminderRepository = ReminderRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        refreshUser()
    }

    fun loadDashboardData() {
        refreshUser()
    }

    fun refreshDateAndGreeting() {
        _uiState.update {
            it.copy(
                dateText = GreetingUtils.formatFullDate(),
                greeting = GreetingUtils.getTimeBasedGreeting()
            )
        }
    }

    fun refreshUser() {
        val name = MindBridgePrefs.getUserName()
        val displayName = if (name.isNotBlank()) name else "User"
        val userReminders = UserAccountDataStore.getReminders().filter { it.isToday && it.detailedStatus != "Missed" }.map { r ->
            Reminder(r.id, r.title, r.timeOrDate, r.isCompleted)
        }
        val completed = userReminders.count { it.isCompleted }
        _uiState.update { 
            it.copy(
                userName = displayName,
                dateText = GreetingUtils.formatFullDate(),
                greeting = GreetingUtils.getTimeBasedGreeting(),
                reminders = userReminders,
                completedCount = completed,
                totalCount = userReminders.size,
                isLoading = true,
                errorMessage = null
            )
        }

        viewModelScope.launch {
            val result = reminderRepository.getReminders()
            result.onSuccess { remoteList ->
                val mapped = remoteList.filter { it.isToday && it.detailedStatus != "Missed" }.map { r ->
                    Reminder(r.id, r.title, r.timeOrDate, r.isCompleted)
                }
                val comp = mapped.count { it.isCompleted }
                _uiState.update {
                    it.copy(
                        reminders = mapped,
                        completedCount = comp,
                        totalCount = mapped.size,
                        isLoading = false,
                        errorMessage = null
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(isLoading = false, errorMessage = err.message)
                }
            }
        }
    }

    fun selectTab(tab: HomeTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun openSchedule() {
        _uiState.update { it.copy(navigateToSchedule = true) }
    }

    fun openCompanion() {
        _uiState.update { it.copy(navigateToCompanion = true) }
    }

    fun openGames() {
        _uiState.update { it.copy(navigateToGames = true) }
    }

    fun openMemory() {
        _uiState.update { it.copy(navigateToMemory = true) }
    }

    fun openReminders() {
        _uiState.update { it.copy(navigateToReminders = true) }
    }

    fun toggleReminder(id: String) {
        _uiState.update { state ->
            val updated = state.reminders.map { rem ->
                if (rem.id == id) rem.copy(isCompleted = !rem.isCompleted) else rem
            }
            val completed = updated.count { it.isCompleted }
            state.copy(reminders = updated, completedCount = completed)
        }
        viewModelScope.launch {
            reminderRepository.toggleReminder(id)
        }
    }

    fun resetNavigation() {
        _uiState.update {
            it.copy(
                navigateToSchedule = false,
                navigateToCompanion = false,
                navigateToGames = false,
                navigateToMemory = false,
                navigateToReminders = false
            )
        }
    }

    fun resetState() {
        val name = MindBridgePrefs.getUserName()
        val displayName = if (name.isNotBlank()) name else "User"
        _uiState.value = HomeUiState(userName = displayName)
        refreshUser()
    }
}
