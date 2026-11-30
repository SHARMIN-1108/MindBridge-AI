package com.example.mindbridge.ui.aiconversations

data class ConversationItem(
    val id: String,
    val title: String,
    val dateTime: String,
    val snippet: String
)

/**
 * UI State for the AI Conversation History Screen adhering to MVVM architecture.
 */
data class AiConversationsUiState(
    val conversations: List<ConversationItem> = emptyList(),
    val selectedTab: Int = 0
)
