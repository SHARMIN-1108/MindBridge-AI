package com.example.mindbridge.data.local

import android.util.Log
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.InputData
import com.google.ai.edge.litertlm.ResponseCallback
import com.google.ai.edge.litertlm.SamplerConfig
import com.google.ai.edge.litertlm.Session
import com.google.ai.edge.litertlm.SessionConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

/**
 * Manages the on-device LiteRT-LM Engine and Session lifecycle on a dedicated
 * single-threaded background dispatcher to keep the UI responsive and thread-safe.
 *
 * Uses Engine.createSession() with explicit Qwen2.5 ChatML formatting,
 * request-ID isolation against stale callbacks, sentence-boundary length control,
 * and repetition-loop protection.
 */
class OnDeviceLlmService {

    class RepetitionLoopException : RuntimeException("Model entered a repetitive output loop")

    data class InferenceMetrics(
        val engineInitMs: Long,
        val sessionCreateMs: Long,
        val ttftMs: Long,
        val decodeMs: Long,
        val totalMs: Long,
        val promptChars: Int,
        val outputChunks: Int,
        val outputChars: Int,
        val chunksPerSec: Double
    )

    companion object {
        private const val TAG = "OnDeviceLlmService"
        const val DEFAULT_MAX_CHARS = 750
        const val STORY_MAX_CHARS = 1400
        const val DEFAULT_MAX_CHUNKS = 240
        const val STORY_MAX_CHUNKS = 380

        fun buildChatMlPrompt(systemInstruction: String, userMessage: String): String =
            "<|im_start|>system\n$systemInstruction<|im_end|>\n" +
                "<|im_start|>user\n$userMessage<|im_end|>\n" +
                "<|im_start|>assistant\n"

        /**
         * Detects consecutive 3x repetition of any >=16-char phrase at the tail of generated text.
         */
        fun hasRepetitionLoop(text: String): Boolean {
            val trimmed = text.trim()
            if (trimmed.length < 48) return false
            val maxPatternLen = minOf(80, trimmed.length / 3)
            for (len in 16..maxPatternLen) {
                val tail = trimmed.substring(trimmed.length - len)
                val window = trimmed.substring(maxOf(0, trimmed.length - (len * 3 + 6)))
                var count = 0
                var idx = 0
                while (true) {
                    val found = window.indexOf(tail, idx)
                    if (found < 0) break
                    count++
                    idx = found + tail.length
                }
                if (count >= 3) return true
            }
            return false
        }
    }

    private val llmDispatcher = Executors.newSingleThreadExecutor { r ->
        Thread(r, "MindBridge-LiteRT-LM").apply { isDaemon = true }
    }.asCoroutineDispatcher()

    private var engine: Engine? = null
    @Volatile
    private var activeSession: Session? = null
    private var loadedModelPath: String? = null
    private val activeRequestId = AtomicLong(0L)
    @Volatile
    var lastEngineInitMs: Long = 0L
        private set
    @Volatile
    var lastInferenceMetrics: InferenceMetrics? = null
        private set

    suspend fun ensureInitialized(
        modelPath: String,
        systemInstruction: String
    ): Result<Unit> = withContext(llmDispatcher) {
        try {
            val modelFile = File(modelPath)
            if (!modelFile.exists() || modelFile.length() == 0L) {
                return@withContext Result.failure(IllegalStateException("Model file not found"))
            }

            if (engine != null && loadedModelPath == modelPath) {
                return@withContext Result.success(Unit)
            }

            releaseInternal()

            val startMs = System.currentTimeMillis()
            val config = EngineConfig(
                modelPath = modelPath,
                backend = Backend.CPU()
            )
            val newEngine = Engine(config)
            newEngine.initialize()
            val initMs = System.currentTimeMillis() - startMs
            lastEngineInitMs = initMs
            Log.i(TAG, "LiteRT-LM Engine initialized in $initMs ms (size=${modelFile.length()} bytes)")

            engine = newEngine
            loadedModelPath = modelPath
            Result.success(Unit)
        } catch (t: Throwable) {
            Log.e(TAG, "LiteRT-LM Engine initialization failed: ${t.javaClass.simpleName}: ${t.message}", t)
            releaseInternal()
            Result.failure(t)
        }
    }

