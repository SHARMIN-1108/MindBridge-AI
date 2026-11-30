package com.example.mindbridge.data.repository

import com.example.mindbridge.ui.games.GameDifficulty

/**
 * Singleton repository to share game difficulty and selected game across screens.
 */
object GameRepository {
    var difficulty: GameDifficulty = GameDifficulty.EASY
    var selectedGameId: String = "1"
}
