package com.example.mindbridge.utils

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Shared helpers for time-of-day greetings and formatted display dates.
 */
object GreetingUtils {

    fun getTimeBasedGreeting(calendar: Calendar = Calendar.getInstance()): String {
        val hour = calendar.get(Calendar.HOUR_OF_DAY)
        return when (hour) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            in 17..20 -> "Good evening"
            else -> "Good night"
        }
    }

    fun formatFullDate(date: Date = Date()): String {
        return SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault()).format(date)
    }

    fun formatShortDate(date: Date = Date()): String {
        return SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(date)
    }
}
