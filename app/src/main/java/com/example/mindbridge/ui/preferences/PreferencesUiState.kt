package com.example.mindbridge.ui.preferences

data class PreferenceItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: String,
    val suggestions: List<String> = emptyList()
)

/**
 * UI State for the Personal Preferences / Things I Like Screen adhering to MVVM architecture.
 */
data class PreferencesUiState(
    val preferences: List<PreferenceItem> = defaultPreferences(),
    val editingItem: PreferenceItem? = null,
    val editingText: String = "",
    val showEditDialog: Boolean = false,
    val successMessage: String? = null,
    val selectedTab: Int = 3
) {
    companion object {
        fun defaultPreferences(): List<PreferenceItem> = listOf(
            PreferenceItem(
                id = "1",
                title = "Favorite activities",
                subtitle = "Walking · Gentle brain games",
                icon = "💡",
                suggestions = listOf("Walking", "Gentle brain games", "Morning stretches", "Listening to radio", "Sitting in garden", "Light yoga")
            ),
            PreferenceItem(
                id = "2",
                title = "Music",
                subtitle = "Familiar songs · Jazz",
                icon = "🎵",
                suggestions = listOf("Familiar songs", "Jazz", "Classical", "Folk songs", "Oldies & 60s", "Piano melodies", "Nature sounds")
            ),
            PreferenceItem(
                id = "3",
                title = "Foods",
                subtitle = "Tea · Apple pie",
                icon = "🍽️",
                suggestions = listOf("Tea", "Apple pie", "Warm soup", "Fresh fruit", "Biscuits", "Hot cocoa", "Oatmeal", "Pancakes")
            ),
            PreferenceItem(
                id = "4",
                title = "Hobbies",
                subtitle = "Gardening · Reading",
                icon = "🪴",
                suggestions = listOf("Gardening", "Reading", "Knitting", "Painting", "Bird watching", "Puzzles", "Photo albums", "Crafts")
            ),
            PreferenceItem(
                id = "5",
                title = "Familiar places",
                subtitle = "Home · Riverside Park",
                icon = "📍",
                suggestions = listOf("Home", "Riverside Park", "Botanical Garden", "Local Library", "Community Center", "Sunny Porch", "Old School")
            ),
            PreferenceItem(
                id = "6",
                title = "Conversation topics",
                subtitle = "Family · Garden · Seaside",
                icon = "💬",
                suggestions = listOf("Family", "Garden", "Seaside", "Childhood memories", "Favorite pets", "Travel stories", "Old friends", "Cooking")
            )
        )
    }
}
