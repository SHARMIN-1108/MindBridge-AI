package com.example.mindbridge

import com.example.mindbridge.data.local.CompanionMemoryStore
import com.example.mindbridge.data.local.DeviceAiCompatibility
import com.example.mindbridge.data.local.LocalModelManager
import com.example.mindbridge.data.local.MindBridgePrefs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase4DOnboardingAuditTest {

    @Test
    fun deviceCompatibilityCategorizesRamSafely() {
        val (lowCompat, lowMsg) = LocalModelManager.assessDeviceCompatibility(2_000_000_000L)
        assertEquals(DeviceAiCompatibility.UNSUPPORTED, lowCompat)
        assertNotNull(lowMsg)
        assertTrue(lowMsg!!.contains("memory", ignoreCase = true))

        val (midCompat, midMsg) = LocalModelManager.assessDeviceCompatibility(4_000_000_000L)
        assertEquals(DeviceAiCompatibility.LIMITED_MEMORY, midCompat)
        assertNotNull(midMsg)

        val (highCompat, highMsg) = LocalModelManager.assessDeviceCompatibility(8_000_000_000L)
        assertEquals(DeviceAiCompatibility.SUITABLE, highCompat)
        assertNull(highMsg)
    }

    @Test
    fun modelMetadataIsSharedAndContainsNoUserIdentity() {
        assertFalse(LocalModelManager.MODEL_FILENAME.contains("user", ignoreCase = true))
        assertTrue(LocalModelManager.EXPECTED_SIZE_BYTES > 1_500_000_000L)
        assertEquals(64, LocalModelManager.EXPECTED_SHA256.length)
    }

    @Test
    fun logoutClearsSessionWithoutLeakingAccountCaches() {
        MindBridgePrefs.saveUser(101, "AccountA", "a@example.com")
        MindBridgePrefs.savePersonalPreferencesJson("[{\"id\":\"1\"}]")
        MindBridgePrefs.clear()

        assertFalse(MindBridgePrefs.isLoggedIn())
        assertEquals(-1, MindBridgePrefs.getUserId())
        assertNull(MindBridgePrefs.getPersonalPreferencesJson())

        CompanionMemoryStore.clearMemories("p4d_a")
        CompanionMemoryStore.clearMemories("p4d_b")
        CompanionMemoryStore.saveMemory("Account A favorite song", "p4d_a")
        assertEquals(0, CompanionMemoryStore.load("p4d_b").memories.size)
    }
}
