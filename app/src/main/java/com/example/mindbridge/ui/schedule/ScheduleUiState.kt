package com.example.mindbridge.ui.schedule

import com.example.mindbridge.data.local.UserAccountDataStore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class RoutineItem(
    val id: String,
    val time: String,
    val title: String,
    val period: RoutinePeriod,
    val isCompleted: Boolean,
    val subtitle: String? = null
)

enum class RoutinePeriod {
    MORNING, AFTERNOON, EVENING
}

/**
 * UI State for the Daily Schedule Screen adhering to MVVM architecture.
 */
data class ScheduleUiState(
    val dateText: String = SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault()).format(Date()),
    val subtitleText: String = "Your personal daily schedule.",
    val isLoading: Boolean = false,
    val items: List<RoutineItem> = emptyList(),
    val selectedTab: Int = 0,
    val navigateToReminders: Boolean = false,
    val showAddRoutineDialog: Boolean = false,
    val showCalendarDialog: Boolean = false,
    val newRoutineTitle: String = "",
    val newRoutineTime: String = "9:00 AM",
    val newRoutinePeriod: RoutinePeriod = RoutinePeriod.MORNING,
    val errorMessage: String? = null
)
