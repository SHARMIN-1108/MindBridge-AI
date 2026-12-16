package com.example.mindbridge

import com.example.mindbridge.ui.companion.ChatMessage
import com.example.mindbridge.ui.companion.CompanionActionType
import com.example.mindbridge.ui.companion.CompanionContextData
import com.example.mindbridge.ui.companion.CompanionFeatureAction
import com.example.mindbridge.ui.companion.CompanionResponseEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EmergencySupportActionTest {

    private val ctx = CompanionContextData(
        patientName = "Sharmin",
        caregiverName = "Caregiver",
        caregiverPhone = "+15551234567"
    )

    @Test
    fun emergencyPromptProducesOpenEmergencyAndSupportAction() {
        val result = CompanionResponseEngine.generateReply(
            input = "This is an emergency. I am lost and need help now.",
            ctx = ctx,
            memoryIndex = 0,
            triviaIndex = 0,
            storyIndex = 0,
            wordGameIndex = 0
        )

        assertTrue(result.shouldPreferLocal)
        assertTrue(result.highlightCaregiverCard)
        assertNotNull(result.suggestedAction)
        assertEquals(CompanionActionType.OPEN_SUPPORT, result.suggestedAction?.type)
        assertTrue(
            result.suggestedAction?.label?.contains("Open Emergency and Support") == true
        )
        assertTrue(result.text.contains("Open Emergency and Support"))
    }

    @Test
    fun emergencyTakesPriorityOverMedicationMemoryAndAlbum() {
        val result = CompanionResponseEngine.generateReply(
            input = "This is an emergency! I feel dizzy and forgot my medication, memory, and family album.",
            ctx = ctx,
            memoryIndex = 0,
            triviaIndex = 0,
            storyIndex = 0,
            wordGameIndex = 0
        )

        assertTrue(result.shouldPreferLocal)
        assertEquals(CompanionActionType.OPEN_SUPPORT, result.suggestedAction?.type)
    }

    @Test
    fun ordinaryConversationsDoNotShowEmergencyButton() {
        val prompts = listOf(
            "Hello, how are you?",
            "Tell me a short story.",
            "What is the weather like?"
        )

        for (prompt in prompts) {
            val result = CompanionResponseEngine.generateReply(
                input = prompt,
                ctx = ctx,
                memoryIndex = 0,
                triviaIndex = 0,
                storyIndex = 0,
                wordGameIndex = 0
            )
            assertNotEquals(
                "Ordinary prompt '$prompt' must not trigger OPEN_SUPPORT",
                CompanionActionType.OPEN_SUPPORT,
                result.suggestedAction?.type
            )
            assertFalse(result.text.contains("Open Emergency and Support"))
        }
    }

    @Test
    fun chatMessagePreservesSuggestedActionForEmergencyAndNullForOrdinaryChat() {
        val emergencyAction = CompanionFeatureAction(
            type = CompanionActionType.OPEN_SUPPORT,
            label = "🚨 Open Emergency and Support"
        )
        val emergencyMsg = ChatMessage(
            id = "1",
            text = "You are not alone.",
            isUser = false,
            suggestedAction = emergencyAction
        )
        val normalMsg = ChatMessage(
            id = "2",
            text = "Hello!",
            isUser = false
        )

        assertEquals(CompanionActionType.OPEN_SUPPORT, emergencyMsg.suggestedAction?.type)
        assertNull(normalMsg.suggestedAction)
    }
}
