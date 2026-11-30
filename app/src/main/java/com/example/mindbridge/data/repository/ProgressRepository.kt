package com.example.mindbridge.data.repository

import android.util.Log
import com.example.mindbridge.data.local.MindBridgePrefs
import com.example.mindbridge.data.network.ApiClient
import com.example.mindbridge.data.network.model.ProgressApiResponse
import com.example.mindbridge.data.network.model.SaveGameScoreRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Singleton repository to track, fetch, and share user activity progress stats across the app.
 * Persists brain games gameplay scores to PHP/MySQL backend game_sessions table.
 */
object ProgressRepository {
    data class ProgressStats(
        val totalScore: Int = 0,
        val gamesPlayed: Int = 0,
        val highestLevel: Int = 1,
        val memoriesSavedCount: Int = 0,
        val weeklyStreak: Int = 0
    )

    private val _stats = MutableStateFlow(ProgressStats())
    val stats: StateFlow<ProgressStats> = _stats.asStateFlow()

    private val scope = CoroutineScope(Dispatchers.IO)

    fun addGameScore(
        scoreEarned: Int,
        levelReached: Int,
        gameId: String = "1",
        gameTitle: String = "Brain Game",
        patientId: Int? = null
    ) {
        _stats.update {
            it.copy(
                totalScore = it.totalScore + scoreEarned,
                gamesPlayed = it.gamesPlayed + 1,
                highestLevel = maxOf(it.highestLevel, levelReached)
            )
        }

        // Persist to backend game_sessions table
        scope.launch {
            try {
                val targetPatientId = patientId ?: if (MindBridgePrefs.getUserRole().equals("CAREGIVER", ignoreCase = true)) {
                    MindBridgePrefs.getActivePatientId()
                } else null

                val req = SaveGameScoreRequest(
                    gameId = gameId,
                    gameTitle = gameTitle,
                    score = scoreEarned,
                    levelReached = levelReached,
                    durationSeconds = 30,
                    patientId = targetPatientId
                )
                val response = ApiClient.apiService.saveGameScore(req)
                if (response.isSuccessful && response.body()?.success == true) {
                    Log.d("ProgressRepository", "Game score saved to MySQL successfully")
                } else {
                    Log.w("ProgressRepository", "Failed to save game score to backend: ${response.message()}")
                }
            } catch (e: Exception) {
                Log.w("ProgressRepository", "Error saving game score to backend: ${e.message}")
            }
        }
    }

    fun incrementMemoryCount() {
        _stats.update {
            it.copy(memoriesSavedCount = it.memoriesSavedCount + 1)
        }
    }

    suspend fun fetchProgress(patientId: Int? = null): ProgressApiResponse? = withContext(Dispatchers.IO) {
        val targetId = patientId ?: if (MindBridgePrefs.getUserRole().equals("CAREGIVER", ignoreCase = true)) {
            MindBridgePrefs.getActivePatientId()
        } else null
        try {
            val res = ApiClient.apiService.getProgress(targetId)
            if (res.isSuccessful && res.body()?.success == true) {
                val body = res.body()!!
                if (body.totalScore != null) {
                    _stats.update {
                        it.copy(
                            totalScore = body.totalScore,
                            gamesPlayed = body.gamesPlayed ?: it.gamesPlayed,
                            highestLevel = body.highestLevel ?: it.highestLevel
                        )
                    }
                }
                return@withContext body
            }
        } catch (_: Throwable) {}
        null
    }

    fun resetState() {
        _stats.value = ProgressStats()
    }
}
