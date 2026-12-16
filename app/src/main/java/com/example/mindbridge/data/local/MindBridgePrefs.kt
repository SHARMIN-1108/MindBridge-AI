package com.example.mindbridge.data.local

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Local preferences singleton to manage user session and auth state backed by SharedPreferences.
 */
object MindBridgePrefs {
    private const val PREF_NAME = "MindBridgeUserPrefs"
    private const val KEY_TOKEN = "auth_token"
    private const val KEY_TOKEN_EXPIRES = "auth_token_expires"
    private const val KEY_USER_ID = "user_id"
    private const val KEY_USER_NAME = "user_name"
    private const val KEY_USER_EMAIL = "user_email"
    private const val KEY_USER_ROLE = "user_role"
    private const val KEY_ACCOUNTS_JSON = "key_registered_accounts_json"
    private const val KEY_SOUND_PREF = "sound_preference"
    private const val KEY_TEXT_SIZE_PREF = "text_size_preference"
    private const val KEY_THEME_PRESET = "theme_preset"
    private const val KEY_USER_AGE = "user_age"
    const val KEY_NOTIF_REMINDERS = "notif_pref_reminders"
    const val KEY_NOTIF_FAMILY = "notif_pref_family"
    const val KEY_NOTIF_CHECKIN = "notif_pref_checkin"
    private const val KEY_ACTIVE_BASE_URL = "key_active_base_url"
    private const val KEY_CUSTOM_BASE_URL = "key_custom_base_url"
    private const val KEY_FCM_TOKEN = "key_fcm_token"
    private const val KEY_ACTIVE_PATIENT_ID = "key_active_patient_id"
    private const val KEY_ACTIVE_PATIENT_NAME = "key_active_patient_name"
    private const val KEY_ACTIVE_PATIENT_ROLE = "key_active_patient_role"
    private const val KEY_PERSONAL_PREFERENCES_JSON = "key_personal_preferences_json"
    private const val KEY_MEDICATIONS_JSON = "key_local_medications_json"
    private const val KEY_PREFERRED_CALL_NAME = "key_preferred_call_name"
    private const val KEY_PENDING_REMINDER_COMPLETIONS_JSON = "key_pending_reminder_completions_json"

    private var sharedPreferences: SharedPreferences? = null

    private val _textSizePreferenceFlow = MutableStateFlow("Normal")
    val textSizePreferenceFlow: StateFlow<String> = _textSizePreferenceFlow.asStateFlow()

    private val _themePresetFlow = MutableStateFlow(com.example.mindbridge.ui.theme.ThemePreset.MIDNIGHT_BLUE)
    val themePresetFlow: StateFlow<com.example.mindbridge.ui.theme.ThemePreset> = _themePresetFlow.asStateFlow()

    fun init(context: Context) {
        if (sharedPreferences == null) {
            sharedPreferences = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            _textSizePreferenceFlow.value = getTextSizePreference()
            val savedTheme = getThemePreset()
            _themePresetFlow.value = savedTheme
            com.example.mindbridge.ui.theme.ThemeManager.currentPreset = savedTheme
        }
    }

    private val prefs: SharedPreferences?
        get() = sharedPreferences

    private var fallbackToken: String? = null
    private var fallbackUserId: Int = -1
    private var fallbackTokenExpires: String? = null
    private var fallbackUserName: String = ""
    private var fallbackUserEmail: String = ""
    private var fallbackUserRole: String = "PERSON_USING_APP"
    private var fallbackSoundPref: String = "Voice on • Gentle volume"
    private var fallbackTextSizePref: String = "Normal" // Default to Normal font size
    private var fallbackUserAge: String = ""

    fun saveAuthToken(token: String?, expiresAt: String? = null) {
        fallbackToken = token
        fallbackTokenExpires = expiresAt
        SecureAccountVault.saveActiveToken(token, expiresAt)
        try {
            // Ensure tokens are never stored in unencrypted SharedPreferences
            prefs?.edit()
                ?.remove(KEY_TOKEN)
                ?.remove(KEY_TOKEN_EXPIRES)
                ?.apply()
        } catch (_: Throwable) {}
    }

