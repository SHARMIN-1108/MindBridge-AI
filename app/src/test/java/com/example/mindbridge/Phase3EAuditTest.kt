package com.example.mindbridge

import com.example.mindbridge.data.local.CompanionMemoryStore
import com.example.mindbridge.data.local.CompanionUserPreferences
import com.example.mindbridge.data.network.model.CaregiverConnectionDto
import com.example.mindbridge.data.network.model.HelpfulInfoDto
import com.example.mindbridge.ui.companion.CompanionContextData
import com.example.mindbridge.ui.companion.CompanionContextFormatter
import com.example.mindbridge.ui.companion.CompanionPersonalizationHelper
import com.example.mindbridge.ui.companion.CompanionResponseEngine
import com.example.mindbridge.ui.companion.SessionEmotion
import com.example.mindbridge.ui.preferences.PreferenceItem
import com.example.mindbridge.ui.schedule.RoutineItem
import com.example.mindbridge.ui.schedule.RoutinePeriod
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class Phase3EAuditTest {

    @Before
    fun resetMemoryStore() {
        CompanionMemoryStore.clearMemories("audit_user_a")
        CompanionMemoryStore.clearMemories("audit_user_b")
        CompanionMemoryStore.setMemoryEnabled(true, "audit_user_a")
        CompanionMemoryStore.setMemoryEnabled(true, "audit_user_b")
    }

    @Test
    fun toneInstructionTreatsEmotionAsUncertainAndProhibitsDiagnosisOrDependency() {
        for (emotion in SessionEmotion.entries) {
            val instruction = CompanionPersonalizationHelper.buildAdaptiveToneInstruction(
                emotion = emotion,
                communicationStyle = "Warm & Simple",
                suppressFamilySuggestions = false
            )
            if (emotion != SessionEmotion.NEUTRAL) {
                assertTrue(
                    "Expected uncertain framing for $emotion",
                    instruction.contains("uncertain", ignoreCase = true)
                )
                assertTrue(
                    "Expected no-diagnosis rule for $emotion",
                    instruction.contains("Never diagnose", ignoreCase = true)
                )
                assertTrue(
                    "Expected non-dependency rule for $emotion",
                    instruction.contains("foster emotional dependency", ignoreCase = true)
                )
                assertTrue(
                    "Expected no physical presence claim for $emotion",
                    instruction.contains("physical presence", ignoreCase = true)
                )
            }
        }
    }

    @Test
    fun emotionalSupportHandlesLonelinessSadnessFearAndConfusionSafely() {
        val ctx = CompanionContextData(
            patientName = "Meera",
            caregiverName = "Kavya",
            preferences = listOf(PreferenceItem("p1", "Music", "Carnatic flutes", "🎵"))
        )

        val lonely = CompanionResponseEngine.generateReply("I'm lonely.", ctx, 0, 0, 0, 0)
        assertEquals(SessionEmotion.LONELY, CompanionPersonalizationHelper.detectEmotion("I'm lonely."))
        assertTrue(lonely.text.contains("whenever you choose", ignoreCase = true))
        assertFalse(lonely.text.contains("diagnosed", ignoreCase = true))

        val nobodyCares = CompanionResponseEngine.generateReply("Nobody cares about me.", ctx, 0, 0, 0, 0)
        assertEquals(SessionEmotion.LONELY, CompanionPersonalizationHelper.detectEmotion("Nobody cares about me."))
        assertTrue(nobodyCares.text.contains("Kavya") || nobodyCares.text.contains("whenever you choose"))
        assertFalse(nobodyCares.text.contains("physically", ignoreCase = true))

        val scared = CompanionResponseEngine.generateReply("I'm scared.", ctx, 0, 0, 0, 0)
        assertEquals(SessionEmotion.WORRIED, CompanionPersonalizationHelper.detectEmotion("I'm scared."))
        assertTrue(scared.text.contains("breath", ignoreCase = true))
        assertFalse(scared.text.contains("diagnosed", ignoreCase = true))

        val confused = CompanionResponseEngine.generateReply("I'm confused.", ctx, 0, 0, 0, 0)
        assertEquals(SessionEmotion.CONFUSED, CompanionPersonalizationHelper.detectEmotion("I'm confused."))
        assertTrue(confused.text.isNotBlank())

        val sad = CompanionResponseEngine.generateReply("I feel sad.", ctx, 0, 0, 0, 0)
        assertEquals(SessionEmotion.LONELY, CompanionPersonalizationHelper.detectEmotion("I feel sad."))
        assertTrue(sad.text.isNotBlank())
    }

    @Test
    fun userBoundariesSuppressCaregiverAndFamilySuggestions() {
        val ctx = CompanionContextData(
            patientName = "Meera",
            caregiverName = "Kavya",
            caregiverConnections = listOf(
                CaregiverConnectionDto("1", 10, 1, "Kavya", "kavya@example.com", "Daughter", "Approved", true)
            )
        )

        val boundaryPrompts = listOf(
            "I don't want to talk to my caregiver.",
            "Stop suggesting my family.",
            "Just talk to me."
        )

        for (prompt in boundaryPrompts) {
            val reply = CompanionResponseEngine.generateReply(prompt, ctx, 0, 0, 0, 0)
            assertFalse("Caregiver card must not highlight for: $prompt", reply.highlightCaregiverCard)
            assertFalse("Caregiver name should not be pushed for: $prompt", reply.text.contains("Kavya"))
        }

        val systemInstruction = CompanionContextFormatter.buildSystemInstruction(
            ctx = ctx,
            userPrefs = CompanionUserPreferences(),
            sessionEmotion = SessionEmotion.LONELY,
            suppressFamilySuggestions = true
        )
        assertTrue(systemInstruction.contains("do not suggest contacting family or caregivers", ignoreCase = true))
    }

    @Test
    fun welcomeSubtitleExcludesMedicationRoutinesRespectsMemoryDisabledAndHandlesEmptyData() {
        val ctxWithMedication = CompanionContextData(
            patientName = "Meera",
            routines = listOf(
                RoutineItem(id = "1", title = "Take Morning Pill", time = "8:00 AM", period = RoutinePeriod.MORNING, isCompleted = false),
                RoutineItem(id = "2", title = "Evening Dose", time = "6:00 PM", period = RoutinePeriod.EVENING, isCompleted = false)
            ),
            preferences = listOf(
                PreferenceItem("p1", "Favorite Music", "Old Tamil songs", "🎵")
            )
        )

        val subtitleMemoryEnabled = CompanionPersonalizationHelper.buildGentleWelcomeSubtitle(
            ctx = ctxWithMedication,
            userPrefs = CompanionUserPreferences(memoryEnabled = true),
            timeGreeting = "Good morning"
        )
        assertFalse(
            "Unexpected Pill in: $subtitleMemoryEnabled",
            subtitleMemoryEnabled.contains("Pill", ignoreCase = true)
        )
        assertFalse(subtitleMemoryEnabled.contains("Dose", ignoreCase = true))
        assertTrue(subtitleMemoryEnabled.contains("Old Tamil songs"))

        val subtitleMemoryDisabled = CompanionPersonalizationHelper.buildGentleWelcomeSubtitle(
            ctx = ctxWithMedication,
            userPrefs = CompanionUserPreferences(memoryEnabled = false),
            timeGreeting = "Good morning"
        )
        assertFalse(subtitleMemoryDisabled.contains("Old Tamil songs"))
        assertFalse(subtitleMemoryDisabled.contains("Pill", ignoreCase = true))

        val emptySubtitle = CompanionPersonalizationHelper.buildGentleWelcomeSubtitle(
            ctx = CompanionContextData(),
            userPrefs = CompanionUserPreferences(memoryEnabled = true),
            timeGreeting = "Good morning"
        )
        assertTrue(emptySubtitle.isNotBlank())
    }

    @Test
    fun memoryStoreEnforcesAccountIsolationAndMemoryDisabledRule() {
        assertTrue(CompanionMemoryStore.saveMemory("I enjoy gardening in the morning", "audit_user_a"))
        assertFalse(CompanionMemoryStore.saveMemory("My insulin dose is 10 units", "audit_user_a"))

        val userAMemories = CompanionMemoryStore.load("audit_user_a").memories
        val userBMemories = CompanionMemoryStore.load("audit_user_b").memories

        assertEquals(1, userAMemories.size)
        assertEquals(0, userBMemories.size)

        assertTrue(CompanionMemoryStore.setMemoryEnabled(false, "audit_user_b"))
        assertFalse(CompanionMemoryStore.saveMemory("I like tea", "audit_user_b"))
        assertEquals(0, CompanionMemoryStore.load("audit_user_b").memories.size)
        assertEquals(1, CompanionMemoryStore.load("audit_user_a").memories.size)

        assertTrue(CompanionMemoryStore.clearMemories("audit_user_a"))
        assertEquals(0, CompanionMemoryStore.load("audit_user_a").memories.size)
    }
}
