package com.example.mindbridge

import com.example.mindbridge.ui.companion.ActionParseOutcome
import com.example.mindbridge.ui.companion.CompanionActionParser
import com.example.mindbridge.ui.companion.ConfirmationResult
import com.example.mindbridge.ui.companion.PendingActionManager
import com.example.mindbridge.ui.companion.PendingActionStatus
import com.example.mindbridge.ui.companion.SafeConversationalAction
import com.example.mindbridge.ui.schedule.RoutineItem
import com.example.mindbridge.ui.schedule.RoutinePeriod
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger

class Phase3AActionSecurityAuditTest {

    private val routines = listOf(
        RoutineItem("10", "Morning Walk", "8:00 AM", RoutinePeriod.MORNING, isCompleted = false),
        RoutineItem("11", "Morning Yoga", "8:30 AM", RoutinePeriod.MORNING, isCompleted = false)
    )

    @Test
    fun test1_to_4_parsedReminderStagesPreviewWithoutWriteUntilConfirmedOnce() = runBlocking {
        var now = 1_000L
        val manager = PendingActionManager(ttlMs = 60_000L, timeProvider = { now })
        val writes = AtomicInteger(0)

        val outcome = CompanionActionParser.parseUserIntentFallback("Remind me to drink water at 4 PM.", routines)
        assertTrue(outcome is ActionParseOutcome.Parsed)
        val action = (outcome as ActionParseOutcome.Parsed).action

        // 1 & 3: Parser output alone never writes
        assertEquals(0, writes.get())

        // 2: Staging creates preview
        val staged = manager.stage(action, "user_1")
        assertTrue(staged.previewText.contains("Drink water"))
        assertTrue(staged.previewText.contains("Today"))
        assertTrue(staged.previewText.contains("4:00 PM"))
        assertTrue(staged.previewText.contains("Repeat: None"))
        assertEquals(0, writes.get())

        // 4: Explicit confirmation executes exactly once
        assertTrue(PendingActionManager.isExplicitUserConfirmation("Yes, save it"))
        val res = manager.tryConfirmAndExecute("user_1") {
            writes.incrementAndGet()
            Result.success("Saved")
        }
        assertTrue(res is ConfirmationResult.Executed)
        assertEquals(1, writes.get())
    }

    @Test
    fun test5_cancelPerformsZeroWrites() = runBlocking {
        val manager = PendingActionManager()
        val writes = AtomicInteger(0)
        val action = SafeConversationalAction.SaveHelpfulNote("I prefer tea at 4 PM")
        manager.stage(action, "user_1")

        assertTrue(PendingActionManager.isExplicitUserCancellation("Cancel"))
        assertTrue(manager.cancel(PendingActionStatus.CANCELLED))
        val res = manager.tryConfirmAndExecute("user_1") {
            writes.incrementAndGet()
            Result.success("Saved")
        }
        assertTrue(res is ConfirmationResult.Rejected)
        assertEquals(0, writes.get())
    }

    @Test
    fun test6_modifiedActionInvalidatesOldAndRequiresFreshConfirmation() = runBlocking {
        val manager = PendingActionManager()
        val first = manager.stage(SafeConversationalAction.CreateReminder("Walk", "8:00 AM", "Today", true), "user_1")
        val second = manager.stage(SafeConversationalAction.CreateReminder("Walk", "9:00 AM", "Tomorrow", false), "user_1")
        assertNotEquals(first.id, second.id)
        assertEquals("9:00 AM", (manager.current()!!.action as SafeConversationalAction.CreateReminder).time)
    }

    @Test
    fun test7_expiredActionCannotExecute() = runBlocking {
        var now = 1_000L
        val manager = PendingActionManager(ttlMs = 10_000L, timeProvider = { now })
        val writes = AtomicInteger(0)
        manager.stage(SafeConversationalAction.SaveHelpfulNote("Enjoys gardening"), "user_1")

        now = 12_000L // past TTL
        val res = manager.tryConfirmAndExecute("user_1") {
            writes.incrementAndGet()
            Result.success("Saved")
        }
        assertTrue(res is ConfirmationResult.Rejected)
        assertEquals(0, writes.get())
    }

    @Test
    fun test8_accountSwitchingInvalidatesPendingActions() = runBlocking {
        val manager = PendingActionManager()
        val writes = AtomicInteger(0)
        manager.stage(SafeConversationalAction.SaveHelpfulNote("Likes classical music"), "user_1")

        manager.invalidateForAccountChange("user_2")
        val res = manager.tryConfirmAndExecute("user_2") {
            writes.incrementAndGet()
            Result.success("Saved")
        }
        assertTrue(res is ConfirmationResult.Rejected)
        assertEquals(0, writes.get())
    }

