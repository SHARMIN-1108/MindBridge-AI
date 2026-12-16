package com.example.mindbridge.data.repository

import android.content.Context
import com.example.mindbridge.data.local.SecureAccountVault
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.io.File

class RegisteredAccount(
    val name: String,
    val email: String,
    val password: String = "",
    val userId: Int = -1,
    val role: String = "patient",
    val token: String = "",
    val tokenExpires: String = "",
    val isTrustedDevice: Boolean = false,
    val lastAuthenticatedAt: Long = 0L
)

object AuthAccountRepository {
    private var appContext: Context? = null

    fun init(context: Context) {
        if (appContext == null) {
            appContext = context.applicationContext
            SecureAccountVault.init(context.applicationContext)
        }
    }

    fun maskEmail(email: String): String {
        val clean = email.trim()
        val atIdx = clean.indexOf('@')
        if (atIdx <= 0) return clean
        val local = clean.substring(0, atIdx)
        val domain = clean.substring(atIdx)
        val visible = local.take(2)
        val maskedLocal = if (local.length <= 2) "${visible}***" else "$visible***"
        return "$maskedLocal$domain"
    }

    private val fallbackAccounts = mutableListOf<RegisteredAccount>()

    private fun getFile(): File? {
        return try {
            appContext?.filesDir?.let { File(it, "mindbridge_registered_accounts_v2.json") }
        } catch (_: Throwable) {
            null
        }
    }

    private fun loadAccounts(): MutableList<RegisteredAccount> {
        try {
            val file = getFile()
            if (file != null && file.exists()) {
                val json = file.readText()
                if (json.isNotBlank()) {
                    val type = object : TypeToken<List<RegisteredAccountDto>>() {}.type
                    val dtos = Gson().fromJson<List<RegisteredAccountDto>>(json, type)
                    if (dtos != null && dtos.isNotEmpty()) {
                        var needsScrub = false
                        val migrated = dtos.filterNotNull().map {
                            val cleanEmail = it.email ?: ""
                            // Scrub any legacy plaintext password or token from JSON into encrypted vault
                            if (!it.password.isNullOrEmpty() || !it.token.isNullOrEmpty()) {
                                needsScrub = true
                                if (cleanEmail.isNotBlank() && !it.token.isNullOrBlank()) {
                                    SecureAccountVault.saveAccountToken(cleanEmail, it.token, it.tokenExpires)
                                }
                            }
                            RegisteredAccount(
                                name = if (!it.name.isNullOrBlank()) it.name else "Valued User",
                                email = cleanEmail,
                                password = "",
                                userId = it.userId,
                                role = if (!it.role.isNullOrBlank()) it.role else "patient",
                                token = "",
                                tokenExpires = "",
                                isTrustedDevice = it.isTrustedDevice,
                                lastAuthenticatedAt = it.lastAuthenticatedAt
                            )
                        }.filter { it.email.isNotBlank() }.toMutableList()
                        if (needsScrub) {
                            saveAccounts(migrated)
                        }
                        return migrated
                    }
                }
            }
        } catch (_: Throwable) {}

        return fallbackAccounts.toMutableList()
    }

    private fun saveAccounts(list: List<RegisteredAccount>) {
        try {
            val file = getFile()
            if (file != null) {
                val dtos = list.map {
                    RegisteredAccountDto(
                        name = it.name,
                        email = it.email,
                        password = null,
                        userId = it.userId,
                        role = it.role,
                        token = null,
                        tokenExpires = null,
                        isTrustedDevice = it.isTrustedDevice,
                        lastAuthenticatedAt = it.lastAuthenticatedAt
                    )
                }
                val json = Gson().toJson(dtos)
                file.writeText(json)
            }
        } catch (_: Throwable) {}
    }

    private data class RegisteredAccountDto(
        val name: String,
        val email: String,
        val password: String? = null,
        val userId: Int = -1,
        val role: String? = "patient",
        val token: String? = null,
        val tokenExpires: String? = null,
        val isTrustedDevice: Boolean = false,
        val lastAuthenticatedAt: Long = 0L
    )

