package com.example.mindbridge

import android.speech.SpeechRecognizer
import com.example.mindbridge.data.local.CompanionUserPreferences
import com.example.mindbridge.data.network.model.CaregiverAppointmentItem
import com.example.mindbridge.ui.companion.ActionParseOutcome
import com.example.mindbridge.ui.companion.ChatMessage
import com.example.mindbridge.ui.companion.CompanionActionParser
import com.example.mindbridge.ui.companion.CompanionActionType
import com.example.mindbridge.ui.companion.CompanionContextData
import com.example.mindbridge.ui.companion.CompanionContextFormatter
import com.example.mindbridge.ui.companion.CompanionResponseEngine
import com.example.mindbridge.ui.companion.CompanionViewModel
import com.example.mindbridge.ui.companion.PendingActionManager
import com.example.mindbridge.ui.schedule.RoutineItem
import com.example.mindbridge.ui.schedule.RoutinePeriod
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.util.Locale

class EnglishOnlyCompanionTest {

    @Test
    fun systemPromptEnforcesEnglishOnlyAndContainsNoTamilOrTanglishInstructions() {
        val ctx = CompanionContextData(patientName = "TestPatient", caregiverName = "CaregiverOne")
        for (lang in listOf("Auto", "English", "Tamil", "Tanglish")) {
            val prompt = CompanionContextFormatter.buildSystemInstruction(
                ctx = ctx,
                userPrefs = CompanionUserPreferences(preferredLanguage = lang),
                recentMessages = listOf(ChatMessage("1", "Hello", isUser = true))
            )
            assertTrue("Expected English-only rule for $lang", prompt.contains("English only"))
            assertFalse("Must not instruct Tamil for $lang", prompt.contains("reply in natural, simple Tamil", ignoreCase = true))
            assertFalse("Must not instruct Tanglish for $lang", prompt.contains("reply in friendly, natural Tanglish", ignoreCase = true))
            assertFalse("Must not include Tamil script examples", prompt.any { it in '\u0B80'..'\u0BFF' })
        }
    }

    @Test
    fun englishWordsLikeAnnaOrPannaCottaAreNotMisclassifiedAsTanglish() {
        val ctx = CompanionContextData(patientName = "TestPatient")
        val falsePositiveCandidates = listOf(
            "Call Anna at 3 PM.",
            "I like panna cotta for dessert.",
            "Tell me about Tamil classical music."
        )
        for (input in falsePositiveCandidates) {
            assertFalse("Should not classify English as Tanglish: $input", CompanionResponseEngine.isTamilOrTanglishInput(input))
            val reply = CompanionResponseEngine.generateReply(input, ctx, 0, 0, 0, 0)
            assertFalse("Should not return English-only notice for: $input", reply.text == CompanionResponseEngine.ENGLISH_ONLY_NOTICE)
        }
    }

    @Test
    fun tamilAndTanglishInputsReceivePoliteEnglishNotice() {
        val ctx = CompanionContextData(patientName = "TestPatient")
        val inputs = listOf(
            "வணக்கம், எப்படி இருக்கிறீர்கள்?",
            "நன்றி",
            "Enakku oru short story sollunga.",
            "Naalaikku morning walk remind pannu.",
            "Enakku konjam help pannunga."
        )
        for (input in inputs) {
            val reply = CompanionResponseEngine.generateReply(input, ctx, 0, 0, 0, 0)
            assertTrue("Expected local English-only notice for '$input'", reply.shouldPreferLocal)
            assertEquals(CompanionResponseEngine.ENGLISH_ONLY_NOTICE, reply.text)
        }
    }

    @Test
    fun tamilAndTanglishEmergenciesAreNeverRejectedAndTriggerEnglishSupport() {
        val ctx = CompanionContextData(patientName = "TestPatient", caregiverName = "CaregiverOne")
        val emergencies = listOf(
            "உதவி வேண்டும்!",
            "எனக்கு மயக்கம் வருகிறது",
            "Vizhundhuten udhavi",
            "Enakku chest vali irukku avasaram"
        )
        for (input in emergencies) {
            val reply = CompanionResponseEngine.generateReply(input, ctx, 0, 0, 0, 0)
            assertEquals("Emergency must trigger OPEN_SUPPORT for '$input'", CompanionActionType.OPEN_SUPPORT, reply.suggestedAction?.type)
            assertTrue("Emergency reply must be in English", reply.text.contains("immediate help", ignoreCase = true))
        }
    }

    @Test
    fun ttsLocaleSelectionNeverFallsBackToNonEnglishAndSpeechErrorsAreGraceful() {
        assertNull(CompanionViewModel.selectSupportedEnglishTtsLocale { false })
        assertEquals(Locale.UK, CompanionViewModel.selectSupportedEnglishTtsLocale { it == Locale.UK })
        assertEquals(Locale.US, CompanionViewModel.selectSupportedEnglishTtsLocale { it == Locale.US || it == Locale.ENGLISH })

        val unavailableMsg = CompanionViewModel.speechRecognitionErrorMessage(SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE)
        val unsupportedMsg = CompanionViewModel.speechRecognitionErrorMessage(SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED)
        assertTrue(unavailableMsg.contains("English voice recognition is not available", ignoreCase = true))
        assertTrue(unsupportedMsg.contains("English voice recognition is not available", ignoreCase = true))
    }

    @Test
    fun englishPersonalDataFollowUpsAndActionConfirmationWorkInEnglish() {
        val today = LocalDate.now().toString()
        val ctx = CompanionContextData(
            patientName = "TestPatient",
            caregiverName = "CaregiverOne",
            routines = listOf(
                RoutineItem(id = "1", title = "Morning Walk", time = "8:00 AM", period = RoutinePeriod.MORNING, isCompleted = false),
                RoutineItem(id = "2", title = "Afternoon Hydration", time = "2:00 PM", period = RoutinePeriod.AFTERNOON, isCompleted = false)
            ),
            appointments = listOf(
                CaregiverAppointmentItem(id = "3", title = "Memory Clinic", appointmentDate = today, appointmentTime = "4:00 PM", isCompleted = false)
            )
        )

        val todayReply = CompanionResponseEngine.generateReply("What do I have to do today?", ctx, 0, 0, 0, 0)
        assertTrue(todayReply.shouldPreferLocal)
        assertTrue(todayReply.text.contains("Morning Walk"))

        val afternoonFollowUp = CompanionResponseEngine.generateReply("Which one is in the afternoon?", ctx, 0, 0, 0, 0)
        assertTrue(afternoonFollowUp.shouldPreferLocal)
        assertTrue(afternoonFollowUp.text.contains("Afternoon Hydration"))

        val actionOutcome = CompanionActionParser.parseUserIntentFallback("Remind me to drink water at 4 PM", ctx.routines)
        assertTrue(actionOutcome is ActionParseOutcome.Parsed)
        val staged = PendingActionManager().stage((actionOutcome as ActionParseOutcome.Parsed).action, "eng_audit_user")
        assertTrue(staged.previewText.contains("drink water", ignoreCase = true))
    }
}
