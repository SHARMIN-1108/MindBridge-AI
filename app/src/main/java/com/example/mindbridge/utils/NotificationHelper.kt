package com.example.mindbridge.utils

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.mindbridge.MainActivity

/**
 * Notification channels and notification builder helper for MindBridge AI.
 * Creates distinct priority channels:
 * - Reminders & Routines (High importance, sound, vibration)
 * - Daily Check-Ins (Standard importance, gentle sound)
 * - Family Updates & Memories (Standard importance)
 * - Emergency Alerts (Maximum priority, alarm sound, persistent vibration)
 */
object NotificationHelper {

    const val CHANNEL_REMINDERS = "mindbridge_channel_reminders"
    const val CHANNEL_CHECKINS = "mindbridge_channel_checkins"
    const val CHANNEL_FAMILY = "mindbridge_channel_family"
    const val CHANNEL_EMERGENCY = "mindbridge_channel_emergency"

    // Backward-compatibility alias for RoutineAlarmReceiver
    const val CHANNEL_ID = CHANNEL_REMINDERS

    const val EXTRA_TARGET_SCREEN = "extra_target_screen"
    const val EXTRA_REFERENCE_ID = "extra_reference_id"
    const val EXTRA_REFERENCE_TYPE = "extra_reference_type"
    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val defaultSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val alarmSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)

            val soundAttributes = AudioAttributes.Builder()
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .build()

            val emergencySoundAttributes = AudioAttributes.Builder()
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .setUsage(AudioAttributes.USAGE_ALARM)
                .build()

            // 1. Reminders & Routines (Alarm-style)
            val remindersChannel = NotificationChannel(
                CHANNEL_REMINDERS,
                "Reminders & Alarms",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alarm-style repeating alerts for daily routines, medication doses, and appointments"
                enableLights(true)
                lightColor = Color.GREEN
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 800, 300, 800, 300, 800)
                setSound(alarmSoundUri ?: defaultSoundUri, emergencySoundAttributes)
            }

            // 2. Daily Check-Ins
            val checkinsChannel = NotificationChannel(
                CHANNEL_CHECKINS,
                "Daily Check-Ins",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Gentle prompts for mood and daily wellbeing check-ins"
                enableLights(true)
                lightColor = Color.BLUE
                enableVibration(true)
            }

            // 3. Family Updates & Memories
            val familyChannel = NotificationChannel(
                CHANNEL_FAMILY,
                "Family & Memories",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Updates when photos, voice memories, or family moments are shared"
                enableLights(true)
                lightColor = Color.MAGENTA
            }

            // 4. Emergency Alerts
            val emergencyChannel = NotificationChannel(
                CHANNEL_EMERGENCY,
                "Emergency Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Urgent alerts for emergency assistance and safety"
                enableLights(true)
                lightColor = Color.RED
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 500, 200, 500, 200, 500)
                setSound(alarmSoundUri, emergencySoundAttributes)
            }

            notificationManager.createNotificationChannels(
                listOf(remindersChannel, checkinsChannel, familyChannel, emergencyChannel)
            )
        }
    }

    // Alias for legacy call
    fun createChannel(context: Context) {
        createChannels(context)
    }

    /**
     * Resolves the appropriate channel ID based on notification type string.
     */
    fun getChannelForType(type: String?): String {
        return when (type?.uppercase()?.trim()) {
            "ROUTINE_REMINDER", "MEDICATION_REMINDER", "APPOINTMENT_REMINDER",
            "MISSED_MEDICATION", "OVERDUE_TASK", "APPOINTMENT_CHANGE",
            "CAREGIVER_ACTIVITY", "PROGRESS_UPDATE" -> CHANNEL_REMINDERS

            "DAILY_CHECKIN" -> CHANNEL_CHECKINS

            "FAMILY_PHOTO", "MEMORY_ADDED", "VOICE_MEMORY", "FAMILY_UPDATE" -> CHANNEL_FAMILY

            "EMERGENCY" -> CHANNEL_EMERGENCY

            else -> CHANNEL_REMINDERS
        }
    }

    /**
     * Resolves target screen name based on notification type string.
     */
    fun getTargetScreenForType(type: String?): String {
        return when (type?.uppercase()?.trim()) {
            "ROUTINE_REMINDER", "OVERDUE_TASK", "CAREGIVER_ACTIVITY" -> "SCHEDULE"
            "MEDICATION_REMINDER", "APPOINTMENT_REMINDER", "MISSED_MEDICATION", "APPOINTMENT_CHANGE" -> "REMINDERS"
            "DAILY_CHECKIN" -> "DAILY_CHECK_IN"
            "FAMILY_PHOTO" -> "ALBUM"
            "MEMORY_ADDED", "VOICE_MEMORY" -> "MEMORY"
            "FAMILY_UPDATE" -> "FAMILY_UPDATES"
            "CAREGIVER_REQUEST", "CAREGIVER_REQUEST_STATUS" -> "FAMILY_CONNECTION"
            "EMERGENCY" -> "SUPPORT"
            "PROGRESS_UPDATE" -> "PROGRESS"
            "SECURITY_ALERT" -> "PRIVACY"
            "SYSTEM_UPDATE" -> "MY_PROFILE"
            else -> "NOTIFICATIONS"
        }
    }

    /**
     * Builds and posts a notification to the system notification bar.
     */
    fun showNotification(
        context: Context,
        notificationId: Int,
        title: String,
        message: String,
        type: String? = null,
        referenceId: Int? = null,
        referenceType: String? = null
    ) {
        val channelId = getChannelForType(type)
        val targetScreen = getTargetScreenForType(type)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_TARGET_SCREEN, targetScreen)
            putExtra(EXTRA_NOTIFICATION_ID, notificationId)
            if (referenceId != null) putExtra(EXTRA_REFERENCE_ID, referenceId)
            if (referenceType != null) putExtra(EXTRA_REFERENCE_TYPE, referenceType)
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val isUrgent = channelId == CHANNEL_EMERGENCY || channelId == CHANNEL_REMINDERS

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(if (isUrgent) NotificationCompat.PRIORITY_MAX else NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)

        if (channelId == CHANNEL_EMERGENCY || channelId == CHANNEL_REMINDERS) {
            builder.setCategory(NotificationCompat.CATEGORY_ALARM)
            builder.setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            builder.setFullScreenIntent(pendingIntent, true)

            // Add direct action buttons: "✓ Mark Complete" and "Dismiss"
            val taskIdStr = (referenceId ?: notificationId).toString()
            val taskTypeStr = referenceType ?: type ?: "routine"

            val completeIntent = Intent(context, com.example.mindbridge.receiver.TaskActionReceiver::class.java).apply {
                action = com.example.mindbridge.receiver.TaskActionReceiver.ACTION_COMPLETE_TASK
                putExtra(com.example.mindbridge.receiver.TaskActionReceiver.EXTRA_TASK_ID, taskIdStr)
                putExtra(com.example.mindbridge.receiver.TaskActionReceiver.EXTRA_TASK_TYPE, taskTypeStr)
                putExtra(com.example.mindbridge.receiver.TaskActionReceiver.EXTRA_NOTIFICATION_ID, notificationId)
            }
            val completePendingIntent = PendingIntent.getBroadcast(
                context,
                notificationId * 3 + 1,
                completeIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(android.R.drawable.checkbox_on_background, "✓ Mark Complete", completePendingIntent)

            val dismissIntent = Intent(context, com.example.mindbridge.receiver.TaskActionReceiver::class.java).apply {
                action = com.example.mindbridge.receiver.TaskActionReceiver.ACTION_DISMISS_ALARM
                putExtra(com.example.mindbridge.receiver.TaskActionReceiver.EXTRA_NOTIFICATION_ID, notificationId)
            }
            val dismissPendingIntent = PendingIntent.getBroadcast(
                context,
                notificationId * 3 + 2,
                dismissIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(android.R.drawable.ic_menu_close_clear_cancel, "Dismiss", dismissPendingIntent)
        }

        try {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
        } catch (_: SecurityException) {
            // POST_NOTIFICATIONS permission not granted yet
        } catch (_: Throwable) {}
    }

    /**
     * Dedicated alarm notification triggered by exact AlarmManager wake-up.
     */
    fun showAlarmNotification(
        context: Context,
        taskId: String,
        taskType: String,
        title: String,
        message: String
    ) {
        val notifId = "$taskType:$taskId".hashCode()
        showNotification(
            context = context,
            notificationId = notifId,
            title = title,
            message = message,
            type = when (taskType.lowercase().trim()) {
                "medication" -> "MEDICATION_REMINDER"
                "appointment" -> "APPOINTMENT_REMINDER"
                "reminder" -> "ROUTINE_REMINDER"
                else -> "ROUTINE_REMINDER"
            },
            referenceId = taskId.toIntOrNull(),
            referenceType = taskType
        )
    }
}