    fun registerAccount(
        name: String,
        email: String,
        @Suppress("UNUSED_PARAMETER") password: String = "",
        userId: Int = -1,
        role: String = "patient",
        token: String = "",
        tokenExpires: String = "",
        isTrustedDevice: Boolean? = null
    ) {
        val accounts = loadAccounts()
        val cleanEmail = email.trim()
        val existing = accounts.find { it.email.equals(cleanEmail, ignoreCase = true) }
        accounts.removeAll { it.email.equals(cleanEmail, ignoreCase = true) }

        val effectiveName = name.ifBlank { existing?.name ?: "Valued User" }
        val effectiveUserId = if (userId > 0) userId else (existing?.userId ?: -1)
        val effectiveRole = if (role.isNotBlank()) role else (existing?.role ?: "patient")
        val effectiveTrusted = isTrustedDevice ?: existing?.isTrustedDevice ?: false

        if (token.isNotBlank()) {
            SecureAccountVault.saveAccountToken(cleanEmail, token, tokenExpires)
        }

        val updated = RegisteredAccount(
            name = effectiveName,
            email = cleanEmail,
            password = "",
            userId = effectiveUserId,
            role = effectiveRole,
            token = "",
            tokenExpires = "",
            isTrustedDevice = effectiveTrusted,
            lastAuthenticatedAt = System.currentTimeMillis()
        )
        accounts.add(updated)
        if (getFile() == null) {
            fallbackAccounts.clear()
            fallbackAccounts.addAll(accounts)
        }
        saveAccounts(accounts)
    }

    fun setTrustedDevice(email: String, trusted: Boolean) {
        val cleanEmail = email.trim()
        val accounts = loadAccounts()
        val updated = accounts.map {
            if (it.email.equals(cleanEmail, ignoreCase = true)) {
                RegisteredAccount(
                    name = it.name,
                    email = it.email,
                    userId = it.userId,
                    role = it.role,
                    isTrustedDevice = trusted,
                    lastAuthenticatedAt = it.lastAuthenticatedAt
                )
            } else it
        }
        if (getFile() == null) {
            fallbackAccounts.clear()
            fallbackAccounts.addAll(updated)
        }
        saveAccounts(updated)
    }

    fun removeAccount(email: String) {
        val cleanEmail = email.trim()
        val accounts = loadAccounts()
        accounts.removeAll { it.email.equals(cleanEmail, ignoreCase = true) }
        if (getFile() == null) {
            fallbackAccounts.clear()
            fallbackAccounts.addAll(accounts)
        }
        saveAccounts(accounts)
        SecureAccountVault.removeAccountToken(cleanEmail)
    }

    fun clearAllForTesting() {
        fallbackAccounts.clear()
        try {
            getFile()?.delete()
        } catch (_: Throwable) {}
    }

    fun getRegisteredAccounts(): List<RegisteredAccount> {
        return loadAccounts().toList()
    }

    fun switchToAccount(email: String): RegisteredAccount? {
        return loadAccounts().find { it.email.equals(email.trim(), ignoreCase = true) }
    }

    class LoginCheckResult(
        val success: Boolean,
        val errorMessage: String?,
        val account: RegisteredAccount?
    )

    fun validateLogin(emailInput: String, passwordInput: String): LoginCheckResult {
        val accounts = loadAccounts()
        val cleanEmail = emailInput.trim()
        val cleanPassword = passwordInput.trim()

        val foundAcc = accounts.find { it.email.equals(cleanEmail, ignoreCase = true) }
        val validAcc = accounts.find { it.email.equals(cleanEmail, ignoreCase = true) && it.password == cleanPassword }

        return when {
            foundAcc == null -> LoginCheckResult(false, "The email which you entered is incorrect", null)
            validAcc == null -> LoginCheckResult(false, "The password which you entered is incorrect", null)
            else -> LoginCheckResult(true, null, validAcc)
        }
    }
}
