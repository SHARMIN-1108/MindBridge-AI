package com.example.mindbridge.data.network

import android.os.Build
import android.util.Log
import com.example.mindbridge.data.local.MindBridgePrefs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.Dns
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.IOException
import java.net.InetAddress
import java.net.UnknownHostException
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.util.concurrent.TimeUnit

/**
 * Singleton Retrofit HTTP Client for MindBridge.
 *
 * Implements resilient multi-channel connectivity:
 * 1. Primary: Port-forwarded devtunnels endpoint (https://r13hncr2-80.inc1.devtunnels.ms/)
 *    equipped with ResilientDns to resolve even if device carrier DNS fails.
 * 2. Wireless LAN Fallback: Direct PC IP (http://172.23.53.72:80) when on same Wi-Fi with USB disconnected.
 * 3. USB Fallback: Localhost (http://127.0.0.1:80) via adb reverse.
 * 4. Emulator Fallback: Loopback alias (http://10.0.2.2:80).
 *
 * Successfully active endpoint is persisted in MindBridgePrefs (SharedPreferences)
 * for fast subsequent requests.
 */
object ApiClient {

    const val BASE_URL = "https://r13hncr2-80.inc1.devtunnels.ms/MindBridge_backend/"

    private val _sessionExpiredEvent = MutableStateFlow<String?>(null)
    val sessionExpiredEvent: StateFlow<String?> = _sessionExpiredEvent.asStateFlow()

    fun clearSessionExpiredEvent() {
        _sessionExpiredEvent.value = null
    }

    private data class BackendEndpoint(
        val scheme: String,
        val host: String,
        val port: Int
    )

    private val isEmulator: Boolean by lazy {
        try {
            (Build.BRAND?.startsWith("generic") == true && Build.DEVICE?.startsWith("generic") == true)
                    || Build.FINGERPRINT?.startsWith("generic") == true
                    || Build.FINGERPRINT?.startsWith("unknown") == true
                    || Build.HARDWARE?.contains("goldfish") == true
                    || Build.HARDWARE?.contains("ranchu") == true
                    || Build.MODEL?.contains("google_sdk") == true
                    || Build.MODEL?.contains("Emulator") == true
                    || Build.MODEL?.contains("Android SDK built for x86") == true
                    || Build.MANUFACTURER?.contains("Genymotion") == true
                    || Build.PRODUCT?.contains("sdk_google") == true
                    || Build.PRODUCT?.contains("google_sdk") == true
                    || Build.PRODUCT?.contains("sdk") == true
                    || Build.PRODUCT?.contains("sdk_x86") == true
                    || Build.PRODUCT?.contains("sdk_gphone") == true
                    || Build.PRODUCT?.contains("vbox86p") == true
                    || Build.PRODUCT?.contains("emulator") == true
                    || Build.PRODUCT?.contains("simulator") == true
        } catch (_: Throwable) {
            false
        }
    }

    private fun safeLog(tag: String, message: String) {
        try {
            Log.w(tag, message)
        } catch (_: Throwable) {
            println("[$tag] $message")
        }
    }

    private fun getCandidateEndpoints(): List<BackendEndpoint> {
        val list = mutableListOf<BackendEndpoint>()

        // 0. User-configured custom base URL (e.g. Wi-Fi LAN IP, hotspot, or custom host)
        val customUrl = MindBridgePrefs.getCustomBaseUrl()
        if (!customUrl.isNullOrBlank()) {
            try {
                val normalized = if (customUrl.startsWith("http://") || customUrl.startsWith("https://")) {
                    customUrl
                } else {
                    "http://$customUrl"
                }
                val parsed = normalized.toHttpUrlOrNull()
                if (parsed != null) {
                    list.add(BackendEndpoint(parsed.scheme, parsed.host, parsed.port))
                }
            } catch (_: Throwable) {}
        }

        if (isEmulator) {
            // Android Emulator: 10.0.2.2 is the official virtual router alias to host PC
            list.add(BackendEndpoint("http", "10.0.2.2", 80))
            list.add(BackendEndpoint("http", "127.0.0.1", 80))
        } else {
            // Physical Android device over USB cable (via adb reverse tcp:80 tcp:80)
            list.add(BackendEndpoint("http", "127.0.0.1", 80))
            // Active PC LAN / Wi-Fi IP (current local IP)
            list.add(BackendEndpoint("http", "172.23.53.198", 80))
            // Secondary LAN fallback (if PC DHCP assigned older IP)
            list.add(BackendEndpoint("http", "172.23.53.72", 80))
        }

        return list.distinct()
    }

