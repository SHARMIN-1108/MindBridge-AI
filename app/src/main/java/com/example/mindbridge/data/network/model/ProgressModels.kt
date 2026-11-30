package com.example.mindbridge.data.network.model

import com.google.gson.annotations.SerializedName

data class ProgressApiResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("patientId") val patientId: Int? = null,
    @SerializedName("patientName") val patientName: String? = null,
    @SerializedName("dateRange") val dateRange: String? = null,
    @SerializedName("bannerMessage") val bannerMessage: String? = null,
    @SerializedName("footerText") val footerText: String? = null,
    @SerializedName("totalScore") val totalScore: Int? = null,
    @SerializedName("gamesPlayed") val gamesPlayed: Int? = null,
    @SerializedName("highestLevel") val highestLevel: Int? = null,
    @SerializedName("metrics") val metrics: List<ProgressMetricDto> = emptyList()
)

data class SaveGameScoreRequest(
    @SerializedName("gameId") val gameId: String,
    @SerializedName("gameTitle") val gameTitle: String,
    @SerializedName("score") val score: Int,
    @SerializedName("levelReached") val levelReached: Int,
    @SerializedName("durationSeconds") val durationSeconds: Int = 0,
    @SerializedName("patientId") val patientId: Int? = null
)

data class ProgressMetricDto(
    @SerializedName("id") val id: String,
    @SerializedName("title") val title: String,
    @SerializedName("valueText") val valueText: String,
    @SerializedName("subtitle") val subtitle: String,
    @SerializedName("progress") val progress: Float,
    @SerializedName("iconEmoji") val iconEmoji: String
)

