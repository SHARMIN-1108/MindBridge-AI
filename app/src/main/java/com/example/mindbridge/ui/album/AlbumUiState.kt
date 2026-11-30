package com.example.mindbridge.ui.album

import com.example.mindbridge.data.local.UserAccountDataStore

data class AlbumPhoto(
    val id: String,
    val title: String,
    val date: String,
    val emojiThumb: String,
    val imageUri: String? = null,
    val category: AlbumCategory = AlbumCategory.MY_FAMILY,
    val isSelected: Boolean = false
)

enum class AlbumCategory {
    MY_FAMILY, SPECIAL_DAYS, PLACES_I_LOVE
}

/**
 * UI State for the Family Album Screen adhering to MVVM architecture.
 */
data class AlbumUiState(
    val subtitle: String = "Familiar faces. Favorite moments.",
    val selectedCategory: AlbumCategory = AlbumCategory.MY_FAMILY,
    val allPhotos: List<AlbumPhoto> = UserAccountDataStore.getAlbumPhotos(),
    val selectedPersonName: String = "Family",
    val selectedTab: Int = 1,
    val navigateToVoice: Boolean = false,
    val navigateToPlaces: Boolean = false,
    val errorMessage: String? = null
) {
    val photos: List<AlbumPhoto>
        get() = allPhotos.filter { it.category == selectedCategory }
}