    fun getAuthToken(): String? {
        val vaultToken = SecureAccountVault.getActiveToken()?.token?.takeIf { it.isNotBlank() }
        if (vaultToken != null) return vaultToken
        return try {
            val legacy = prefs?.getString(KEY_TOKEN, null)
            if (!legacy.isNullOrBlank()) {
                val legacyExp = prefs?.getString(KEY_TOKEN_EXPIRES, null)
                SecureAccountVault.saveActiveToken(legacy, legacyExp)
                prefs?.edit()?.remove(KEY_TOKEN)?.remove(KEY_TOKEN_EXPIRES)?.apply()
                legacy
            } else {
                fallbackToken
            }
        } catch (_: Throwable) {
            fallbackToken
        }
    }

    fun getAuthTokenExpires(): String? {
        val vaultExp = SecureAccountVault.getActiveToken()?.tokenExpires?.takeIf { it.isNotBlank() }
        if (vaultExp != null) return vaultExp
        return try {
            prefs?.getString(KEY_TOKEN_EXPIRES, null) ?: fallbackTokenExpires
        } catch (_: Throwable) {
            fallbackTokenExpires
        }
    }

    fun saveUser(id: Int, name: String, email: String) {
        fallbackUserId = id
        fallbackUserName = name
        fallbackUserEmail = email.trim().lowercase()
        try {
            prefs?.edit()
                ?.putInt(KEY_USER_ID, id)
                ?.putString(KEY_USER_NAME, name)
                ?.putString(KEY_USER_EMAIL, email.trim().lowercase())
                ?.apply()
        } catch (_: Throwable) {}
    }

    fun saveUserName(name: String) {
        fallbackUserName = name
        try {
            prefs?.edit()?.putString(KEY_USER_NAME, name)?.apply()
        } catch (_: Throwable) {}
    }

    fun saveUserRole(role: String) {
        fallbackUserRole = role
        try {
            prefs?.edit()?.putString(KEY_USER_ROLE, role)?.apply()
        } catch (_: Throwable) {}
    }

    fun getUserRole(): String {
        return try {
            prefs?.getString(KEY_USER_ROLE, null) ?: fallbackUserRole
        } catch (_: Throwable) {
            fallbackUserRole
        }
    }

    fun getUserName(): String {
        return try {
            prefs?.getString(KEY_USER_NAME, null) ?: fallbackUserName
        } catch (_: Throwable) {
            fallbackUserName
        }
    }

    fun isCaregiverRole(role: String? = getUserRole()): Boolean {
        val r = role?.trim()?.lowercase() ?: return false
        return r == "caregiver" || r == "family_caregiver" || r == "family caregiver" || r == "primary caregiver"
    }

    fun isPlaceholderName(name: String?): Boolean {
        val t = name?.trim()?.lowercase() ?: return true
        return t.isBlank() || t == "patient" || t == "user" || t == "unknown" ||
            t == "caregiver" || t == "no approved patient linked"
    }

    fun sanitizeDisplayName(name: String?): String? {
        val trimmed = name?.trim() ?: return null
        return if (isPlaceholderName(trimmed)) null else trimmed
    }

    fun getSafeUserDisplayName(): String {
        return sanitizeDisplayName(getUserName()) ?: ""
    }

    private var fallbackPreferredCallName: String? = null

    fun savePreferredCallName(name: String?) {
        val clean = sanitizeDisplayName(name)
        fallbackPreferredCallName = clean
        try {
            if (clean == null) {
                prefs?.edit()?.remove(KEY_PREFERRED_CALL_NAME)?.apply()
            } else {
                prefs?.edit()?.putString(KEY_PREFERRED_CALL_NAME, clean)?.apply()
            }
        } catch (_: Throwable) {}
    }

    fun getPreferredCallName(): String? {
        return try {
            sanitizeDisplayName(prefs?.getString(KEY_PREFERRED_CALL_NAME, null) ?: fallbackPreferredCallName)
        } catch (_: Throwable) {
            sanitizeDisplayName(fallbackPreferredCallName)
        }
    }

