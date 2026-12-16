package com.example.mindbridge

import com.example.mindbridge.data.local.CompanionUserPreferences
import com.example.mindbridge.data.network.model.HelpfulInfoDto
import com.example.mindbridge.ui.companion.CompanionContextData
import com.example.mindbridge.ui.companion.CompanionContextFormatter
import com.example.mindbridge.ui.companion.CompanionPersonalizationHelper
import com.example.mindbridge.ui.companion.CompanionResponseEngine
import com.example.mindbridge.ui.companion.SessionEmotion
import com.example.mindbridge.ui.preferences.PreferenceItem
import com.example.mindbridge.ui.schedule.RoutineItem
import com.example.mindbridge.ui.schedule.RoutinePeriod
import org.junit.Assert.*
import org.junit.Test

class Phase3EPersonalizationTest {

    @Test
    fun detectsEmotionsAndAdaptsSystemTone() {
        assertEquals(SessionEmotion.LONELY, CompanionPersonalizationHelper.detectEmotion("I feel lonely today"))
        assertEquals(SessionEmotion.WORRIED, CompanionPersonalizationHelper.detectEmotion("I am worried about tomorrow"))
        assertEquals(SessionEmotion.TIRED, CompanionPersonalizationHelper.detectEmotion("I feel very tired"))
        assertEquals(SessionEmotion.CONFUSED, CompanionPersonalizationHelper.detectEmotion("I forgot where I was going"))
        assertEquals(SessionEmotion.POSITIVE, CompanionPersonalizationHelper.detectEmotion("I am feeling good!"))
        assertNull(CompanionPersonalizationHelper.detectEmotion("What is the solar system?"))

        val ctx = CompanionContextData(
            patientName = "Anitha",
            helpfulInfo = HelpfulInfoDto(communicationStyle = "Calm & Short")
        )
        val prompt = CompanionContextFormatter.buildSystemInstruction(
            ctx = ctx,
            userPrefs = CompanionUserPreferences(),
            sessionEmotion = SessionEmotion.LONELY
        )
        assertTrue(prompt.contains("Calm & Short"))
        assertTrue(prompt.contains("never foster emotional dependency"))
    }

    @Test
    fun buildsNonIntrusivePersonalizedWelcomeAndLonelinessComfort() {
        val ctx = CompanionContextData(
            patientName = "Anitha",
            caregiverName = "Sanjana",
            routines = listOf(RoutineItem("1", "Morning Walk", "8:00 AM", RoutinePeriod.MORNING, false)),
            preferences = listOf(PreferenceItem("2", "Favorite Music", "Carnatic classical", "🎵"))
        )
        val welcome = CompanionPersonalizationHelper.buildGentleWelcomeSubtitle(ctx, CompanionUserPreferences(), "Good morning")
        assertTrue(welcome.contains("Morning Walk"))

        val lonelyReply = CompanionResponseEngine.generateReply("I feel lonely", ctx, 0, 0, 0, 0)
        assertTrue(lonelyReply.text.contains("Carnatic classical"))
        assertTrue(lonelyReply.text.contains("Sanjana"))
    }
}
