package com.example.mindbridge.utils

import android.content.Context
import android.media.AudioAttributes
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.util.Log

/**
 * Manages alarm audio playback when scheduled task alarms fire.
 * Rings loudly with alarm audio attributes and stops cleanly when task is completed or dismissed.
 */
object AlarmSoundPlayer {

    private const val TAG = "AlarmSoundPlayer"
    private var ringtone: Ringtone? = null

    @Synchronized
    fun play(context: Context) {
        try {
            stop()
            val alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)

            ringtone = RingtoneManager.getRingtone(context.applicationContext, alarmUri)?.apply {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    isLooping = true
                }
                audioAttributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                play()
            }
            Log.i(TAG, "Alarm sound started")
        } catch (e: Exception) {
            Log.w(TAG, "Failed to play alarm ringtone: ${e.message}")
        }
    }

    @Synchronized
    fun stop() {
        try {
            ringtone?.let {
                if (it.isPlaying) {
                    it.stop()
                    Log.i(TAG, "Alarm sound stopped")
                }
            }
            ringtone = null
        } catch (e: Exception) {
            Log.w(TAG, "Failed to stop alarm ringtone: ${e.message}")
        }
    }
}
