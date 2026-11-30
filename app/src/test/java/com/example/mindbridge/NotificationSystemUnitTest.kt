package com.example.mindbridge

import com.example.mindbridge.data.network.model.NotificationItem
import com.example.mindbridge.ui.notifications.NotificationsUiState
import com.example.mindbridge.utils.NotificationHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for MindBridge notification models, channel routing, and screen navigation mapping.
 */
class NotificationSystemUnitTest {

    @Test
    fun testChannelMappingForUrgentTypes() {
        assertEquals(NotificationHelper.CHANNEL_REMINDERS, NotificationHelper.getChannelForType("ROUTINE_REMINDER"))
        assertEquals(NotificationHelper.CHANNEL_REMINDERS, NotificationHelper.getChannelForType("MEDICATION_REMINDER"))
        assertEquals(NotificationHelper.CHANNEL_REMINDERS, NotificationHelper.getChannelForType("OVERDUE_TASK"))
        assertEquals(NotificationHelper.CHANNEL_CHECKINS, NotificationHelper.getChannelForType("DAILY_CHECKIN"))
        assertEquals(NotificationHelper.CHANNEL_FAMILY, NotificationHelper.getChannelForType("FAMILY_PHOTO"))
        assertEquals(NotificationHelper.CHANNEL_FAMILY, NotificationHelper.getChannelForType("MEMORY_ADDED"))
        assertEquals(NotificationHelper.CHANNEL_EMERGENCY, NotificationHelper.getChannelForType("EMERGENCY"))
    }

    @Test
    fun testTargetScreenMapping() {
        assertEquals("SCHEDULE", NotificationHelper.getTargetScreenForType("ROUTINE_REMINDER"))
        assertEquals("SCHEDULE", NotificationHelper.getTargetScreenForType("OVERDUE_TASK"))
        assertEquals("REMINDERS", NotificationHelper.getTargetScreenForType("MEDICATION_REMINDER"))
        assertEquals("DAILY_CHECK_IN", NotificationHelper.getTargetScreenForType("DAILY_CHECKIN"))
        assertEquals("ALBUM", NotificationHelper.getTargetScreenForType("FAMILY_PHOTO"))
        assertEquals("MEMORY", NotificationHelper.getTargetScreenForType("MEMORY_ADDED"))
        assertEquals("FAMILY_CONNECTION", NotificationHelper.getTargetScreenForType("CAREGIVER_REQUEST"))
        assertEquals("SUPPORT", NotificationHelper.getTargetScreenForType("EMERGENCY"))
        assertEquals("NOTIFICATIONS", NotificationHelper.getTargetScreenForType("SYSTEM"))
    }

    @Test
    fun testNotificationItemProperties() {
        val item = NotificationItem(
            id = 42,
            userId = 8,
            title = "Morning Routine",
            message = "Time for breakfast and medication",
            type = "ROUTINE_REMINDER",
            referenceId = 12,
            referenceType = "routine",
            scheduledAt = "2026-11-20 08:30:00",
            isRead = false,
            createdAt = "2026-11-20 08:30:05"
        )

        assertEquals(42, item.id)
        assertEquals(8, item.userId)
        assertEquals("Morning Routine", item.title)
        assertFalse(item.isRead)
        assertEquals(12, item.referenceId)
    }

    @Test
    fun testEmptyStateForNewAccounts() {
        val state = NotificationsUiState(
            notifications = emptyList(),
            unreadCount = 0
        )
        assertTrue(state.notifications.isEmpty())
        assertEquals(0, state.unreadCount)
        assertEquals(3, state.preferences.size)
    }
}

