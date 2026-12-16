package com.example.mindbridge.data.repository

import android.util.Log
import com.example.mindbridge.data.network.ApiClient
import com.example.mindbridge.data.network.model.CompanionChatRequest
import com.example.mindbridge.data.network.model.CompanionChatResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class CompanionRepository {

    private val apiService = ApiClient.apiService

    suspend fun getCompanionState(): Result<CompanionChatResponse> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.getCompanionState()
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                val err = response.errorBody()?.string() ?: "Failed to load companion state"
                Log.w(TAG, "getCompanionState error: $err")
                Result.failure(Exception(err))
            }
        } catch (e: Exception) {
            Log.e(TAG, "getCompanionState network error", e)
            Result.failure(e)
        }
    }

    suspend fun sendMessage(message: String, aiResponse: String? = null): Result<CompanionChatResponse> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.sendCompanionMessage(
                CompanionChatRequest(message = message, aiResponse = aiResponse)
            )
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                val err = response.errorBody()?.string() ?: "Failed to get AI companion response"
                Log.w(TAG, "sendMessage error: $err")
                Result.failure(Exception(err))
            }
        } catch (e: Exception) {
            Log.e(TAG, "sendMessage network error", e)
            Result.failure(e)
        }
    }

    suspend fun getAiRecommendations(
        patientId: Int? = null
    ): Result<com.example.mindbridge.data.network.model.GetAiRecommendationsResponse> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.getAiRecommendations(patientId)
            val body = response.body()
            if (response.isSuccessful && body != null && body.success) {
                Result.success(body)
            } else {
                Result.failure(Exception(body?.errorMessage ?: "Failed to load AI recommendations (${response.code()})"))
            }
        } catch (e: Exception) {
            Log.e(TAG, "getAiRecommendations network error", e)
            Result.failure(e)
        }
    }

    /**
     * Queries the non-PII RAG endpoint (`ai/retrieve_knowledge.php`) with only the general question.
     * Never sends patient names, caregiver details, medication info, or reminders.
     */
    suspend fun retrieveKnowledge(
        question: String
    ): Result<com.example.mindbridge.data.network.model.RetrieveKnowledgeResponse> = withContext(Dispatchers.IO) {
        val cleanQuestion = question.trim().take(500)
        if (cleanQuestion.isEmpty()) {
            return@withContext Result.success(
                com.example.mindbridge.data.network.model.RetrieveKnowledgeResponse(
                    success = true,
                    retrieved = false,
                    results = emptyList()
                )
            )
        }
        try {
            val response = apiService.retrieveKnowledge(
                com.example.mindbridge.data.network.model.RetrieveKnowledgeRequest(question = cleanQuestion)
            )
            val body = response.body()
            if (response.isSuccessful && body != null && body.success) {
                Result.success(body)
            } else {
                Result.failure(Exception(body?.errorMessage ?: "Knowledge retrieval unavailable (${response.code()})"))
            }
        } catch (e: Exception) {
            Log.w(TAG, "retrieveKnowledge failed safely: ${e.message}")
            Result.failure(e)
        }
    }

    companion object {
        private const val TAG = "CompanionRepository"
    }
}
