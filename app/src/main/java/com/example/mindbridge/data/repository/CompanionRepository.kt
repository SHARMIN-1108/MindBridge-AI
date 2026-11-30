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

    suspend fun sendMessage(message: String): Result<CompanionChatResponse> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.sendCompanionMessage(CompanionChatRequest(message = message))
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

    companion object {
        private const val TAG = "CompanionRepository"
    }
}
