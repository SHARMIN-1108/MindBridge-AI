package com.example.mindbridge

import com.example.mindbridge.data.local.CompanionMemoryStore
import com.example.mindbridge.data.local.CompanionUserPreferences
import com.example.mindbridge.data.local.OnDeviceLlmService
import com.example.mindbridge.ui.companion.ChatMessage
import com.example.mindbridge.ui.companion.CompanionContextData
import com.example.mindbridge.ui.companion.CompanionContextFormatter
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase3HOptimizationTest {

    @Test
    fun repetitionLoopDetectorCatchesTamilAndEnglishLoopsWithoutFalsePositives() {
        val tamilLoop = "வணக்கம். தனியியலான தமிழ் பட்டியில் வருகிறேன். தனியியலான தமிழ் பட்டியில் வருகிறேன். தனியியலான தமிழ் பட்டியில் வருகிறேன்."
        assertTrue(OnDeviceLlmService.hasRepetitionLoop(tamilLoop))

        val tanglishLoop = "போது போனது நான் தேவையில் போனது. போது போனது நான் தேவையில் போனது. போது போனது நான் தேவையில் போனது."
        assertTrue(OnDeviceLlmService.hasRepetitionLoop(tanglishLoop))

        val normalStory = "Once upon a time, an owl named Ollie watched the stars above a quiet village and helped Lily feel calm."
        assertFalse(OnDeviceLlmService.hasRepetitionLoop(normalStory))
    }

    @Test
    fun systemPromptBoundsConversationHistoryToFourTurnsAndOmitsEmptyBloat() {
        val history = (1..10).map { i ->
            ChatMessage(id = "$i", text = "Turn message number $i", isUser = i % 2 == 1)
        }
        val prompt = CompanionContextFormatter.buildSystemInstruction(
            ctx = CompanionContextData(patientName = "TestPatient"),
            userPrefs = CompanionUserPreferences(),
            recentMessages = history
        )
        assertFalse(prompt.contains("Turn message number 1\n"))
        assertFalse(prompt.contains("Turn message number 6\n"))
        assertTrue(prompt.contains("Turn message number 7"))
        assertTrue(prompt.contains("Turn message number 10"))
        assertFalse(prompt.contains("Medications: None recorded"))
        assertFalse(prompt.contains("Saved Memories: None recorded"))
        assertFalse(prompt.contains("Family & Important People: None recorded"))
    }

    @Test
    fun responseLengthConstantsAndLifecycleMethodsAreSafe() = runBlocking {
        assertEquals(750, OnDeviceLlmService.DEFAULT_MAX_CHARS)
        assertEquals(1400, OnDeviceLlmService.STORY_MAX_CHARS)

        val llm = OnDeviceLlmService()
        llm.cancelGeneration()
        llm.resetConversation("test")
        llm.release()

        CompanionMemoryStore.clearMemories("p3h_user_a")
        CompanionMemoryStore.clearMemories("p3h_user_b")
        CompanionMemoryStore.saveMemory("I like evening tea", "p3h_user_a")
        assertEquals(0, CompanionMemoryStore.load("p3h_user_b").memories.size)
    }
}
