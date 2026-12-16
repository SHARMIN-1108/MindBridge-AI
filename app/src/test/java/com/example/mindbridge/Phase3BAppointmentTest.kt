package com.example.mindbridge

import com.example.mindbridge.data.network.model.CaregiverAppointmentItem
import com.example.mindbridge.ui.companion.ActionParseOutcome
import com.example.mindbridge.ui.companion.CompanionActionParser
import com.example.mindbridge.ui.companion.CompanionAppointmentHelper
import com.example.mindbridge.ui.companion.PendingActionManager
import com.example.mindbridge.ui.companion.SafeConversationalAction
import com.example.mindbridge.ui.reminders.ReminderItem
import org.junit.Assert.*
import org.junit.Test
import java.util.Calendar

class Phase3BAppointmentTest {

    @Test
    fun filtersTomorrowAndThisWeekAcrossYearBoundaryAndExcludesPast() {
        val baseCal = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 30, 10, 0, 0)
        }
        val todayMs = baseCal.timeInMillis
        val appts = listOf(
            CaregiverAppointmentItem(id = "0", title = "Past Checkup", appointmentDate = "2026-12-20", appointmentTime = "9:00 AM", isCompleted = false),
            CaregiverAppointmentItem(id = "1", title = "Eye Clinic Checkup", appointmentDate = "2026-12-31", appointmentTime = "10:00 AM", isCompleted = false),
            CaregiverAppointmentItem(id = "2", title = "New Year Doctor Visit", appointmentDate = "2027-01-02", appointmentTime = "11:00 AM", isCompleted = false),
            CaregiverAppointmentItem(id = "3", title = "Dental Visit", appointmentDate = "2027-01-15", appointmentTime = "4:00 PM", isCompleted = false)
        )

        val unified = CompanionAppointmentHelper.collectUpcomingAppointments(appts, emptyList())
        val tomorrow = CompanionAppointmentHelper.filterForPeriod(unified, "Naalaikku appointment irukka?", todayMs)
        assertEquals(1, tomorrow.size)
        assertEquals("Eye Clinic Checkup", tomorrow.first().title)

        val thisWeek = CompanionAppointmentHelper.filterForPeriod(unified, "What appointments do I have this week?", todayMs)
        assertEquals(2, thisWeek.size)
        assertEquals(listOf("Eye Clinic Checkup", "New Year Doctor Visit"), thisWeek.map { it.title })
    }

    @Test
    fun preservesSameTitleAppointmentsOnDifferentDatesWhileDeduplicatingMatchingRecords() {
        val appts = listOf(
            CaregiverAppointmentItem(id = "1", title = "Doctor Visit", appointmentDate = "2026-12-02", appointmentTime = "10:00 AM", isCompleted = false),
            CaregiverAppointmentItem(id = "2", title = "Doctor Visit", appointmentDate = "2026-12-10", appointmentTime = "4:00 PM", isCompleted = false)
        )
        val reminders = listOf(
            ReminderItem(id = "1", title = "Doctor Visit", timeOrDate = "10:00 AM", status = "To do", isCompleted = false, isToday = false)
        )

        val unified = CompanionAppointmentHelper.collectUpcomingAppointments(appts, reminders)
        assertEquals(2, unified.size)
    }

    @Test
    fun createsAppointmentWithMandatoryConfirmationAndWeekdayResolution() {
        val baseCal = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 1, 10, 0, 0) // Tuesday
        }
        val todayMs = baseCal.timeInMillis

        val outcome = CompanionActionParser.parseUserIntentFallback(
            "Create an appointment with my dentist next Monday at 10 AM.",
            emptyList(),
            todayMs
        )
        assertTrue(outcome is ActionParseOutcome.Parsed)
        val appt = (outcome as ActionParseOutcome.Parsed).action as SafeConversationalAction.CreateAppointment
        assertTrue(appt.title.contains("Dentist", ignoreCase = true))
        assertEquals("2026-12-07", appt.date)
        assertEquals("10:00 AM", appt.time)
        assertFalse(appt.isToday)

        val manager = PendingActionManager()
        val staged = manager.stage(appt, "user_1")
        assertTrue(staged.previewText.contains("Create appointment"))
        assertTrue(staged.previewText.contains("2026-12-07"))
        assertTrue(staged.previewText.contains("10:00 AM"))
    }
}