    fun generateResponseStream(
        modelPath: String,
        systemInstruction: String,
        userMessage: String,
        maxChars: Int = DEFAULT_MAX_CHARS,
        maxChunks: Int = if (maxChars >= STORY_MAX_CHARS) STORY_MAX_CHUNKS else DEFAULT_MAX_CHUNKS
    ): Flow<String> = callbackFlow {
        val myRequestId = activeRequestId.incrementAndGet()
        val initResult = ensureInitialized(modelPath, systemInstruction)
        if (initResult.isFailure) {
            close(initResult.exceptionOrNull() ?: IllegalStateException("Failed to initialize on-device AI"))
            return@callbackFlow
        }

        if (activeRequestId.get() != myRequestId) {
            close()
            return@callbackFlow
        }

        val currentEngine = engine
        if (currentEngine == null) {
            close(IllegalStateException("Engine not initialized"))
            return@callbackFlow
        }

        val requestStartMs = System.currentTimeMillis()
        runCatching { activeSession?.cancelProcess() }
        runCatching { activeSession?.close() }
        val sessionStartMs = System.currentTimeMillis()
        val session = currentEngine.createSession(
            SessionConfig(
                samplerConfig = SamplerConfig(
                    topK = 24,
                    topP = 0.85,
                    temperature = 0.55
                )
            )
        )
        val sessionCreateMs = System.currentTimeMillis() - sessionStartMs
        activeSession = session

        val finished = AtomicBoolean(false)
        val accumulated = StringBuilder()
        var chunkCount = 0
        var firstTokenMs: Long? = null
        val chatMlPrompt = buildChatMlPrompt(systemInstruction, userMessage)

        fun recordMetrics(reason: String) {
            val nowMs = System.currentTimeMillis()
            val totalMs = (nowMs - requestStartMs).coerceAtLeast(1L)
            val ttftMs = ((firstTokenMs ?: nowMs) - sessionStartMs).coerceAtLeast(0L)
            val decodeMs = if (firstTokenMs != null) (nowMs - firstTokenMs!!).coerceAtLeast(1L) else 0L
            val chunksPerSec = if (decodeMs > 0L) (chunkCount * 1000.0) / decodeMs.toDouble() else 0.0
            val metrics = InferenceMetrics(
                engineInitMs = lastEngineInitMs,
                sessionCreateMs = sessionCreateMs,
                ttftMs = ttftMs,
                decodeMs = decodeMs,
                totalMs = totalMs,
                promptChars = chatMlPrompt.length,
                outputChunks = chunkCount,
                outputChars = accumulated.length,
                chunksPerSec = chunksPerSec
            )
            lastInferenceMetrics = metrics
            Log.i(
                TAG,
                "PERF($reason) reqId=$myRequestId engineInitMs=${metrics.engineInitMs} " +
                    "sessionCreateMs=${metrics.sessionCreateMs} ttftMs=${metrics.ttftMs} " +
                    "decodeMs=${metrics.decodeMs} totalMs=${metrics.totalMs} " +
                    "promptChars=${metrics.promptChars} chunks=$chunkCount outChars=${accumulated.length} " +
                    "chunksPerSec=${"%.2f".format(chunksPerSec)}"
            )
        }

        Log.i(
            TAG,
            "generateContentStream start reqId=$myRequestId sessionCreateMs=$sessionCreateMs sysChars=${systemInstruction.length} " +
                "userChars=${userMessage.length} promptChars=${chatMlPrompt.length} maxChars=$maxChars maxChunks=$maxChunks"
        )

        session.generateContentStream(
            listOf(InputData.Text(chatMlPrompt)),
            object : ResponseCallback {
                override fun onNext(response: String) {
                    if (finished.get() || activeRequestId.get() != myRequestId) return
                    if (firstTokenMs == null) {
                        firstTokenMs = System.currentTimeMillis()
                    }
                    chunkCount++
                    accumulated.append(response)
                    val currentText = accumulated.toString()

                    // Check repetition periodically (every 8 chunks) to avoid per-token substring overhead on CPU
                    if (chunkCount % 8 == 0 && hasRepetitionLoop(currentText)) {
                        if (finished.compareAndSet(false, true)) {
                            recordMetrics("repetition_loop")
                            runCatching { session.cancelProcess() }
                            close(RepetitionLoopException())
                        }
                        return
                    }

                    trySend(response)

                    val trimmedEnd = response.trimEnd()
                    val atSentenceEnd = trimmedEnd.endsWith(".") || trimmedEnd.endsWith("!") || trimmedEnd.endsWith("?")
                    val hitSoftLimit = (currentText.length >= maxChars || chunkCount >= maxChunks) && atSentenceEnd
                    val hitHardTokenSafety = chunkCount >= maxChunks + 60
                    if (hitSoftLimit || hitHardTokenSafety) {
                        if (finished.compareAndSet(false, true)) {
                            recordMetrics(if (hitHardTokenSafety) "hard_limit" else "soft_limit")
                            runCatching { session.cancelProcess() }
                            close()
                        }
                    }
                }

                override fun onDone() {
                    if (finished.compareAndSet(false, true)) {
                        recordMetrics("done")
                        close()
                    }
                }

                override fun onError(throwable: Throwable) {
                    Log.e(
                        TAG,
                        "generateContentStream onError reqId=$myRequestId chunks=$chunkCount err=${throwable.javaClass.simpleName}: ${throwable.message}",
                        throwable
                    )
                    if (activeRequestId.get() != myRequestId) {
                        if (finished.compareAndSet(false, true)) {
                            close()
                        }
                        return
                    }
                    if (finished.compareAndSet(false, true)) {
                        close(throwable)
                    }
                }
            }
        )

        awaitClose {
            finished.set(true)
            runCatching { session.cancelProcess() }
            runCatching { session.close() }
            if (activeSession === session) {
                activeSession = null
            }
        }
    }.flowOn(llmDispatcher)

    suspend fun resetConversation(@Suppress("UNUSED_PARAMETER") systemInstruction: String) = withContext(llmDispatcher) {
        activeRequestId.incrementAndGet()
        runCatching { activeSession?.cancelProcess() }
        runCatching { activeSession?.close() }
        activeSession = null
    }

    fun cancelGeneration() {
        activeRequestId.incrementAndGet()
        CoroutineScope(llmDispatcher).launch {
            runCatching { activeSession?.cancelProcess() }
        }
    }

    suspend fun release() = withContext(llmDispatcher) {
        releaseInternal()
    }

    private fun releaseInternal() {
        activeRequestId.incrementAndGet()
        runCatching { activeSession?.cancelProcess() }
        runCatching { activeSession?.close() }
        runCatching { engine?.close() }
        activeSession = null
        engine = null
        loadedModelPath = null
    }
}
