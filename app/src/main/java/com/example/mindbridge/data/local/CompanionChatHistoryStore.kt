package com.example.mindbridge.data.local

import android.content.Context
import android.content.SharedPreferences
import com.example.mindbridge.ui.companion.ChatMessage
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

data class PersistedChatExchange(
    val localId: String,
    val userMessage: String,
    val aiResponse: String,
    val timestampMillis: Long = System.currentTimeMillis(),
    val synced: Boolean = false
)

/**
 * Account-scoped local persistence for AI Companion conversation exchanges.
 * Preserves messages across app restarts and offline periods without mixing accounts.
 */
object CompanionChatHistoryStore {

    private const val PREFS_NAME = "mindbridge_companion_chat_history"
    private const val KEY_PREFIX = "history_"
    private const val MAX_EXCHANGES = 40

    private val gson = Gson()
    private val lock = Any()
    private var prefs: SharedPreferences? = null
    private val memoryFallback = mutableMapOf<String, String>()

    fun init(context: Context) {
        if (prefs == null) {
            prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        }
    }

    private fun readRaw(accountKey: String): String? {
        val k = KEY_PREFIX + accountKey
        return try {
            prefs?.getString(k, null) ?: memoryFallback[k]
        } catch (_: Throwable) {
            memoryFallback[k]
        }
    }

    private fun writeRaw(accountKey: String, json: String?) {
        val k = KEY_PREFIX + accountKey
        if (json == null) {
            memoryFallback.remove(k)
        } else {
            memoryFallback[k] = json
        }
        try {
            if (json == null) {
                prefs?.edit()?.remove(k)?.apply()
            } else {
                prefs?.edit()?.putString(k, json)?.apply()
            }
        } catch (_: Throwable) {}
    }

    fun getExchanges(accountKey: String): List<PersistedChatExchange> = synchronized(lock) {
        val raw = readRaw(accountKey) ?: return emptyList()
        return try {
            val type = object : TypeToken<List<PersistedChatExchange>>() {}.type
            gson.fromJson<List<PersistedChatExchange>>(raw, type) ?: emptyList()
        } catch (_: Throwable) {
            emptyList()
        }
    }

    private fun saveExchanges(accountKey: String, list: List<PersistedChatExchange>) {
        val bounded = if (list.size > MAX_EXCHANGES) list.takeLast(MAX_EXCHANGES) else list
        if (bounded.isEmpty()) {
            writeRaw(accountKey, null)
        } else {
            writeRaw(accountKey, gson.toJson(bounded))
        }
    }

    fun saveExchange(
        accountKey: String,
        userMessage: String,
        aiResponse: String,
        timestampMillis: Long = System.currentTimeMillis(),
        synced: Boolean = false
    ): PersistedChatExchange = synchronized(lock) {
        val id = "local_${timestampMillis}_${getExchanges(accountKey).size + 1}"
        val entry = PersistedChatExchange(
            localId = id,
            userMessage = userMessage,
            aiResponse = aiResponse,
            timestampMillis = timestampMillis,
            synced = synced
        )
        saveExchanges(accountKey, getExchanges(accountKey) + entry)
        entry
    }

    fun markSynced(accountKey: String, localId: String) = synchronized(lock) {
        val updated = getExchanges(accountKey).map {
            if (it.localId == localId) it.copy(synced = true) else it
        }
        saveExchanges(accountKey, updated)
    }

    fun getPendingUploads(accountKey: String): List<PersistedChatExchange> = synchronized(lock) {
        getExchanges(accountKey).filter { !it.synced }
    }

    fun loadMessages(accountKey: String): List<ChatMessage> {
        val exchanges = getExchanges(accountKey)
        if (exchanges.isEmpty()) return emptyList()
        val result = ArrayList<ChatMessage>(exchanges.size * 2)
        for (ex in exchanges) {
            result.add(ChatMessage(id = "${ex.localId}_u", text = ex.userMessage, isUser = true))
            result.add(ChatMessage(id = "${ex.localId}_a", text = ex.aiResponse, isUser = false))
        }
        return result
    }

    /**
     * Merges authoritative server messages with any unsynced local exchanges so offline
     * or in-flight messages (including repeated questions) are never silently discarded.
     */
    fun mergeWithServerHistory(
        accountKey: String,
        serverMessages: List<ChatMessage>
    ): List<ChatMessage> = synchronized(lock) {
        val pending = getPendingUploads(accountKey)
        if (serverMessages.isEmpty()) {
            return loadMessages(accountKey)
        }
        if (pending.isEmpty()) {
            return serverMessages
        }

        // Count (user, ai) pairs already present on the server vs locally synced exchanges
        val serverPairCounts = mutableMapOf<Pair<String, String>, Int>()
        var i = 0
        while (i + 1 < serverMessages.size) {
            val u = serverMessages[i]
            val a = serverMessages[i + 1]
            if (u.isUser && !a.isUser) {
                val key = u.text.trim() to a.text.trim()
                serverPairCounts[key] = (serverPairCounts[key] ?: 0) + 1
                i += 2
            } else {
                i++
            }
        }
        val syncedPairCounts = mutableMapOf<Pair<String, String>, Int>()
        for (ex in getExchanges(accountKey)) {
            if (ex.synced) {
                val key = ex.userMessage.trim() to ex.aiResponse.trim()
                syncedPairCounts[key] = (syncedPairCounts[key] ?: 0) + 1
            }
        }

        val extra = mutableListOf<ChatMessage>()
        for (ex in pending) {
            val key = ex.userMessage.trim() to ex.aiResponse.trim()
            val serverCount = serverPairCounts[key] ?: 0
            val syncedCount = syncedPairCounts[key] ?: 0
            if (serverCount > syncedCount) {
                markSynced(accountKey, ex.localId)
                syncedPairCounts[key] = syncedCount + 1
            } else {
                extra.add(ChatMessage(id = "${ex.localId}_u", text = ex.userMessage, isUser = true))
                extra.add(ChatMessage(id = "${ex.localId}_a", text = ex.aiResponse, isUser = false))
            }
        }
        return serverMessages + extra
    }

    fun clear(accountKey: String) = synchronized(lock) {
        writeRaw(accountKey, null)
    }
}
