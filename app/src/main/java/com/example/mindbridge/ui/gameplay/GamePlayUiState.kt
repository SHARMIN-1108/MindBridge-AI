package com.example.mindbridge.ui.gameplay

enum class RecallPhase {
    MEMORIZE, RECALL
}

/**
 * UI State for the Interactive Game Play Screen adhering to MVVM architecture.
 */
data class GamePlayUiState(
    val gameId: String = "1",
    val gameTitle: String = "Match the Pictures",
    val level: Int = 1,
    val score: Int = 0,
    val isGameOver: Boolean = false,
    val isLevelWon: Boolean = false,
    val feedbackMessage: String = "Tap cards to find matches at your own pace.",

    // For Game 1 (Match Pictures)
    val selectedCardIndex: Int? = null,
    val matchedPairs: Set<Int> = emptySet(),
    val cards: List<String> = listOf("🌻", "🍎", "🌻", "🍎", "⭐", "⭐"),

    // For Game 2 (Remember Objects)
    val phase: RecallPhase = RecallPhase.MEMORIZE,
    val targetObjects: List<String> = listOf("☕"),
    val objectOptions: List<String> = listOf("☕", "🍎", "🔑", "🌻"),
    val recallResult: String? = null,

    // For Game 3 (Complete Pattern)
    val patternSequence: List<String> = listOf("🟦", "🔴", "🟦", "🔴"),
    val patternOptions: List<String> = listOf("🟦", "🔴", "⭐"),
    val correctPatternAnswer: String = "🟦",
    val patternResult: String? = null
)
