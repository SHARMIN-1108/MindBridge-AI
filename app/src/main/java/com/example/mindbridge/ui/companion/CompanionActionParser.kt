package com.example.mindbridge.ui.companion

import com.example.mindbridge.data.local.CompanionMemoryStore
import com.example.mindbridge.ui.schedule.RoutineItem
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

sealed class SafeConversationalAction {
    data class CreateReminder(
        val title: String,
        val time: String,
        val date: String,
        val isToday: Boolean,
        val recurrence: String = "None"
    ) : SafeConversationalAction()

    data class CreateAppointment(
        val title: String,
        val time: String,
        val date: String,
        val isToday: Boolean
    ) : SafeConversationalAction()

    data class CompleteRoutine(
        val routineId: String,
        val routineTitle: String
    ) : SafeConversationalAction()

    data class SaveHelpfulNote(
        val note: String
    ) : SafeConversationalAction()
}

sealed class ActionParseOutcome {
    data class Parsed(val action: SafeConversationalAction) : ActionParseOutcome()
    data class AmbiguousRoutine(val candidates: List<RoutineItem>) : ActionParseOutcome()
    data class Rejected(val reason: String) : ActionParseOutcome()
    data object None : ActionParseOutcome()
}

/**
 * Extracts and validates Phase 3A safe conversational actions (create reminder,
 * complete routine, save helpful note). Never executes any write on its own.
 */
object CompanionActionParser {

    private val actionTagRegex = Regex("""\[ACTION:([^\]]+)\]""", RegexOption.IGNORE_CASE)

    fun stripActionTags(text: String): String {
        return text.replace(actionTagRegex, "").trim()
    }

    fun parseFromLlmOutput(
        rawOutput: String,
        routines: List<RoutineItem>,
        todayMillis: Long = System.currentTimeMillis()
    ): Pair<String, ActionParseOutcome> {
        val matches = actionTagRegex.findAll(rawOutput).toList()
        val cleanText = stripActionTags(rawOutput)
        if (matches.isEmpty()) return cleanText to ActionParseOutcome.None
        // Reject responses containing multiple action tags to prevent hidden multi-writes
        if (matches.size > 1) return cleanText to ActionParseOutcome.Rejected("Multiple action tags rejected")

        val payload = matches.first().groupValues[1].trim()
        val parts = payload.split("|").map { it.trim() }
        val actionType = parts.firstOrNull()?.uppercase(Locale.ROOT)
            ?: return cleanText to ActionParseOutcome.Rejected("Malformed action tag")
        val params = parts.drop(1).mapNotNull { kv ->
            val idx = kv.indexOf('=')
            if (idx > 0) kv.substring(0, idx).trim().lowercase(Locale.ROOT) to kv.substring(idx + 1).trim() else null
        }.toMap()

        val outcome: ActionParseOutcome = when (actionType) {
            "CREATE_REMINDER" -> {
                val title = params["title"]?.takeIf { it.isNotBlank() }
                    ?: return cleanText to ActionParseOutcome.Rejected("Missing reminder title")
                val rawTime = params["time"]?.takeIf { it.isNotBlank() } ?: "9:00 AM"
                val rawDate = params["date"]?.takeIf { it.isNotBlank() } ?: "Today"
                if (isPastDate(rawDate, todayMillis)) {
                    return cleanText to ActionParseOutcome.Rejected("Cannot create a reminder for a past date ($rawDate).")
                }
                val isToday = rawDate.equals("Today", ignoreCase = true)
                val recurrence = normalizeRecurrence(params["repeat"] ?: params["recurrence"])
                ActionParseOutcome.Parsed(
                    SafeConversationalAction.CreateReminder(
                        title = title,
                        time = normalizeTimeLabel(rawTime),
                        date = if (isToday) "Today" else rawDate,
                        isToday = isToday,
                        recurrence = recurrence
                    )
                )
            }
            "CREATE_APPOINTMENT" -> {
                val rawTitle = params["title"]?.takeIf { it.isNotBlank() }
                    ?: return cleanText to ActionParseOutcome.Rejected("Missing appointment title")
                val title = if (CompanionAppointmentHelper.isAppointmentTitle(rawTitle)) rawTitle else "$rawTitle Appointment"
                val rawTime = params["time"]?.takeIf { it.isNotBlank() } ?: "10:00 AM"
                val rawDate = params["date"]?.takeIf { it.isNotBlank() } ?: "Tomorrow"
                val resolvedDate = CompanionAppointmentHelper.resolveWeekdayDate(rawDate, todayMillis) ?: rawDate
                if (isPastDate(resolvedDate, todayMillis)) {
                    return cleanText to ActionParseOutcome.Rejected("Cannot create an appointment for a past date ($rawDate).")
                }
                val isToday = resolvedDate.equals("Today", ignoreCase = true) ||
                    resolvedDate == CompanionAppointmentHelper.formatIsoDate(todayMillis)
                ActionParseOutcome.Parsed(
                    SafeConversationalAction.CreateAppointment(
                        title = title,
                        time = normalizeTimeLabel(rawTime),
                        date = if (isToday) "Today" else resolvedDate,
                        isToday = isToday
                    )
                )
            }
            "COMPLETE_ROUTINE" -> {
                val id = params["id"].orEmpty()
                val titleHint = params["title"].orEmpty()
                val exactById = routines.firstOrNull { it.id == id && !it.isCompleted }
                if (exactById != null) {
                    ActionParseOutcome.Parsed(SafeConversationalAction.CompleteRoutine(exactById.id, exactById.title))
                } else {
                    matchRoutineOutcome(titleHint, routines)
                }
            }
            "SAVE_NOTE" -> {
                val note = params["note"]?.takeIf { it.isNotBlank() }
                    ?: return cleanText to ActionParseOutcome.Rejected("Empty note")
                if (CompanionMemoryStore.containsSensitiveContent(note)) {
                    ActionParseOutcome.Rejected("Sensitive medical, medication, or private details cannot be saved as a note.")
                } else {
                    ActionParseOutcome.Parsed(SafeConversationalAction.SaveHelpfulNote(note))
                }
            }
            else -> ActionParseOutcome.Rejected("Unsupported action type")
        }

        return cleanText to outcome
    }

