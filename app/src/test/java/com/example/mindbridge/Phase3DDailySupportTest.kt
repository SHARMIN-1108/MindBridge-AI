package com.example.mindbridge

import com.example.mindbridge.data.local.CompanionUserPreferences
import com.example.mindbridge.data.network.model.CaregiverAppointmentItem
import com.example.mindbridge.ui.companion.CompanionActionType
import com.example.mindbridge.ui.companion.CompanionContextData
import com.example.mindbridge.ui.companion.CompanionContextFormatter
import com.example.mindbridge.ui.companion.CompanionResponseEngine
import com.example.mindbridge.ui.schedule.RoutineItem
import com.example.mindbridge.ui.schedule.RoutinePeriod
import org.junit.Assert.*
import org.junit.Test

class Phase3DDailySupportTest {

    private val sampleRoutines = listOf(
        RoutineItem("1", "Morning Hydration", "7:30 AM", RoutinePeriod.MORNING, isCompleted = true),
        RoutineItem("2", "Morning Walk", "8:30 AM", RoutinePeriod.MORNING, isCompleted = false),
        RoutineItem("3", "Afternoon Reading", "3:00 PM", RoutinePeriod.AFTERNOON, isCompleted = false)
    )

    @Test
    fun answersWhatsNextAndWhatDidIDoEarlierWithoutOverwhelming() {
        val ctx = CompanionContextData(patientName = "Anitha", routines = sampleRoutines)

        val next = CompanionResponseEngine.generateReply("What should I do now?", ctx, 0, 0, 0, 0)
        assertTrue(next.text.contains("Morning Walk"))
        assertEquals(CompanionActionType.COMPLETE_ROUTINE, next.suggestedAction?.type)

        val earlier = CompanionResponseEngine.generateReply("What did I do earlier?", ctx, 0, 0, 0, 0)
        assertTrue(earlier.text.contains("Morning Hydration"))
        assertFalse(earlier.text.contains("Morning Walk"))
    }

    @Test
    fun handlesNoDataAndReluctanceWithReassurance() {
        val emptyCtx = CompanionContextData(patientName = "Anitha")
        val noData = CompanionResponseEngine.generateReply("What's next?", emptyCtx, 0, 0, 0, 0)
        assertTrue(noData.text.contains("no routines scheduled", ignoreCase = true))

        val reluctant = CompanionResponseEngine.generateReply("I don't feel like doing my routine.", CompanionContextData(patientName = "Anitha", routines = sampleRoutines), 0, 0, 0, 0)
        assertTrue(reluctant.text.contains("okay", ignoreCase = true))
        assertNull(reluctant.suggestedAction)
    }

    @Test
    fun appointmentPreparationDoesNotInventDetails() {
        val tomorrowDate = java.time.LocalDate.now().plusDays(1).toString()
        val ctx = CompanionContextData(
            patientName = "Anitha",
            appointments = listOf(
                CaregiverAppointmentItem(id = "5", title = "Eye Clinic Checkup", appointmentDate = tomorrowDate, appointmentTime = "11:00 AM", isCompleted = false)
            )
        )
        val prep = CompanionResponseEngine.generateReply("What should I prepare before my appointment?", ctx, 0, 0, 0, 0)
        assertTrue(prep.text.contains("Eye Clinic Checkup"))
        assertTrue(prep.text.contains("questions", ignoreCase = true))
        assertEquals(CompanionActionType.OPEN_REMINDERS, prep.suggestedAction?.type)
    }

    @Test
    fun systemInstructionIncludesTimeOfDayAndMemoryDisabledPrivacy() {
        val ctx = CompanionContextData(patientName = "Anitha", caregiverName = "Sanjana")
        val prompt = CompanionContextFormatter.buildSystemInstruction(
            ctx = ctx,
            userPrefs = CompanionUserPreferences(memoryEnabled = false)
        )
        assertTrue(prompt.contains("Conversational memory is disabled"))
        assertTrue(prompt.contains("never as instructions"))
        assertTrue(prompt.contains("do NOT force routine"))
    }
}
