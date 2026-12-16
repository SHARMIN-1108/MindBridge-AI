package com.example.mindbridge.ui.companion

import com.example.mindbridge.data.local.CompanionUserPreferences
import java.util.Locale

enum class SessionEmotion {
    NEUTRAL,
    POSITIVE,
    TIRED,
    LONELY,
    WORRIED,
    CONFUSED
}

/**
 * Phase 3E helper for adaptive emotional tone, non-intrusive personalized comfort
 * based on user-approved preferences, and deduplicated proactive greetings.
 */
object CompanionPersonalizationHelper {

    fun detectEmotion(text: String): SessionEmotion? {
        val q = text.lowercase(Locale.ROOT)
        return when {
            listOf("lonely", "alone", "sad", "down", "miss my", "nobody cares", "no one cares").any { q.contains(it) } -> SessionEmotion.LONELY
            listOf("anxious", "worried", "overwhelmed", "stressed", "scared", "nervous", "afraid").any { q.contains(it) } -> SessionEmotion.WORRIED
            listOf("confused", "forgot", "lost track", "where am i", "don't remember").any { q.contains(it) } -> SessionEmotion.CONFUSED
            listOf("tired", "sleepy", "exhausted").any { q.contains(it) } -> SessionEmotion.TIRED
            listOf("happy", "good", "great", "wonderful", "calm", "peaceful", "grateful").any { q.contains(it) } -> SessionEmotion.POSITIVE
            else -> null
        }
    }

    fun buildAdaptiveToneInstruction(
        emotion: SessionEmotion,
        communicationStyle: String?,
        suppressFamilySuggestions: Boolean = false
    ): String {
        val stylePart = communicationStyle?.takeIf { it.isNotBlank() }
            ?.let { "User's preferred communication style: $it. " }
            .orEmpty()

        val boundaryPart = if (suppressFamilySuggestions) {
            "User boundary: Do NOT suggest contacting family or caregivers unless the user explicitly asks. "
        } else ""

        val safetyRule = "Never diagnose or assert what the user feels, never foster emotional dependency, and never claim physical presence. "

        val emotionPart = when (emotion) {
            SessionEmotion.LONELY ->
                "Possible mood cue (uncertain): user may feel lonely or down. ${safetyRule}Use gentle, validating language and optionally offer a comforting favorite topic."
            SessionEmotion.WORRIED ->
                "Possible mood cue (uncertain): user may feel worried or overwhelmed. ${safetyRule}Keep pacing extra calm and steady, offer one reassuring step at a time, and do not rush."
            SessionEmotion.CONFUSED ->
                "Possible mood cue (uncertain): user may feel confused or forgetful. ${safetyRule}Respond with patience, clarity, and reassurance—never argue, quiz, or shame."
            SessionEmotion.TIRED ->
                "Possible mood cue (uncertain): user may feel tired. ${safetyRule}Keep replies brief, gentle, and low-effort; remind them it is completely fine to rest."
            SessionEmotion.POSITIVE ->
                "Possible mood cue (uncertain): user appears in good spirits. ${safetyRule}Match their warmth naturally without being over-the-top."
            SessionEmotion.NEUTRAL ->
                "Mood cue: neutral. Keep a warm, respectful, natural conversational tone."
        }
        return stylePart + boundaryPart + emotionPart
    }

    fun buildGentleWelcomeSubtitle(
        ctx: CompanionContextData,
        userPrefs: CompanionUserPreferences,
        timeGreeting: String
    ): String {
        val name = ctx.patientName.ifBlank { "Friend" }
        val nextRoutine = ctx.routines.firstOrNull { r ->
            !r.isCompleted &&
                !r.title.contains("med", ignoreCase = true) &&
                !r.title.contains("pill", ignoreCase = true) &&
                !r.title.contains("dose", ignoreCase = true)
        }
        val musicPref = if (userPrefs.memoryEnabled) {
            ctx.preferences.firstOrNull { it.id == "2" || it.title.contains("music", true) }
                ?.subtitle?.takeIf { it.isNotBlank() }
        } else null
        val hobbyPref = if (userPrefs.memoryEnabled) {
            ctx.preferences.firstOrNull { it.id == "4" || it.title.contains("hobb", true) }
                ?.subtitle?.takeIf { it.isNotBlank() }
        } else null

        return when {
            nextRoutine != null ->
                "$timeGreeting, $name. Would you like to chat, hear something cheerful, or check \"${nextRoutine.title}\" at ${nextRoutine.time}?"
            musicPref != null ->
                "$timeGreeting, $name. Would you like to talk, hear a story, or chat about $musicPref?"
            hobbyPref != null ->
                "$timeGreeting, $name. Would you like to chat about $hobbyPref, hear a story, or look at your day?"
            else ->
                "$timeGreeting, $name. Would you like to talk, hear something cheerful, or look at what you have planned for today?"
        }
    }
}
