package com.example.mindbridge.ui.companion

import com.example.mindbridge.data.local.ModelState
import com.example.mindbridge.data.network.model.AiRecommendationDto
import com.example.mindbridge.data.network.model.EmotionOption
import com.example.mindbridge.data.network.model.QuickPrompt
import com.example.mindbridge.ui.reminders.ReminderItem

enum class CompanionVisualState {
    IDLE,
    LISTENING,
    THINKING,
    SPEAKING,
    ERROR,
    FINISHED
}

data class ChatMessage(
    val id: String,
    val text: String,
    val isUser: Boolean,
    val timestamp: Long = System.currentTimeMillis(),
    val suggestedAction: CompanionFeatureAction? = null,
    val secondaryActions: List<CompanionFeatureAction> = emptyList()
)

data class TriviaPrompt(
    val question: String,
    val hint: String,
    val answer: String
)

data class PersonalizedTopic(
    val icon: String,
    val title: String,
    val subtitle: String,
    val prompt: String
)

data class CompanionUiState(
    val userName: String = "",
    val greeting: String = "How are you feeling today?",
    val subtitle: String = "I am MindBridge AI, your digital companion. Tap the microphone to speak naturally.",
    val messageInput: String = "",
    val visualState: CompanionVisualState = CompanionVisualState.IDLE,
    val isListening: Boolean = false,
    val isSpeaking: Boolean = false,
    val isVoiceEnabled: Boolean = true,
    val isVoicePaused: Boolean = false,
    val listeningStatus: String = "Tap the large microphone and speak naturally.",
    val liveTranscript: String = "",
    val rmsLevel: Float = 0f,
    val caregiverName: String = "Caregiver",
    val caregiverPhone: String = "",
    val selectedEmotion: String? = null,
    val latestReplyText: String = "Hello! I am MindBridge AI, your supportive digital companion. How are you feeling today?",
    val activeTrivia: TriviaPrompt? = null,
    val isTriviaAnswerRevealed: Boolean = false,
    val showCaregiverHelpBanner: Boolean = false,
    val caregiverAlertStatus: String? = null,
    val personalizedTopics: List<PersonalizedTopic> = emptyList(),
    val aiRecommendations: List<AiRecommendationDto> = emptyList(),
    val detectedEmotionLabel: String? = null,
    val detectedEmotionConfidence: Float = 0f,
    val detectedEmotionTip: String? = null,
    val approvedMemoryCount: Int = 0,
    val emotionalOptions: List<EmotionOption> = listOf(
        EmotionOption("😊", "Feeling Good", "I am feeling happy and good today."),
        EmotionOption("😌", "Calm & Peaceful", "I feel calm and peaceful today."),
        EmotionOption("😐", "Just Okay", "I am feeling just okay today."),
        EmotionOption("🥱", "A Bit Tired", "I am feeling a little tired today."),
        EmotionOption("😔", "Feeling Lonely", "I am feeling a little lonely or down today."),
        EmotionOption("😣", "Worried", "I feel a little anxious or overwhelmed today.")
    ),
    val quickPrompts: List<QuickPrompt> = listOf(
        QuickPrompt("🌻", "Talk about my day", "Let's talk about how my day is going."),
        QuickPrompt("🖼️", "Reminisce a memory", "Can you share one of my approved memories?"),
        QuickPrompt("📅", "Daily routines", "What are my daily routines for today?"),
        QuickPrompt("💊", "My medications", "What medications do I have scheduled?"),
        QuickPrompt("🗓️", "Appointments", "Do I have any upcoming appointments or reminders?"),
        QuickPrompt("👨‍👩‍👧", "Family & loved ones", "Can we talk about my family and important people?"),
        QuickPrompt("🎵", "Music & hobbies", "Let's talk about my favorite music, hobbies, and activities."),
        QuickPrompt("📞", "Reach caregiver", "I would like to reach my caregiver.")
    ),
    val funActivityPrompts: List<QuickPrompt> = listOf(
        QuickPrompt("🧩", "Trivia Question", "Let's play a fun trivia question!"),
        QuickPrompt("🔤", "Word Game", "Let's play a simple word association or proverb game!"),
        QuickPrompt("📖", "Gentle Story", "Can you tell me a peaceful short story?"),
        QuickPrompt("💬", "Topic Idea", "Suggest a warm conversation topic for us.")
    ),
    val messages: List<ChatMessage> = emptyList(),
    val suggestedAction: CompanionFeatureAction? = null,
    val secondaryActions: List<CompanionFeatureAction> = emptyList(),
    val modelState: ModelState = ModelState(),
    val isGenerating: Boolean = false,
    val errorMessage: String? = null,
    val pendingRemindersCount: Int = 0,
    val reminderCompletionPrompt: ReminderCompletionPromptState? = null
)

data class ReminderCompletionPromptState(
    val pendingReminders: List<ReminderItem> = emptyList(),
    val selectedReminder: ReminderItem? = null,
    val showNoPendingMessage: Boolean = false
)
