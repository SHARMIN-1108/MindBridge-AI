package com.example.mindbridge.data.local

import android.app.ActivityManager
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.StatFs
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

enum class ModelStatus {
    NOT_DOWNLOADED,
    DOWNLOADING,
    VERIFYING,
    READY,
    ERROR
}

enum class DeviceAiCompatibility {
    SUITABLE,
    LIMITED_MEMORY,
    UNSUPPORTED
}

data class ModelState(
    val status: ModelStatus = ModelStatus.NOT_DOWNLOADED,
    val progress: Float = 0f,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = LocalModelManager.EXPECTED_SIZE_BYTES,
    val availableStorageBytes: Long = 0L,
    val isWifiConnected: Boolean = true,
    val needsMobileDataConfirmation: Boolean = false,
    val compatibility: DeviceAiCompatibility = DeviceAiCompatibility.SUITABLE,
    val compatibilityMessage: String? = null,
    val errorMessage: String? = null
)

/**
 * Manages the on-device Qwen2.5-1.5B-Instruct LiteRT-LM model lifecycle:
 * storage checks, Wi-Fi preference, resumable download, SHA-256 verification, and deletion.
 */
object LocalModelManager {

    const val MODEL_NAME = "Qwen2.5-1.5B-Instruct"
    const val MODEL_LICENSE = "Apache 2.0"
    const val MODEL_FILENAME = "Qwen2.5-1.5B-Instruct_multi-prefill-seq_q8_ekv4096.litertlm"
    const val MODEL_DOWNLOAD_URL =
        "https://huggingface.co/litert-community/Qwen2.5-1.5B-Instruct/resolve/main/Qwen2.5-1.5B-Instruct_multi-prefill-seq_q8_ekv4096.litertlm"
    const val EXPECTED_SIZE_BYTES = 1_597_922_856L
    const val EXPECTED_SHA256 = "c4a9b7289365ab80fe599b844b77ad253eb3c53fb0e5d963d699146a6f01255e"
    private const val REQUIRED_FREE_MARGIN_BYTES = 350_000_000L // ~350 MB safety margin
    private const val MIN_RAM_UNSUPPORTED_BYTES = 3_500_000_000L // < 3.5 GB RAM cannot reliably host 2.1 GB PSS
    private const val RECOMMENDED_RAM_BYTES = 5_500_000_000L     // >= 5.5 GB (~6+ GB device) suitable for smooth AI

    fun assessDeviceCompatibility(totalRamBytes: Long): Pair<DeviceAiCompatibility, String?> {
        if (totalRamBytes <= 0L) return DeviceAiCompatibility.SUITABLE to null
        return when {
            totalRamBytes < MIN_RAM_UNSUPPORTED_BYTES ->
                DeviceAiCompatibility.UNSUPPORTED to
                    "This device does not have enough memory (RAM) for the offline AI model. Routines, reminders, medications, memories, and caregiver features remain fully available."
            totalRamBytes < RECOMMENDED_RAM_BYTES ->
                DeviceAiCompatibility.LIMITED_MEMORY to
                    "Your device has moderate memory; offline AI replies may be slower."
            else ->
                DeviceAiCompatibility.SUITABLE to null
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var downloadJob: Job? = null

    private val _state = MutableStateFlow(ModelState())
    val state: StateFlow<ModelState> = _state.asStateFlow()

    private val httpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    fun getModelFile(context: Context): File {
        val dir = File(context.applicationContext.filesDir, "llm_models")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, MODEL_FILENAME)
    }

    private fun getPartFile(context: Context): File {
        val dir = File(context.applicationContext.filesDir, "llm_models")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "$MODEL_FILENAME.part")
    }

    fun isModelReady(context: Context): Boolean {
        val file = getModelFile(context)
        return file.exists() && file.length() == EXPECTED_SIZE_BYTES
    }

