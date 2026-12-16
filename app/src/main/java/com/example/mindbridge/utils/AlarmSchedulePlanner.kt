package com.example.mindbridge.utils

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/**
 * Pure, unit-testable alarm scheduling & deduplication planner.
 * Guarantees:
 * - One deterministic requestCode per (taskType, taskId)
 * - One-time ("None") past reminders are NOT rolled to tomorrow
 * - "Daily" advances +1 day if today's time already passed
 * - "Weekly" advances +7 days if today's occurrence already passed
 * - Occurrence dedup key prevents duplicate alerts across refreshes, reboots, and sync polling
 */
object AlarmSchedulePlanner {

    const val REPEAT_INTERVAL_MS: Long = 15L * 60L * 1000L

    fun alarmRequestCode(taskType: String, taskId: String): Int =
        "$taskType:$taskId".hashCode()

    fun repeatRequestCode(taskType: String, taskId: String): Int =
        "repeat:$taskType:$taskId".hashCode()

    fun occurrenceDedupKey(
        taskType: String,
        taskId: String,
        now: Calendar = Calendar.getInstance()
    ): String {
        val dayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = now.timeZone
        }.format(now.time)
        return "${taskType.lowercase(Locale.US)}:$taskId:$dayStr"
    }

    /**
     * Computes the exact next trigger timestamp in epoch millis, or null if no future alarm should be scheduled.
     */
    fun computeNextTriggerMillis(
        timeString: String,
        dateString: String? = null,
        repeatType: String = "None",
        isCompleted: Boolean = false,
        now: Calendar = Calendar.getInstance(),
        timeZone: TimeZone = now.timeZone
    ): Long? {
        if (isCompleted) return null

        val targetCal = ReminderTimeUtils.parseDateTime(timeString, dateString, now, timeZone)
            ?: return null

        val normalizedRepeat = repeatType.trim().lowercase(Locale.US)
        val nowMillis = now.timeInMillis

        if (targetCal.timeInMillis > nowMillis) {
            return targetCal.timeInMillis
        }

        // Scheduled time has already passed relative to `now`
        return when (normalizedRepeat) {
            "daily" -> {
                while (targetCal.timeInMillis <= nowMillis) {
                    targetCal.add(Calendar.DAY_OF_YEAR, 1)
                }
                targetCal.timeInMillis
            }
            "weekly" -> {
                while (targetCal.timeInMillis <= nowMillis) {
                    targetCal.add(Calendar.DAY_OF_YEAR, 7)
                }
                targetCal.timeInMillis
            }
            else -> {
                // One-time reminder ("None") in the past: NEVER roll to tomorrow
                null
            }
        }
    }

    /**
     * Computes the next 15-minute repeat trigger timestamp in epoch millis for an active
     * uncompleted occurrence on `now`'s calendar day, anchored to the original scheduled time
     * so refreshes/acknowledgements never reset the 15-minute cadence.
     * Returns null if completed, not on today's occurrence, not yet past scheduled time, or past midnight.
     */
    fun computeNextRepeatMillis(
        timeString: String,
        dateString: String? = null,
        isCompleted: Boolean = false,
        now: Calendar = Calendar.getInstance(),
        timeZone: TimeZone = now.timeZone
    ): Long? {
        if (isCompleted) return null

        val scheduledCal = ReminderTimeUtils.parseDateTime(timeString, dateString, now, timeZone)
            ?: return null

        val sameDay = scheduledCal.get(Calendar.YEAR) == now.get(Calendar.YEAR) &&
            scheduledCal.get(Calendar.DAY_OF_YEAR) == now.get(Calendar.DAY_OF_YEAR)
        if (!sameDay) return null

        val nowMillis = now.timeInMillis
        if (scheduledCal.timeInMillis > nowMillis) return null

        val elapsed = nowMillis - scheduledCal.timeInMillis
        val slotIndex = (elapsed / REPEAT_INTERVAL_MS) + 1L
        val nextRepeatMillis = scheduledCal.timeInMillis + slotIndex * REPEAT_INTERVAL_MS

        val nextCal = Calendar.getInstance(timeZone).apply { timeInMillis = nextRepeatMillis }
        val stillSameDay = nextCal.get(Calendar.YEAR) == scheduledCal.get(Calendar.YEAR) &&
            nextCal.get(Calendar.DAY_OF_YEAR) == scheduledCal.get(Calendar.DAY_OF_YEAR)
        return if (stillSameDay) nextRepeatMillis else null
    }
}
