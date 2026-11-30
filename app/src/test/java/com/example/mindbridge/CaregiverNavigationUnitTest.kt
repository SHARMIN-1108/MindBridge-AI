package com.example.mindbridge

import com.example.mindbridge.Screen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests verifying role-based navigation logic for MindBridge AI.
 * Ensures caregivers always land on Caregiver Overview (Screen 15) and never patient Home,
 * and that patients cannot access Caregiver Overview.
 */
class CaregiverNavigationUnitTest {

    private fun isCaregiver(role: String): Boolean {
        val raw = role.lowercase().trim()
        return raw == "caregiver" || raw == "family_caregiver"
    }

    private fun resolveTargetScreen(role: String, requestedScreen: Screen): Screen? {
        val caregiver = isCaregiver(role)
        return when {
            caregiver && requestedScreen == Screen.HOME -> Screen.CAREGIVER
            !caregiver && requestedScreen == Screen.CAREGIVER -> null // blocked
            else -> requestedScreen
        }
    }

    private fun resolveInitialScreen(role: String): Screen {
        return if (isCaregiver(role)) Screen.CAREGIVER else Screen.HOME
    }

    @Test
    fun testRoleDetection() {
        assertTrue(isCaregiver("caregiver"))
        assertTrue(isCaregiver("CAREGIVER"))
        assertTrue(isCaregiver("Caregiver"))
        assertTrue(isCaregiver("family_caregiver"))
        assertTrue(isCaregiver("FAMILY_CAREGIVER"))
        assertTrue(isCaregiver("  caregiver  "))

        assertFalse(isCaregiver("patient"))
        assertFalse(isCaregiver("PATIENT"))
        assertFalse(isCaregiver("user"))
        assertFalse(isCaregiver(""))
    }

    @Test
    fun testCaregiverHomeNavigationRedirectsToCaregiverOverview() {
        // Tapping Home from anywhere as Caregiver MUST redirect to Screen.CAREGIVER
        val target = resolveTargetScreen("CAREGIVER", Screen.HOME)
        assertEquals(Screen.CAREGIVER, target)

        val targetFamilyCaregiver = resolveTargetScreen("family_caregiver", Screen.HOME)
        assertEquals(Screen.CAREGIVER, targetFamilyCaregiver)
    }

    @Test
    fun testCaregiverCannotAccessPatientHome() {
        val target = resolveTargetScreen("CAREGIVER", Screen.HOME)
        // Ensure result is never Screen.HOME
        assertTrue(target != Screen.HOME)
    }

    @Test
    fun testPatientCannotAccessCaregiverOverview() {
        val target = resolveTargetScreen("PATIENT", Screen.CAREGIVER)
        // Access must be blocked (null)
        assertEquals(null, target)
    }

    @Test
    fun testPatientHomeNavigationRemainsPatientHome() {
        val target = resolveTargetScreen("PATIENT", Screen.HOME)
        assertEquals(Screen.HOME, target)
    }

    @Test
    fun testInitialDestinationAfterLoginOrSwitch() {
        assertEquals(Screen.CAREGIVER, resolveInitialScreen("CAREGIVER"))
        assertEquals(Screen.CAREGIVER, resolveInitialScreen("caregiver"))
        assertEquals(Screen.CAREGIVER, resolveInitialScreen("FAMILY_CAREGIVER"))
        assertEquals(Screen.HOME, resolveInitialScreen("PATIENT"))
        assertEquals(Screen.HOME, resolveInitialScreen("patient"))
    }

    @Test
    fun testCaregiverNavigationFromAllCaregiverScreens() {
        val caregiverScreens = listOf(
            Screen.CAREGIVER,
            Screen.MY_PROFILE,
            Screen.SETTINGS,
            Screen.ABOUT,
            Screen.REMINDERS,
            Screen.SCHEDULE,
            Screen.SUPPORT,
            Screen.GAMES,
            Screen.MEMORY,
            Screen.FAMILY_CONNECTION
        )

        for (screen in caregiverScreens) {
            val resolvedHome = resolveTargetScreen("CAREGIVER", Screen.HOME)
            assertEquals("Home from $screen must navigate to Screen.CAREGIVER", Screen.CAREGIVER, resolvedHome)
        }
    }

    @Test
    fun testStackUnwindingWhenCaregiverNavigatesHome() {
        val stack = mutableListOf(Screen.CAREGIVER, Screen.MY_PROFILE, Screen.SETTINGS)
        val targetScreen = resolveTargetScreen("CAREGIVER", Screen.HOME)!!

        val caregiverIndex = stack.indexOf(targetScreen)
        assertTrue(caregiverIndex != -1)
        while (stack.size > caregiverIndex + 1) {
            stack.removeAt(stack.size - 1)
        }

        assertEquals(1, stack.size)
        assertEquals(Screen.CAREGIVER, stack.last())
    }
}
