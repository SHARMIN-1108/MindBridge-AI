package com.example.mindbridge.data.local

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.google.gson.Gson
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class VaultTokenEntry(
    val token: String = "",
    val tokenExpires: String = ""
)

/**
 * Android Keystore-backed AES-256-GCM encrypted token vault.
 * Isolates each saved account's bearer token and never stores plaintext tokens
 * in ordinary SharedPreferences or JSON files.
 */
object SecureAccountVault {

    private const val PREFS_NAME = "mindbridge_secure_vault"
    private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    private const val KEY_ALIAS = "mindbridge_account_vault_v1"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val GCM_TAG_BITS = 128
    private const val IV_LEN_BYTES = 12
    private const val ACTIVE_KEY = "active_session_token"

    private val gson = Gson()
    private val lock = Any()
    private var prefs: SharedPreferences? = null
    private val jvmFallback = mutableMapOf<String, String>()

    fun init(context: Context) {
        if (prefs == null) {
            prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        }
    }

    private fun accountKey(email: String): String {
        val clean = email.trim().lowercase(Locale.US)
        return "acct_tok_${clean.hashCode()}"
    }

    private fun getOrCreateAesKey(): SecretKey? {
        return try {
            val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
            val existing = ks.getKey(KEY_ALIAS, null) as? SecretKey
            if (existing != null) return existing

            val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
            val spec = KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
            keyGen.init(spec)
            keyGen.generateKey()
        } catch (_: Throwable) {
            null
        }
    }

    private fun encrypt(plaintext: String): String? {
        val key = getOrCreateAesKey() ?: return null
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, key)
            val iv = cipher.iv
            val encrypted = cipher.doFinal(plaintext.toByteArray(StandardCharsets.UTF_8))
            val combined = ByteArray(iv.size + encrypted.size)
            System.arraycopy(iv, 0, combined, 0, iv.size)
            System.arraycopy(encrypted, 0, combined, iv.size, encrypted.size)
            Base64.encodeToString(combined, Base64.NO_WRAP)
        } catch (_: Throwable) {
            null
        }
    }

    private fun decrypt(encoded: String): String? {
        val key = getOrCreateAesKey() ?: return null
        return try {
            val combined = Base64.decode(encoded, Base64.NO_WRAP)
            if (combined.size <= IV_LEN_BYTES) return null
            val iv = combined.copyOfRange(0, IV_LEN_BYTES)
            val ciphertext = combined.copyOfRange(IV_LEN_BYTES, combined.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8)
        } catch (_: Throwable) {
            null
        }
    }

    private fun putEntry(key: String, entry: VaultTokenEntry?): Unit = synchronized(lock) {
        if (entry == null || entry.token.isBlank()) {
            jvmFallback.remove(key)
            prefs?.edit()?.remove(key)?.apply()
            return@synchronized
        }
        val json = gson.toJson(entry)
        val encrypted = encrypt(json)
        if (encrypted != null && prefs != null) {
            prefs!!.edit().putString(key, encrypted).apply()
            jvmFallback.remove(key)
        } else if (prefs == null) {
            // Pure JVM unit-test environment without Android Context/Keystore
            jvmFallback[key] = json
        }
    }

    private fun getEntry(key: String): VaultTokenEntry? = synchronized(lock) {
        val p = prefs
        if (p != null) {
            val enc = p.getString(key, null) ?: return null
            val dec = decrypt(enc) ?: return null
            return try {
                gson.fromJson(dec, VaultTokenEntry::class.java)
            } catch (_: Throwable) {
                null
            }
        }
        val raw = jvmFallback[key] ?: return null
        return try {
            gson.fromJson(raw, VaultTokenEntry::class.java)
        } catch (_: Throwable) {
            null
        }
    }

    fun saveActiveToken(token: String?, tokenExpires: String?) {
        if (token.isNullOrBlank()) {
            putEntry(ACTIVE_KEY, null)
        } else {
            putEntry(ACTIVE_KEY, VaultTokenEntry(token = token.trim(), tokenExpires = tokenExpires?.trim() ?: ""))
        }
    }

    fun getActiveToken(): VaultTokenEntry? = getEntry(ACTIVE_KEY)

    fun clearActiveToken() {
        putEntry(ACTIVE_KEY, null)
    }

    fun saveAccountToken(email: String, token: String?, tokenExpires: String?) {
        if (email.isBlank()) return
        if (token.isNullOrBlank()) {
            putEntry(accountKey(email), null)
        } else {
            putEntry(accountKey(email), VaultTokenEntry(token = token.trim(), tokenExpires = tokenExpires?.trim() ?: ""))
        }
    }

    fun getAccountToken(email: String): VaultTokenEntry? {
        if (email.isBlank()) return null
        return getEntry(accountKey(email))
    }

    fun removeAccountToken(email: String) {
        if (email.isBlank()) return
        putEntry(accountKey(email), null)
    }

    fun isTokenExpired(tokenExpires: String?, nowMillis: Long = System.currentTimeMillis()): Boolean {
        val raw = tokenExpires?.trim().orEmpty()
        if (raw.isEmpty()) return false
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
            val parsed: Date = sdf.parse(raw) ?: return true
            parsed.time <= nowMillis
        } catch (_: Throwable) {
            true
        }
    }

    fun clearAllForTesting() = synchronized(lock) {
        jvmFallback.clear()
        prefs?.edit()?.clear()?.apply()
    }
}