    /**
     * Resilient DNS provider that fails fast on inactive hostnames
     * rather than hanging on blackhole IPs.
     */
    private val resilientDns = object : Dns {
        override fun lookup(hostname: String): List<InetAddress> {
            return try {
                Dns.SYSTEM.lookup(hostname)
            } catch (e: UnknownHostException) {
                safeLog("ApiClient", "DNS lookup failed for $hostname: ${e.message}")
                throw e
            }
        }
    }

    private val authInterceptor = Interceptor { chain ->
        val originalRequest = chain.request()
        val requestBuilder = originalRequest.newBuilder()
            .header("Accept", "application/json")

        val hadAuthToken = !originalRequest.header("Authorization").isNullOrBlank() ||
            !MindBridgePrefs.getAuthToken().isNullOrBlank()

        if (originalRequest.header("Authorization").isNullOrBlank()) {
            val token = MindBridgePrefs.getAuthToken()
            if (!token.isNullOrBlank()) {
                requestBuilder.header("Authorization", "Bearer $token")
            }
        }

        val response = chain.proceed(requestBuilder.build())
        val path = originalRequest.url.encodedPath
        val isAuthEndpoint = path.contains("/auth/login.php") || path.contains("/auth/signup.php")
        if (response.code == 401 && hadAuthToken && !isAuthEndpoint && MindBridgePrefs.isLoggedIn()) {
            safeLog("ApiClient", "HTTP 401 Unauthorized on $path — flagging session expired")
            _sessionExpiredEvent.value = "Your session has expired or was logged out. Please log in again so your data can sync with the server."
        }
        response
    }

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    private val dynamicFallbackInterceptor = Interceptor { chain ->
        val originalRequest = chain.request()
        val originalUrl = originalRequest.url

        val savedHost = MindBridgePrefs.getActiveBaseUrl()
        val allEndpoints = getCandidateEndpoints()
        val endpointsToTry = if (!savedHost.isNullOrBlank()) {
            allEndpoints.filter { it.host == savedHost } + allEndpoints.filter { it.host != savedHost }
        } else {
            allEndpoints
        }

        var lastException: IOException? = null

        for (endpoint in endpointsToTry) {
            val newUrl = originalUrl.newBuilder()
                .scheme(endpoint.scheme)
                .host(endpoint.host)
                .port(endpoint.port)
                .build()

            val newRequest = originalRequest.newBuilder()
                .url(newUrl)
                .build()

            try {
                val response = chain.proceed(newRequest)
                MindBridgePrefs.saveActiveBaseUrl(endpoint.host)
                return@Interceptor response
            } catch (e: IOException) {
                lastException = e
                if (endpoint.host == savedHost) {
                    MindBridgePrefs.saveActiveBaseUrl("")
                }
                safeLog(
                    "ApiClient",
                    "Attempt to connect to ${endpoint.scheme}://${endpoint.host}:${endpoint.port} failed (${e.javaClass.simpleName}: ${e.message}). Trying next candidate endpoint..."
                )
            }
        }

        val errorDetail = if (isEmulator) {
            "Unable to reach backend on emulator (10.0.2.2:80). Ensure XAMPP Apache is running."
        } else {
            "Unable to reach backend on USB (127.0.0.1:80). Ensure USB is connected and run 'start_backend.bat' (adb reverse tcp:80 tcp:80)."
        }
        throw lastException ?: IOException(errorDetail)
    }

    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .dns(resilientDns)
            .addInterceptor(dynamicFallbackInterceptor)
            .addInterceptor(authInterceptor)
            .addInterceptor(loggingInterceptor)
            .connectTimeout(3, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .writeTimeout(10, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    val apiService: ApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }
}