    fun refreshState(context: Context) {
        val appCtx = context.applicationContext
        val available = getAvailableStorageBytes(appCtx)
        val wifi = isWifiConnected(appCtx)
        val (compat, compatMsg) = assessDeviceCompatibility(getDeviceTotalRamBytes(appCtx))

        if (downloadJob?.isActive == true) {
            _state.update {
                it.copy(
                    availableStorageBytes = available,
                    isWifiConnected = wifi,
                    compatibility = compat,
                    compatibilityMessage = compatMsg
                )
            }
            return
        }

        val ready = isModelReady(appCtx)
        val partFile = getPartFile(appCtx)
        val partialBytes = if (partFile.exists()) partFile.length() else 0L

        _state.update {
            it.copy(
                status = if (ready) ModelStatus.READY else ModelStatus.NOT_DOWNLOADED,
                progress = if (ready) 1f else (partialBytes.toFloat() / EXPECTED_SIZE_BYTES).coerceIn(0f, 0.99f),
                downloadedBytes = if (ready) EXPECTED_SIZE_BYTES else partialBytes,
                totalBytes = EXPECTED_SIZE_BYTES,
                availableStorageBytes = available,
                isWifiConnected = wifi,
                needsMobileDataConfirmation = false,
                compatibility = compat,
                compatibilityMessage = compatMsg,
                errorMessage = null
            )
        }
    }