    fun getUserEmail(): String {
        return try {
            prefs?.getString(KEY_USER_EMAIL, null) ?: fallbackUserEmail
        } catch (_: Throwable) {
            fallbackUserEmail
        }
    }

    fun getUserId(): Int {
        return try {
            prefs?.getInt(KEY_USER_ID, -1) ?: fallbackUserId
        } catch (_: Throwable) {
            fallbackUserId
        }
    }

    fun saveSoundPreference(pref: String) {
        fallbackSoundPref = pref
        try {
            prefs?.edit()?.putString(KEY_SOUND_PREF, pref)?.apply()
        } catch (_: Throwable) {}
    }

    fun getSoundPreference(): String {
        return try {
            prefs?.getString(KEY_SOUND_PREF, null) ?: fallbackSoundPref
        } catch (_: Throwable) {
            fallbackSoundPref
        }
    }

    fun saveTextSizePreference(size: String) {
        fallbackTextSizePref = size
        _textSizePreferenceFlow.value = size
        try {
            prefs?.edit()?.putString(KEY_TEXT_SIZE_PREF, size)?.apply()
        } catch (_: Throwable) {}
    }

    fun getTextSizePreference(): String {
        return try {
            prefs?.getString(KEY_TEXT_SIZE_PREF, null) ?: fallbackTextSizePref
        } catch (_: Throwable) {
            fallbackTextSizePref
        }
    }

    fun saveThemePreset(preset: com.example.mindbridge.ui.theme.ThemePreset) {
        _themePresetFlow.value = preset
        com.example.mindbridge.ui.theme.ThemeManager.currentPreset = preset
        try {
            prefs?.edit()?.putString(KEY_THEME_PRESET, preset.name)?.apply()
        } catch (_: Throwable) {}
    }

    fun getThemePreset(): com.example.mindbridge.ui.theme.ThemePreset {
        return try {
            val saved = prefs?.getString(KEY_THEME_PRESET, null)
            if (saved != null) {
                com.example.mindbridge.ui.theme.ThemePreset.valueOf(saved)
            } else {
                com.example.mindbridge.ui.theme.ThemePreset.MIDNIGHT_BLUE
            }
        } catch (_: Throwable) {
            com.example.mindbridge.ui.theme.ThemePreset.MIDNIGHT_BLUE
        }
    }

    fun saveUserAge(age: String) {
        fallbackUserAge = age
        try {
            prefs?.edit()?.putString(KEY_USER_AGE, age)?.apply()
        } catch (_: Throwable) {}
    }

    fun getUserAge(): String {
        return try {
            prefs?.getString(KEY_USER_AGE, null) ?: fallbackUserAge
        } catch (_: Throwable) {
            fallbackUserAge
        }
    }

    fun saveNotificationPref(key: String, enabled: Boolean) {
        try {
            prefs?.edit()?.putBoolean(key, enabled)?.apply()
        } catch (_: Throwable) {}
    }

    fun getNotificationPref(key: String, defaultVal: Boolean = true): Boolean {
        return try {
            prefs?.getBoolean(key, defaultVal) ?: defaultVal
        } catch (_: Throwable) {
            defaultVal
        }
    }

    fun saveAccountsJson(json: String) {
        try {
            prefs?.edit()?.putString(KEY_ACCOUNTS_JSON, json)?.apply()
        } catch (_: Throwable) {}
    }

    fun getAccountsJson(): String? {
        return try {
            prefs?.getString(KEY_ACCOUNTS_JSON, null)
        } catch (_: Throwable) {
            null
        }
    }

    fun savePersonalPreferencesJson(json: String) {
        try {
            val uId = getUserId()
            if (uId <= 0) return
            val userKey = "${KEY_PERSONAL_PREFERENCES_JSON}_$uId"
            prefs?.edit()
                ?.putString(userKey, json)
                ?.apply()
        } catch (_: Throwable) {}
    }

    fun getPersonalPreferencesJson(): String? {
        return try {
            val uId = getUserId()
            if (uId <= 0) return null
            val userKey = "${KEY_PERSONAL_PREFERENCES_JSON}_$uId"
            prefs?.getString(userKey, null)
        } catch (_: Throwable) {
            null
        }
    }

