package com.example.mindbridge.ui.progress

data class MetricItem(
    val id: String,
    val title: String,
    val valueText: String,
    val subtitle: String,
    val progress: Float,
    val iconEmoji: String
)

/**
 * UI State for the Activity Progress Screen adhering to MVVM architecture.
 */
data class ProgressUiState(
    val dateRange: String = "This Week",
    val bannerMessage: String = "Start your daily activities and games to track your progress here.",
    val totalScore: Int = 0,
    val gamesPlayed: Int = 0,
    val highestLevel: Int = 1,
    val memoriesSavedCount: Int = 0,
    val weeklyStreak: Int = 0,
    val metrics: List<MetricItem> = listOf(
        MetricItem("1", "Total Score Earned", "0 pts", "Earned from Brain Games", 0.0f, "⭐"),
        MetricItem("2", "Games played", "0", "Gentle brain games played", 0.0f, "🧩"),
        MetricItem("3", "Memories added", "0", "Stories and photos saved", 0.0f, "🖼️"),
        MetricItem("4", "Highest Level Reached", "Level 1", "Cognitive challenge level", 0.1f, "🏆")
    ),
    val footerText: String = "Every moment counts. Enjoy activities at your own pace.",
    val selectedTab: Int = 2
)