    fun parseUserIntentFallback(
        userMessage: String,
        routines: List<RoutineItem>,
        todayMillis: Long = System.currentTimeMillis()
    ): ActionParseOutcome {
        val trimmed = userMessage.trim()
        val lower = trimmed.lowercase(Locale.ROOT)

        // 0. Create Appointment (English, Tanglish, Tamil)
        val isCreateAppointment = (lower.contains("create") || lower.contains("schedule") || lower.contains("book") || lower.contains("add") || lower.contains("pannu")) &&
            (lower.contains("appointment") || lower.contains("dentist") || lower.contains("doctor") || lower.contains("checkup"))

        if (isCreateAppointment) {
            if (lower.contains("yesterday") || lower.contains("netru") || trimmed.contains("நேற்று")) {
                return ActionParseOutcome.Rejected("I cannot create an appointment for a past date. Please choose today or a future date.")
            }
            val weekdayDate = CompanionAppointmentHelper.resolveWeekdayDate(lower, todayMillis)
            val isTomorrow = lower.contains("tomorrow") || lower.contains("naalaikku") ||
                lower.contains("nalaikku") || trimmed.contains("நாளை")
            val isToday = lower.contains("today") || lower.contains("innaikku") || trimmed.contains("இன்று")
            val date = when {
                weekdayDate != null -> weekdayDate
                isToday -> "Today"
                isTomorrow -> "Tomorrow"
                else -> "Tomorrow"
            }
            val time = extractTimeFromText(trimmed)
            val rawTitle = extractAppointmentTitle(trimmed)
            val title = if (CompanionAppointmentHelper.isAppointmentTitle(rawTitle)) {
                rawTitle
            } else {
                "$rawTitle Appointment".trim()
            }
            if (title.isNotBlank()) {
                return ActionParseOutcome.Parsed(
                    SafeConversationalAction.CreateAppointment(
                        title = title,
                        time = time,
                        date = date,
                        isToday = isToday || date == CompanionAppointmentHelper.formatIsoDate(todayMillis)
                    )
                )
            }
        }

        // 1. Create Reminder (English, Tanglish, Tamil)
        val isReminderRequest = lower.contains("remind me") ||
            lower.contains("set a reminder") ||
            lower.contains("add a reminder") ||
            lower.contains("remind pannu") ||
            lower.contains("nyabagam paduthu") ||
            lower.contains("gnyabagam paduthu") ||
            trimmed.contains("நினைவூட்டு") ||
            trimmed.contains("நினைவுபடுத்து")

        if (isReminderRequest) {
            if (lower.contains("yesterday") || lower.contains("netru") || trimmed.contains("நேற்று")) {
                return ActionParseOutcome.Rejected("I cannot set a reminder for a past date. Please choose today or a future date.")
            }
            val isTomorrow = lower.contains("tomorrow") || lower.contains("naalaikku") ||
                lower.contains("nalaikku") || trimmed.contains("நாளை")
            val date = if (isTomorrow) "Tomorrow" else "Today"
            val time = extractTimeFromText(trimmed)
            val title = extractReminderTitle(trimmed)
            val recurrence = when {
                lower.contains("every day") || lower.contains("daily") -> "Daily"
                lower.contains("every week") || lower.contains("weekly") -> "Weekly"
                else -> "None"
            }
            if (title.isNotBlank()) {
                return ActionParseOutcome.Parsed(
                    SafeConversationalAction.CreateReminder(
                        title = title,
                        time = time,
                        date = date,
                        isToday = !isTomorrow,
                        recurrence = recurrence
                    )
                )
            }
        }

        // 2. Complete Routine (English, Tanglish, Tamil)
        val isRoutineDone = lower.contains("finished my") ||
            lower.contains("completed my") ||
            lower.contains("done with my") ||
            lower.contains("mudichiten") ||
            lower.contains("mudichitten") ||
            lower.contains("finish panniten") ||
            trimmed.contains("முடித்துவிட்டேன்") ||
            trimmed.contains("முடிச்சிட்டேன்")

        if (isRoutineDone && routines.isNotEmpty()) {
            return matchRoutineOutcome(trimmed, routines)
        }

        // 3. Save Helpful Note (explicit note command)
        val notePrefixes = listOf("save note ", "save a note ", "add note ", "note down ")
        for (prefix in notePrefixes) {
            if (lower.startsWith(prefix)) {
                val note = trimmed.substring(prefix.length).trim()
                if (note.isNotBlank()) {
                    return if (CompanionMemoryStore.containsSensitiveContent(note)) {
                        ActionParseOutcome.Rejected("For your privacy and safety, I cannot save medical, medication, password, or financial details as a note.")
                    } else {
                        ActionParseOutcome.Parsed(SafeConversationalAction.SaveHelpfulNote(note))
                    }
                }
            }
        }

        return ActionParseOutcome.None
    }

