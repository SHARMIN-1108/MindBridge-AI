package com.example.mindbridge.ui.familyupdates

sealed class FeedItem {
    data class PhotoUpdate(
        val id: String,
        val title: String,
        val senderAndDate: String,
        val message: String
    ) : FeedItem()

    data class AudioUpdate(
        val id: String,
        val title: String,
        val details: String,
        val icon: String
    ) : FeedItem()

    data class CallUpdate(
        val id: String,
        val title: String,
        val details: String,
        val icon: String
    ) : FeedItem()
}

/**
 * UI State for the Family Updates Screen adhering to MVVM architecture.
 */
data class FamilyUpdatesUiState(
    val subtitle: String = "A little news from the people you love.",
    val feedHeader: String = "Family Updates",
    val feedItems: List<FeedItem> = emptyList(),
    val showEmptyState: Boolean = true,
    val selectedTab: Int = 1
)
