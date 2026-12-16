package com.example.mindbridge.data.local

import android.content.Context
import android.util.Log
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel
import java.util.Locale
import kotlin.math.ln
import kotlin.math.sqrt

data class EmotionPrediction(
    val label: String,
    val confidence: Float,
    val supportTip: String? = null
)

sealed class ReachCaregiverResolution {
    data class ReadyToCall(
        val caregiverName: String,
        val phoneNumber: String
    ) : ReachCaregiverResolution()

    data class MissingContact(
        val caregiverName: String,
        val title: String,
        val guidanceMessage: String,
        val canNotifyCaregiver: Boolean
    ) : ReachCaregiverResolution()
}

data class EmotionVocabBundle(
    @SerializedName("labels") val labels: List<String> = emptyList(),
    @SerializedName("maxFeatures") val maxFeatures: Int = 2000,
    @SerializedName("idf") val idf: List<Float> = emptyList(),
    @SerializedName("vocab") val vocab: Map<String, Int> = emptyMap()
)

/**
 * On-device TensorFlow Lite emotion classifier trained on `dair-ai/emotion`.
 * Runs in <5 ms locally on CPU and surfaces gentle mood-support cues without
 * modifying Qwen2.5-1.5B LiteRT-LM inference, reminders, or authentication.
 */
class OnDeviceEmotionTfliteClassifier(private val context: Context) {

    @Volatile
    private var interpreter: Interpreter? = null

    @Volatile
    private var vocabBundle: EmotionVocabBundle? = null

    private val lock = Any()

    fun classify(text: String): EmotionPrediction? {
        if (text.isBlank()) return null
        return try {
            ensureInitialized()
            val bundle = vocabBundle ?: return null
            val tflite = interpreter ?: return null
            if (bundle.labels.isEmpty() || bundle.idf.isEmpty()) return null

            val idfArray = bundle.idf.toFloatArray()
            val featureVector = vectorizeText(text, bundle.vocab, idfArray, bundle.maxFeatures)
            val input = arrayOf(featureVector)
            val output = Array(1) { FloatArray(bundle.labels.size) }

            synchronized(lock) {
                tflite.run(input, output)
            }

            val probs = output[0]
            var bestIdx = 0
            var bestProb = -1f
            for (i in probs.indices) {
                if (probs[i] > bestProb) {
                    bestProb = probs[i]
                    bestIdx = i
                }
            }
            val label = bundle.labels.getOrElse(bestIdx) { "unknown" }
            EmotionPrediction(
                label = label,
                confidence = bestProb.coerceIn(0f, 1f),
                supportTip = supportTipForEmotion(label, bestProb)
            )
        } catch (t: Throwable) {
            Log.w(TAG, "TFLite emotion classification skipped: ${t.message}")
            null
        }
    }

    fun close() {
        synchronized(lock) {
            runCatching { interpreter?.close() }
            interpreter = null
        }
    }

    private fun ensureInitialized() {
        if (interpreter != null && vocabBundle != null) return
        synchronized(lock) {
            if (vocabBundle == null) {
                val json = context.assets.open(VOCAB_ASSET).bufferedReader().use { it.readText() }
                vocabBundle = Gson().fromJson(json, EmotionVocabBundle::class.java)
            }
            if (interpreter == null) {
                val modelBuffer = loadModelBuffer(MODEL_ASSET)
                val options = Interpreter.Options().apply { setNumThreads(2) }
                interpreter = Interpreter(modelBuffer, options)
            }
        }
    }

    private fun loadModelBuffer(assetName: String): ByteBuffer {
        context.assets.openFd(assetName).use { afd ->
            FileInputStream(afd.fileDescriptor).use { fis ->
                return fis.channel.map(
                    FileChannel.MapMode.READ_ONLY,
                    afd.startOffset,
                    afd.declaredLength
                )
            }
        }
    }

    companion object {
        private const val TAG = "EmotionTflite"
        private const val MODEL_ASSET = "mindbridge_emotion.tflite"
        private const val VOCAB_ASSET = "mindbridge_emotion_vocab.json"
        private val TOKEN_REGEX = Regex("[a-z0-9]{2,}")

        /**
         * Matches sklearn TfidfVectorizer(ngram_range=(1,2), sublinear_tf=True, norm='l2',
         * token_pattern=r'(?u)\b[a-z0-9]{2,}\b').
         */
        fun vectorizeText(
            text: String,
            vocab: Map<String, Int>,
            idf: FloatArray,
            maxFeatures: Int
        ): FloatArray {
            val vec = FloatArray(maxFeatures)
            val tokens = TOKEN_REGEX.findAll(text.lowercase(Locale.US)).map { it.value }.toList()
            if (tokens.isEmpty()) return vec

            val counts = HashMap<Int, Int>()
            for (i in tokens.indices) {
                vocab[tokens[i]]?.let { idx ->
                    if (idx in 0 until maxFeatures) {
                        counts[idx] = (counts[idx] ?: 0) + 1
                    }
                }
                if (i + 1 < tokens.size) {
                    val bigram = "${tokens[i]} ${tokens[i + 1]}"
                    vocab[bigram]?.let { idx ->
                        if (idx in 0 until maxFeatures) {
                            counts[idx] = (counts[idx] ?: 0) + 1
                        }
                    }
                }
            }

            if (counts.isEmpty()) return vec

            var normSq = 0.0
            for ((idx, count) in counts) {
                val tf = 1.0 + ln(count.toDouble())
                val idfWeight = if (idx < idf.size) idf[idx].toDouble() else 1.0
                val weighted = tf * idfWeight
                vec[idx] = weighted.toFloat()
                normSq += weighted * weighted
            }

            if (normSq > 0.0) {
                val invNorm = (1.0 / sqrt(normSq)).toFloat()
                for (idx in counts.keys) {
                    vec[idx] *= invNorm
                }
            }
            return vec
        }

        fun supportTipForEmotion(label: String, confidence: Float): String? {
            if (confidence < 0.55f) return null
            return when (label.lowercase(Locale.US)) {
                "sadness" -> "It sounds like things feel heavy right now — a warm memory or talking to your caregiver can help."
                "fear" -> "You are safe here. Take one slow breath, and tap Reach Caregiver anytime if you need reassurance."
                "anger" -> "Let's pause for a calm moment together whenever you're ready."
                "joy", "love" -> "It's wonderful to hear that positive spirit today!"
                else -> null
            }
        }

        fun shouldShowMoodCueReachCaregiver(label: String?): Boolean {
            return !label.isNullOrBlank()
        }

        fun resolveReachCaregiverAction(
            caregiverName: String,
            caregiverPhone: String,
            isCaregiverRole: Boolean
        ): ReachCaregiverResolution {
            val safeName = caregiverName.trim().ifBlank { "Caregiver" }
            val cleanPhone = caregiverPhone.trim()
            return if (cleanPhone.isNotEmpty()) {
                ReachCaregiverResolution.ReadyToCall(
                    caregiverName = safeName,
                    phoneNumber = cleanPhone
                )
            } else {
                val guidance = if (isCaregiverRole) {
                    "No caregiver phone number is configured for this patient profile yet. Open Help & Support to add or update contact details."
                } else {
                    "No phone number is saved for $safeName yet. You can send an in-app notification now, or open Help & Support to add their phone number."
                }
                ReachCaregiverResolution.MissingContact(
                    caregiverName = safeName,
                    title = "Caregiver Contact Not Configured",
                    guidanceMessage = guidance,
                    canNotifyCaregiver = !isCaregiverRole
                )
            }
        }
    }
}
