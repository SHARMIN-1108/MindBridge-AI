package com.example.mindbridge.data.local

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

data class CompanionMemoryEntry(
    val id: String,
    val text: String,
    val createdAt: Long = System.currentTimeMillis()
)

data class CompanionUserPreferences(
    val memoryEnabled: Boolean = true,
    val preferredLanguage: String = "Auto", // "Auto", "English", "Tamil", "Tanglish"
    val responseLength: String = "Short",   // "Short", "Detailed"
    val memories: List<CompanionMemoryEntry> = emptyList()
)

/**
 * Account-isolated, strictly optional store for non-sensitive conversational preferences.
 * Medical, medication, financial, and sensitive personal data are explicitly excluded.
 */
object CompanionMemoryStore {

    private const val PREF_NAME = "mindbridge_companion_memory"
    private const val MAX_MEMORIES = 20

    private var sharedPreferences: SharedPreferences? = null
    private val inMemoryFallback = mutableMapOf<String, CompanionUserPreferences>()

    private val sensitiveKeywords = listOf(
        "password", "pin", "otp", "cvv", "bank", "credit card", "debit card", "account number",
        "aadhaar", "ssn", "secret", "medication", "medicine", "pill", "tablet", "dosage", "dose",
        "insulin", "diagnosis", "disease", "disorder", "depression", "bipolar", "schizophrenia",
        "cancer", "diabetes", "blood pressure", "prescription"
    )

    fun init(context: Context) {
        if (sharedPreferences == null) {
            sharedPreferences = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        }
    }

    fun currentAccountKey(): String {
        val id = MindBridgePrefs.getUserId()
        val email = MindBridgePrefs.getUserEmail().trim().lowercase()
        return when {
            id > 0 -> "user_$id"
            email.isNotBlank() -> "email_${email.hashCode()}"
            else -> "guest"
        }
    }

    fun containsSensitiveContent(text: String): Boolean {
        val lower = text.lowercase()
        return sensitiveKeywords.any { lower.contains(it) }
    }

    fun load(accountKey: String = currentAccountKey()): CompanionUserPreferences {
        val prefs = sharedPreferences
        if (prefs == null) {
            return inMemoryFallback[accountKey] ?: CompanionUserPreferences()
        }
        val raw = prefs.getString(accountKey, null) ?: return CompanionUserPreferences()
        return try {
            val obj = JSONObject(raw)
            val arr = obj.optJSONArray("memories") ?: JSONArray()
            val list = mutableListOf<CompanionMemoryEntry>()
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                val id = item.optString("id")
                val text = item.optString("text")
                if (id.isNotBlank() && text.isNotBlank()) {
                    list.add(CompanionMemoryEntry(id, text, item.optLong("createdAt", 0L)))
                }
            }
            CompanionUserPreferences(
                memoryEnabled = obj.optBoolean("memoryEnabled", true),
                preferredLanguage = obj.optString("preferredLanguage", "Auto"),
                responseLength = obj.optString("responseLength", "Short"),
                memories = list
            )
        } catch (_: Throwable) {
            CompanionUserPreferences()
        }
    }

    private fun persist(accountKey: String, data: CompanionUserPreferences): Boolean {
        inMemoryFallback[accountKey] = data
        val prefs = sharedPreferences ?: return true
        return try {
            val arr = JSONArray()
            data.memories.forEach { m ->
                arr.put(
                    JSONObject().apply {
                        put("id", m.id)
                        put("text", m.text)
                        put("createdAt", m.createdAt)
                    }
                )
            }
            val root = JSONObject().apply {
                put("memoryEnabled", data.memoryEnabled)
                put("preferredLanguage", data.preferredLanguage)
                put("responseLength", data.responseLength)
                put("memories", arr)
            }
            prefs.edit().putString(accountKey, root.toString()).commit()
        } catch (_: Throwable) {
            false
        }
    }

    fun setMemoryEnabled(enabled: Boolean, accountKey: String = currentAccountKey()): Boolean {
        val current = load(accountKey)
        return persist(accountKey, current.copy(memoryEnabled = enabled))
    }

    fun setPreferredLanguage(language: String, accountKey: String = currentAccountKey()): Boolean {
        val normalized = when (language.trim().lowercase()) {
            "tamil", "தமிழ்" -> "Tamil"
            "tanglish" -> "Tanglish"
            "english" -> "English"
            else -> "Auto"
        }
        val current = load(accountKey)
        return persist(accountKey, current.copy(preferredLanguage = normalized))
    }

    fun setResponseLength(length: String, accountKey: String = currentAccountKey()): Boolean {
        val normalized = if (length.equals("Detailed", ignoreCase = true)) "Detailed" else "Short"
        val current = load(accountKey)
        return persist(accountKey, current.copy(responseLength = normalized))
    }

    /**
     * Saves a non-sensitive user-approved preference. Returns false if memory is disabled,
     * the text is blank, or it contains sensitive medical/financial/secret content.
     */
    fun saveMemory(text: String, accountKey: String = currentAccountKey()): Boolean {
        val clean = text.trim()
        if (clean.isEmpty() || containsSensitiveContent(clean)) return false
        val current = load(accountKey)
        if (!current.memoryEnabled) return false

        val deduped = current.memories.filterNot { it.text.equals(clean, ignoreCase = true) }
        val updated = (listOf(CompanionMemoryEntry(System.currentTimeMillis().toString(), clean)) + deduped)
            .take(MAX_MEMORIES)
        return persist(accountKey, current.copy(memories = updated))
    }

    fun updateMemory(id: String, newText: String, accountKey: String = currentAccountKey()): Boolean {
        val clean = newText.trim()
        if (clean.isEmpty() || containsSensitiveContent(clean)) return false
        val current = load(accountKey)
        val updated = current.memories.map { if (it.id == id) it.copy(text = clean) else it }
        return persist(accountKey, current.copy(memories = updated))
    }

    fun deleteMemoryByQuery(query: String, accountKey: String = currentAccountKey()): Boolean {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return false
        val current = load(accountKey)
        val remaining = current.memories.filterNot { it.text.lowercase().contains(q) }
        if (remaining.size == current.memories.size) return false
        return persist(accountKey, current.copy(memories = remaining))
    }

    fun deleteMemory(id: String, accountKey: String = currentAccountKey()): Boolean {
        val current = load(accountKey)
        val remaining = current.memories.filterNot { it.id == id }
        if (remaining.size == current.memories.size) return false
        return persist(accountKey, current.copy(memories = remaining))
    }

    fun clearMemories(accountKey: String = currentAccountKey()): Boolean {
        val current = load(accountKey)
        return persist(accountKey, current.copy(memories = emptyList()))
    }
}
