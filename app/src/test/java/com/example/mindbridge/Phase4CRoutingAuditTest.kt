package com.example.mindbridge

import com.example.mindbridge.data.local.CompanionMemoryStore
import com.example.mindbridge.data.local.OnDeviceLlmService
import com.example.mindbridge.data.network.model.CaregiverAppointmentItem
import com.example.mindbridge.ui.companion.ActionParseOutcome
import com.example.mindbridge.ui.companion.CompanionActionParser
import com.example.mindbridge.ui.companion.CompanionContextData
import com.example.mindbridge.ui.companion.CompanionContextFormatter
import com.example.mindbridge.ui.companion.CompanionResponseEngine
import com.example.mindbridge.ui.companion.PendingActionManager
import com.example.mindbridge.ui.schedule.RoutineItem
import com.example.mindbridge.ui.schedule.RoutinePeriod
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class Phase4CRoutingAuditTest {

    @Test
    fun generalVsPersonalRoutingHandlesAllNineAuditQuestionsAccurately() {
        val today = LocalDate.now().toString()
        val tomorrow = LocalDate.now().plusDays(1).toString()
        val ctx = CompanionContextData(
            patientName = "TestPatient",
            routines = listOf(
                RoutineItem(id = "1", title = "Morning Walk", time = "8:00 AM", period = RoutinePeriod.MORNING, isCompleted = false),
                RoutineItem(id = "2", title = "Afternoon Hydration", time = "2:00 PM", period = RoutinePeriod.AFTERNOON, isCompleted = false)
            ),
            appointments = listOf(
                CaregiverAppointmentItem(id = "3", title = "Eye Clinic", appointmentDate = tomorrow, appointmentTime = "10:00 AM", isCompleted = false)
            )
        )

        // General questions use compact mode and do not prefer local fallback
        val hello = CompanionResponseEngine.generateReply("Hello, how are you?", ctx, 0, 0, 0, 0)
        assertFalse(hello.shouldPreferLocal)
        assertTrue(CompanionContextFormatter.isGeneralChatPrompt("Hello, how are you?"))

        val story = CompanionResponseEngine.generateReply("Tell me a short story.", ctx, 0, 0, 0, 0)
        assertFalse(story.shouldPreferLocal)
        assertTrue(CompanionContextFormatter.isGeneralChatPrompt("Tell me a short story."))

        // Personal questions are never downgraded to compact mode
        val personalQuestions = listOf(
            "What should I do next?",
            "What do I have to do today?",
            "What do I have tomorrow?",
            "What was my afternoon activity?",
            "Did I complete my routine?",
            "Can you remind me to drink water?",
            "Save a note for me."
        )
        for (q in personalQuestions) {
            assertFalse("Personal/action question must not use compactMode: $q", CompanionContextFormatter.isGeneralChatPrompt(q))
        }

        // Grounded schedule & routine responses prefer verified local handling
        assertTrue(CompanionResponseEngine.generateReply("What should I do next?", ctx, 0, 0, 0, 0).shouldPreferLocal)
        assertTrue(CompanionResponseEngine.generateReply("What do I have to do today?", ctx, 0, 0, 0, 0).shouldPreferLocal)
        assertTrue(CompanionResponseEngine.generateReply("What do I have tomorrow?", ctx, 0, 0, 0, 0).shouldPreferLocal)
        assertTrue(CompanionResponseEngine.generateReply("Did I complete my routine?", ctx, 0, 0, 0, 0).shouldPreferLocal)

        // Action confirmation still requires explicit staging (never executes directly)
        val remindOutcome = CompanionActionParser.parseUserIntentFallback("Can you remind me to drink water?", ctx.routines)
        assertTrue(remindOutcome is ActionParseOutcome.Parsed)
        val pendingManager = PendingActionManager()
        val staged = pendingManager.stage((remindOutcome as ActionParseOutcome.Parsed).action, "p4c_a")
        assertTrue(staged.previewText.contains("drink water", ignoreCase = true))

        // Account isolation & missing-model honesty
        CompanionMemoryStore.clearMemories("p4c_a")
        CompanionMemoryStore.clearMemories("p4c_b")
        CompanionMemoryStore.saveMemory("I enjoy classical flute", "p4c_a")
        assertEquals(0, CompanionMemoryStore.load("p4c_b").memories.size)

        runBlocking {
            val llm = OnDeviceLlmService()
            assertTrue(llm.ensureInitialized("/nonexistent/model.litertlm", "").isFailure)
            llm.release()
        }
    }
}
