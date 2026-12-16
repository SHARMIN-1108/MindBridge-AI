package com.example.mindbridge.data.local

import android.content.Context
import com.example.mindbridge.ui.album.AlbumPhoto
import com.example.mindbridge.ui.family.FamilyMemberItem
import com.example.mindbridge.ui.memory.MemoryItem
import com.example.mindbridge.ui.reminders.ReminderItem
import com.example.mindbridge.ui.schedule.RoutineItem
import com.example.mindbridge.ui.voice.VoiceMemoItem
import com.google.gson.Gson
import java.io.File

data class SharingPref(
    val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val isEnabled: Boolean = false
)

/**
 * Persistent data store that saves and loads user-specific reminders, routines, memories,
 * album photos, family members, voice memos, and progress per user email to device file storage.
 */
object UserAccountDataStore {
    private var appContext: Context? = null

    fun init(context: Context) {
        if (appContext == null) {
            appContext = context.applicationContext
        }
    }

    data class UserAccountPayload(
        val reminders: List<ReminderItem> = emptyList(),
        val memories: List<MemoryItem> = emptyList(),
        val routines: List<RoutineItem> = emptyList(),
        val albumPhotos: List<AlbumPhoto> = emptyList(),
        val familyMembers: List<FamilyMemberItem> = emptyList(),
        val voiceMemos: List<VoiceMemoItem> = emptyList(),
        val privacyPrefs: List<SharingPref> = emptyList(),
        val progress: ProgressStatsData = ProgressStatsData()
    )

    data class ProgressStatsData(
        val totalScore: Int = 0,
        val gamesPlayed: Int = 0,
        val highestLevel: Int = 1,
        val memoriesSavedCount: Int = 0,
        val weeklyStreak: Int = 0
    )

    private fun currentEmail(): String {
        val email = UserSessionManager.currentUserEmail
        return if (email.isNotBlank()) email.trim().lowercase().replace(Regex("[^a-z0-9_@.-]"), "_") else "guest_user"
    }

    private fun getFileForEmail(email: String): File? {
        return try {
            val safeEmail = email.trim().lowercase().replace(Regex("[^a-z0-9_@.-]"), "_")
            appContext?.filesDir?.let { File(it, "mindbridge_user_$safeEmail.json") }
        } catch (_: Throwable) {
            null
        }
    }

    private val LEGACY_DEMO_REMINDER_TITLES = setOf(
        "breakfast",
        "morning walk",
        "call with emma",
        "community appointment",
        "lunch",
        "water the garden"
    )

    private val LEGACY_DEMO_REMINDER_IDS = setOf("1", "2", "3", "4", "5", "6")

    private val TEST_ROUTINE_TITLES = setOf(
        "morning sunshine walk"
    )
    private val TEST_ROUTINE_IDS = setOf("88", "89", "90")

    /**
     * Sanitizes a routine list by removing uninvited test routines.
     */
    fun sanitizeRoutines(list: List<RoutineItem>): List<RoutineItem> {
        return list.filterNot { item ->
            val titleClean = item.title.trim().lowercase()
            val idClean = item.id.trim()
            (idClean in TEST_ROUTINE_IDS) || (titleClean in TEST_ROUTINE_TITLES)
        }
    }

    /**
     * Preserves all genuine reminders (including numeric IDs 1-6 and common titles like Lunch/Breakfast).
     * Only filters malformed blank items or explicit demo-prefixed fixtures.
     */
    fun sanitizeReminders(list: List<ReminderItem>): List<ReminderItem> {
        return list.filterNot { item ->
            val titleClean = item.title.trim()
            val idClean = item.id.trim()
            idClean.isEmpty() || titleClean.isEmpty() || idClean.startsWith("demo_", ignoreCase = true)
        }
    }

    private fun loadPayload(): UserAccountPayload {
        try {
            val file = getFileForEmail(currentEmail())
            if (file != null && file.exists()) {
                val json = file.readText()
                if (json.isNotBlank()) {
                    val payload = Gson().fromJson(json, UserAccountPayload::class.java) ?: UserAccountPayload()
                    val sanitizedReminders = sanitizeReminders(payload.reminders)
                    val sanitizedRoutines = sanitizeRoutines(payload.routines)
                    // If demo reminders or test routines were stripped from the loaded payload, immediately persist the clean version
                    if (sanitizedReminders.size != payload.reminders.size || sanitizedRoutines.size != payload.routines.size) {
                        val cleanedPayload = payload.copy(reminders = sanitizedReminders, routines = sanitizedRoutines)
                        val cleanJson = Gson().toJson(cleanedPayload)
                        file.writeText(cleanJson)
                        return cleanedPayload
                    }
                    return payload
                }
            }
        } catch (_: Throwable) {}
        return UserAccountPayload()
    }

    fun clearAll() {
        savePayload(UserAccountPayload())
    }

    private fun savePayload(payload: UserAccountPayload) {
        try {
            val file = getFileForEmail(currentEmail())
            if (file != null) {
                val json = Gson().toJson(payload)
                file.writeText(json)
            }
        } catch (_: Throwable) {}
    }

    fun clearForNewUser(email: String) {
        try {
            val file = getFileForEmail(email)
            if (file != null && file.exists()) {
                file.delete()
            }
        } catch (_: Throwable) {}
    }

    fun getReminders(): List<ReminderItem> = sanitizeReminders(loadPayload().reminders)

    fun saveReminders(list: List<ReminderItem>) {
        val payload = loadPayload()
        savePayload(payload.copy(reminders = sanitizeReminders(list)))
    }

    fun getMemories(): List<MemoryItem> = loadPayload().memories

    fun saveMemories(list: List<MemoryItem>) {
        val payload = loadPayload()
        savePayload(payload.copy(memories = list))
    }

    fun getRoutines(): List<RoutineItem> = sanitizeRoutines(loadPayload().routines)

    fun saveRoutines(list: List<RoutineItem>) {
        val payload = loadPayload()
        savePayload(payload.copy(routines = sanitizeRoutines(list)))
    }

    fun getAlbumPhotos(): List<AlbumPhoto> = loadPayload().albumPhotos

    fun saveAlbumPhotos(list: List<AlbumPhoto>) {
        val payload = loadPayload()
        savePayload(payload.copy(albumPhotos = list))
    }

    fun getFamilyMembers(): List<FamilyMemberItem> = loadPayload().familyMembers

    fun saveFamilyMembers(list: List<FamilyMemberItem>) {
        val payload = loadPayload()
        savePayload(payload.copy(familyMembers = list))
    }

    fun getVoiceMemos(): List<VoiceMemoItem> = loadPayload().voiceMemos

    fun saveVoiceMemos(list: List<VoiceMemoItem>) {
        val payload = loadPayload()
        savePayload(payload.copy(voiceMemos = list))
    }

    fun getPrivacyPrefs(): List<SharingPref> {
        val payload = loadPayload()
        if (payload.privacyPrefs.isNotEmpty()) return payload.privacyPrefs
        val name = UserSessionManager.currentUserFullName
        return listOf(
            SharingPref("1", "Shared memories · On", "Primary caregiver for $name: selected memories", true),
            SharingPref("2", "Voice recordings · Off", "Primary caregiver for $name: not shared", false),
            SharingPref("3", "Activity summaries · On", "Primary caregiver for $name: weekly activity counts", true)
        )
    }

    fun savePrivacyPrefs(list: List<SharingPref>) {
        val payload = loadPayload()
        savePayload(payload.copy(privacyPrefs = list))
    }

    fun getProgress(): ProgressStatsData = loadPayload().progress
}
