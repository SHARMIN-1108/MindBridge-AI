package com.example.mindbridge.ui.places

data class PlaceItem(
    val id: String,
    val title: String,
    val description: String,
    val iconEmoji: String
)

/**
 * UI State for the Safe / Familiar Places Screen adhering to MVVM architecture.
 */
data class PlacesUiState(
    val subtitle: String = "Places you know, with a little help to get there.",
    val places: List<PlaceItem> = emptyList(),
    val selectedTab: Int = 0
)
