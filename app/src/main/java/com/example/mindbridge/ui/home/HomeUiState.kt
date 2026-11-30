package com.example.mindbridge.ui.home

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class Reminder(
    val id: String,
    val title: String,
    val time: String,
    val isCompleted: Boolean
)

/**
 * UI State for the Home Dashboard Screen adhering to MVVM architecture.
 */
data class HomeUiState(
    val userName: String = "",
    val dateText: String = SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault()).format(Date()),
    val greeting: String = "Good morning",
    val reminders: List<Reminder> = emptyList(),
    val completedCount: Int = 0,
    val totalCount: Int = 0,
    val isLoading: Boolean = false,
    val selectedTab: HomeTab = HomeTab.HOME,
    val navigateToSchedule: Boolean = false,
    val navigateToCompanion: Boolean = false,
    val navigateToGames: Boolean = false,
    val navigateToMemory: Boolean = false,
    val navigateToReminders: Boolean = false,
    val errorMessage: String? = null
)

enum class HomeTab {
    HOME, MEMORIES, ACTIVITIES, PROFILE
}
