package com.example.mindbridge.ui.companion

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.Locale
import java.util.UUID

enum class PendingActionStatus {
    AWAITING_CONFIRMATION,
    EXECUTING,
    EXECUTED,
    CANCELLED,
    EXPIRED,
    INVALIDATED
}

data class PendingAction(
    val id: String,
    val action: SafeConversationalAction,
    val accountKey: String,
    val previewText: String,
    val createdAtMs: Long,
    val expiresAtMs: Long,
    val status: PendingActionStatus = PendingActionStatus.AWAITING_CONFIRMATION
)

sealed class ConfirmationResult {
    data class Executed(val message: String) : ConfirmationResult()
    data class Failed(val errorMessage: String) : ConfirmationResult()
    data class Rejected(val reason: String) : ConfirmationResult()
    data class NeedsClarification(val prompt: String) : ConfirmationResult()
}

/**
 * Deterministic, single-execution pending-action state machine for Phase 3A.
 * No repository write can happen without staging a validated preview and
 * receiving explicit user confirmation from the same authenticated account.
 */
class PendingActionManager(
    private val ttlMs: Long = 120_000L,
    private val timeProvider: () -> Long = { System.currentTimeMillis() }
) {
    private val mutex = Mutex()
    private var currentPending: PendingAction? = null

    fun current(): PendingAction? = currentPending

    fun stage(action: SafeConversationalAction, accountKey: String): PendingAction {
        val now = timeProvider()
        val preview = buildPreviewText(action)
        val pending = PendingAction(
            id = UUID.randomUUID().toString(),
            action = action,
            accountKey = accountKey,
            previewText = preview,
            createdAtMs = now,
            expiresAtMs = now + ttlMs,
            status = PendingActionStatus.AWAITING_CONFIRMATION
        )
        currentPending = pending
        return pending
    }

    fun cancel(newStatus: PendingActionStatus = PendingActionStatus.CANCELLED): Boolean {
        val pending = currentPending ?: return false
        currentPending = pending.copy(status = newStatus)
        currentPending = null
        return true
    }

    fun invalidateForAccountChange(newAccountKey: String) {
        val pending = currentPending ?: return
        if (pending.accountKey != newAccountKey) {
            currentPending = null
        }
    }

    suspend fun tryConfirmAndExecute(
        currentAccountKey: String,
        isUncertainVoice: Boolean = false,
        executor: suspend (SafeConversationalAction) -> Result<String>
    ): ConfirmationResult = mutex.withLock {
        if (isUncertainVoice) {
            return@withLock ConfirmationResult.NeedsClarification(
                "I wasn't sure I heard you clearly. Please say 'Confirm' to save, or 'Cancel' to discard."
            )
        }

        val pending = currentPending
            ?: return@withLock ConfirmationResult.Rejected("There is no pending action to confirm.")

        if (pending.status != PendingActionStatus.AWAITING_CONFIRMATION) {
            return@withLock ConfirmationResult.Rejected("That action is no longer pending.")
        }

        if (pending.accountKey != currentAccountKey) {
            currentPending = null
            return@withLock ConfirmationResult.Rejected("Your account changed, so the pending action was cleared.")
        }

        if (timeProvider() > pending.expiresAtMs) {
            currentPending = null
            return@withLock ConfirmationResult.Rejected("That confirmation timed out. Please ask again if you still want to do it.")
        }

        // Lock into EXECUTING before running the write so double-taps/concurrent calls cannot re-run
        currentPending = pending.copy(status = PendingActionStatus.EXECUTING)

        val result = try {
            executor(pending.action)
        } catch (t: Throwable) {
            Result.failure(t)
        }

        return@withLock result.fold(
            onSuccess = { msg ->
                currentPending = null
                ConfirmationResult.Executed(msg)
            },
            onFailure = { err ->
                currentPending = null
                ConfirmationResult.Failed(
                    err.message ?: "I couldn't save that to the server right now. Nothing was changed."
                )
            }
        )
    }

    companion object {
        private val confirmPhrases = setOf(
            "yes", "yes please", "yes, save it", "yes save it", "confirm", "yes confirm",
            "yes, confirm", "save it", "ok save it", "okay save it", "do it", "proceed",
            "go ahead", "mark it done", "yes mark it done", "ஆம்", "ஆமா", "seri save pannu",
            "ok confirm"
        )

        private val cancelPhrases = setOf(
            "no", "cancel", "no cancel", "no, cancel", "don't save", "do not save",
            "no, don't save", "discard", "never mind", "nevermind", "stop",
            "வேண்டாம்", "venam", "venda"
        )

        fun isExplicitUserConfirmation(text: String): Boolean {
            val norm = text.trim().lowercase(Locale.ROOT).replace(Regex("[.!]+$"), "").trim()
            return norm in confirmPhrases
        }

        fun isExplicitUserCancellation(text: String): Boolean {
            val norm = text.trim().lowercase(Locale.ROOT).replace(Regex("[.!]+$"), "").trim()
            return norm in cancelPhrases
        }

        fun buildPreviewText(action: SafeConversationalAction): String {
            return when (action) {
                is SafeConversationalAction.CreateReminder ->
                    "Please confirm — Save reminder:\n• Task: ${action.title}\n• Date: ${action.date}\n• Time: ${action.time}\n• Repeat: ${action.recurrence}\n\nSay \"Yes, save it\" or \"Confirm\" to save, or \"Cancel\" to discard."
                is SafeConversationalAction.CreateAppointment ->
                    "Please confirm — Create appointment:\n• Appointment: ${action.title}\n• Date: ${action.date}\n• Time: ${action.time}\n\nSay \"Yes, save it\" or \"Confirm\" to save, or \"Cancel\" to discard."
                is SafeConversationalAction.CompleteRoutine ->
                    "Please confirm — Mark routine as completed:\n• Routine: ${action.routineTitle}\n• Date: Today\n\nSay \"Confirm\" to mark it done, or \"Cancel\" to discard."
                is SafeConversationalAction.SaveHelpfulNote ->
                    "Please confirm — Save helpful note:\n• Note: \"${action.note}\"\n\nSay \"Yes, save it\" or \"Confirm\" to save, or \"Cancel\" to discard."
            }
        }
    }
}
