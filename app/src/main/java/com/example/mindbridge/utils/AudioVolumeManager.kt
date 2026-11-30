package com.example.mindbridge.utils

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Handler
import android.os.Looper
import android.util.Log

/**
 * Utility to dynamically adjust device media volume based on Sound & Voice preferences.
 */
object AudioVolumeManager {
    fun applySoundPreference(context: Context, preference: String) {
        try {
            val audioManager = context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            val stream = AudioManager.STREAM_MUSIC
            val maxVolume = audioManager.getStreamMaxVolume(stream)

            val (targetVol, toneVol) = when {
                preference.contains("gentle", ignoreCase = true) -> {
                    Pair(maxOf(1, (maxVolume * 0.35f).toInt()), 35)
                }
                preference.contains("high", ignoreCase = true) -> {
                    Pair(maxOf(1, (maxVolume * 0.95f).toInt()), 95)
                }
                preference.contains("off", ignoreCase = true) -> {
                    Pair(0, 0)
                }
                else -> {
                    Pair(maxOf(1, (maxVolume * 0.5f).toInt()), 50)
                }
            }

            // Set system music/media volume and show the Android volume indicator
            try {
                audioManager.setStreamVolume(
                    stream,
                    targetVol,
                    AudioManager.FLAG_SHOW_UI
                )
            } catch (se: SecurityException) {
                Log.w("AudioVolumeManager", "setStreamVolume security exception: ${se.message}")
            }

            // Play sample feedback tone at the chosen volume level so user physically hears the difference
            if (toneVol > 0) {
                Handler(Looper.getMainLooper()).postDelayed({
                    try {
                        val toneGen = ToneGenerator(AudioManager.STREAM_MUSIC, toneVol)
                        toneGen.startTone(ToneGenerator.TONE_PROP_BEEP, 250)
                        Handler(Looper.getMainLooper()).postDelayed({
                            try { toneGen.release() } catch (_: Throwable) {}
                        }, 350)
                    } catch (_: Throwable) {}
                }, 100)
            }
        } catch (e: Throwable) {
            Log.e("AudioVolumeManager", "applySoundPreference failed", e)
        }
    }
}
