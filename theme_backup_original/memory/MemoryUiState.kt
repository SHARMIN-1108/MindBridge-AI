package com.example.mindbridge.ui.memory

data class MemoryItem(
    val id: String,
    val date: String,
    val title: String,
    val description: String
)

data class MemoryUiState(
    val subtitle: String = "Your personal moments and memories.",
    val memories: List<MemoryItem> = emptyList(),
    val selectedTab: Int = 1,
    val navigateToAlbum: Boolean = false,
    val navigateToAddMemory: Boolean = false
)
