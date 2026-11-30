package com.example.mindbridge.data.network.model

import com.google.gson.annotations.SerializedName

data class FamilyUpdateApiItem(
    @SerializedName("id") val id: String,
    @SerializedName("type") val type: String,
    @SerializedName("title") val title: String,
    @SerializedName("senderAndDate") val senderAndDate: String,
    @SerializedName("details") val details: String,
    @SerializedName("icon") val icon: String? = null
)

data class FamilyUpdatesResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("subtitle") val subtitle: String? = null,
    @SerializedName("feedHeader") val feedHeader: String? = null,
    @SerializedName("feedItems") val feedItems: List<FamilyUpdateApiItem> = emptyList()
)

