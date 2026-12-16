package com.example.mindbridge.ui.reminders

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ReminderItem(
    val id: String,
    val title: String,
    val timeOrDate: String,
    val status: String,
    val isCompleted: Boolean,
    val isToday: Boolean,
    val repeatType: String = "None",
    val category: String = "today",
    val detailedStatus: String = "To do",
    val acknowledgedAt: String? = null
)

/**
 * UI State for the Reminder Center Screen adhering to MVVM architecture.
 */
data class RemindersUiState(
    val dateText: String = SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date()),
    val subtitleText: String = "Your personal reminders.",
    val reminders: List<ReminderItem> = emptyList(),
    val selectedTab: Int = 0, // 0 = Today, 1 = Upcoming, 2 = History
    val medicationOnlyFilter: Boolean = false,
    val showAddDialog: Boolean = false,
    val newTitle: String = "",
    val newTime: String = "3:00 PM",
    val newIsToday: Boolean = true,
    val newDateNote: String = "Upcoming",
    val newRepeatType: String = "None", // "None", "Daily", "Weekly"
    val editingReminderId: String? = null,
    val editingReminderTitle: String = "",
    val editingReminderTime: String = "",
    val editingReminderIsToday: Boolean = true,
    val editingReminderIsCompleted: Boolean = false,
    val editingReminderRepeatType: String = "None",
    val errorMessage: String? = null,
    val isLoading: Boolean = false
)
