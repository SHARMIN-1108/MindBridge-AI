package com.example.mindbridge.ui.companion

import android.app.Application
import android.speech.tts.TextToSpeech
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.mindbridge.data.local.MindBridgePrefs
import com.example.mindbridge.data.network.model.EmotionOption
import com.example.mindbridge.data.network.model.QuickPrompt
import com.example.mindbridge.data.repository.CompanionRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * ViewModel for the AI Companion Screen adhering to MVVM architecture.
 * Directly integrates with CompanionRepository to persist and retrieve from MySQL backend.
 */
class CompanionViewModel(application: Application) : AndroidViewModel(application), TextToSpeech.OnInitListener {

    private val repository = CompanionRepository()
    private var textToSpeech: TextToSpeech? = null
    private var isTtsReady = false

    private val userName: String
        get() = MindBridgePrefs.getUserName().ifBlank { "Friend" }

    private val _uiState = MutableStateFlow(
        CompanionUiState(
            userName = MindBridgePrefs.getUserName().ifBlank { "Friend" },
            greeting = "Hello. How are you feeling today?",
            subtitle = "I'm happy to spend some time with you today."
        )
    )
    val uiState: StateFlow<CompanionUiState> = _uiState.asStateFlow()

    init {
        try {
            textToSpeech = TextToSpeech(application, this)
        } catch (_: Exception) {}
        loadStateFromBackend()
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            textToSpeech?.language = Locale.getDefault()
            isTtsReady = true
        }
    }

    fun loadStateFromBackend() {
        val currentName = userName
        _uiState.update { it.copy(userName = currentName) }

        viewModelScope.launch {
            val result = repository.getCompanionState()
            result.onSuccess { response ->
                val resolvedName = response.patientName?.ifBlank { currentName } ?: currentName
                val greeting = response.greeting ?: "Hello $resolvedName. How are you feeling today?"
                
                val chatMessages = response.messages?.map { msg ->
                    ChatMessage(
                        id = msg.id,
                        text = msg.text,
                        isUser = msg.isUser
                    )
                } ?: listOf(ChatMessage("1", greeting, false))

                _uiState.update { state ->
                    state.copy(
                        userName = resolvedName,
                        greeting = greeting,
                        caregiverName = response.caregiver?.name ?: state.caregiverName,
                        caregiverPhone = response.caregiver?.phone ?: state.caregiverPhone,
                        emotionalOptions = response.emotionalOptions ?: state.emotionalOptions,
                        quickPrompts = response.quickPrompts ?: state.quickPrompts,
                        messages = if (chatMessages.isNotEmpty()) chatMessages else state.messages
                    )
                }
            }.onFailure {
                // Keep local defaults gracefully
            }
        }
    }

    fun onMessageChanged(message: String) {
        _uiState.update { it.copy(messageInput = message) }
    }

    fun sendMessage() {
        val currentMsg = _uiState.value.messageInput.trim()
        if (currentMsg.isNotEmpty()) {
            _uiState.update { it.copy(messageInput = "") }
            sendPrompt(currentMsg)
        }
    }

    fun sendPrompt(promptText: String) {
        val trimmed = promptText.trim()
        if (trimmed.isEmpty()) return

        val userMsg = ChatMessage(System.currentTimeMillis().toString(), trimmed, true)
        _uiState.update { state ->
            state.copy(
                messages = state.messages + userMsg,
                visualState = CompanionVisualState.THINKING
            )
        }

        viewModelScope.launch {
            val result = repository.sendMessage(trimmed)
            result.onSuccess { response ->
                val replyText = response.reply ?: "I am here with you, $userName."
                val aiReply = ChatMessage(
                    id = response.id ?: (System.currentTimeMillis() + 1).toString(),
                    text = replyText,
                    isUser = false
                )
                _uiState.update { state ->
                    state.copy(
                        messages = state.messages + aiReply,
                        visualState = CompanionVisualState.SPEAKING
                    )
                }
                speakText(replyText)
            }.onFailure {
                // Fallback to local thoughtful reply if server is temporarily unreachable
                delay(400L)
                val fallbackReply = getFallbackAiResponse(trimmed)
                val aiReply = ChatMessage(
                    id = (System.currentTimeMillis() + 1).toString(),
                    text = fallbackReply,
                    isUser = false
                )
                _uiState.update { state ->
                    state.copy(
                        messages = state.messages + aiReply,
                        visualState = CompanionVisualState.SPEAKING
                    )
                }
                speakText(fallbackReply)
            }
        }
    }

    private fun speakText(text: String) {
        if (isTtsReady && textToSpeech != null) {
            _uiState.update { it.copy(isSpeaking = true) }
            textToSpeech?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "companion_voice")
            viewModelScope.launch {
                // Keep speaking visual active for approximate reading duration
                val duration = (text.length * 55L).coerceIn(1500L, 7000L)
                delay(duration)
                _uiState.update { it.copy(isSpeaking = false, visualState = CompanionVisualState.IDLE) }
            }
        } else {
            viewModelScope.launch {
                delay(2000L)
                _uiState.update { it.copy(visualState = CompanionVisualState.IDLE) }
            }
        }
    }

    fun stopSpeaking() {
        if (isTtsReady && textToSpeech != null) {
            textToSpeech?.stop()
        }
        _uiState.update { it.copy(isSpeaking = false, visualState = CompanionVisualState.IDLE) }
    }

    fun toggleListening() {
        val nextListening = !_uiState.value.isListening
        _uiState.update {
            it.copy(
                isListening = nextListening,
                visualState = if (nextListening) CompanionVisualState.LISTENING else CompanionVisualState.IDLE
            )
        }
    }

    private fun getFallbackAiResponse(input: String): String {
        val query = input.lowercase().trim()
        val name = userName
        return when {
            query.contains("date") || query.contains("today") || query.contains("day") ->
                "Today is a wonderful day to take things one peaceful moment at a time, $name."
            query.contains("schedule") || query.contains("routine") ->
                "You have a gentle, relaxing routine scheduled for today, $name. Everything is right on track."
            query.contains("memory") || query.contains("remember") ->
                "Your memories and loved ones are always close to your heart, $name."
            query.contains("feel") || query.contains("lonely") || query.contains("tired") ->
                "I am right here with you, $name. You are safe, loved, and never alone."
            else ->
                "Thank you for sharing that with me, $name. I am always happy to talk with you."
        }
    }

    fun resetState() {
        stopSpeaking()
        loadStateFromBackend()
    }

    override fun onCleared() {
        super.onCleared()
        textToSpeech?.stop()
        textToSpeech?.shutdown()
        textToSpeech = null
    }
}