    private fun matchRoutineOutcome(query: String, routines: List<RoutineItem>): ActionParseOutcome {
        val pending = routines.filter { !it.isCompleted }
        if (pending.isEmpty()) return ActionParseOutcome.None
        if (pending.size == 1 && query.isNotBlank()) {
            val only = pending.first()
            return ActionParseOutcome.Parsed(SafeConversationalAction.CompleteRoutine(only.id, only.title))
        }

        val qLower = query.lowercase(Locale.ROOT)
        val stopWords = setOf("finished", "completed", "done", "with", "my", "the", "routine", "mudichiten", "mudichitten", "finish", "panniten")
        val words = qLower.split(Regex("\\s+")).filter { it.length >= 3 && it !in stopWords }

        val scored = pending.map { item ->
            val titleLower = item.title.lowercase(Locale.ROOT)
            val periodMatch = if (qLower.contains(item.period.name.lowercase(Locale.ROOT))) 1 else 0
            val wordMatches = words.count { w -> titleLower.contains(w) } * 3
            item to (periodMatch + wordMatches)
        }

        val maxScore = scored.maxOfOrNull { it.second } ?: 0
        if (maxScore == 0) {
            return ActionParseOutcome.AmbiguousRoutine(pending)
        }
        val topMatches = scored.filter { it.second == maxScore }.map { it.first }
        return if (topMatches.size == 1) {
            val chosen = topMatches.first()
            ActionParseOutcome.Parsed(SafeConversationalAction.CompleteRoutine(chosen.id, chosen.title))
        } else {
            ActionParseOutcome.AmbiguousRoutine(topMatches)
        }
    }

    fun isPastDate(rawDate: String, todayMillis: Long = System.currentTimeMillis()): Boolean {
        val lower = rawDate.trim().lowercase(Locale.ROOT)
        if (lower == "yesterday" || lower == "netru" || rawDate.contains("நேற்று")) return true
        if (lower == "today" || lower == "tomorrow") return false
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
            val parsed = sdf.parse(rawDate.trim()) ?: return false
            val todayCal = Calendar.getInstance().apply {
                timeInMillis = todayMillis
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            parsed.before(Date(todayCal.timeInMillis))
        } catch (_: Throwable) {
            false
        }
    }

