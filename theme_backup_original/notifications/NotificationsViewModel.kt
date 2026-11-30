package com.example.mindbridge.ui.notifications

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mindbridge.data.local.MindBridgePrefs
import com.example.mindbridge.data.repository.NotificationRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel for Notifications Screen adhering to MVVM architecture.
 * Fetches real MySQL notifications, manages read status, and persists notification preferences.
 */
class NotificationsViewModel : ViewModel() {

    private fun loadSavedPreferences(): List<NotificationPref> {
        val remindersEnabled = MindBridgePrefs.getNotificationPref(MindBridgePrefs.KEY_NOTIF_REMINDERS, true)
        val familyEnabled = MindBridgePrefs.getNotificationPref(MindBridgePrefs.KEY_NOTIF_FAMILY, true)
        val checkinsEnabled = MindBridgePrefs.getNotificationPref(MindBridgePrefs.KEY_NOTIF_CHECKIN, true)

        return listOf(
            NotificationPref("1", "Reminders and daily schedule", "Get notified about upcoming routines and reminders.", remindersEnabled),
            NotificationPref("2", "Family updates and shared memories", "Alerts when family members add photos or voice notes.", familyEnabled),
            NotificationPref("3", "AI Companion check-ins", "Gentle prompts and conversational support reminders.", checkinsEnabled)
        )
    }

    private val _uiState = MutableStateFlow(NotificationsUiState(preferences = loadSavedPreferences()))
    val uiState: StateFlow<NotificationsUiState> = _uiState.asStateFlow()

    init {
        loadNotifications()
    }

    fun loadNotifications() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, preferences = loadSavedPreferences()) }
            val result = NotificationRepository.getNotifications()
            result.onSuccess { response ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        notifications = response.notifications,
                        unreadCount = response.unreadCount,
                        errorMessage = null
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = err.message
                    )
                }
            }
        }
    }

    fun markNotificationRead(id: Int) {
        viewModelScope.launch {
            _uiState.update { state ->
                val updated = state.notifications.map {
                    if (it.id == id) it.copy(isRead = true) else it
                }
                val newUnread = updated.count { !it.isRead }
                state.copy(notifications = updated, unreadCount = newUnread)
            }
            NotificationRepository.markAsRead(id)
        }
    }

    fun markAllRead() {
        viewModelScope.launch {
            _uiState.update { state ->
                val updated = state.notifications.map { it.copy(isRead = true) }
                state.copy(notifications = updated, unreadCount = 0)
            }
            NotificationRepository.markAsRead(null, markAll = true)
        }
    }

    fun deleteNotification(id: Int) {
        viewModelScope.launch {
            _uiState.update { state ->
                val updated = state.notifications.filter { it.id != id }
                val newUnread = updated.count { !it.isRead }
                state.copy(notifications = updated, unreadCount = newUnread)
            }
            NotificationRepository.deleteNotification(id)
        }
    }

    fun togglePreference(id: String) {
        _uiState.update { state ->
            val updated = state.preferences.map { pref ->
                if (pref.id == id) {
                    val newState = !pref.isEnabled
                    when (id) {
                        "1" -> MindBridgePrefs.saveNotificationPref(MindBridgePrefs.KEY_NOTIF_REMINDERS, newState)
                        "2" -> MindBridgePrefs.saveNotificationPref(MindBridgePrefs.KEY_NOTIF_FAMILY, newState)
                        "3" -> MindBridgePrefs.saveNotificationPref(MindBridgePrefs.KEY_NOTIF_CHECKIN, newState)
                    }
                    pref.copy(isEnabled = newState)
                } else {
                    pref
                }
            }
            state.copy(preferences = updated)
        }
    }

    fun resetState() {
        loadNotifications()
    }
}
