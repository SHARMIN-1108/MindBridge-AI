package com.example.mindbridge.utils

import com.example.mindbridge.ui.reminders.ReminderItem
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/**
 * Shared, timezone-aware reminder time, date, recurrence, completion, and overdue helper.
 */
object ReminderTimeUtils {

    private val timeFormats = listOf(
        "h:mm a", "hh:mm a", "h:mma", "hh:mma",
        "H:mm", "HH:mm", "HH:mm:ss"
    )

    private val dateFormats = listOf(
        "yyyy-MM-dd",
        "EEE, d MMM yyyy",
        "d MMM yyyy",
        "MMM d, yyyy",
        "MM/dd/yyyy",
        "dd/MM/yyyy"
    )

    fun parseTimeString(
        timeStr: String,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Calendar? {
        val patternRegex = Regex("""(\d{1,2}:\d{2}(?::\d{2})?\s*(?:AM|PM|am|pm)?)""")
        val match = patternRegex.find(timeStr)
        val clean = match?.value?.trim() ?: run {
            val s = timeStr.trim()
            val dashIdx = s.indexOfAny(charArrayOf('-', '·'))
            if (dashIdx != -1) s.substring(0, dashIdx).trim() else s
        }
        if (clean.isBlank()) return null

        for (pattern in timeFormats) {
            try {
                val sdf = SimpleDateFormat(pattern, Locale.US).apply {
                    isLenient = false
                    this.timeZone = timeZone
                }
                val date = sdf.parse(clean)
                if (date != null) {
                    return Calendar.getInstance(timeZone).apply { time = date }
                }
            } catch (_: Throwable) {}
        }
        return null
    }

    fun parseDateString(
        dateStr: String,
        now: Calendar = Calendar.getInstance(),
        timeZone: TimeZone = now.timeZone
    ): Calendar? {
        val clean = dateStr.trim()
        if (clean.isBlank()) return null

        if (clean.equals("today", ignoreCase = true)) {
            return (now.clone() as Calendar).apply { this.timeZone = timeZone }
        }
        if (clean.equals("tomorrow", ignoreCase = true)) {
            return (now.clone() as Calendar).apply {
                this.timeZone = timeZone
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        for (pattern in dateFormats) {
            try {
                val sdf = SimpleDateFormat(pattern, Locale.US).apply {
                    isLenient = false
                    this.timeZone = timeZone
                }
                val date = sdf.parse(clean)
                if (date != null) {
                    return Calendar.getInstance(timeZone).apply { time = date }
                }
            } catch (_: Throwable) {}
        }
        return null
    }

    fun parseDateTime(
        timeStr: String,
        dateStr: String? = null,
        now: Calendar = Calendar.getInstance(),
        timeZone: TimeZone = now.timeZone
    ): Calendar? {
        val timeCal = parseTimeString(timeStr, timeZone) ?: return null
        val target = (now.clone() as Calendar).apply { this.timeZone = timeZone }

        val datePart = dateStr?.trim()?.takeIf { it.isNotBlank() }
            ?: extractEmbeddedDateHint(timeStr)

        if (datePart != null && !datePart.equals("upcoming", ignoreCase = true)) {
            val parsedDate = parseDateString(datePart, now, timeZone)
            if (parsedDate != null) {
                target.set(Calendar.YEAR, parsedDate.get(Calendar.YEAR))
                target.set(Calendar.MONTH, parsedDate.get(Calendar.MONTH))
                target.set(Calendar.DAY_OF_MONTH, parsedDate.get(Calendar.DAY_OF_MONTH))
            }
        }

        target.set(Calendar.HOUR_OF_DAY, timeCal.get(Calendar.HOUR_OF_DAY))
        target.set(Calendar.MINUTE, timeCal.get(Calendar.MINUTE))
        target.set(Calendar.SECOND, 0)
        target.set(Calendar.MILLISECOND, 0)
        return target
    }

    private fun extractEmbeddedDateHint(timeOrDate: String): String? {
        val lower = timeOrDate.lowercase(Locale.US)
        if (lower.contains("tomorrow")) return "Tomorrow"
        val isoMatch = Regex("""\b(\d{4}-\d{2}-\d{2})\b""").find(timeOrDate)
        if (isoMatch != null) return isoMatch.groupValues[1]
        if (lower.contains("today")) return "Today"
        return null
    }

    /**
     * Resolves whether a reminder is genuinely completed for the current occurrence.
     * Prevents stale completions from previous days on Daily reminders or conflicting "To do"/"Pending" status.
     */
    fun resolveEffectiveCompletion(
        rawIsCompleted: Boolean,
        status: String?,
        detailedStatus: String?,
        repeatType: String?,
        completedAt: String?,
        now: Calendar = Calendar.getInstance()
    ): Boolean {
        if (!rawIsCompleted) return false
        val st = status?.trim().orEmpty()
        val dst = detailedStatus?.trim().orEmpty()
        if (st.equals("To do", ignoreCase = true) ||
            st.equals("Pending", ignoreCase = true) ||
            st.equals("Missed", ignoreCase = true) ||
            dst.equals("Pending", ignoreCase = true) ||
            dst.equals("Missed", ignoreCase = true)
        ) {
            return false
        }

        if ((repeatType.equals("Daily", ignoreCase = true) || repeatType.equals("Weekly", ignoreCase = true)) && !completedAt.isNullOrBlank()) {
            val completedCal = parseDateString(completedAt.substringBefore(" "), now, now.timeZone)
            if (completedCal != null && !isSameDay(completedCal, now)) {
                return false
            }
        }
        return true
    }

    /**
     * Returns true ONLY if the reminder is uncompleted, scheduled for today or a past date,
     * and its scheduled timestamp is strictly before [now]. Future reminders are NEVER overdue.
     */
    fun isReminderOverdue(
        reminder: ReminderItem,
        now: Calendar = Calendar.getInstance(),
        graceMinutes: Long = 30L
    ): Boolean {
        if (reminder.isCompleted) return false
        if (reminder.category.equals("history", ignoreCase = true)) return false

        val embeddedDate = extractEmbeddedDateHint(reminder.timeOrDate)
        if (embeddedDate.equals("Tomorrow", ignoreCase = true)) return false
        if (!reminder.isToday && embeddedDate == null) {
            // Upcoming/future reminder without a past date is never overdue
            return false
        }

        val scheduled = parseDateTime(reminder.timeOrDate, embeddedDate, now, now.timeZone)
            ?: return false

        // If scheduled date is after today, never overdue
        if (scheduled.get(Calendar.YEAR) > now.get(Calendar.YEAR) ||
            (scheduled.get(Calendar.YEAR) == now.get(Calendar.YEAR) &&
                scheduled.get(Calendar.DAY_OF_YEAR) > now.get(Calendar.DAY_OF_YEAR))
        ) {
            return false
        }

        val cutoffMillis = now.timeInMillis - (graceMinutes.coerceAtLeast(0L) * 60_000L)
        return scheduled.timeInMillis <= cutoffMillis
    }

    private fun isSameDay(a: Calendar, b: Calendar): Boolean {
        return a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
            a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
    }
}
