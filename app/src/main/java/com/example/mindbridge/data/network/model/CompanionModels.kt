package com.example.mindbridge.data.network.model

import com.google.gson.annotations.SerializedName

data class CompanionChatRequest(
    @SerializedName("message") val message: String
)

data class CaregiverContact(
    @SerializedName("name") val name: String? = null,
    @SerializedName("phone") val phone: String? = null
)

data class EmotionOption(
    @SerializedName("emoji") val emoji: String = "😊",
    @SerializedName("label") val label: String = "",
    @SerializedName("prompt") val prompt: String = ""
)

data class QuickPrompt(
    @SerializedName("icon") val icon: String = "💬",
    @SerializedName("label") val label: String = "",
    @SerializedName("prompt") val prompt: String = ""
)

data class CompanionHistoryMessage(
    @SerializedName("id") val id: String = "",
    @SerializedName("text") val text: String = "",
    @SerializedName("isUser") val isUser: Boolean = false
)

data class CompanionChatResponse(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("id") val id: String? = null,
    @SerializedName("reply") val reply: String? = null,
    @SerializedName("greeting") val greeting: String? = null,
    @SerializedName("patientName") val patientName: String? = null,
    @SerializedName("caregiver") val caregiver: CaregiverContact? = null,
    @SerializedName("emotionalOptions") val emotionalOptions: List<EmotionOption>? = null,
    @SerializedName("quickPrompts") val quickPrompts: List<QuickPrompt>? = null,
    @SerializedName("messages") val messages: List<CompanionHistoryMessage>? = null,
    @SerializedName("message") val errorMessage: String? = null
)
