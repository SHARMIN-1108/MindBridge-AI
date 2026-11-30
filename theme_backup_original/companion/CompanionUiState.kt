package com.example.mindbridge.ui.companion

import com.example.mindbridge.data.network.model.EmotionOption
import com.example.mindbridge.data.network.model.QuickPrompt

enum class CompanionVisualState {
    IDLE,
    LISTENING,
    THINKING,
    SPEAKING
}

data class ChatMessage(
    val id: String,
    val text: String,
    val isUser: Boolean,
    val timestamp: Long = System.currentTimeMillis()
)

data class CompanionUiState(
    val userName: String = "",
    val greeting: String = "Hello. How are you feeling today?",
    val subtitle: String = "I am here to listen and help at your pace.",
    val messageInput: String = "",
    val visualState: CompanionVisualState = CompanionVisualState.IDLE,
    val isListening: Boolean = false,
    val isSpeaking: Boolean = false,
    val rmsLevel: Float = 0f,
    val caregiverName: String = "Caregiver",
    val caregiverPhone: String = "",
    val emotionalOptions: List<EmotionOption> = listOf(
        EmotionOption("😊", "Feeling good", "I am feeling good today!"),
        EmotionOption("😌", "Calm & peaceful", "I feel calm and peaceful today."),
        EmotionOption("🥱", "A bit tired", "I am feeling a bit tired."),
        EmotionOption("😟", "A little anxious", "I feel a little anxious today."),
        EmotionOption("💬", "Want to chat", "I would love to have a friendly chat.")
    ),
    val quickPrompts: List<QuickPrompt> = listOf(
        QuickPrompt("📅", "Today's schedule", "What is my schedule or routine for today?"),
        QuickPrompt("💊", "My medications", "What medications do I have scheduled?"),
        QuickPrompt("👨‍👩‍👧", "Talk about family", "Can you tell me about my family?"),
        QuickPrompt("🖼️", "Recall a memory", "Can you share one of my favorite memories?"),
        QuickPrompt("📖", "Tell me a story", "Can you tell me a peaceful, gentle story?"),
        QuickPrompt("🧩", "Fun trivia", "Let us play a simple, fun trivia game!")
    ),
    val messages: List<ChatMessage> = emptyList(),
    val errorMessage: String? = null
)
