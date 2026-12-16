package com.example.mindbridge

import android.os.Debug
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.mindbridge.data.local.CompanionMemoryStore
import com.example.mindbridge.data.local.CompanionUserPreferences
import com.example.mindbridge.data.local.LocalModelManager
import com.example.mindbridge.data.local.ModelStatus
import com.example.mindbridge.data.local.OnDeviceLlmService
import com.example.mindbridge.data.network.model.CaregiverAppointmentItem
import com.example.mindbridge.ui.companion.ChatMessage
import com.example.mindbridge.ui.companion.CompanionContextData
import com.example.mindbridge.ui.companion.CompanionContextFormatter
import com.example.mindbridge.ui.companion.CompanionResponseEngine
import com.example.mindbridge.ui.schedule.RoutineItem
import com.example.mindbridge.ui.schedule.RoutinePeriod
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.LocalDate
import java.util.Locale
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

@RunWith(AndroidJUnit4::class)
class OnDeviceQwenValidationAndroidTest {

    companion object {
        private const val TAG = "QwenDeviceValidation"
    }

    private fun appendReport(reportFile: File, line: String) {
        Log.i(TAG, line)
        reportFile.appendText("$line\n")
    }

    private fun logMem(reportFile: File, label: String) {
        val memInfo = Debug.MemoryInfo()
        Debug.getMemoryInfo(memInfo)
        appendReport(
            reportFile,
            String.format(
                Locale.US,
                "MEM[%s]: totalPss=%.1f MB, nativePss=%.1f MB, dalvikPss=%.1f MB",
                label,
                memInfo.totalPss / 1024.0,
                memInfo.nativePss / 1024.0,
                memInfo.dalvikPss / 1024.0
            )
        )
    }

    private suspend fun runPrompt(
        reportFile: File,
        service: OnDeviceLlmService,
        modelPath: String,
        systemInstruction: String,
        prompt: String,
        maxChars: Int = OnDeviceLlmService.DEFAULT_MAX_CHARS
    ): String {
        val startMs = System.currentTimeMillis()
        var firstTokenMs = -1L
        var chunkCount = 0
        val sb = StringBuilder()
        var loopDetected = false

        try {
            service.generateResponseStream(modelPath, systemInstruction, prompt, maxChars).collect { chunk ->
                if (firstTokenMs < 0) {
                    firstTokenMs = System.currentTimeMillis() - startMs
                }
                chunkCount++
                sb.append(chunk)
            }
        } catch (_: OnDeviceLlmService.RepetitionLoopException) {
            loopDetected = true
        }

        val totalMs = System.currentTimeMillis() - startMs
        val response = sb.toString().trim()
        val charsPerSec = if (totalMs > 0) (response.length * 1000.0) / totalMs else 0.0
        appendReport(
            reportFile,
            String.format(
                Locale.US,
                "QWEN_PROMPT='%s' | firstToken=%d ms | total=%d ms | chunks=%d | len=%d chars (%.1f chars/s) | loopGuarded=%s | RESPONSE='%s'",
                prompt,
                firstTokenMs,
                totalMs,
                chunkCount,
                response.length,
                charsPerSec,
                loopDetected,
                response.replace("\n", " ")
            )
        )
        assertTrue("Expected non-empty response or loop guard for '$prompt'", response.isNotBlank() || loopDetected)
        return response
    }

    @Test
    fun benchmarkPhase4CCompactLatency() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val reportFile = File(context.filesDir, "qwen_phase4c_latency.txt")
        reportFile.writeText("=== MindBridge Phase 4C Latency Benchmark ===\n")
        logMem(reportFile, "before_model_load")

        LocalModelManager.refreshState(context)
        val modelFile = LocalModelManager.getModelFile(context)
        assertTrue(LocalModelManager.isModelReady(context))

