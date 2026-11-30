package com.example.mindbridge.ui.progress

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mindbridge.data.local.MindBridgePrefs
import com.example.mindbridge.data.local.UserAccountDataStore
import com.example.mindbridge.data.repository.ProgressRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel for the Activity Progress Screen adhering to MVVM architecture.
 */
class ProgressViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(ProgressUiState())
    val uiState: StateFlow<ProgressUiState> = _uiState.asStateFlow()

    init {
        refreshProgress()
    }

    fun refreshProgress() {
        val patientId = if (MindBridgePrefs.getUserRole().equals("CAREGIVER", ignoreCase = true)) {
            MindBridgePrefs.getActivePatientId()
        } else null

        viewModelScope.launch {
            val response = ProgressRepository.fetchProgress(patientId)
            val stats = ProgressRepository.stats.value
            if (response != null && response.metrics.isNotEmpty()) {
                _uiState.update { current ->
                    current.copy(
                        dateRange = response.dateRange ?: current.dateRange,
                        bannerMessage = response.bannerMessage ?: current.bannerMessage,
                        footerText = response.footerText ?: current.footerText,
                        totalScore = response.totalScore ?: stats.totalScore,
                        gamesPlayed = response.gamesPlayed ?: stats.gamesPlayed,
                        highestLevel = response.highestLevel ?: stats.highestLevel,
                        metrics = response.metrics.map { m ->
                            MetricItem(
                                id = m.id,
                                title = m.title,
                                valueText = m.valueText,
                                subtitle = m.subtitle,
                                progress = m.progress,
                                iconEmoji = m.iconEmoji
                            )
                        }
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        totalScore = stats.totalScore,
                        gamesPlayed = stats.gamesPlayed,
                        highestLevel = stats.highestLevel,
                        metrics = listOf(
                            MetricItem("1", "Total Score Earned", "${stats.totalScore} pts", "Earned from Brain Games", if (stats.totalScore > 0) 0.5f else 0.0f, "⭐"),
                            MetricItem("2", "Games played", "${stats.gamesPlayed}", "Gentle brain games played", if (stats.gamesPlayed > 0) 0.4f else 0.0f, "🧩"),
                            MetricItem("3", "Memories added", "${stats.memoriesSavedCount}", "Stories and photos saved", if (stats.memoriesSavedCount > 0) 0.3f else 0.0f, "🖼️"),
                            MetricItem("4", "Highest Level Reached", "Level ${stats.highestLevel}", "Cognitive challenge level", 0.1f * stats.highestLevel.toFloat(), "🏆")
                        )
                    )
                }
            }
        }
    }

    fun resetState() {
        refreshProgress()
    }
}
