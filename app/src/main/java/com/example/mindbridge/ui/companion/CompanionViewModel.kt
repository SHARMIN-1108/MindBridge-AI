package com.example.mindbridge.ui.companion

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mindbridge.data.local.MindBridgePrefs
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel for the AI Companion Screen adhering to MVVM architecture.
 */
class CompanionViewModel : ViewModel() {

    private val userName: String
        get() = MindBridgePrefs.getUserName().ifBlank { "Friend" }

    private val _uiState = MutableStateFlow(
        CompanionUiState(
            userName = MindBridgePrefs.getUserName().ifBlank { "Friend" },
            greeting = "Hello, ${MindBridgePrefs.getUserName().ifBlank { "Friend" }}. How are you feeling today?",
            messages = listOf(
                ChatMessage("1", "Hello, ${MindBridgePrefs.getUserName().ifBlank { "Friend" }}. How are you feeling today?", false)
            )
        )
    )
    val uiState: StateFlow<CompanionUiState> = _uiState.asStateFlow()

    init {
        val name = userName
        _uiState.update {
            it.copy(
                userName = name,
                greeting = "Hello, $name. How are you feeling today?",
                messages = listOf(ChatMessage("1", "Hello, $name. How are you feeling today?", false))
            )
        }
    }

    fun onMessageChanged(message: String) {
        _uiState.update { it.copy(messageInput = message) }
    }

    fun sendMessage() {
        val currentMsg = _uiState.value.messageInput.trim()
        if (currentMsg.isNotEmpty()) {
            val userMsg = ChatMessage(System.currentTimeMillis().toString(), currentMsg, true)
            _uiState.update { state ->
                state.copy(
                    messages = state.messages + userMsg,
                    messageInput = ""
                )
            }
            viewModelScope.launch {
                delay(500L)
                val aiReply = ChatMessage(
                    (System.currentTimeMillis() + 1).toString(),
                    getAiResponse(currentMsg),
                    false
                )
                _uiState.update { state ->
                    state.copy(messages = state.messages + aiReply)
                }
            }
        }
    }

    fun sendPrompt(promptText: String) {
        val userMsg = ChatMessage(System.currentTimeMillis().toString(), promptText, true)
        _uiState.update { state ->
            state.copy(messages = state.messages + userMsg)
        }
        viewModelScope.launch {
            delay(500L)
            val aiReply = ChatMessage(
                (System.currentTimeMillis() + 1).toString(),
                getAiResponse(promptText),
                false
            )
            _uiState.update { state ->
                state.copy(messages = state.messages + aiReply)
            }
        }
    }

    private fun getAiResponse(input: String): String {
        val query = input.lowercase().trim()
        val name = userName
        val currentDate = "Today"
        
        return when {
            query.contains("date") || query.contains("today") || query.contains("day") || query.contains("what day") ->
                "Today is $currentDate, $name. It's a wonderful day to take things one moment at a time!"
            
            query.contains("time") ->
                "It's currently around mid-morning, $name. You can check your Daily Schedule or Reminders anytime."
            
            query.contains("schedule") || query.contains("routine") || query.contains("appointment") || query.contains("reminder") ->
                "Here is your routine for today, $name. You're doing great!"
            
            query.contains("memory") || query.contains("remember") || query.contains("forget") || query.contains("forgot") ->
                "Memories are precious treasures, $name. If you're trying to recall a special moment or person, visit your Family Album or Memory Journey anytime."
            
            query.contains("family") ->
                "Family is so important, $name. You have wonderful people who love and support you."
            
            query.contains("weather") || query.contains("sunny") || query.contains("rain") || query.contains("cold") || query.contains("hot") ->
                "The weather today is lovely for a gentle walk outside in the fresh air. Enjoy your stroll at your own pace, $name."
            
            query.contains("feel") || query.contains("sad") || query.contains("anxious") || query.contains("worried") || query.contains("confused") || query.contains("lonely") ->
                "It is completely natural to feel that way, $name. Take a gentle, deep breath with me. I am right here beside you, and you are safe and cared for."
            
            query.contains("help") || query.contains("support") || query.contains("caregiver") || query.contains("emergency") ->
                "I am here to guide and assist you with anything you need, $name. If you need urgent assistance, tap 'Contact Caregiver'."
            
            query.contains("name") || query.contains("who am i") ->
                "You are $name, a wonderful person with a rich life full of cherished memories. I am your personal AI Companion."
            
            else ->
                "I understand your question, $name. As your real-time AI companion, I'm here to help answer questions, guide your routines, and share in your memories."
        }
    }

    fun toggleListening() {
        _uiState.update { it.copy(isListening = !it.isListening) }
    }

    fun resetState() {
        val name = userName
        _uiState.value = CompanionUiState(
            userName = name,
            greeting = "Hello, $name. How are you feeling today?",
            messages = listOf(ChatMessage("1", "Hello, $name. How are you feeling today?", false))
        )
    }
}