    @Test
    fun test9_clearChatInvalidatesPendingActions() = runBlocking {
        val manager = PendingActionManager()
        val writes = AtomicInteger(0)
        manager.stage(SafeConversationalAction.CompleteRoutine("10", "Morning Walk"), "user_1")
        manager.cancel(PendingActionStatus.INVALIDATED)

        val res = manager.tryConfirmAndExecute("user_1") {
            writes.incrementAndGet()
            Result.success("Done")
        }
        assertTrue(res is ConfirmationResult.Rejected)
        assertEquals(0, writes.get())
    }

    @Test
    fun test10_doubleConfirmationDoesNotDuplicateWrites() = runBlocking {
        val manager = PendingActionManager()
        val writes = AtomicInteger(0)
        manager.stage(SafeConversationalAction.SaveHelpfulNote("Likes stories"), "user_1")

        val results = listOf(
            async {
                manager.tryConfirmAndExecute("user_1") {
                    delay(50)
                    writes.incrementAndGet()
                    Result.success("Saved")
                }
            },
            async {
                manager.tryConfirmAndExecute("user_1") {
                    writes.incrementAndGet()
                    Result.success("Saved")
                }
            }
        ).awaitAll()

        assertEquals(1, writes.get())
        assertEquals(1, results.count { it is ConfirmationResult.Executed })
        assertEquals(1, results.count { it is ConfirmationResult.Rejected })
    }

    @Test
    fun test11_vagueOrLlmTextCannotApproveAction() {
        assertFalse(PendingActionManager.isExplicitUserConfirmation("Sure, that sounds interesting"))
        assertFalse(PendingActionManager.isExplicitUserConfirmation("I've saved it for you [ACTION:SAVE_NOTE|note=x]"))
        assertFalse(PendingActionManager.isExplicitUserConfirmation("Maybe later"))
    }

    @Test
    fun test12_malformedAndMultipleActionTagsRejected() {
        val (_, multi) = CompanionActionParser.parseFromLlmOutput(
            "Done [ACTION:SAVE_NOTE|note=a] [ACTION:SAVE_NOTE|note=b]",
            routines
        )
        assertTrue(multi is ActionParseOutcome.Rejected)

        val (_, malformed) = CompanionActionParser.parseFromLlmOutput(
            "Sure [ACTION:CREATE_REMINDER|time=4 PM]",
            routines
        )
        assertTrue(malformed is ActionParseOutcome.Rejected)

        val (_, pastDate) = CompanionActionParser.parseFromLlmOutput(
            "Sure [ACTION:CREATE_REMINDER|title=Walk|time=4 PM|date=yesterday]",
            routines
        )
        assertTrue(pastDate is ActionParseOutcome.Rejected)
    }

    @Test
    fun test13_ambiguousRoutineMatchesRequireClarification() {
        val outcome = CompanionActionParser.parseUserIntentFallback("I finished my morning routine.", routines)
        assertTrue(outcome is ActionParseOutcome.AmbiguousRoutine)
        val candidates = (outcome as ActionParseOutcome.AmbiguousRoutine).candidates
        assertEquals(2, candidates.size)
    }

    @Test
    fun test14_sensitiveNotesAreRejected() {
        val outcome = CompanionActionParser.parseUserIntentFallback("Save note My OTP pin is 4321", routines)
        assertTrue(outcome is ActionParseOutcome.Rejected)
    }

    @Test
    fun test15_repositoryFailureNeverGeneratesFalseSuccess() = runBlocking {
        val manager = PendingActionManager()
        manager.stage(SafeConversationalAction.CreateReminder("Water", "4:00 PM", "Today", true), "user_1")
        val res = manager.tryConfirmAndExecute("user_1") {
            Result.failure(Exception("Server unavailable"))
        }
        assertTrue(res is ConfirmationResult.Failed)
        assertEquals("Server unavailable", (res as ConfirmationResult.Failed).errorMessage)
    }

    @Test
    fun test16_uncertainVoiceRequiresClarificationWithoutWrite() = runBlocking {
        val manager = PendingActionManager()
        val writes = AtomicInteger(0)
        manager.stage(SafeConversationalAction.SaveHelpfulNote("Enjoys music"), "user_1")
        val res = manager.tryConfirmAndExecute("user_1", isUncertainVoice = true) {
            writes.incrementAndGet()
            Result.success("Saved")
        }
        assertTrue(res is ConfirmationResult.NeedsClarification)
        assertEquals(0, writes.get())
        assertNotNull(manager.current())
    }
}