    fun saveLocalMedicationsJson(json: String) {
        try {
            val uId = getUserId()
            if (uId <= 0) return
            val userKey = "${KEY_MEDICATIONS_JSON}_$uId"
            prefs?.edit()
                ?.putString(userKey, json)
                ?.apply()
        } catch (_: Throwable) {}
    }

    fun getLocalMedicationsJson(): String? {
        return try {
            val uId = getUserId()
            if (uId <= 0) return null
            val userKey = "${KEY_MEDICATIONS_JSON}_$uId"
            prefs?.getString(userKey, null)
        } catch (_: Throwable) {
            null
        }
    }

    fun saveActiveBaseUrl(host: String) {
        try {
            prefs?.edit()?.putString(KEY_ACTIVE_BASE_URL, host)?.apply()
        } catch (_: Throwable) {}
    }

    fun getActiveBaseUrl(): String? {
        return try {
            prefs?.getString(KEY_ACTIVE_BASE_URL, null)
        } catch (_: Throwable) {
            null
        }
    }

    private var fallbackCustomBaseUrl: String? = null

    fun saveCustomBaseUrl(url: String?) {
        fallbackCustomBaseUrl = url
        try {
            if (url.isNullOrBlank()) {
                prefs?.edit()?.remove(KEY_CUSTOM_BASE_URL)?.apply()
            } else {
                prefs?.edit()?.putString(KEY_CUSTOM_BASE_URL, url.trim())?.apply()
            }
        } catch (_: Throwable) {}
    }

    fun getCustomBaseUrl(): String? {
        return try {
            prefs?.getString(KEY_CUSTOM_BASE_URL, null) ?: fallbackCustomBaseUrl
        } catch (_: Throwable) {
            fallbackCustomBaseUrl
        }
    }

    private var fallbackFcmToken: String? = null

    fun saveActivePatientId(patientId: Int?) {
        try {
            if (patientId == null || patientId <= 0) {
                prefs?.edit()?.remove(KEY_ACTIVE_PATIENT_ID)?.apply()
            } else {
                prefs?.edit()?.putInt(KEY_ACTIVE_PATIENT_ID, patientId)?.apply()
            }
        } catch (_: Throwable) {}
    }

    fun getActivePatientId(): Int? {
        return try {
            if (prefs?.contains(KEY_ACTIVE_PATIENT_ID) == true) {
                val id = prefs?.getInt(KEY_ACTIVE_PATIENT_ID, -1) ?: -1
                if (id > 0) id else null
            } else {
                null
            }
        } catch (_: Throwable) {
            null
        }
    }

    private var fallbackActivePatientName: String? = null
    private var fallbackActivePatientRole: String? = null

    fun saveActivePatientName(name: String?) {
        fallbackActivePatientName = name
        try {
            if (name.isNullOrBlank() || name.equals("Patient", ignoreCase = true)) {
                prefs?.edit()?.remove(KEY_ACTIVE_PATIENT_NAME)?.apply()
            } else {
                prefs?.edit()?.putString(KEY_ACTIVE_PATIENT_NAME, name.trim())?.apply()
            }
        } catch (_: Throwable) {}
    }

    fun getActivePatientName(): String? {
        return try {
            val name = prefs?.getString(KEY_ACTIVE_PATIENT_NAME, null) ?: fallbackActivePatientName
            if (!name.isNullOrBlank() && !name.equals("Patient", ignoreCase = true)) name else null
        } catch (_: Throwable) {
            fallbackActivePatientName
        }
    }

    fun saveActivePatientRole(role: String?) {
        fallbackActivePatientRole = role
        try {
            if (role.isNullOrBlank()) {
                prefs?.edit()?.remove(KEY_ACTIVE_PATIENT_ROLE)?.apply()
            } else {
                prefs?.edit()?.putString(KEY_ACTIVE_PATIENT_ROLE, role.trim())?.apply()
            }
        } catch (_: Throwable) {}
    }

    fun getActivePatientRole(): String? {
        return try {
            prefs?.getString(KEY_ACTIVE_PATIENT_ROLE, null) ?: fallbackActivePatientRole
        } catch (_: Throwable) {
            fallbackActivePatientRole
        }
    }

