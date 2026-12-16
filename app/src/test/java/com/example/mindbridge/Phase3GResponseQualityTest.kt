package com.example.mindbridge

import com.example.mindbridge.data.local.CompanionMemoryStore
import com.example.mindbridge.data.local.CompanionUserPreferences
import com.example.mindbridge.data.local.OnDeviceLlmService
import com.example.mindbridge.data.network.model.CaregiverAppointmentItem
import com.example.mindbridge.data.network.model.CaregiverMedicationItem
import com.example.mindbridge.ui.companion.ActionParseOutcome
import com.example.mindbridge.ui.companion.ChatMessage
import com.example.mindbridge.ui.companion.CompanionActionParser
import com.example.mindbridge.ui.companion.CompanionContextData
import com.example.mindbridge.ui.companion.CompanionContextFormatter
import com.example.mindbridge.ui.companion.CompanionResponseEngine
import com.example.mindbridge.ui.companion.PendingActionManager
import com.example.mindbridge.ui.reminders.ReminderItem
import com.example.mindbridge.ui.schedule.RoutineItem
import com.example.mindbridge.ui.schedule.RoutinePeriod
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class Phase3GResponseQualityTest {

    @Test
    fun todaysScheduleAndAfternoonFollowUpAreGroundedAndPreferLocal() {
        val tomorrowOrToday = LocalDate.now().toString()
        val ctx = CompanionContextData(
            patientName = "TestPatient",
            routines = listOf(
                RoutineItem(id = "1", title = "Morning Walk", time = "8:00 AM", period = RoutinePeriod.MORNING, isCompleted = false),
                RoutineItem(id = "2", title = "Afternoon Hydration", time = "2:00 PM", period = RoutinePeriod.AFTERNOON, isCompleted = false)
            ),
            appointments = listOf(
                CaregiverAppointmentItem(id = "3", title = "Memory Clinic Checkup", appointmentDate = tomorrowOrToday, appointmentTime = "4:30 PM", isCompleted = false)
            ),
            reminders = listOf(
                ReminderItem(id = "4", title = "fresh juice", timeOrDate = "12:57 PM", status = "Today", isCompleted = false, isToday = true)
            )
        )

        val todayReply = CompanionResponseEngine.generateReply("What do I have to do today?", ctx, 0, 0, 0, 0)
        assertTrue(todayReply.shouldPreferLocal)
        assertTrue(todayReply.text.contains("Morning Walk"))
        assertTrue(todayReply.text.contains("Afternoon Hydration"))
        assertTrue(todayReply.text.contains("Memory Clinic Checkup"))

        val afternoonReply = CompanionResponseEngine.generateReply(
            "Which one of those things is in the afternoon?",
            ctx,
            0,
            0,
            0,
            0
        )
        assertTrue(afternoonReply.shouldPreferLocal)
        assertTrue(afternoonReply.text.contains("Afternoon Hydration"))
        assertFalse(afternoonReply.text.contains("Morning Walk"))
    }

    @Test
    fun missingScheduleDataIsNotFabricated() {
        val emptyCtx = CompanionContextData(patientName = "TestPatient")
        val reply = CompanionResponseEngine.generateReply("What do I have to do today?", emptyCtx, 0, 0, 0, 0)
        assertTrue(reply.shouldPreferLocal)
        assertTrue(reply.text.contains("no routines", ignoreCase = true))
    }

    @Test
    fun appointmentAndMedicationStatusUseVerifiedData() {
        val tomorrow = LocalDate.now().plusDays(1).toString()
        val ctx = CompanionContextData(
            patientName = "TestPatient",
            appointments = listOf(
                CaregiverAppointmentItem(id = "10", title = "Dental Review", appointmentDate = tomorrow, appointmentTime = "10:30 AM", isCompleted = false)
            ),
            medications = listOf(
                CaregiverMedicationItem(id = "20", name = "Donepezil", dosage = "5mg", scheduleTime = "8:00 AM", status = "Taken", isTakenToday = true),
                CaregiverMedicationItem(id = "21", name = "Vitamin D", dosage = "1000 IU", scheduleTime = "6:00 PM", status = "Pending", isTakenToday = false)
            )
        )

        val apptReply = CompanionResponseEngine.generateReply("When is my next appointment?", ctx, 0, 0, 0, 0)
        assertTrue(apptReply.shouldPreferLocal)
        assertTrue(apptReply.text.contains("Dental Review"))

        val takenMedCtx = CompanionContextData(
            patientName = "TestPatient",
            medications = listOf(
                CaregiverMedicationItem(id = "20", name = "Donepezil", dosage = "5mg", scheduleTime = "8:00 AM", status = "Taken", isTakenToday = true)
            )
        )
        val takenReply = CompanionResponseEngine.generateReply("Did I take my medicine?", takenMedCtx, 0, 0, 0, 0)
        assertTrue(takenReply.shouldPreferLocal)
        assertTrue(takenReply.text.contains("Donepezil"))
        assertTrue(takenReply.text.contains("as taken", ignoreCase = true))

        val pendingMedCtx = CompanionContextData(
            patientName = "TestPatient",
            medications = listOf(
                CaregiverMedicationItem(id = "21", name = "Vitamin D", dosage = "1000 IU", scheduleTime = "6:00 PM", status = "Pending", isTakenToday = false)
            )
        )
        val pendingReply = CompanionResponseEngine.generateReply("Did I take my medicine?", pendingMedCtx, 0, 0, 0, 0)
        assertTrue(pendingReply.shouldPreferLocal)
        assertTrue(pendingReply.text.contains("Vitamin D"))
        assertTrue(pendingReply.text.contains("don't see", ignoreCase = true))
    }

    @Test
    fun storyRequestsRouteToConversationalAiAndPromptEnforcesEnglishOnly() {
        val ctx = CompanionContextData(patientName = "TestPatient")
        val tanglishStory = CompanionResponseEngine.generateReply("Enakku oru short story sollunga.", ctx, 0, 0, 0, 0)
        assertTrue("Tanglish input should return English-only notice locally", tanglishStory.shouldPreferLocal)
        assertEquals(CompanionResponseEngine.ENGLISH_ONLY_NOTICE, tanglishStory.text)

        val englishStory = CompanionResponseEngine.generateReply("Tell me a short story.", ctx, 0, 0, 0, 0)
        assertFalse("English story should route to Qwen when ready", englishStory.shouldPreferLocal)

        val sysPrompt = CompanionContextFormatter.buildSystemInstruction(
            ctx = ctx,
            userPrefs = CompanionUserPreferences(preferredLanguage = "Auto"),
            recentMessages = listOf(
                ChatMessage("1", "Tell me about stars", isUser = true),
                ChatMessage("2", "Stars are glowing balls of gas.", isUser = false)
            )
        )
        assertTrue(sysPrompt.contains("English only"))
        assertFalse(sysPrompt.contains("Enakku oru short story sollunga."))
        assertFalse(sysPrompt.contains("வணக்கம், எப்படி இருக்கிறீர்கள்?"))
        assertTrue(sysPrompt.contains("[RECENT CONVERSATION CONTEXT]"))
        assertTrue(sysPrompt.contains("Stars are glowing balls of gas."))
    }

    @Test
    fun clearChatAndAccountSwitchingIsolateContextAndFailedInferenceIsHonest() = runBlocking {
        CompanionMemoryStore.clearMemories("p3g_user_a")
        CompanionMemoryStore.clearMemories("p3g_user_b")
        assertTrue(CompanionMemoryStore.saveMemory("I love jasmine flowers", "p3g_user_a"))
        assertEquals(0, CompanionMemoryStore.load("p3g_user_b").memories.size)

        val freshPrompt = CompanionContextFormatter.buildSystemInstruction(
            ctx = CompanionContextData(patientName = "TestPatient"),
            recentMessages = emptyList()
        )
        assertFalse(freshPrompt.contains("\n[RECENT CONVERSATION CONTEXT]\n"))

        val llm = OnDeviceLlmService()
        val failResult = llm.ensureInitialized("/nonexistent/model.litertlm", freshPrompt)
        assertTrue(failResult.isFailure)
        llm.release()
    }

    @Test
    fun actionConfirmationSafetyRemainsIntact() {
        val outcome = CompanionActionParser.parseUserIntentFallback(
            userMessage = "Remind me to drink water at 4 PM",
            routines = emptyList()
        )
        assertTrue(outcome is ActionParseOutcome.Parsed)
        val manager = PendingActionManager()
        val staged = manager.stage((outcome as ActionParseOutcome.Parsed).action, "p3g_user_a")
        assertNotNull(staged)
        assertTrue(staged.previewText.contains("4:00 PM") || staged.previewText.contains("4 PM"))
    }
}