    private fun normalizeRecurrence(raw: String?): String {
        return when (raw?.trim()?.lowercase(Locale.ROOT)) {
            "daily", "every day" -> "Daily"
            "weekly", "every week" -> "Weekly"
            else -> "None"
        }
    }

    private fun extractTimeFromText(text: String): String {
        val lower = text.lowercase(Locale.ROOT)
        val amPmRegex = Regex("""(\d{1,2})(?::(\d{2}))?\s*(am|pm)""", RegexOption.IGNORE_CASE)
        amPmRegex.find(lower)?.let { m ->
            val h = m.groupValues[1].toIntOrNull()?.coerceIn(1, 12) ?: 9
            val min = m.groupValues[2].ifBlank { "00" }
            val mer = m.groupValues[3].uppercase(Locale.ROOT)
            return "$h:$min $mer"
        }

        val manikkuRegex = Regex("""(\d{1,2})(?::(\d{2}))?\s*manikku""", RegexOption.IGNORE_CASE)
        manikkuRegex.find(lower)?.let { m ->
            val h = m.groupValues[1].toIntOrNull()?.coerceIn(1, 12) ?: 9
            val min = m.groupValues[2].ifBlank { "00" }
            val isEvening = lower.contains("evening") || lower.contains("night") || lower.contains("saayangaalam") || lower.contains("raathiri")
            val mer = if (isEvening || h in 1..5) "PM" else "AM"
            return "$h:$min $mer"
        }

        return when {
            lower.contains("morning") || lower.contains("kaalaila") || text.contains("காலை") -> "8:00 AM"
            lower.contains("afternoon") || lower.contains("madhiyam") -> "1:00 PM"
            lower.contains("evening") || lower.contains("saayangaalam") -> "6:00 PM"
            lower.contains("night") -> "8:30 PM"
            else -> "9:00 AM"
        }
    }

    private fun extractAppointmentTitle(text: String): String {
        var cleaned = text
            .replace(Regex("""^(please\s+)?(can you\s+)?(create|schedule|book|add)\s+(an?\s+)?(appointment\s+)?(with\s+(my\s+)?)?""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\b(next\s+)?(monday|tuesday|wednesday|thursday|friday|saturday|sunday|tomorrow|today|naalaikku|nalaikku|innaikku)\b""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\b(at\s+)?\d{1,2}(:\d{2})?\s*(am|pm|manikku)\b""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\b(book pannu|schedule pannu|pannu)\b""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""[.,!?]+$"""), "")
            .replace(Regex("""\s+"""), " ")
            .trim()
        if (cleaned.isNotEmpty()) {
            cleaned = cleaned.replaceFirstChar { it.uppercase(Locale.ROOT) }
        }
        return cleaned.ifBlank { "Doctor Appointment" }
    }

    private fun extractReminderTitle(text: String): String {
        var cleaned = text
            .replace(Regex("""^(please\s+)?(can you\s+)?(remind me to|set a reminder to|add a reminder to|remind me)\s*""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\b(tomorrow|today|naalaikku|nalaikku|morning|afternoon|evening|night|kaalaila|every day|daily|weekly|every week)\b""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\b(at\s+)?\d{1,2}(:\d{2})?\s*(am|pm|manikku)\b""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\b(remind pannu|nyabagam paduthu|gnyabagam paduthu|panna)\b""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""[.,!?]+$"""), "")
            .replace(Regex("""\s+"""), " ")
            .trim()

        if (cleaned.isNotEmpty()) {
            cleaned = cleaned.replaceFirstChar { it.uppercase(Locale.ROOT) }
        }
        return cleaned
    }

    private fun normalizeTimeLabel(raw: String): String {
        val m = Regex("""(\d{1,2})(?::(\d{2}))?\s*(am|pm)?""", RegexOption.IGNORE_CASE).find(raw.trim())
        if (m != null) {
            val h = m.groupValues[1].toIntOrNull() ?: return "9:00 AM"
            val min = m.groupValues[2].ifBlank { "00" }
            val mer = m.groupValues[3].uppercase(Locale.ROOT).ifBlank { if (h in 1..6) "PM" else "AM" }
            return "$h:$min $mer"
        }
        return "9:00 AM"
    }
}
