package com.example.mindbridge.data.local

/**
 * Single user session manager providing currentUserId, currentUserFullName,
 * currentUserEmail, and authToken. Adheres strictly to requirements.
 */
object UserSessionManager {

    val currentUserId: Int
        get() = MindBridgePrefs.getUserId()

    val currentUserFullName: String
        get() {
            val name = MindBridgePrefs.getUserName()
            return if (name.isNotBlank()) name else "User"
        }

    val currentUserEmail: String
        get() {
            val email = MindBridgePrefs.getUserEmail()
            return if (email.isNotBlank()) email else ""
        }

    val currentUserRole: String
        get() = MindBridgePrefs.getUserRole()

    val authToken: String?
        get() = MindBridgePrefs.getAuthToken()

    val authTokenExpires: String?
        get() = MindBridgePrefs.getAuthTokenExpires()

    fun saveUserSession(
        userId: Int,
        fullName: String,
        email: String,
        token: String,
        role: String? = null,
        tokenExpires: String? = null
    ) {
        MindBridgePrefs.saveAuthToken(token, tokenExpires)
        MindBridgePrefs.saveUser(userId, fullName.trim(), email.trim())
        if (!role.isNullOrBlank()) {
            MindBridgePrefs.saveUserRole(role)
        }
    }

    fun clearSession() {
        MindBridgePrefs.clear()
        OfflineReminderCompletionQueue.clear()
        com.example.mindbridge.data.repository.CaregiverRepository.resetState()
        com.example.mindbridge.data.repository.PreferencesRepository.resetState()
    }
}