    fun startDownload(context: Context, allowMobileData: Boolean = false) {
        val appCtx = context.applicationContext
        if (downloadJob?.isActive == true) return
        if (isModelReady(appCtx)) {
            refreshState(appCtx)
            return
        }

        val (compat, compatMsg) = assessDeviceCompatibility(getDeviceTotalRamBytes(appCtx))
        if (compat == DeviceAiCompatibility.UNSUPPORTED) {
            _state.update {
                it.copy(
                    status = ModelStatus.ERROR,
                    compatibility = compat,
                    compatibilityMessage = compatMsg,
                    needsMobileDataConfirmation = false,
                    errorMessage = compatMsg
                )
            }
            return
        }

        if (!isNetworkAvailable(appCtx)) {
            _state.update {
                it.copy(
                    status = ModelStatus.ERROR,
                    isWifiConnected = false,
                    needsMobileDataConfirmation = false,
                    errorMessage = "No internet connection detected. Please connect to Wi-Fi or mobile data to download the offline AI model."
                )
            }
            return
        }

        val available = getAvailableStorageBytes(appCtx)
        val partFile = getPartFile(appCtx)
        val existingBytes = if (partFile.exists()) partFile.length() else 0L
        val remainingNeeded = (EXPECTED_SIZE_BYTES - existingBytes).coerceAtLeast(0L) + REQUIRED_FREE_MARGIN_BYTES

        if (available < remainingNeeded) {
            val availGb = String.format("%.2f", available / (1024.0 * 1024.0 * 1024.0))
            val needGb = String.format("%.2f", remainingNeeded / (1024.0 * 1024.0 * 1024.0))
            _state.update {
                it.copy(
                    status = ModelStatus.ERROR,
                    availableStorageBytes = available,
                    needsMobileDataConfirmation = false,
                    errorMessage = "Not enough storage space ($availGb GB free, need at least $needGb GB)."
                )
            }
            return
        }

        val wifi = isWifiConnected(appCtx)
        if (!wifi && !allowMobileData) {
            _state.update {
                it.copy(
                    status = ModelStatus.NOT_DOWNLOADED,
                    isWifiConnected = false,
                    needsMobileDataConfirmation = true,
                    errorMessage = null
                )
            }
            return
        }

        _state.update {
            it.copy(
                status = ModelStatus.DOWNLOADING,
                needsMobileDataConfirmation = false,
                errorMessage = null,
                availableStorageBytes = available,
                isWifiConnected = wifi
            )
        }

        downloadJob = scope.launch {
            try {
                downloadWithResumeAndVerify(appCtx)
            } catch (_: CancellationException) {
                _state.update {
                    it.copy(
                        status = ModelStatus.NOT_DOWNLOADED,
                        errorMessage = null
                    )
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        status = ModelStatus.ERROR,
                        errorMessage = e.message ?: "Download failed. Please check your connection and retry."
                    )
                }
            }
        }
    }

    private fun downloadWithResumeAndVerify(context: Context) {
        val partFile = getPartFile(context)
        val finalFile = getModelFile(context)
        var resumeFrom = if (partFile.exists()) partFile.length() else 0L
        if (resumeFrom > EXPECTED_SIZE_BYTES) {
            partFile.delete()
            resumeFrom = 0L
        }

        if (resumeFrom < EXPECTED_SIZE_BYTES) {
            val requestBuilder = Request.Builder().url(MODEL_DOWNLOAD_URL)
            if (resumeFrom > 0L) {
                requestBuilder.addHeader("Range", "bytes=$resumeFrom-")
            }

            httpClient.newCall(requestBuilder.build()).execute().use { response ->
                if (!response.isSuccessful && response.code != 206) {
                    throw IllegalStateException("Server returned HTTP ${response.code}")
                }
                val body = response.body ?: throw IllegalStateException("Empty download response")
                val isResumed = response.code == 206 && resumeFrom > 0L
                if (!isResumed && resumeFrom > 0L) {
                    partFile.delete()
                    resumeFrom = 0L
                }

                var totalDownloaded = resumeFrom
                val buffer = ByteArray(64 * 1024)
                var lastEmitTime = 0L

                body.byteStream().use { input ->
                    FileOutputStream(partFile, isResumed).use { output ->
                        while (true) {
                            if (downloadJob?.isCancelled == true) {
                                throw CancellationException()
                            }
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            totalDownloaded += read

                            val now = System.currentTimeMillis()
                            if (now - lastEmitTime >= 250L || totalDownloaded >= EXPECTED_SIZE_BYTES) {
                                lastEmitTime = now
                                val pct = (totalDownloaded.toFloat() / EXPECTED_SIZE_BYTES).coerceIn(0f, 1f)
                                _state.update {
                                    it.copy(
                                        status = ModelStatus.DOWNLOADING,
                                        progress = pct,
                                        downloadedBytes = totalDownloaded
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        _state.update {
            it.copy(
                status = ModelStatus.VERIFYING,
                progress = 1f,
                downloadedBytes = partFile.length()
            )
        }

        if (partFile.length() != EXPECTED_SIZE_BYTES) {
            partFile.delete()
            throw IllegalStateException("Downloaded file size mismatch. Please retry.")
        }

        val actualSha = computeSha256(partFile)
        if (!actualSha.equals(EXPECTED_SHA256, ignoreCase = true)) {
            partFile.delete()
            throw IllegalStateException("Model integrity check (SHA-256) failed. Please retry.")
        }

        if (finalFile.exists()) finalFile.delete()
        if (!partFile.renameTo(finalFile)) {
            throw IllegalStateException("Could not finalize downloaded model file.")
        }

        _state.update {
            it.copy(
                status = ModelStatus.READY,
                progress = 1f,
                downloadedBytes = EXPECTED_SIZE_BYTES,
                availableStorageBytes = getAvailableStorageBytes(context),
                errorMessage = null
            )
        }
    }

    fun cancelDownload() {
        downloadJob?.cancel()
        downloadJob = null
    }

    fun dismissMobileDataPrompt() {
        _state.update { it.copy(needsMobileDataConfirmation = false) }
    }

    fun deleteModel(context: Context) {
        cancelDownload()
        val appCtx = context.applicationContext
        runCatching { getModelFile(appCtx).delete() }
        runCatching { getPartFile(appCtx).delete() }
        refreshState(appCtx)
    }

    private fun computeSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(64 * 1024)
        FileInputStream(file).use { fis ->
            while (true) {
                val read = fis.read(buffer)
                if (read == -1) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    fun getAvailableStorageBytes(context: Context): Long {
        return try {
            val stat = StatFs(context.filesDir.absolutePath)
            stat.availableBytes
        } catch (_: Throwable) {
            0L
        }
    }

    fun getDeviceTotalRamBytes(context: Context): Long {
        return try {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
                ?: return 0L
            val info = ActivityManager.MemoryInfo()
            am.getMemoryInfo(info)
            info.totalMem
        } catch (_: Throwable) {
            0L
        }
    }

    fun isNetworkAvailable(context: Context): Boolean {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (_: Throwable) {
            false
        }
    }

    fun isWifiConnected(context: Context): Boolean {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
        } catch (_: Throwable) {
            false
        }
    }
}
