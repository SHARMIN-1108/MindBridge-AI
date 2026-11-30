package com.example.mindbridge.utils

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.util.Log
import java.io.File

/**
 * Helper to record real microphone audio using MediaRecorder and playback using MediaPlayer.
 */
class AudioRecorderHelper(private val context: Context) {
    private var mediaRecorder: MediaRecorder? = null
    private var mediaPlayer: MediaPlayer? = null
    private var outputFile: File? = null

    fun startRecording(): Boolean {
        try {
            outputFile = File(context.cacheDir, "voice_memo_${System.currentTimeMillis()}.m4a")

            mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setOutputFile(outputFile!!.absolutePath)
                prepare()
                start()
            }
            return true
        } catch (e: Throwable) {
            Log.e("AudioRecorderHelper", "Start recording failed", e)
            return false
        }
    }

    fun stopRecording(): String? {
        try {
            mediaRecorder?.apply {
                stop()
                release()
            }
            mediaRecorder = null
            return outputFile?.absolutePath
        } catch (e: Throwable) {
            Log.e("AudioRecorderHelper", "Stop recording failed", e)
            return null
        }
    }

    fun playAudio(filePath: String, onCompletion: () -> Unit = {}) {
        try {
            stopPlayback()
            val soundPref = com.example.mindbridge.data.local.MindBridgePrefs.getSoundPreference()
            if (soundPref.contains("off", ignoreCase = true)) {
                onCompletion()
                return
            }
            val volume = when {
                soundPref.contains("gentle", ignoreCase = true) -> 0.35f
                soundPref.contains("high", ignoreCase = true) -> 1.0f
                else -> 0.5f
            }
            mediaPlayer = MediaPlayer().apply {
                setDataSource(filePath)
                prepare()
                setVolume(volume, volume)
                start()
                setOnCompletionListener {
                    onCompletion()
                    release()
                    mediaPlayer = null
                }
            }
        } catch (e: Throwable) {
            Log.e("AudioRecorderHelper", "Play audio failed", e)
        }
    }

    fun stopPlayback() {
        try {
            mediaPlayer?.apply {
                if (isPlaying) stop()
                release()
            }
            mediaPlayer = null
        } catch (_: Throwable) {}
    }
}
