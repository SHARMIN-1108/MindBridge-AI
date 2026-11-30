package com.example.mindbridge.ui.gameplay

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mindbridge.data.repository.GameRepository
import com.example.mindbridge.data.repository.ProgressRepository
import com.example.mindbridge.ui.games.GameDifficulty
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel for the Interactive Game Play Screen adhering to MVVM architecture.
 */
class GamePlayViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(GamePlayUiState())
    val uiState: StateFlow<GamePlayUiState> = _uiState.asStateFlow()

    fun loadGame(gameId: String, nextLevel: Int = 1) {
        val difficulty = GameRepository.difficulty
        val diffText = if (difficulty == GameDifficulty.MEDIUM) " (Medium)" else " (Easy)"

        when (gameId) {
            "1" -> {
                val pairCount = if (difficulty == GameDifficulty.MEDIUM) minOf(3 + nextLevel, 6) else minOf(1 + nextLevel, 4)
                val baseEmojis = listOf("🌻", "🍎", "⭐", "🚗", "⚽", "🌙", "🎈", "🐱")
                val selectedEmojis = baseEmojis.take(pairCount)
                val cards = (selectedEmojis + selectedEmojis).shuffled()

                _uiState.update {
                    it.copy(
                        gameId = "1",
                        gameTitle = "Match the Pictures - Level $nextLevel$diffText",
                        level = nextLevel,
                        cards = cards,
                        isGameOver = false,
                        isLevelWon = false,
                        matchedPairs = emptySet(),
                        selectedCardIndex = null,
                        feedbackMessage = "Level $nextLevel$diffText: Find all $pairCount matching pairs!"
                    )
                }
            }
            "2" -> {
                val allObjs = listOf("☕", "🍎", "🔑", "🌻", "📚", "🎨")
                val targetCount = if (difficulty == GameDifficulty.MEDIUM) minOf(1 + nextLevel, 3) else 1
                val targetList = allObjs.take(targetCount)
                val extraCount = if (difficulty == GameDifficulty.MEDIUM) 3 else 2
                val options = (targetList + allObjs.filter { !targetList.contains(it) }.shuffled().take(extraCount)).shuffled()
                val memorizeTime = if (difficulty == GameDifficulty.MEDIUM) 2200L else 3800L

                _uiState.update {
                    it.copy(
                        gameId = "2",
                        gameTitle = "Remember the Objects - Level $nextLevel$diffText",
                        level = nextLevel,
                        phase = RecallPhase.MEMORIZE,
                        targetObjects = targetList,
                        objectOptions = options,
                        isGameOver = false,
                        isLevelWon = false,
                        recallResult = null,
                        feedbackMessage = "Level $nextLevel$diffText: Memorize ${targetList.joinToString(" & ")}..."
                    )
                }
                viewModelScope.launch {
                    delay(memorizeTime)
                    _uiState.update {
                        it.copy(
                            phase = RecallPhase.RECALL,
                            feedbackMessage = "Which object(s) did you just see?"
                        )
                    }
                }
            }
            "3" -> {
                val shapes = if (difficulty == GameDifficulty.MEDIUM) listOf("🟦", "🔴", "⭐", "🟢") else listOf("🟦", "🔴")
                val patternLength = if (difficulty == GameDifficulty.MEDIUM) 3 + (nextLevel * 2) else 2 + (nextLevel * 2)
                val sequence = List(patternLength) { shapes[it % shapes.size] }
                val correct = sequence.last()
                val options = if (difficulty == GameDifficulty.MEDIUM) shapes.shuffled() else (shapes + listOf("⭐")).shuffled()

                _uiState.update {
                    it.copy(
                        gameId = "3",
                        gameTitle = "Complete the Pattern - Level $nextLevel$diffText",
                        level = nextLevel,
                        patternSequence = sequence,
                        patternOptions = options,
                        correctPatternAnswer = correct,
                        isGameOver = false,
                        isLevelWon = false,
                        patternResult = null,
                        feedbackMessage = "Level $nextLevel$diffText: Choose the shape that completes the pattern."
                    )
                }
            }
        }
    }

    fun onCardClicked(index: Int) {
        val state = _uiState.value
        if (state.gameId != "1" || state.isGameOver || state.isLevelWon) return
        if (state.matchedPairs.contains(index) || state.selectedCardIndex == index) return

        if (state.selectedCardIndex == null) {
            _uiState.update { it.copy(selectedCardIndex = index) }
        } else {
            val firstIndex = state.selectedCardIndex
            val firstCard = state.cards[firstIndex]
            val secondCard = state.cards[index]

            if (firstCard == secondCard) {
                val newMatched = state.matchedPairs + firstIndex + index
                val isWon = newMatched.size == state.cards.size
                val earned = 10 * state.level
                if (isWon) {
                    ProgressRepository.addGameScore(earned, state.level, "1", "Match the Pictures")
                }
                _uiState.update {
                    it.copy(
                        matchedPairs = newMatched,
                        selectedCardIndex = null,
                        score = it.score + earned,
                        isLevelWon = isWon,
                        isGameOver = isWon,
                        feedbackMessage = if (isWon) "Level ${state.level} Completed! Moving to next level..." else "Great job! Found a match."
                    )
                }
                if (isWon) {
                    viewModelScope.launch {
                        delay(1500L)
                        loadGame("1", state.level + 1)
                    }
                }
            } else {
                _uiState.update {
                    it.copy(
                        selectedCardIndex = null,
                        feedbackMessage = "Not a match. Try again gently."
                    )
                }
            }
        }
    }

    fun onObjectSelected(option: String) {
        val state = _uiState.value
        if (state.gameId != "2" || state.phase != RecallPhase.RECALL || state.isGameOver) return

        val isCorrect = state.targetObjects.all { option.contains(it) } || option == state.targetObjects.first()
        if (isCorrect) {
            val earned = 15 * state.level
            ProgressRepository.addGameScore(earned, state.level, "2", "Remember the Objects")
            _uiState.update {
                it.copy(
                    recallResult = "Correct! Advancing to Level ${state.level + 1}...",
                    score = it.score + earned,
                    isLevelWon = true,
                    isGameOver = true,
                    feedbackMessage = "Wonderful memory recall!"
                )
            }
            viewModelScope.launch {
                delay(1500L)
                loadGame("2", state.level + 1)
            }
        } else {
            _uiState.update {
                it.copy(
                    recallResult = "Not quite. Level Failed.",
                    isGameOver = true,
                    feedbackMessage = "Game Over. You reached Level ${state.level}!"
                )
            }
        }
    }

    fun onPatternSelected(option: String) {
        val state = _uiState.value
        if (state.gameId != "3" || state.isGameOver) return

        val isCorrect = option == state.correctPatternAnswer
        if (isCorrect) {
            val earned = 15 * state.level
            ProgressRepository.addGameScore(earned, state.level, "3", "Complete the Pattern")
            _uiState.update {
                it.copy(
                    patternResult = "Correct! Advancing to Level ${state.level + 1}...",
                    score = it.score + earned,
                    isLevelWon = true,
                    isGameOver = true,
                    feedbackMessage = "Brilliant pattern completion!"
                )
            }
            viewModelScope.launch {
                delay(1500L)
                loadGame("3", state.level + 1)
            }
        } else {
            _uiState.update {
                it.copy(
                    patternResult = "Not quite. Level Failed.",
                    isGameOver = true,
                    feedbackMessage = "Game Over. You reached Level ${state.level}!"
                )
            }
        }
    }

    fun restartGame() {
        loadGame(_uiState.value.gameId, 1)
    }

    fun resetState() {
        _uiState.value = GamePlayUiState()
    }
}
