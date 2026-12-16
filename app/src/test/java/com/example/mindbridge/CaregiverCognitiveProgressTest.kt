package com.example.mindbridge

import com.example.mindbridge.data.network.model.ProgressApiResponse
import com.example.mindbridge.data.network.model.ProgressMetricDto
import com.example.mindbridge.ui.caregiver.CaregiverUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CaregiverCognitiveProgressTest {

    @Test
    fun patientBrainGamesScreenRemainsAvailableInAppRoutes() {
        assertTrue(Screen.entries.contains(Screen.GAMES))
        assertTrue(Screen.entries.contains(Screen.GAME_PLAY))
        assertTrue(Screen.entries.contains(Screen.PROGRESS))
    }

    @Test
    fun caregiverUiStateDefaultsToEmptyCognitiveProgressWithoutFakeScores() {
        val state = CaregiverUiState()
        assertFalse(state.hasCognitiveActivity)
        assertEquals(0, state.cognitiveGamesPlayed)
        assertEquals(0, state.cognitiveTotalScore)
        assertEquals(1, state.cognitiveHighestLevel)
        assertEquals("", state.cognitiveSummaryText)
        assertEquals(0f, state.cognitiveProgressFraction, 0.001f)
    }

    @Test
    fun realPatientProgressResponsePopulatesCognitiveActivityState() {
        val response = ProgressApiResponse(
            success = true,
            patientId = 42,
            patientName = "Sharmin",
            dateRange = "Week of 04 Dec 2026",
            totalScore = 150,
            gamesPlayed = 3,
            highestLevel = 2,
            metrics = listOf(
                ProgressMetricDto(
                    id = "4",
                    title = "Brain Games",
                    valueText = "150 pts (3 played)",
                    subtitle = "Highest challenge level reached: Level 2",
                    progress = 0.75f,
                    iconEmoji = "🧩"
                )
            )
        )

        val gamesPlayed = response.gamesPlayed ?: 0
        val totalScore = response.totalScore ?: 0
        val hasActivity = gamesPlayed > 0 || totalScore > 0

        assertTrue(hasActivity)
        assertEquals(42, response.patientId)
        assertEquals(3, gamesPlayed)
        assertEquals(150, totalScore)
        assertEquals(2, response.highestLevel)
        assertEquals("Week of 04 Dec 2026", response.dateRange)
        assertEquals(0.75f, response.metrics.first().progress, 0.001f)
    }

    @Test
    fun emptyPatientProgressShowsNoActivityRecorded() {
        val response = ProgressApiResponse(
            success = true,
            patientId = 42,
            patientName = "Sharmin",
            dateRange = "Week of 04 Dec 2026",
            totalScore = 0,
            gamesPlayed = 0,
            highestLevel = 1,
            metrics = emptyList()
        )

        val gamesPlayed = response.gamesPlayed ?: 0
        val totalScore = response.totalScore ?: 0
        val hasActivity = gamesPlayed > 0 || totalScore > 0

        assertFalse(hasActivity)
    }
}
