package com.example.mindbridge

import com.example.mindbridge.ui.companion.ActionParseOutcome
import com.example.mindbridge.ui.companion.CompanionActionParser
import com.example.mindbridge.ui.companion.SafeConversationalAction
import com.example.mindbridge.ui.schedule.RoutineItem
import com.example.mindbridge.ui.schedule.RoutinePeriod
import org.junit.Assert.*
import org.junit.Test

class Phase3ASafeActionsTest {

    private val sampleRoutines = listOf(
        RoutineItem(id = "10", title = "Morning Walk", time = "8:00 AM", period = RoutinePeriod.MORNING, isCompleted = false),
        RoutineItem(id = "11", title = "Evening Tea", time = "5:00 PM", period = RoutinePeriod.EVENING, isCompleted = false)
    )

    @Test
    fun parsesEnglishAndTanglishReminders() {
        val r1 = CompanionActionParser.parseUserIntentFallback("Remind me to drink water at 4 PM.", sampleRoutines)
        assertTrue(r1 is ActionParseOutcome.Parsed)
        val c1 = (r1 as ActionParseOutcome.Parsed).action as SafeConversationalAction.CreateReminder
        assertEquals("Drink water", c1.title)
        assertEquals("4:00 PM", c1.time)
        assertEquals("Today", c1.date)
        assertTrue(c1.isToday)
        assertEquals("None", c1.recurrence)

        val r2 = CompanionActionParser.parseUserIntentFallback("Naalaikku morning 8 manikku walk panna remind pannu.", sampleRoutines)
        assertTrue(r2 is ActionParseOutcome.Parsed)
        val c2 = (r2 as ActionParseOutcome.Parsed).action as SafeConversationalAction.CreateReminder
        assertEquals("8:00 AM", c2.time)
        assertEquals("Tomorrow", c2.date)
        assertFalse(c2.isToday)
    }

    @Test
    fun parsesRoutineCompletionInEnglishAndTanglish() {
        val a1 = CompanionActionParser.parseUserIntentFallback("I finished my morning walk.", sampleRoutines)
        assertTrue(a1 is ActionParseOutcome.Parsed)
        assertEquals("10", ((a1 as ActionParseOutcome.Parsed).action as SafeConversationalAction.CompleteRoutine).routineId)

        val a2 = CompanionActionParser.parseUserIntentFallback("Morning walk mudichiten.", sampleRoutines)
        assertTrue(a2 is ActionParseOutcome.Parsed)
        assertEquals("10", ((a2 as ActionParseOutcome.Parsed).action as SafeConversationalAction.CompleteRoutine).routineId)
    }

    @Test
    fun parsesLlmActionTagsAndStripsTagFromDisplay() {
        val raw = "I've noted that down for you. [ACTION:CREATE_REMINDER|title=Call daughter|time=10:00 AM|date=Tomorrow]"
        val (clean, outcome) = CompanionActionParser.parseFromLlmOutput(raw, sampleRoutines)
        assertEquals("I've noted that down for you.", clean)
        assertTrue(outcome is ActionParseOutcome.Parsed)
        val cr = (outcome as ActionParseOutcome.Parsed).action as SafeConversationalAction.CreateReminder
        assertEquals("Call daughter", cr.title)
        assertEquals("10:00 AM", cr.time)
        assertFalse(cr.isToday)
    }

    @Test
    fun blocksSensitiveSaveNote() {
        val raw = "Okay. [ACTION:SAVE_NOTE|note=My medication dose is 500mg]"
        val (_, outcome) = CompanionActionParser.parseFromLlmOutput(raw, sampleRoutines)
        assertTrue(outcome is ActionParseOutcome.Rejected)
    }
}