    fun saveFcmToken(token: String?) {
        fallbackFcmToken = token
        try {
            if (token.isNullOrBlank()) {
                prefs?.edit()?.remove(KEY_FCM_TOKEN)?.apply()
            } else {
                prefs?.edit()?.putString(KEY_FCM_TOKEN, token.trim())?.apply()
            }
        } catch (_: Throwable) {}
    }

    fun getFcmToken(): String? {
        return try {
            prefs?.getString(KEY_FCM_TOKEN, null) ?: fallbackFcmToken
        } catch (_: Throwable) {
            fallbackFcmToken
        }
    }

    private val fallbackPendingReminderCompletionsByScope = mutableMapOf<String, String>()

    private fun pendingCompletionsScopeKey(): String {
        val uId = getUserId()
        return if (uId > 0) "${KEY_PENDING_REMINDER_COMPLETIONS_JSON}_$uId" else KEY_PENDING_REMINDER_COMPLETIONS_JSON
    }

    fun savePendingReminderCompletionsJson(json: String?) {
        val scopeKey = pendingCompletionsScopeKey()
        if (json.isNullOrBlank()) {
            fallbackPendingReminderCompletionsByScope.remove(scopeKey)
        } else {
            fallbackPendingReminderCompletionsByScope[scopeKey] = json
        }
        try {
            if (json.isNullOrBlank()) {
                prefs?.edit()?.remove(scopeKey)?.apply()
            } else {
                prefs?.edit()?.putString(scopeKey, json)?.apply()
            }
        } catch (_: Throwable) {}
    }

    fun getPendingReminderCompletionsJson(): String? {
        val scopeKey = pendingCompletionsScopeKey()
        return try {
            prefs?.getString(scopeKey, null) ?: fallbackPendingReminderCompletionsByScope[scopeKey]
        } catch (_: Throwable) {
            fallbackPendingReminderCompletionsByScope[scopeKey]
        }
    }

    fun isLoggedIn(): Boolean {
        val token = getAuthToken()
        if (token.isNullOrBlank()) return false

        val expires = getAuthTokenExpires()
        if (!expires.isNullOrBlank()) {
            try {
                val format = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.US)
                val expiryDate = format.parse(expires)
                if (expiryDate != null && expiryDate.before(java.util.Date())) {
                    return false
                }
            } catch (_: Throwable) {}
        }
        return true
    }

    fun clear() {
        fallbackToken = null
        fallbackTokenExpires = null
        SecureAccountVault.clearActiveToken()
        fallbackUserId = -1
        fallbackUserName = ""
        fallbackUserEmail = ""
        fallbackUserRole = "PERSON_USING_APP"
        fallbackUserAge = ""
        fallbackFcmToken = null
        fallbackActivePatientName = null
        fallbackActivePatientRole = null
        fallbackPreferredCallName = null
        fallbackPendingReminderCompletionsByScope.remove(KEY_PENDING_REMINDER_COMPLETIONS_JSON)
        saveActivePatientId(null)
        saveActivePatientName(null)
        saveActivePatientRole(null)
        savePreferredCallName(null)
        try {
            prefs?.edit()
                ?.remove(KEY_TOKEN)
                ?.remove(KEY_TOKEN_EXPIRES)
                ?.remove(KEY_USER_ID)
                ?.remove(KEY_USER_NAME)
                ?.remove(KEY_USER_EMAIL)
                ?.remove(KEY_USER_ROLE)
                ?.remove(KEY_USER_AGE)
                ?.remove(KEY_ACTIVE_PATIENT_ID)
                ?.remove(KEY_ACTIVE_PATIENT_NAME)
                ?.remove(KEY_ACTIVE_PATIENT_ROLE)
                ?.remove(KEY_FCM_TOKEN)
                ?.remove(KEY_PERSONAL_PREFERENCES_JSON)
                ?.remove(KEY_MEDICATIONS_JSON)
                ?.remove(KEY_PREFERRED_CALL_NAME)
                ?.remove(KEY_PENDING_REMINDER_COMPLETIONS_JSON)
                ?.apply()
        } catch (_: Throwable) {}
    }
}
