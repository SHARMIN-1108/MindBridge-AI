package com.example.mindbridge

import com.example.mindbridge.data.local.CompanionMemoryStore
import com.example.mindbridge.ui.companion.ChatMessage
import com.example.mindbridge.ui.companion.CompanionContextData
import com.example.mindbridge.ui.companion.CompanionContextFormatter
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class Phase2CContinuityAndMemoryTest {

    private val userA = "test_user_a"
    private val userB = "test_user_b"

    @Before
    fun setup() {
        CompanionMemoryStore.setMemoryEnabled(true, userA)
        CompanionMemoryStore.clearMemories(userA)
        CompanionMemoryStore.setPreferredLanguage("Auto", userA)
        CompanionMemoryStore.setResponseLength("Short", userA)

        CompanionMemoryStore.setMemoryEnabled(true, userB)
        CompanionMemoryStore.clearMemories(userB)
        CompanionMemoryStore.setPreferredLanguage("Auto", userB)
    }

    @Test
    fun saveReviewUpdateDeleteClearAndDisableMemory() {
        assertTrue(CompanionMemoryStore.saveMemory("Enjoys gardening", userA))
        assertEquals(listOf("Enjoys gardening"), CompanionMemoryStore.load(userA).memories.map { it.text })

        val id = CompanionMemoryStore.load(userA).memories.first().id
        assertTrue(CompanionMemoryStore.updateMemory(id, "Enjoys rose gardening", userA))
        assertEquals("Enjoys rose gardening", CompanionMemoryStore.load(userA).memories.first().text)

        assertTrue(CompanionMemoryStore.deleteMemory(id, userA))
        assertTrue(CompanionMemoryStore.load(userA).memories.isEmpty())

        assertTrue(CompanionMemoryStore.setMemoryEnabled(false, userA))
        assertFalse(CompanionMemoryStore.saveMemory("Likes classical music", userA))
        assertTrue(CompanionMemoryStore.load(userA).memories.isEmpty())
    }

    @Test
    fun sensitiveContentIsNeverStored() {
        assertFalse(CompanionMemoryStore.saveMemory("My medication dosage is 500mg", userA))
        assertFalse(CompanionMemoryStore.saveMemory("My bank password is 1234", userA))
        assertFalse(CompanionMemoryStore.saveMemory("Diagnosis is diabetes", userA))
        assertTrue(CompanionMemoryStore.load(userA).memories.isEmpty())
    }

    @Test
    fun accountIsolationSeparatesUserAAndUserB() {
        assertTrue(CompanionMemoryStore.saveMemory("User A likes carnatic music", userA))
        assertTrue(CompanionMemoryStore.setPreferredLanguage("Tamil", userA))

        assertTrue(CompanionMemoryStore.saveMemory("User B likes cricket", userB))
        assertTrue(CompanionMemoryStore.setPreferredLanguage("English", userB))

        val prefsA = CompanionMemoryStore.load(userA)
        val prefsB = CompanionMemoryStore.load(userB)

        assertEquals("Tamil", prefsA.preferredLanguage)
        assertEquals(listOf("User A likes carnatic music"), prefsA.memories.map { it.text })

        assertEquals("English", prefsB.preferredLanguage)
        assertEquals(listOf("User B likes cricket"), prefsB.memories.map { it.text })
    }

    @Test
    fun contextFormatterIncludesLanguagePreferencesAndBoundedHistory() {
        CompanionMemoryStore.setPreferredLanguage("Tanglish", userA)
        CompanionMemoryStore.saveMemory("Likes evening stories", userA)
        val prefs = CompanionMemoryStore.load(userA)

        val history = (1..12).map { i ->
            ChatMessage(id = "$i", text = "Message $i", isUser = i % 2 == 1)
        }
        val prompt = CompanionContextFormatter.buildSystemInstruction(
            ctx = CompanionContextData(patientName = "Anitha", caregiverName = "Sanjana"),
            userPrefs = prefs,
            recentMessages = history
        )

        assertTrue(prompt.contains("English only"))
        assertFalse(prompt.contains("Preferred Language: Tanglish"))
        assertTrue(prompt.contains("Likes evening stories"))
        assertTrue(prompt.contains("[RECENT CONVERSATION CONTEXT]"))
        assertFalse(prompt.contains("Message 1\n")) // Only last 8 messages kept
        assertTrue(prompt.contains("Message 12"))
    }
}
