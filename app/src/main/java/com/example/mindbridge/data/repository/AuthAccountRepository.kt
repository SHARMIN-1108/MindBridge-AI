package com.example.mindbridge.data.repository

import android.content.Context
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
    val tokenExpires: String = ""
)

object AuthAccountRepository {
    private var appContext: Context? = null

    fun init(context: Context) {
        if (appContext == null) {
            appContext = context.applicationContext
        }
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
                        return dtos.filterNotNull().map {
                            RegisteredAccount(
                                name = if (!it.name.isNullOrBlank()) it.name else "Valued User",
                                email = it.email ?: "",
                                password = it.password ?: "",
                                userId = it.userId,
                                role = if (!it.role.isNullOrBlank()) it.role else "patient",
                                token = it.token ?: "",
                                tokenExpires = it.tokenExpires ?: ""
                            )
                        }.filter { it.email.isNotBlank() }.toMutableList()
                    }
                }
            }
        } catch (_: Throwable) {}

        return fallbackAccounts
    }

    private fun saveAccounts(list: List<RegisteredAccount>) {
        try {
            val file = getFile()
            if (file != null) {
                val dtos = list.map {
                    RegisteredAccountDto(
                        name = it.name,
                        email = it.email,
                        password = it.password,
                        userId = it.userId,
                        role = it.role,
                        token = it.token,
                        tokenExpires = it.tokenExpires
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
        val password: String? = "",
        val userId: Int = -1,
        val role: String? = "patient",
        val token: String? = "",
        val tokenExpires: String? = ""
    )

    fun registerAccount(
        name: String,
        email: String,
        password: String = "",
        userId: Int = -1,
        role: String = "patient",
        token: String = "",
        tokenExpires: String = ""
    ) {
        val accounts = loadAccounts()
        val cleanEmail = email.trim()
        val existing = accounts.find { it.email.equals(cleanEmail, ignoreCase = true) }
        accounts.removeAll { it.email.equals(cleanEmail, ignoreCase = true) }

        val effectiveName = name.ifBlank { existing?.name ?: "Valued User" }
        val effectivePassword = password.ifBlank { existing?.password ?: "" }
        val effectiveUserId = if (userId > 0) userId else (existing?.userId ?: -1)
        val effectiveRole = if (role.isNotBlank()) role else (existing?.role ?: "patient")
        val effectiveToken = token.ifBlank { existing?.token ?: "" }
        val effectiveTokenExpires = tokenExpires.ifBlank { existing?.tokenExpires ?: "" }

        accounts.add(
            RegisteredAccount(
                name = effectiveName,
                email = cleanEmail,
                password = effectivePassword,
                userId = effectiveUserId,
                role = effectiveRole,
                token = effectiveToken,
                tokenExpires = effectiveTokenExpires
            )
        )
        saveAccounts(accounts)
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