        val ctx = CompanionContextData(patientName = "TestPatient", caregiverName = "CaregiverOne")
        val fullSys = CompanionContextFormatter.buildSystemInstruction(ctx = ctx, compactMode = false)
        val compactSys = CompanionContextFormatter.buildSystemInstruction(ctx = ctx, compactMode = true)
        appendReport(reportFile, "PROMPT_LENS: full=${fullSys.length} chars, compact=${compactSys.length} chars")

        val benchPrompts = listOf(
            "Hello, how are you?",
            "Explain Alzheimer's disease in simple language.",
            "Give me one simple breathing tip.",
            "What are three calming indoor hobbies?",
            "Say good morning in one sentence."
        )

        val service = OnDeviceLlmService()
        try {
            val coldStart = System.currentTimeMillis()
            service.ensureInitialized(modelFile.absolutePath, "")
            val coldMs = System.currentTimeMillis() - coldStart
            val warmStart = System.currentTimeMillis()
            service.ensureInitialized(modelFile.absolutePath, "")
            val warmMs = System.currentTimeMillis() - warmStart
            appendReport(reportFile, "ENGINE_INIT: coldMs=$coldMs, prewarmedRepeatMs=$warmMs")
            logMem(reportFile, "after_model_load")

            val fullFirstTokens = mutableListOf<Long>()
            for (p in benchPrompts) {
                val start = System.currentTimeMillis()
                var ft = -1L
                service.generateResponseStream(modelFile.absolutePath, fullSys, p).collect {
                    if (ft < 0) ft = System.currentTimeMillis() - start
                }
                val tot = System.currentTimeMillis() - start
                fullFirstTokens.add(ft)
                appendReport(reportFile, "FULL | prompt='$p' | firstTokenMs=$ft | totalMs=$tot")
            }

            val compactFirstTokens = mutableListOf<Long>()
            for (p in benchPrompts) {
                val start = System.currentTimeMillis()
                var ft = -1L
                service.generateResponseStream(modelFile.absolutePath, compactSys, p).collect {
                    if (ft < 0) ft = System.currentTimeMillis() - start
                }
                val tot = System.currentTimeMillis() - start
                compactFirstTokens.add(ft)
                appendReport(reportFile, "COMPACT | prompt='$p' | firstTokenMs=$ft | totalMs=$tot")
            }

            val fullMed = fullFirstTokens.sorted()[fullFirstTokens.size / 2]
            val compactMed = compactFirstTokens.sorted()[compactFirstTokens.size / 2]
            appendReport(reportFile, "MEDIAN_FIRST_TOKEN: fullMs=$fullMed, compactMs=$compactMed")
            logMem(reportFile, "after_benchmark")
        } finally {
            service.release()
            logMem(reportFile, "after_release")
        }
    }

    @Test
    fun validateFullOnDeviceQwenLifecycleAndPrompts() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val reportFile = File(context.filesDir, "qwen_phase3h_validation.txt")
        reportFile.writeText("=== MindBridge Phase 3H Device Validation ===\n")
        logMem(reportFile, "baseline_before_model")

        LocalModelManager.refreshState(context)
        val modelState = LocalModelManager.state.value
        val modelFile = LocalModelManager.getModelFile(context)
        appendReport(
            reportFile,
            "MODEL_CHECK: status=${modelState.status}, isModelReady=${LocalModelManager.isModelReady(context)}, size=${modelFile.length()}"
        )
        assertEquals(ModelStatus.READY, modelState.status)
        assertTrue(LocalModelManager.isModelReady(context))

        val today = LocalDate.now().toString()
        val ctx = CompanionContextData(
            patientName = "TestPatient",
            caregiverName = "CaregiverOne",
            routines = listOf(
                RoutineItem(id = "101", title = "Morning Walk", time = "8:00 AM", period = RoutinePeriod.MORNING, isCompleted = false),
                RoutineItem(id = "102", title = "Afternoon Hydration", time = "2:00 PM", period = RoutinePeriod.AFTERNOON, isCompleted = false)
            ),
            appointments = listOf(
                CaregiverAppointmentItem(id = "201", title = "Memory Clinic Follow-up", appointmentDate = today, appointmentTime = "4:30 PM", isCompleted = false)
            )
        )
        val systemInstruction = CompanionContextFormatter.buildSystemInstruction(
            ctx = ctx,
            userPrefs = CompanionUserPreferences(memoryEnabled = true)
        )
        appendReport(reportFile, "SYSTEM_PROMPT_LEN: ${systemInstruction.length} chars")

        val service = OnDeviceLlmService()
        try {
            val loadStart = System.currentTimeMillis()
            val initResult = service.ensureInitialized(modelFile.absolutePath, systemInstruction)
            val loadMs = System.currentTimeMillis() - loadStart
            appendReport(reportFile, "MODEL_LOAD: success=${initResult.isSuccess}, loadTimeMs=$loadMs")
            assertTrue(initResult.isSuccess)
            logMem(reportFile, "after_model_load")

            // 10 consecutive prompts (English, story with length cap, Tamil simple, Tanglish simple & story, follow-up)
            runPrompt(reportFile, service, modelFile.absolutePath, systemInstruction, "Hello, how are you?")
            runPrompt(reportFile, service, modelFile.absolutePath, systemInstruction, "Explain Alzheimer's disease in simple language.")
            val story = runPrompt(reportFile, service, modelFile.absolutePath, systemInstruction, "Tell me a short story.", OnDeviceLlmService.STORY_MAX_CHARS)
            assertTrue("Story should stay concise under cap", story.length <= OnDeviceLlmService.STORY_MAX_CHARS + 200)

            // Short Tamil & Tanglish + Tanglish story
            runPrompt(reportFile, service, modelFile.absolutePath, systemInstruction, "வணக்கம்")
            runPrompt(reportFile, service, modelFile.absolutePath, systemInstruction, "நன்றி")
            runPrompt(reportFile, service, modelFile.absolutePath, systemInstruction, "Enakku konjam help pannunga.")
            runPrompt(reportFile, service, modelFile.absolutePath, systemInstruction, "Enakku oru short story sollunga.", OnDeviceLlmService.STORY_MAX_CHARS)

            // Grounded schedule & follow-up
            val todaySchedule = CompanionResponseEngine.generateReply("What do I have to do today?", ctx, 0, 0, 0, 0)
            assertTrue(todaySchedule.shouldPreferLocal)
            appendReport(reportFile, "VERIFIED_LOCAL='What do I have to do today?' | RESPONSE='${todaySchedule.text}'")
            val afternoonSchedule = CompanionResponseEngine.generateReply("Which one of those things is in the afternoon?", ctx, 0, 0, 0, 0)
            assertTrue(afternoonSchedule.shouldPreferLocal)
            appendReport(reportFile, "VERIFIED_LOCAL='Which one of those things is in the afternoon?' | RESPONSE='${afternoonSchedule.text}'")

            // Multi-turn follow-up after reset
            service.resetConversation(systemInstruction)
            val hobbies = runPrompt(reportFile, service, modelFile.absolutePath, systemInstruction, "What are three calming indoor hobbies?")
            val followUpSys = CompanionContextFormatter.buildSystemInstruction(
                ctx = ctx,
                userPrefs = CompanionUserPreferences(memoryEnabled = true),
                recentMessages = listOf(
                    ChatMessage("1", "What are three calming indoor hobbies?", isUser = true),
                    ChatMessage("2", hobbies, isUser = false)
                )
            )
            runPrompt(reportFile, service, modelFile.absolutePath, followUpSys, "Tell me a bit more about the first one.")
            runPrompt(reportFile, service, modelFile.absolutePath, systemInstruction, "Give me one simple breathing tip.")
            logMem(reportFile, "after_10_prompts")

            // Repeated cancel/retry cycles measuring cancel-to-stop latency separately from prefill
            for (cycle in 1..2) {
                var cancelIssuedMs = 0L
                var chunks = 0
                runCatching {
                    service.generateResponseStream(
                        modelFile.absolutePath,
                        systemInstruction,
                        "Write a detailed story about a quiet mountain village."
                    ).take(3).collect {
                        chunks++
                        if (chunks == 2) {
                            cancelIssuedMs = System.currentTimeMillis()
                            service.cancelGeneration()
                        }
                    }
                }
                val cancelToStopMs = if (cancelIssuedMs > 0) System.currentTimeMillis() - cancelIssuedMs else -1L
                appendReport(reportFile, "CANCEL_CYCLE_$cycle: chunks=$chunks, cancelToStopMs=$cancelToStopMs")
            }
            // Retry prompt immediately after cancel
            runPrompt(reportFile, service, modelFile.absolutePath, systemInstruction, "Say good morning in one sentence.")
            logMem(reportFile, "after_cancel_retry")

            // Account isolation
            CompanionMemoryStore.clearMemories("p3h_dev_a")
            CompanionMemoryStore.clearMemories("p3h_dev_b")
            CompanionMemoryStore.saveMemory("Favorite tea is ginger chai", "p3h_dev_a")
            assertEquals(0, CompanionMemoryStore.load("p3h_dev_b").memories.size)
            appendReport(reportFile, "ACCOUNT_ISOLATION: passed")

            // Voice: SpeechRecognizer + real TTS synthesis to file (English + Tamil) + stop()
            val speechAvailable = SpeechRecognizer.isRecognitionAvailable(context)
            var ttsReady = false
            val initLatch = CountDownLatch(1)
            val synthLatch = CountDownLatch(1)
            var synthSuccess = false
            var tts: TextToSpeech? = null
            val ttsOut = File(context.cacheDir, "tts_test_en.wav")
            InstrumentationRegistry.getInstrumentation().runOnMainSync {
                tts = TextToSpeech(context) { status ->
                    ttsReady = (status == TextToSpeech.SUCCESS)
                    initLatch.countDown()
                }
            }
            initLatch.await(5, TimeUnit.SECONDS)
            var enCode = -99
            var taCode = -99
            if (ttsReady) {
                InstrumentationRegistry.getInstrumentation().runOnMainSync {
                    enCode = tts?.setLanguage(Locale.ENGLISH) ?: -99
                    taCode = tts?.isLanguageAvailable(Locale.forLanguageTag("ta-IN")) ?: -99
                    tts?.setLanguage(Locale.ENGLISH)
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {}
                        override fun onDone(utteranceId: String?) {
                            synthSuccess = true
                            synthLatch.countDown()
                        }
                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            synthLatch.countDown()
                        }
                    })
                    tts?.synthesizeToFile("Good morning, take things one step at a time.", null, ttsOut, "p3h_tts")
                }
                synthLatch.await(5, TimeUnit.SECONDS)
                InstrumentationRegistry.getInstrumentation().runOnMainSync {
                    tts?.stop()
                    tts?.shutdown()
                }
            }
            appendReport(
                reportFile,
                "VOICE_CHECK: speechRecognitionAvailable=$speechAvailable, ttsReady=$ttsReady, ttsEn=$enCode, ttsTa=$taCode, ttsSynthesized=$synthSuccess, wavBytes=${ttsOut.length()}"
            )

            // Missing model honest failure
            val failing = OnDeviceLlmService()
            val missing = failing.ensureInitialized("/nonexistent/missing.litertlm", systemInstruction)
            assertTrue(missing.isFailure)
            failing.release()
            appendReport(reportFile, "MISSING_MODEL_TEST: isFailure=${missing.isFailure}")
        } finally {
            service.release()
            logMem(reportFile, "after_release")
        }
    }
}
