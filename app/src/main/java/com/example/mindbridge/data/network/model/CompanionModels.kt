package com.example.mindbridge.data.network.model

import com.google.gson.annotations.SerializedName

data class CompanionChatRequest(
    @SerializedName("message") val message: String,
    @SerializedName("ai_response") val aiResponse: String? = null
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

data class AiRecommendationDto(
    @SerializedName("id") val id: String = "",
    @SerializedName("category") val category: String = "",
    @SerializedName("icon") val icon: String = "",
    @SerializedName("title") val title: String = "",
    @SerializedName("subtitle") val subtitle: String = "",
    @SerializedName("prompt") val prompt: String = ""
)

data class GetAiRecommendationsResponse(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("engine") val engine: String? = null,
    @SerializedName("patientId") val patientId: Int? = null,
    @SerializedName("recommendations") val recommendations: List<AiRecommendationDto>? = null,
    @SerializedName("message") val errorMessage: String? = null
)

data class RetrieveKnowledgeRequest(
    @SerializedName("question") val question: String
)

data class RagAttributionDto(
    @SerializedName("source_name") val sourceName: String = "",
    @SerializedName("document_title") val documentTitle: String = "",
    @SerializedName("source_url") val sourceUrl: String = "",
    @SerializedName("last_verified") val lastVerified: String = ""
)

data class RagPassageDto(
    @SerializedName("id") val id: String = "",
    @SerializedName("category") val category: String = "",
    @SerializedName("title") val title: String = "",
    @SerializedName("content") val content: String = "",
    @SerializedName("urgency") val urgency: String = "standard",
    @SerializedName("similarity") val similarity: Double = 0.0,
    @SerializedName("attribution") val attribution: RagAttributionDto = RagAttributionDto()
)

data class RetrieveKnowledgeResponse(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("engine") val engine: String? = null,
    @SerializedName("query") val query: String? = null,
    @SerializedName("retrieved") val retrieved: Boolean = false,
    @SerializedName("results") val results: List<RagPassageDto>? = null,
    @SerializedName("message") val errorMessage: String? = null
)
