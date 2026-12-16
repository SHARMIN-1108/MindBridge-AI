package com.example.mindbridge.ui.companion

import com.example.mindbridge.data.network.model.CaregiverAppointmentItem
import com.example.mindbridge.ui.reminders.ReminderItem
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class UnifiedAppointment(
    val id: String,
    val title: String,
    val dateStr: String,
    val timeStr: String,
    val displayWhen: String,
    val isCompleted: Boolean
)

/**
 * Date-aware appointment retrieval and relative-date resolver using actual MindBridge app data.
 */
object CompanionAppointmentHelper {

    private val appointmentKeywords = listOf(
        "appointment", "doctor", "clinic", "hospital", "checkup", "therapy", "dentist", "physician", "visit"
    )

    fun isAppointmentTitle(title: String): Boolean {
        val lower = title.lowercase(Locale.ROOT)
        return appointmentKeywords.any { lower.contains(it) }
    }

    fun collectUpcomingAppointments(
        appointments: List<CaregiverAppointmentItem>,
        reminders: List<ReminderItem>
    ): List<UnifiedAppointment> {
        val result = mutableListOf<UnifiedAppointment>()
        val seenKeys = mutableSetOf<String>()

        appointments.filter { !it.isCompleted }.forEach { a ->
            val d = a.appointmentDate?.trim().orEmpty()
            val t = a.appointmentTime?.trim().orEmpty()
            val fallbackWhen = a.timeOrDate?.trim().orEmpty()
            val display = listOfNotNull(
                d.takeIf { it.isNotBlank() },
                t.takeIf { it.isNotBlank() }
            ).joinToString(" at ").ifBlank { fallbackWhen.ifBlank { "Scheduled" } }
            val key = "${a.title.trim().lowercase(Locale.ROOT)}|$d|$t"
            if (seenKeys.add(key)) {
                result.add(
                    UnifiedAppointment(
                        id = a.id,
                        title = a.title,
                        dateStr = d,
                        timeStr = t,
                        displayWhen = display,
                        isCompleted = a.isCompleted
                    )
                )
            }
        }

        reminders.filter { !it.isCompleted && isAppointmentTitle(it.title) }.forEach { r ->
            val d = if (r.isToday) "Today" else ""
            val t = r.timeOrDate.trim()
            val alreadyFromAppts = result.any { existing ->
                existing.id == r.id || (
                    existing.title.equals(r.title, ignoreCase = true) &&
                        (existing.timeStr.isBlank() || t.contains(existing.timeStr, ignoreCase = true))
                    )
            }
            if (!alreadyFromAppts) {
                result.add(
                    UnifiedAppointment(
                        id = r.id,
                        title = r.title,
                        dateStr = d,
                        timeStr = t,
                        displayWhen = t,
                        isCompleted = r.isCompleted
                    )
                )
            }
        }
        return result
    }

    fun filterForPeriod(
        items: List<UnifiedAppointment>,
        query: String,
        todayMillis: Long = System.currentTimeMillis()
    ): List<UnifiedAppointment> {
        val lower = query.lowercase(Locale.ROOT)
        val todayIso = formatIsoDate(todayMillis)
        val tomorrowIso = formatIsoDate(addDays(todayMillis, 1))
        val weekEndIso = formatIsoDate(addDays(todayMillis, 6))

        // Exclude past dated appointments unless user specifically asks about past/missed
        val nonPast = items.filter { item ->
            !item.dateStr.matches(Regex("""\d{4}-\d{2}-\d{2}""")) || item.dateStr >= todayIso
        }

        return when {
            lower.contains("today") || lower.contains("innaikku") || query.contains("இன்று") -> {
                nonPast.filter {
                    it.dateStr.equals("Today", true) ||
                        it.dateStr == todayIso ||
                        it.displayWhen.contains("today", true)
                }
            }
            lower.contains("tomorrow") || lower.contains("naalaikku") || lower.contains("nalaikku") || query.contains("நாளை") -> {
                nonPast.filter {
                    it.dateStr.equals("Tomorrow", true) ||
                        it.dateStr == tomorrowIso ||
                        it.displayWhen.contains("tomorrow", true)
                }
            }
            lower.contains("this week") || lower.contains("indha vaaram") || query.contains("இந்த வாரம்") -> {
                nonPast.filter { item ->
                    item.dateStr.equals("Today", true) ||
                        item.dateStr.equals("Tomorrow", true) ||
                        (item.dateStr.matches(Regex("""\d{4}-\d{2}-\d{2}""")) && item.dateStr >= todayIso && item.dateStr <= weekEndIso) ||
                        item.displayWhen.contains("today", true) ||
                        item.displayWhen.contains("tomorrow", true)
                }
            }
            else -> nonPast
        }
    }

    fun resolveWeekdayDate(weekdayText: String, todayMillis: Long = System.currentTimeMillis()): String? {
        val lower = weekdayText.lowercase(Locale.ROOT)
        val targetDay = when {
            lower.contains("monday") -> Calendar.MONDAY
            lower.contains("tuesday") -> Calendar.TUESDAY
            lower.contains("wednesday") -> Calendar.WEDNESDAY
            lower.contains("thursday") -> Calendar.THURSDAY
            lower.contains("friday") -> Calendar.FRIDAY
            lower.contains("saturday") -> Calendar.SATURDAY
            lower.contains("sunday") -> Calendar.SUNDAY
            else -> return null
        }
        val cal = Calendar.getInstance().apply { timeInMillis = todayMillis }
        val currentDay = cal.get(Calendar.DAY_OF_WEEK)
        var daysUntil = (targetDay - currentDay + 7) % 7
        if (daysUntil == 0) {
            daysUntil = 7
        }
        cal.add(Calendar.DAY_OF_YEAR, daysUntil)
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }

    private fun addDays(millis: Long, days: Int): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = millis
            add(Calendar.DAY_OF_YEAR, days)
        }
        return cal.timeInMillis
    }

    fun formatIsoDate(millis: Long): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(millis))
    }
}
