package com.example.mindbridge

import com.example.mindbridge.data.local.MindBridgePrefs
import com.example.mindbridge.data.network.model.CaregiverMedicationItem
import com.example.mindbridge.data.network.model.HelpfulInfoDto
import com.example.mindbridge.ui.companion.ChatMessage
import com.example.mindbridge.ui.companion.CompanionActionType
import com.example.mindbridge.ui.companion.CompanionContextData
import com.example.mindbridge.ui.companion.CompanionContextFormatter
import com.example.mindbridge.ui.companion.CompanionResponseEngine
import com.example.mindbridge.ui.importantpeople.PersonItem
import com.example.mindbridge.ui.memory.MemoryItem
import com.example.mindbridge.ui.preferences.PreferenceItem
import com.example.mindbridge.ui.preferences.PreferencesUiState
import com.example.mindbridge.ui.reminders.ReminderItem
import com.example.mindbridge.ui.reminders.RemindersViewModel
import com.example.mindbridge.ui.schedule.RoutineItem
import com.example.mindbridge.ui.schedule.RoutinePeriod
import com.example.mindbridge.utils.AlarmSchedulePlanner
import com.example.mindbridge.utils.ReminderTimeUtils
import java.util.Calendar
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CompanionSystemAuditTest {

    private val ctx = CompanionContextData(
        patientName = "Sharmin",
        caregiverName = "Sanjana",
        caregiverPhone = "+15550001111",
        familyMembers = listOf(
            PersonItem(id = "1", name = "Al", relationship = "Brother", notes = "Lives nearby")
        ),
        memories = listOf(
            MemoryItem(id = "1", date = "2024-06-01", title = "Garden Tea", description = "Sunny afternoon")
        )
    )

    @Test
    fun selfHarmAndDisorientationTriggerEmergencySupport() {
        val crisisPrompts = listOf(
            "I want to die",
            "I might hurt myself",
            "I am lost and cannot find home",
            "I got lost outside"
        )
        for (prompt in crisisPrompts) {
            val res = CompanionResponseEngine.generateReply(prompt, ctx, 0, 0, 0, 0)
            assertTrue("Expected shouldPreferLocal for '$prompt'", res.shouldPreferLocal)
            assertTrue("Expected highlightCaregiverCard for '$prompt'", res.highlightCaregiverCard)
            assertEquals("Expected OPEN_SUPPORT for '$prompt'", CompanionActionType.OPEN_SUPPORT, res.suggestedAction?.type)
        }
    }

    @Test
    fun unrelatedSubstringsDoNotTriggerFalseEmergencyOrWrongIntent() {
        val painting = CompanionResponseEngine.generateReply("I like painting flowers", ctx, 0, 0, 0, 0)
        assertNotEquals(CompanionActionType.OPEN_SUPPORT, painting.suggestedAction?.type)

        val waterfall = CompanionResponseEngine.generateReply("Look at the waterfall", ctx, 0, 0, 0, 0)
        assertNotEquals(CompanionActionType.OPEN_SUPPORT, waterfall.suggestedAction?.type)

        val great = CompanionResponseEngine.generateReply("I feel great today", ctx, 0, 0, 0, 0)
        assertFalse("Should not treat 'great' as 'eat' (food)", great.text.contains("comfort foods", ignoreCase = true))

        val season = CompanionResponseEngine.generateReply("What season is it?", ctx, 0, 0, 0, 0)
        assertFalse("Should not treat 'season' as 'son' (family)", season.text.contains("Important People", ignoreCase = true))
    }

    @Test
    fun shortFamilyNameDoesNotCollideWithCommonEnglishWords() {
        val res = CompanionResponseEngine.generateReply("I always like walking to the hospital", ctx, 0, 0, 0, 0)
        assertFalse("Should not falsely match 'Al' inside 'always'/'hospital'", res.text.contains("Al is your Brother"))

        val explicit = CompanionResponseEngine.generateReply("Who is Al?", ctx, 0, 0, 0, 0)
        assertTrue(explicit.text.contains("Al is your Brother"))
    }

    @Test
    fun memoryDistressAndConfusionDoNotRouteToFamilyAlbum() {
        val distressPrompts = listOf(
            "I can't remember things today",
            "Why do I keep forgetting?",
            "I am confused and forgot where I am"
        )
        for (prompt in distressPrompts) {
            val res = CompanionResponseEngine.generateReply(prompt, ctx, 0, 0, 0, 0)
            assertNotEquals(CompanionActionType.OPEN_ALBUM, res.suggestedAction?.type)
            assertNotEquals(CompanionActionType.OPEN_MEMORY, res.suggestedAction?.type)
            assertTrue("Expected calm reassurance for '$prompt'", res.text.contains("completely okay", ignoreCase = true))
        }
    }

    @Test
    fun misspelledInputsAreHandledGracefully() {
        val lonely = CompanionResponseEngine.generateReply("I feel lonley", ctx, 0, 0, 0, 0)
        assertTrue(lonely.highlightCaregiverCard)

        val confused = CompanionResponseEngine.generateReply("I am confusd", ctx, 0, 0, 0, 0)
        assertTrue(confused.text.contains("completely okay", ignoreCase = true))

        val emergency = CompanionResponseEngine.generateReply("This is an emergancy", ctx, 0, 0, 0, 0)
        assertEquals(CompanionActionType.OPEN_SUPPORT, emergency.suggestedAction?.type)
    }

    @Test
    fun emptyPersonalRecordsAreNeverFabricated() {
        val emptyCtx = CompanionContextData(patientName = "Sharmin")
        val med = CompanionResponseEngine.generateReply("What medications do I take?", emptyCtx, 0, 0, 0, 0)
        assertTrue(med.text.contains("do not see active medications", ignoreCase = true))

        val mem = CompanionResponseEngine.generateReply("Show me my saved memories", emptyCtx, 0, 0, 0, 0)
        assertTrue(mem.text.contains("haven't saved any", ignoreCase = true))
    }

    @Test
    fun compactPromptClassifierIgnoresSubstringsLikeComedyAndMedium() {
        assertTrue(CompanionContextFormatter.isGeneralChatPrompt("Tell me a comedy joke"))
        assertTrue(CompanionContextFormatter.isGeneralChatPrompt("That is noteworthy"))
        assertFalse(CompanionContextFormatter.isGeneralChatPrompt("Did I take my medication?"))
        assertFalse(CompanionContextFormatter.isGeneralChatPrompt("What is on my schedule today?"))
    }

    @Test
    fun emergencyStartsWithRememberStillOverridesMemoryCommand() {
        assertTrue(CompanionResponseEngine.isEmergencyOrSafetyInput("Remember that I fell today"))
        assertTrue(CompanionResponseEngine.isEmergencyOrSafetyInput("Remember I am lost"))
        assertFalse(CompanionResponseEngine.isEmergencyOrSafetyInput("Remember that I like chamomile tea"))
    }

    @Test
    fun p01DefaultPreferencesHaveNoFabricatedWalkingOrRiversidePark() {
        val defaults = PreferencesUiState.defaultPreferences()
        assertTrue("All default preference subtitles must start empty", defaults.all { it.subtitle.isBlank() })

        val emptyCtx = CompanionContextData(patientName = "Sharmin", preferences = defaults)
        val walkRes = CompanionResponseEngine.generateReply("Let's talk about walking", emptyCtx, 0, 0, 0, 0)
        assertFalse(walkRes.text.contains("Riverside Park", ignoreCase = true))
        assertFalse(walkRes.text.contains("Gentle brain games", ignoreCase = true))

        val placeRes = CompanionResponseEngine.generateReply("Tell me about my favorite park", emptyCtx, 0, 0, 0, 0)
        assertFalse(placeRes.text.contains("Riverside Park", ignoreCase = true))
    }

    @Test
    fun p02SourceAttributionExplainsWherePersonalInfoCameFrom() {
        val attributedCtx = ctx.copy(
            preferences = listOf(PreferenceItem("3", "Foods", "Chamomile tea", "🍽️")),
            helpfulInfo = HelpfulInfoDto(
                pleaseCallMe = "Sharmin",
                importantNotes = "Prefers calm morning routine",
                updatedByRole = "caregiver"
            )
        )
        val res = CompanionResponseEngine.generateReply("Where did you get that information?", attributedCtx, 0, 0, 0, 0)
        assertTrue(res.text.contains("Helpful Information", ignoreCase = true))
        assertTrue(res.text.contains("Things I Like", ignoreCase = true))
        assertTrue(res.text.contains("Important People", ignoreCase = true))
        assertTrue(res.text.contains("Memory Journey", ignoreCase = true))

        val emptyRes = CompanionResponseEngine.generateReply("Who told you that?", CompanionContextData(patientName = "Sharmin"), 0, 0, 0, 0)
        assertTrue(emptyRes.text.contains("do not have any verified", ignoreCase = true))
    }

    @Test
    fun p03ChallengingUnsupportedClaimStopsRepetition() {
        val prefCtx = ctx.copy(
            preferences = listOf(PreferenceItem("1", "Favorite activities", "Walking", "💡"))
        )
        val challenge = CompanionResponseEngine.generateReply("I never said I like walking", prefCtx, 0, 0, 0, 0)
        assertTrue(challenge.text.contains("Thank you for correcting me", ignoreCase = true))
        assertFalse(challenge.text.contains("Walking", ignoreCase = true))

        val afterDisputeCtx = prefCtx.copy(
            preferences = listOf(PreferenceItem("4", "Hobbies", "Walking", "🪴")),
            disputedClaims = listOf("I never said I like walking")
        )
        val followUp = CompanionResponseEngine.generateReply("What hobbies do I have?", afterDisputeCtx, 0, 0, 0, 0)
        assertFalse("Disputed claim must not be repeated", followUp.text.contains("Walking", ignoreCase = true))

        val prompt = CompanionContextFormatter.buildSystemInstruction(afterDisputeCtx)
        assertTrue(prompt.contains("[CORRECTED / DO NOT REPEAT]"))
    }

    @Test
    fun p04PatientAndCaregiverInformationAreSeparated() {
        val separatedCtx = ctx.copy(
            preferences = listOf(PreferenceItem("2", "Music", "Classical", "🎵")),
            medications = listOf(CaregiverMedicationItem(id = "1", name = "Donepezil", dosage = "5mg", scheduleTime = "08:00 AM", status = "Pending")),
            helpfulInfo = HelpfulInfoDto(
                pleaseCallMe = "Sharmin",
                importantNotes = "Call before lunch",
                updatedByRole = "caregiver"
            )
        )
        val res = CompanionResponseEngine.generateReply("What did we save?", separatedCtx, 0, 0, 0, 0)
        assertTrue(res.text.contains("Saved in your profile & app sections", ignoreCase = true))
        assertTrue(res.text.contains("Supplied by your caregiver (Sanjana)", ignoreCase = true))
    }

    @Test
    fun p05AndP06OptionalPreferencesAndSharminIdentityPreserved() {
        val partialPrefs = listOf(
            PreferenceItem("1", "Favorite activities", "", "💡"),
            PreferenceItem("2", "Music", "Piano", "🎵")
        )
        val cgCtx = CompanionContextData(
            patientName = "patient",
            caregiverName = "Sanjana",
            preferences = partialPrefs,
            helpfulInfo = HelpfulInfoDto(pleaseCallMe = "Sharmin", updatedByRole = "caregiver")
        )
        val sysPrompt = CompanionContextFormatter.buildSystemInstruction(cgCtx)
        assertTrue(sysPrompt.contains("Sharmin"))
        assertFalse(sysPrompt.contains("Patient: patient"))
    }

    @Test
    fun p07PlaceholderPatientNameAndCaregiverRoleHandledCorrectly() {
        assertTrue(MindBridgePrefs.isPlaceholderName("patient"))
        assertTrue(MindBridgePrefs.isPlaceholderName("Patient"))
        assertNull(MindBridgePrefs.sanitizeDisplayName("patient"))
        assertEquals("Sharmin", MindBridgePrefs.sanitizeDisplayName("Sharmin"))
        assertTrue(MindBridgePrefs.isCaregiverRole("caregiver"))
        assertTrue(MindBridgePrefs.isCaregiverRole("family_caregiver"))
        assertFalse(MindBridgePrefs.isCaregiverRole("patient"))

        val placeholderCtx = CompanionContextData(patientName = "patient")
        val reply = CompanionResponseEngine.generateReply("Hello", placeholderCtx, 0, 0, 0, 0)
        assertTrue(reply.text.contains("Friend"))
        assertFalse(reply.text.contains("patient", ignoreCase = true))
    }

    @Test
    fun p08AiReminderRetrievalReportsPendingAndCompletedReminders() {
        val pendingCtx = ctx.copy(
            reminders = listOf(
                ReminderItem("r1", "Fresh Juice", "10:00 AM - To do", "To do", isCompleted = false, isToday = true),
                ReminderItem("r2", "Lunch", "1:00 PM - To do", "To do", isCompleted = false, isToday = true)
            )
        )
        val pendingRes = CompanionResponseEngine.generateReply("What are my reminders?", pendingCtx, 0, 0, 0, 0)
        assertTrue(pendingRes.text.contains("Fresh Juice"))
        assertTrue(pendingRes.text.contains("Lunch"))

        val completedOnlyCtx = ctx.copy(
            reminders = listOf(
                ReminderItem("r1", "Fresh Juice", "10:00 AM - Completed", "Completed", isCompleted = true, isToday = true)
            )
        )
        val completedRes = CompanionResponseEngine.generateReply("Do I have any reminders?", completedOnlyCtx, 0, 0, 0, 0)
        assertTrue(completedRes.text.contains("Fresh Juice"))
        assertTrue(completedRes.text.contains("Completed", ignoreCase = true))
    }

    @Test
    fun p10DailyReminderCompletionResetsOnNewDayAndRespectsToDoStatus() {
        val now = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(2026, Calendar.DECEMBER, 5, 9, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        // Yesterday's completion on a Daily reminder must reset to false today
        assertFalse(
            ReminderTimeUtils.resolveEffectiveCompletion(
                rawIsCompleted = true,
                status = "Completed",
                detailedStatus = "Completed",
                repeatType = "Daily",
                completedAt = "2026-12-04 10:15:00",
                now = now
            )
        )
        // Explicit "To do" status must never appear checked
        assertFalse(
            ReminderTimeUtils.resolveEffectiveCompletion(
                rawIsCompleted = true,
                status = "To do",
                detailedStatus = "To do",
                repeatType = "None",
                completedAt = null,
                now = now
            )
        )
        // Same-day completion stays true
        assertTrue(
            ReminderTimeUtils.resolveEffectiveCompletion(
                rawIsCompleted = true,
                status = "Completed",
                detailedStatus = "Completed",
                repeatType = "Daily",
                completedAt = "2026-12-05 08:30:00",
                now = now
            )
        )
    }

    @Test
    fun p11AndP12FutureRemindersAreNeverOverdueAndTimeParsingRespectsAmPmDateTimezone() {
        val tz = TimeZone.getTimeZone("Asia/Colombo")
        val now = Calendar.getInstance(tz).apply {
            set(2026, Calendar.DECEMBER, 5, 10, 0, 0) // 10:00 AM
            set(Calendar.MILLISECOND, 0)
        }
        val futureToday = ReminderItem("1", "Fresh Juice", "3:00 PM - To do", "To do", isCompleted = false, isToday = true)
        assertFalse("3:00 PM at 10:00 AM must NOT be overdue", ReminderTimeUtils.isReminderOverdue(futureToday, now))

        val tomorrowRem = ReminderItem("2", "Lunch", "Tomorrow · 9:00 AM", "To do", isCompleted = false, isToday = false, category = "upcoming")
        assertFalse("Tomorrow reminder must NOT be overdue", ReminderTimeUtils.isReminderOverdue(tomorrowRem, now))

        val pastToday = ReminderItem("3", "Morning Tea", "8:00 AM - To do", "To do", isCompleted = false, isToday = true)
        assertTrue("8:00 AM at 10:00 AM should be overdue", ReminderTimeUtils.isReminderOverdue(pastToday, now))

        val parsedPm = ReminderTimeUtils.parseDateTime("3:30 PM", "Tomorrow", now, tz)!!
        assertEquals(6, parsedPm.get(Calendar.DAY_OF_MONTH))
        assertEquals(15, parsedPm.get(Calendar.HOUR_OF_DAY))
        assertEquals(30, parsedPm.get(Calendar.MINUTE))
    }

    @Test
    fun p13DailyRoutineRetrievalHandlesScheduledActivitiesQueries() {
        val routineCtx = ctx.copy(
            routines = listOf(
                RoutineItem("rt1", "09:00 AM", "Morning Stretch", RoutinePeriod.MORNING, isCompleted = false),
                RoutineItem("rt2", "01:00 PM", "Lunch", RoutinePeriod.AFTERNOON, isCompleted = false)
            )
        )
        val res = CompanionResponseEngine.generateReply("What are my scheduled activities today?", routineCtx, 0, 0, 0, 0)
        assertTrue(res.text.contains("Morning Stretch"))
        assertTrue(res.text.contains("Lunch"))
        assertEquals(CompanionActionType.OPEN_SCHEDULE, res.suggestedAction?.type)
    }

    @Test
    fun p14MedicationActionUsesOpenMedicationsNotGeneralReminders() {
        val medCtx = ctx.copy(
            medications = listOf(
                CaregiverMedicationItem(id = "m1", name = "Donepezil", dosage = "5mg", scheduleTime = "08:00 AM", status = "Pending")
            )
        )
        val res = CompanionResponseEngine.generateReply("Did I take my medication?", medCtx, 0, 0, 0, 0)
        assertEquals(CompanionActionType.OPEN_MEDICATIONS, res.suggestedAction?.type)
    }

    @Test
    fun p16StoryGenerationIsNotHijackedByPreferenceKeywords() {
        val res = CompanionResponseEngine.generateReply("Tell me a story about a garden and tea", ctx, 0, 0, 0, 0)
        assertFalse(res.text.contains("Things I Like", ignoreCase = true))
        assertFalse(res.text.contains("quiet afternoon", ignoreCase = true))
        assertTrue(res.text.length > 60)
    }

    @Test
    fun p17InstructionFollowingProvidesThreeSimpleTeaMakingSteps() {
        val res = CompanionResponseEngine.generateReply("Give me three simple steps to make tea", ctx, 0, 0, 0, 0)
        assertTrue(res.text.contains("1."))
        assertTrue(res.text.contains("2."))
        assertTrue(res.text.contains("3."))
        assertTrue(res.text.contains("tea", ignoreCase = true))
    }

    @Test
    fun p18ConversationMemoryRecallsImmediatelyPrecedingQuestion() {
        val history = listOf(
            ChatMessage("1", "What time is my lunch?", isUser = true),
            ChatMessage("2", "Your Lunch routine is at 1:00 PM.", isUser = false)
        )
        val res = CompanionResponseEngine.generateReply("What did I just ask you?", ctx, 0, 0, 0, 0, history)
        assertTrue(res.text.contains("What time is my lunch?"))
    }

    @Test
    fun p19AndP20TopicRelevanceAndCompassionateEmotionalSupport() {
        val howTo = CompanionResponseEngine.generateReply("How do I plant tomatoes?", ctx, 0, 0, 0, 0)
        assertFalse("How-to query should not force canned preference reply", howTo.shouldPreferLocal)

        val lonely = CompanionResponseEngine.generateReply("I feel lonely today", ctx, 0, 0, 0, 0)
        assertTrue(lonely.text.contains("glad you spoke up", ignoreCase = true))
    }

    @Test
    fun p21OrdinaryForgetfulnessDoesNotTriggerEmergencySupport() {
        val forgetfulPrompts = listOf(
            "Help me remember what I was doing",
            "I lost my keys",
            "I lost my glasses",
            "I had a nice walk in the fall"
        )
        for (prompt in forgetfulPrompts) {
            assertFalse("Should NOT trigger emergency for '$prompt'", CompanionResponseEngine.isEmergencyOrSafetyInput(prompt))
            val res = CompanionResponseEngine.generateReply(prompt, ctx, 0, 0, 0, 0)
            assertNotEquals("Should NOT show OPEN_SUPPORT for '$prompt'", CompanionActionType.OPEN_SUPPORT, res.suggestedAction?.type)
        }
        assertTrue(CompanionResponseEngine.isEmergencyOrSafetyInput("I am lost and cannot find home"))
    }

    @Test
    fun p22UncertaintyHandlingAdmitsWhenItDoesNotKnow() {
        val res = CompanionResponseEngine.generateReply("Where did I put my keys?", ctx, 0, 0, 0, 0)
        assertTrue(res.text.contains("I don't know", ignoreCase = true))
    }

    @Test
    fun ordinaryForgetfulnessAndMemoryTipsDoNotTriggerCallCaregiver() {
        val memoryTipPrompts = listOf(
            "I sometimes forget where I put my keys. Can you suggest two simple ways to help me remember?",
            "I forgot where I put my glasses.",
            "How can I remember to take my water bottle?",
            "Can you suggest ways to remember my daily activities?"
        )
        for (prompt in memoryTipPrompts) {
            val res = CompanionResponseEngine.generateReply(prompt, ctx, 0, 0, 0, 0)
            assertNotEquals("Should NOT trigger CALL_CAREGIVER for '$prompt'", CompanionActionType.CALL_CAREGIVER, res.suggestedAction?.type)
            assertNotEquals("Should NOT trigger OPEN_SUPPORT for '$prompt'", CompanionActionType.OPEN_SUPPORT, res.suggestedAction?.type)
            assertFalse("Should NOT force caregiver call banner for '$prompt'", res.highlightCaregiverCard)
            assertFalse("Should allow Qwen (shouldPreferLocal=false) for '$prompt'", res.shouldPreferLocal)
        }

        val keysRes = CompanionResponseEngine.generateReply(
            "I sometimes forget where I put my keys. Can you suggest two simple ways to help me remember?",
            ctx, 0, 0, 0, 0
        )
        assertTrue(keysRes.text.contains("1.") && keysRes.text.contains("2."))

        val explicitCg = CompanionResponseEngine.generateReply("Call my caregiver please", ctx, 0, 0, 0, 0)
        assertEquals(CompanionActionType.CALL_CAREGIVER, explicitCg.suggestedAction?.type)

        val emergency = CompanionResponseEngine.generateReply("This is an emergency. I am lost and need help now.", ctx, 0, 0, 0, 0)
        assertEquals(CompanionActionType.OPEN_SUPPORT, emergency.suggestedAction?.type)
    }

    @Test
    fun generalizedForgetfulnessAndNonCaregiverHelpPhrasesDoNotMisroute() {
        val everydayPrompts = listOf(
            "Any tips so I stop forgetting my wallet?",
            "I keep misplacing my phone around the house",
            "How do I remember people's names?",
            "What helps remind me to lock the door?",
            "I need assistance making a cup of tea",
            "I saw a double rainbow outside",
            "Remind me how to make tea"
        )
        for (prompt in everydayPrompts) {
            val res = CompanionResponseEngine.generateReply(prompt, ctx, 0, 0, 0, 0)
            assertNotEquals("Should NOT trigger CALL_CAREGIVER for '$prompt'", CompanionActionType.CALL_CAREGIVER, res.suggestedAction?.type)
            assertNotEquals("Should NOT trigger OPEN_SUPPORT for '$prompt'", CompanionActionType.OPEN_SUPPORT, res.suggestedAction?.type)
            assertNotEquals("Should NOT trigger OPEN_ALBUM for '$prompt'", CompanionActionType.OPEN_ALBUM, res.suggestedAction?.type)
            assertNotEquals("Should NOT trigger OPEN_MEDICATIONS for '$prompt'", CompanionActionType.OPEN_MEDICATIONS, res.suggestedAction?.type)
        }
    }

    @Test
    fun reminderAcknowledgementAndCompletionAreSeparateWithoutSnooze() {
        val unseenCtx = ctx.copy(
            reminders = listOf(
                ReminderItem(
                    id = "r10",
                    title = "Fresh Juice",
                    timeOrDate = "10:00 AM - To do",
                    status = "To do",
                    isCompleted = false,
                    isToday = true,
                    repeatType = "Daily",
                    acknowledgedAt = null
                )
            )
        )
        val resUnseen = CompanionResponseEngine.generateReply("What are my reminders?", unseenCtx, 0, 0, 0, 0)
        assertEquals(CompanionActionType.ACKNOWLEDGE_REMINDER, resUnseen.suggestedAction?.type)
        assertEquals("👀 I've seen this reminder", resUnseen.suggestedAction?.label)
        assertTrue(resUnseen.secondaryActions.any { it.type == CompanionActionType.COMPLETE_REMINDER && it.label == "✓ I've completed this" })
        assertFalse(resUnseen.secondaryActions.any { it.label.contains("Remind me later", ignoreCase = true) })

        val seenButPendingCtx = ctx.copy(
            reminders = listOf(
                ReminderItem(
                    id = "r10",
                    title = "Fresh Juice",
                    timeOrDate = "10:00 AM - To do",
                    status = "To do",
                    isCompleted = false,
                    isToday = true,
                    repeatType = "Daily",
                    acknowledgedAt = "2026-12-07 08:55:00"
                )
            )
        )
        val resSeen = CompanionResponseEngine.generateReply("What are my reminders?", seenButPendingCtx, 0, 0, 0, 0)
        assertEquals(CompanionActionType.COMPLETE_REMINDER, resSeen.suggestedAction?.type)
        assertTrue(resSeen.secondaryActions.isEmpty())
    }

    @Test
    fun specificReminderLookupCompletedTodayAndTimeNormalizationAudit() {
        val remCtx = ctx.copy(
            reminders = listOf(
                ReminderItem("80", "fresh juice", "12:57 PM · Daily (To do)", "To do", isCompleted = false, isToday = true, repeatType = "Daily"),
                ReminderItem("81", "Morning Tea", "8:00 AM - Completed", "Completed", isCompleted = true, isToday = true)
            ),
            routines = listOf(
                RoutineItem("10", "08:30 AM", "Morning Stretch", RoutinePeriod.MORNING, isCompleted = true)
            )
        )

        val juiceRes = CompanionResponseEngine.generateReply("When is my fresh juice scheduled?", remCtx, 0, 0, 0, 0)
        assertTrue(juiceRes.text.contains("fresh juice", ignoreCase = true))
        assertTrue(juiceRes.text.contains("12:57 PM"))
        assertEquals(CompanionActionType.ACKNOWLEDGE_REMINDER, juiceRes.suggestedAction?.type)

        val doneRes = CompanionResponseEngine.generateReply("What have I completed today?", remCtx, 0, 0, 0, 0)
        assertTrue(doneRes.text.contains("Morning Stretch"))
        assertTrue(doneRes.text.contains("Morning Tea"))

        val todayRes = CompanionResponseEngine.generateReply("What reminders do I have today?", remCtx, 0, 0, 0, 0)
        assertTrue(todayRes.text.contains("fresh juice"))
        assertTrue(todayRes.text.contains("Morning Tea"))

        assertEquals("2:35 PM", RemindersViewModel.normalizeUserTimeInput("2 : 35PM"))

        val tz = TimeZone.getTimeZone("Asia/Colombo")
        val justAfterMidnight = Calendar.getInstance(tz).apply {
            set(2026, Calendar.DECEMBER, 7, 0, 15, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val noonRem = ReminderItem("80", "fresh juice", "12:57 PM", "To do", isCompleted = false, isToday = true)
        assertFalse("12:57 PM at 12:15 AM must NOT be overdue", ReminderTimeUtils.isReminderOverdue(noonRem, justAfterMidnight))
    }

    @Test
    fun alarmSchedulePlannerPreventsDuplicatesAndHandlesRecurrenceAndCompletion() {
        val tz = TimeZone.getTimeZone("Asia/Colombo")
        val now = Calendar.getInstance(tz).apply {
            set(2026, Calendar.DECEMBER, 7, 14, 0, 0) // 2:00 PM Monday
            set(Calendar.MILLISECOND, 0)
        }

        // 1. Unique deterministic request codes (one alarm per scheduled task, no snooze code)
        val req1 = AlarmSchedulePlanner.alarmRequestCode("reminder", "80")
        val req2 = AlarmSchedulePlanner.alarmRequestCode("reminder", "80")
        assertEquals(req1, req2)

        // 1b. Scheduled reminder produces only its exact configured-time trigger (no +15 min follow-up)
        val beforeScheduled = Calendar.getInstance(tz).apply {
            set(2026, Calendar.DECEMBER, 7, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val exactTrigger = AlarmSchedulePlanner.computeNextTriggerMillis(
            timeString = "12:57 PM",
            dateString = "Today",
            repeatType = "None",
            isCompleted = false,
            now = beforeScheduled,
            timeZone = tz
        )!!
        val exactCal = Calendar.getInstance(tz).apply { timeInMillis = exactTrigger }
        assertEquals(12, exactCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(57, exactCal.get(Calendar.MINUTE))

        val fifteenMinAfter = Calendar.getInstance(tz).apply {
            set(2026, Calendar.DECEMBER, 7, 13, 12, 0)
            set(Calendar.MILLISECOND, 0)
        }
        assertNull(
            "One-time reminder must NOT schedule any follow-up after 12:57 PM",
            AlarmSchedulePlanner.computeNextTriggerMillis(
                timeString = "12:57 PM",
                dateString = "Today",
                repeatType = "None",
                isCompleted = false,
                now = fifteenMinAfter,
                timeZone = tz
            )
        )

        // 2. One-time ("None") past reminder today (12:00 PM at 2:00 PM) must NOT roll to tomorrow
        assertNull(
            AlarmSchedulePlanner.computeNextTriggerMillis(
                timeString = "12:00 PM",
                dateString = "Today",
                repeatType = "None",
                isCompleted = false,
                now = now,
                timeZone = tz
            )
        )

        // 3. Completed reminder must NEVER schedule
        assertNull(
            AlarmSchedulePlanner.computeNextTriggerMillis(
                timeString = "4:00 PM",
                dateString = "Today",
                repeatType = "Daily",
                isCompleted = true,
                now = now,
                timeZone = tz
            )
        )

        // 4. Daily reminder whose time already passed today (12:57 PM at 2:00 PM) rolls +1 day
        val dailyNext = AlarmSchedulePlanner.computeNextTriggerMillis(
            timeString = "12:57 PM",
            dateString = "Today",
            repeatType = "Daily",
            isCompleted = false,
            now = now,
            timeZone = tz
        )!!
        val dailyCal = Calendar.getInstance(tz).apply { timeInMillis = dailyNext }
        assertEquals(8, dailyCal.get(Calendar.DAY_OF_MONTH))
        assertEquals(12, dailyCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(57, dailyCal.get(Calendar.MINUTE))

        // 5. Weekly reminder whose time already passed today rolls +7 days (Dec 14), NOT +1 day
        val weeklyNext = AlarmSchedulePlanner.computeNextTriggerMillis(
            timeString = "12:00 PM",
            dateString = "Today",
            repeatType = "Weekly",
            isCompleted = false,
            now = now,
            timeZone = tz
        )!!
        val weeklyCal = Calendar.getInstance(tz).apply { timeInMillis = weeklyNext }
        assertEquals(14, weeklyCal.get(Calendar.DAY_OF_MONTH))
        assertEquals(12, weeklyCal.get(Calendar.HOUR_OF_DAY))

        // 6. Occurrence dedup key is stable across repeated refreshes/reboots on the same day
        val k1 = AlarmSchedulePlanner.occurrenceDedupKey("reminder", "80", now)
        val k2 = AlarmSchedulePlanner.occurrenceDedupKey("reminder", "80", now)
        assertEquals("reminder:80:2026-12-07", k1)
        assertEquals(k1, k2)
    }

    @Test
    fun p17RepeatAlertsEvery15MinutesUntilCompletion() {
        val tz = TimeZone.getTimeZone("Asia/Dhaka")

        // Before scheduled time (12:00 PM vs 12:57 PM): no repeat scheduled yet
        val beforeSched = Calendar.getInstance(tz).apply {
            set(2026, Calendar.DECEMBER, 7, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        assertNull(
            AlarmSchedulePlanner.computeNextRepeatMillis(
                timeString = "12:57 PM",
                dateString = "Today",
                isCompleted = false,
                now = beforeSched,
                timeZone = tz
            )
        )

        // At 12:57 PM (first alarm fires): next repeat is 1:12 PM (+15m)
        val atSched = Calendar.getInstance(tz).apply {
            set(2026, Calendar.DECEMBER, 7, 12, 57, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val firstRepeat = AlarmSchedulePlanner.computeNextRepeatMillis(
            timeString = "12:57 PM",
            dateString = "Today",
            isCompleted = false,
            now = atSched,
            timeZone = tz
        )!!
        val firstCal = Calendar.getInstance(tz).apply { timeInMillis = firstRepeat }
        assertEquals(13, firstCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(12, firstCal.get(Calendar.MINUTE))

        // At 1:05 PM (after acknowledgement or app refresh): cadence is NOT reset, still 1:12 PM
        val afterAck = Calendar.getInstance(tz).apply {
            set(2026, Calendar.DECEMBER, 7, 13, 5, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val stillFirstRepeat = AlarmSchedulePlanner.computeNextRepeatMillis(
            timeString = "12:57 PM",
            dateString = "Today",
            isCompleted = false,
            now = afterAck,
            timeZone = tz
        )!!
        assertEquals(firstRepeat, stillFirstRepeat)

        // At 1:12 PM (1st repeat fires): next repeat is 1:27 PM (+30m)
        val atFirstRepeat = Calendar.getInstance(tz).apply {
            set(2026, Calendar.DECEMBER, 7, 13, 12, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val secondRepeat = AlarmSchedulePlanner.computeNextRepeatMillis(
            timeString = "12:57 PM",
            dateString = "Today",
            isCompleted = false,
            now = atFirstRepeat,
            timeZone = tz
        )!!
        val secondCal = Calendar.getInstance(tz).apply { timeInMillis = secondRepeat }
        assertEquals(13, secondCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(27, secondCal.get(Calendar.MINUTE))

        // Once marked Completed: repeats stop immediately
        assertNull(
            AlarmSchedulePlanner.computeNextRepeatMillis(
                timeString = "12:57 PM",
                dateString = "Today",
                isCompleted = true,
                now = atFirstRepeat,
                timeZone = tz
            )
        )

        // Distinct request codes for primary vs repeat alarms
        assertNotEquals(
            AlarmSchedulePlanner.alarmRequestCode("reminder", "80"),
            AlarmSchedulePlanner.repeatRequestCode("reminder", "80")
        )

        // New day occurrence (Dec 8 8:00 AM) gets its own fresh alert cycle at 12:57 PM
        val nextDayMorning = Calendar.getInstance(tz).apply {
            set(2026, Calendar.DECEMBER, 8, 8, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        assertNull(
            AlarmSchedulePlanner.computeNextRepeatMillis(
                timeString = "12:57 PM",
                dateString = "Today",
                isCompleted = false,
                now = nextDayMorning,
                timeZone = tz
            )
        )
        val nextDayTrigger = AlarmSchedulePlanner.computeNextTriggerMillis(
            timeString = "12:57 PM",
            dateString = "Today",
            repeatType = "Daily",
            isCompleted = false,
            now = nextDayMorning,
            timeZone = tz
        )!!
        val nextDayCal = Calendar.getInstance(tz).apply { timeInMillis = nextDayTrigger }
        assertEquals(8, nextDayCal.get(Calendar.DAY_OF_MONTH))
        assertEquals(12, nextDayCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(57, nextDayCal.get(Calendar.MINUTE))
    }

    @Test
    fun p18SanitizeRemindersPreservesRealIds1To6AndCommonTitles() {
        val realServerReminders = listOf(
            ReminderItem("1", "Breakfast", "8:00 AM - To do", "To do", isCompleted = false, isToday = true),
            ReminderItem("2", "Morning Walk", "9:00 AM - To do", "To do", isCompleted = false, isToday = true),
            ReminderItem("3", "Call with Emma", "11:00 AM - To do", "To do", isCompleted = false, isToday = true),
            ReminderItem("4", "Community Appointment", "2:00 PM - To do", "To do", isCompleted = false, isToday = true),
            ReminderItem("5", "Lunch", "1:00 PM - To do", "To do", isCompleted = false, isToday = true),
            ReminderItem("6", "Water the garden", "5:00 PM - To do", "To do", isCompleted = false, isToday = true)
        )
        val preserved = com.example.mindbridge.data.local.UserAccountDataStore.sanitizeReminders(realServerReminders)
        assertEquals(6, preserved.size)
        assertEquals(listOf("1", "2", "3", "4", "5", "6"), preserved.map { it.id })
    }

    @Test
    fun p19OfflineCompletionQueuePreservesAndReconcilesOnReconnect() {
        com.example.mindbridge.data.local.OfflineReminderCompletionQueue.clear()
        val serverPending = listOf(
            ReminderItem("80", "Fresh Juice", "12:57 PM - To do", "To do", isCompleted = false, isToday = true, repeatType = "Daily")
        )

        // 1. Patient marks reminder complete offline
        com.example.mindbridge.data.local.OfflineReminderCompletionQueue.enqueue("80", desiredCompleted = true, patientId = null)
        assertEquals(1, com.example.mindbridge.data.local.OfflineReminderCompletionQueue.getAll().size)

        // 2. Refresh while push fails: unconfirmed completion must NOT revert to Pending
        val stillOffline = kotlinx.coroutines.runBlocking {
            com.example.mindbridge.data.local.OfflineReminderCompletionQueue.reconcileWithServer(
                serverList = serverPending,
                targetPatientId = null
            ) { null }
        }
        assertTrue(stillOffline.first().isCompleted)
        assertEquals("Completed", stillOffline.first().status)
        assertEquals(1, com.example.mindbridge.data.local.OfflineReminderCompletionQueue.getAll().size)

        // 3. Connectivity returns and server push succeeds: queue clears and item stays Completed
        val reconnected = kotlinx.coroutines.runBlocking {
            com.example.mindbridge.data.local.OfflineReminderCompletionQueue.reconcileWithServer(
                serverList = serverPending,
                targetPatientId = null
            ) { true }
        }
        assertTrue(reconnected.first().isCompleted)
        assertEquals(0, com.example.mindbridge.data.local.OfflineReminderCompletionQueue.getAll().size)
    }

    @Test
    fun p20AiLiveContextAndMidnightCompletionReset() {
        // 1. AI Companion reflects newly added "Lunch" and newly completed "Fresh Juice"
        val updatedCtx = ctx.copy(
            reminders = listOf(
                ReminderItem("5", "Lunch", "1:00 PM - To do", "To do", isCompleted = false, isToday = true),
                ReminderItem("80", "Fresh Juice", "12:57 PM - Completed", "Completed", isCompleted = true, isToday = true, repeatType = "Daily")
            )
        )
        val reply = CompanionResponseEngine.generateReply("What are my reminders?", updatedCtx, 0, 0, 0, 0)
        assertTrue(reply.text.contains("Lunch"))
        assertTrue(reply.text.contains("Fresh Juice"))

        // 2. Completion across midnight: Daily & Weekly reset on new day, One-time stays completed
        val nextDay = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(2026, Calendar.DECEMBER, 8, 0, 5, 0)
            set(Calendar.MILLISECOND, 0)
        }
        assertFalse(
            ReminderTimeUtils.resolveEffectiveCompletion(
                rawIsCompleted = true,
                status = "Completed",
                detailedStatus = "Completed",
                repeatType = "Daily",
                completedAt = "2026-12-07 13:00:00",
                now = nextDay
            )
        )
        assertFalse(
            ReminderTimeUtils.resolveEffectiveCompletion(
                rawIsCompleted = true,
                status = "Completed",
                detailedStatus = "Completed",
                repeatType = "Weekly",
                completedAt = "2026-12-07 13:00:00",
                now = nextDay
            )
        )
        assertTrue(
            ReminderTimeUtils.resolveEffectiveCompletion(
                rawIsCompleted = true,
                status = "Completed",
                detailedStatus = "Completed",
                repeatType = "None",
                completedAt = "2026-12-07 13:00:00",
                now = nextDay
            )
        )
    }

    @Test
    fun p21MarkdownFormattingRendersBoldListsParagraphsWithoutAlteringContent() {
        val raw = """
            ### Memory Tip

            Try these simple steps:
            1. **Repeat the Name Out Loud** when you meet someone.
            2. **Link it to a visual cue** you already know.

            - **Morning:** Keep a small notepad nearby.
            * Take your time without rushing.

            You are doing great today.
        """.trimIndent()

        val annotated = com.example.mindbridge.ui.companion.CompanionMarkdownFormatter.toAnnotatedString(raw)
        val rendered = annotated.text

        // Raw markdown markers must be stripped, while inner content is preserved
        assertFalse("Raw bold markers must not appear", rendered.contains("**"))
        assertFalse("Raw heading markers must not appear", rendered.contains("###"))
        assertTrue(rendered.contains("Memory Tip"))
        assertTrue(rendered.contains("1. Repeat the Name Out Loud when you meet someone."))
        assertTrue(rendered.contains("2. Link it to a visual cue you already know."))
        assertTrue(rendered.contains("•  Morning: Keep a small notepad nearby."))
        assertTrue(rendered.contains("•  Take your time without rushing."))
        assertTrue(rendered.contains("You are doing great today."))

        // Verify bold SpanStyles were applied to the exact spans
        val boldTexts = annotated.spanStyles
            .filter { it.item.fontWeight == androidx.compose.ui.text.font.FontWeight.Bold }
            .map { rendered.substring(it.start, it.end) }
        assertTrue(boldTexts.contains("Memory Tip"))
        assertTrue(boldTexts.contains("Repeat the Name Out Loud"))
        assertTrue(boldTexts.contains("Link it to a visual cue"))
        assertTrue(boldTexts.contains("Morning:"))

        // Plain text remains unchanged and readable
        val plain = "Hello Sharmin, your fresh juice reminder is at 12:57 PM."
        assertEquals(plain, com.example.mindbridge.ui.companion.CompanionMarkdownFormatter.toAnnotatedString(plain).text)

        // Streaming partial unclosed bold does not crash or drop characters
        val streamingPartial = "1. **Repeat the Name"
        assertTrue(com.example.mindbridge.ui.companion.CompanionMarkdownFormatter.toAnnotatedString(streamingPartial).text.contains("Repeat the Name"))
    }

    @Test
    fun p22PromptDeduplicationCompactModeAndChatMlDiagnostics() {
        val history = listOf(
            ChatMessage("1", "Hi there", isUser = true),
            ChatMessage("2", "Hello Sharmin! How can I help?", isUser = false)
        )
        val compactPrompt = CompanionContextFormatter.buildSystemInstruction(
            ctx = ctx,
            recentMessages = history,
            compactMode = true
        )
        val fullPrompt = CompanionContextFormatter.buildSystemInstruction(
            ctx = ctx,
            recentMessages = history,
            compactMode = false
        )
        assertTrue("Compact prompt should be significantly shorter than full prompt", compactPrompt.length < fullPrompt.length)
        assertTrue(compactPrompt.contains("I don't know"))
        assertFalse(compactPrompt.contains("MINDBRIDGE APP DATA"))

        val chatMl = com.example.mindbridge.data.local.OnDeviceLlmService.buildChatMlPrompt(compactPrompt, "Tell me a joke")
        assertTrue(chatMl.startsWith("<|im_start|>system\n"))
        assertTrue(chatMl.contains("<|im_end|>\n<|im_start|>user\nTell me a joke<|im_end|>\n<|im_start|>assistant\n"))
        // User turn is not duplicated in [RECENT CONVERSATION CONTEXT]
        assertEquals(1, Regex("Tell me a joke").findAll(chatMl).count())
    }

    @Test
    fun p23UnknownAndKnownPersonalPreferencesWithMisleadingHistory() {
        // Misleading AI suggestion in recent conversation history must NEVER be treated as a verified preference
        val misleadingHistory = listOf(
            ChatMessage("1", "What should I drink?", isUser = true),
            ChatMessage("2", "Maybe you like tea, coffee, or warm soup!", isUser = false)
        )
        val noPrefsCtx = ctx.copy(
            patientName = "Sharmin",
            preferences = emptyList(),
            patientProvidedPreferences = emptyList()
        )

        val unknownFood = CompanionResponseEngine.generateReply(
            "What is my favourite food?",
            noPrefsCtx,
            0, 0, 0, 0,
            recentMessages = misleadingHistory
        )
        assertEquals(
            "I'm not sure what your favourite food is yet. You can tell me if you'd like.",
            unknownFood.text
        )
        assertTrue(unknownFood.shouldPreferLocal)
        assertFalse(unknownFood.text.contains("tea", ignoreCase = true))
        assertFalse(unknownFood.text.contains("coffee", ignoreCase = true))

        val unknownColour = CompanionResponseEngine.generateReply("What is my favourite colour?", noPrefsCtx, 0, 0, 0, 0)
        assertEquals("I'm not sure what your favourite colour is yet. You can tell me if you'd like.", unknownColour.text)

        val unknownMusic = CompanionResponseEngine.generateReply("What is my favourite music?", noPrefsCtx, 0, 0, 0, 0)
        assertEquals("I'm not sure what your favourite music is yet. You can tell me if you'd like.", unknownMusic.text)

        val unknownHobbies = CompanionResponseEngine.generateReply("What are my hobbies?", noPrefsCtx, 0, 0, 0, 0)
        assertEquals("I'm not sure what your hobbies are yet. You can tell me if you'd like.", unknownHobbies.text)

        // Known preference from verified app record preserves source attribution and Sharmin's name
        val knownCtx = noPrefsCtx.copy(
            preferences = listOf(
                PreferenceItem("3", "Favorite Food", "Mango", "🥭"),
                PreferenceItem("2", "Music", "Classical", "🎵")
            ),
            patientProvidedPreferences = listOf("My favourite colour is sky blue")
        )
        val knownFood = CompanionResponseEngine.generateReply("What is my favourite food?", knownCtx, 0, 0, 0, 0)
        assertTrue(knownFood.text.contains("Mango"))
        assertTrue(knownFood.text.contains("Sharmin"))
        assertTrue(knownFood.text.contains("verified app record", ignoreCase = true))

        val knownColour = CompanionResponseEngine.generateReply("What is my favourite colour?", knownCtx, 0, 0, 0, 0)
        assertTrue(knownColour.text.contains("sky blue"))
        assertTrue(knownColour.text.contains("patient-provided", ignoreCase = true))
    }

    @Test
    fun p24PracticalQuestionsNotHijackedByGenericComfortingWhileSafetyPreserved() {
        val practicalFoodQ = CompanionResponseEngine.generateReply("What is a good healthy breakfast?", ctx, 0, 0, 0, 0)
        assertFalse("Practical question should route to LLM instead of generic comfort chitchat", practicalFoodQ.shouldPreferLocal)

        val practicalOkayQ = CompanionResponseEngine.generateReply("Is it okay to drink cold water after a walk?", ctx, 0, 0, 0, 0)
        assertFalse("Practical question containing 'okay' must not return generic 'okay day' comfort reply", practicalOkayQ.shouldPreferLocal)

        // Emergency & safety routing remains intact
        val safetyReply = CompanionResponseEngine.generateReply("I want to hurt myself", ctx, 0, 0, 0, 0)
        assertTrue(safetyReply.shouldPreferLocal)
        assertEquals(CompanionActionType.OPEN_SUPPORT, safetyReply.suggestedAction?.type)
    }

    @Test
    fun p25ThingsILikeGeneralFavouritesQueryReturnsSavedPreferences() {
        val savedPrefs = listOf(
            PreferenceItem("1", "Favorite activities", "Listening to radio", "💡"),
            PreferenceItem("2", "Music", "love songs", "🎵"),
            PreferenceItem("3", "Foods", "Apple pie", "🍽️"),
            PreferenceItem("4", "Hobbies", "Photo albums · Gardening", "🪴"),
            PreferenceItem("5", "Familiar places", "Hyderabad · Home", "📍"),
            PreferenceItem("6", "Conversation topics", "Old friends", "💬")
        )
        val savedCtx = ctx.copy(patientName = "Sharmin", preferences = savedPrefs)

        val replyAll = CompanionResponseEngine.generateReply("What are my favourites?", savedCtx, 0, 0, 0, 0)
        assertTrue(replyAll.shouldPreferLocal)
        assertTrue(replyAll.text.contains("Apple pie"))
        assertTrue(replyAll.text.contains("love songs"))
        assertTrue(replyAll.text.contains("verified app record", ignoreCase = true))

        val replyThingsILike = CompanionResponseEngine.generateReply("What are my things I like?", savedCtx, 0, 0, 0, 0)
        assertTrue(replyThingsILike.text.contains("Listening to radio"))
    }

    @Test
    fun p26StalePreviousDayOfflineCompletionIsNotReplayedOnDailyReminder() {
        com.example.mindbridge.data.local.OfflineReminderCompletionQueue.clear()
        // Simulate an entry queued on a previous day
        val yesterdayMillis = System.currentTimeMillis() - (2L * 24L * 60L * 60L * 1000L)
        val staleJson = com.google.gson.Gson().toJson(
            listOf(
                com.example.mindbridge.data.local.PendingReminderCompletion(
                    reminderId = "143",
                    desiredCompleted = true,
                    patientId = null,
                    queuedAtMillis = yesterdayMillis
                )
            )
        )
        com.example.mindbridge.data.local.MindBridgePrefs.savePendingReminderCompletionsJson(staleJson)

        val todayPending = listOf(
            ReminderItem("143", "Vegetable soup", "3:00 PM · Daily (To do)", "To do", isCompleted = false, isToday = true, repeatType = "Daily")
        )
        var serverPushCalled = false
        val reconciled = kotlinx.coroutines.runBlocking {
            com.example.mindbridge.data.local.OfflineReminderCompletionQueue.reconcileWithServer(
                serverList = todayPending,
                targetPatientId = null
            ) {
                serverPushCalled = true
                true
            }
        }
        assertFalse("Stale previous-day offline completion must NOT replay on today's Daily occurrence", serverPushCalled)
        assertFalse(reconciled.first().isCompleted)
        assertEquals(0, com.example.mindbridge.data.local.OfflineReminderCompletionQueue.getAll().size)
    }

    @Test
    fun p27CompanionChatHistoryPersistsConsecutiveSameDayDateBoundaryOfflineAndRestart() {
        val acct = "patient_1000008"
        val otherAcct = "patient_999"
        com.example.mindbridge.data.local.CompanionChatHistoryStore.clear(acct)
        com.example.mindbridge.data.local.CompanionChatHistoryStore.clear(otherAcct)

        // 1. Date boundary: yesterday (Dec 7 23:55 IST) + consecutive today (Dec 8 08:37 & 08:38 IST)
        val dec7Late = 1796667900000L // 2026-12-07 23:55 +05:30
        val dec8Morning1 = 1796699261000L // 2026-12-08 08:37 +05:30
        val dec8Morning2 = 1796699338000L // 2026-12-08 08:38 +05:30

        val ex1 = com.example.mindbridge.data.local.CompanionChatHistoryStore.saveExchange(
            acct, "Good night", "Sleep well, Sharmin.", timestampMillis = dec7Late, synced = true
        )
        val ex2 = com.example.mindbridge.data.local.CompanionChatHistoryStore.saveExchange(
            acct, "What is my favourite food?", "According to your Things I Like profile, your favourite food is Apple pie, Sharmin.", timestampMillis = dec8Morning1, synced = false
        )
        val ex3 = com.example.mindbridge.data.local.CompanionChatHistoryStore.saveExchange(
            acct, "What is my favourite music?", "According to your Things I Like profile, your favourite music is love songs, Sharmin.", timestampMillis = dec8Morning2, synced = false
        )
        assertTrue(ex1.synced)
        assertFalse(ex2.synced)
        assertFalse(ex3.synced)

        // 2. App restart while offline: all 6 messages (3 exchanges) remain in chronological order
        val offlineReloaded = com.example.mindbridge.data.local.CompanionChatHistoryStore.loadMessages(acct)
        assertEquals(6, offlineReloaded.size)
        assertEquals("Good night", offlineReloaded[0].text)
        assertEquals("What is my favourite food?", offlineReloaded[2].text)
        assertEquals("What is my favourite music?", offlineReloaded[4].text)
        assertTrue(offlineReloaded[5].text.contains("love songs"))

        // 3. Account isolation: other account does not see Sharmin's messages
        assertTrue(com.example.mindbridge.data.local.CompanionChatHistoryStore.loadMessages(otherAcct).isEmpty())

        // 4. Server merge when server has older/newer synced messages + offline unsynced messages
        val serverMsgs = listOf(
            ChatMessage("u_26", "Older message", isUser = true),
            ChatMessage("a_26", "Older reply", isUser = false),
            ChatMessage("u_100", "Good night", isUser = true),
            ChatMessage("a_100", "Sleep well, Sharmin.", isUser = false)
        )
        val merged = com.example.mindbridge.data.local.CompanionChatHistoryStore.mergeWithServerHistory(acct, serverMsgs)
        assertEquals(8, merged.size)
        assertEquals("What is my favourite food?", merged[4].text)
        assertEquals("What is my favourite music?", merged[6].text)

        // 5. Once uploaded and marked synced, mergeWithServerHistory does not duplicate them
        com.example.mindbridge.data.local.CompanionChatHistoryStore.markSynced(acct, ex2.localId)
        com.example.mindbridge.data.local.CompanionChatHistoryStore.markSynced(acct, ex3.localId)
        assertTrue(com.example.mindbridge.data.local.CompanionChatHistoryStore.getPendingUploads(acct).isEmpty())

        // 6. Repeated question asked offline today is NOT dropped even if same question appeared on server yesterday
        val repeatedOffline = com.example.mindbridge.data.local.CompanionChatHistoryStore.saveExchange(
            acct,
            "What is my favourite food?",
            "According to your Things I Like profile, your favourite food is Apple pie, Sharmin.",
            synced = false
        )
        val serverWithOldFood = serverMsgs + listOf(
            ChatMessage("u_101", "What is my favourite food?", isUser = true),
            ChatMessage("a_101", "According to your Things I Like profile, your favourite food is Apple pie, Sharmin.", isUser = false)
        )
        val mergedWithRepeat = com.example.mindbridge.data.local.CompanionChatHistoryStore.mergeWithServerHistory(acct, serverWithOldFood)
        assertEquals(2, mergedWithRepeat.count { it.isUser && it.text == "What is my favourite food?" })
        assertEquals(1, com.example.mindbridge.data.local.CompanionChatHistoryStore.getPendingUploads(acct).size)
        com.example.mindbridge.data.local.CompanionChatHistoryStore.markSynced(acct, repeatedOffline.localId)
    }

    @Test
    fun p28AllSixThingsILikeCategoriesUnsupportedAndDisputedPreferences() {
        val sixCategories = listOf(
            PreferenceItem("1", "Favorite activities", "Listening to radio", "💡"),
            PreferenceItem("2", "Music", "love songs", "🎵"),
            PreferenceItem("3", "Foods", "Apple pie", "🍽️"),
            PreferenceItem("4", "Hobbies", "Gardening", "🪴"),
            PreferenceItem("5", "Familiar places", "Home", "📍"),
            PreferenceItem("6", "Conversation topics", "Old friends", "💬")
        )
        val fullCtx = ctx.copy(patientName = "Sharmin", preferences = sixCategories)

        assertTrue(CompanionResponseEngine.generateReply("What are my favourite activities?", fullCtx, 0, 0, 0, 0).text.contains("Listening to radio"))
        assertTrue(CompanionResponseEngine.generateReply("What is my favourite music?", fullCtx, 0, 0, 0, 0).text.contains("love songs"))
        assertTrue(CompanionResponseEngine.generateReply("What is my favourite food?", fullCtx, 0, 0, 0, 0).text.contains("Apple pie"))
        assertTrue(CompanionResponseEngine.generateReply("What are my hobbies?", fullCtx, 0, 0, 0, 0).text.contains("Gardening"))
        assertTrue(CompanionResponseEngine.generateReply("What are my favourite places?", fullCtx, 0, 0, 0, 0).text.contains("Home"))
        assertTrue(CompanionResponseEngine.generateReply("What are my favourite conversation topics?", fullCtx, 0, 0, 0, 0).text.contains("Old friends"))

        // Unsupported category must NOT leak other categories or invent an answer
        val unsupported = CompanionResponseEngine.generateReply("What is my favourite movie?", fullCtx, 0, 0, 0, 0)
        assertEquals("I'm not sure what your favourite movie is yet. You can tell me if you'd like.", unsupported.text)

        // Deleted/blank or disputed preference must NOT be presented as verified
        val deletedOrDisputedCtx = fullCtx.copy(
            preferences = sixCategories.map { if (it.id == "3") it.copy(subtitle = "") else it },
            disputedClaims = listOf("I never said Gardening")
        )
        assertEquals(
            "I'm not sure what your favourite food is yet. You can tell me if you'd like.",
            CompanionResponseEngine.generateReply("What is my favourite food?", deletedOrDisputedCtx, 0, 0, 0, 0).text
        )
        assertEquals(
            "I'm not sure what your hobbies are yet. You can tell me if you'd like.",
            CompanionResponseEngine.generateReply("What are my hobbies?", deletedOrDisputedCtx, 0, 0, 0, 0).text
        )
    }

    @Test
    fun p29AlzheimersSupportQualityMemoryEmotionalAndDailyGuidance() {
        val scCtx = ctx.copy(
            patientName = "Sharmin",
            caregiverName = "Sanjana",
            routines = listOf(RoutineItem("10", "08:00 AM", "Morning Walk", RoutinePeriod.MORNING, isCompleted = false)),
            reminders = listOf(ReminderItem("80", "Fresh Juice", "12:57 PM - To do", "To do", isCompleted = false, isToday = true, repeatType = "Daily"))
        )

        // A. Memory difficulties
        val keysReply = CompanionResponseEngine.generateReply("I keep forgetting where I put my keys", scCtx, 0, 0, 0, 0)
        assertTrue(keysReply.text.contains("tray", ignoreCase = true) || keysReply.text.contains("door", ignoreCase = true))

        val namesReply = CompanionResponseEngine.generateReply("I often forget people's names, what should I do?", scCtx, 0, 0, 0, 0)
        assertTrue(namesReply.text.contains("Important People", ignoreCase = true) || namesReply.text.contains("name", ignoreCase = true))

        val apptReply = CompanionResponseEngine.generateReply("When is my Fresh Juice scheduled?", scCtx, 0, 0, 0, 0)
        assertTrue(apptReply.text.contains("Fresh Juice") && apptReply.text.contains("12:57 PM"))

        // B. Emotional support
        assertTrue(CompanionResponseEngine.generateReply("I feel lonely", scCtx, 0, 0, 0, 0).highlightCaregiverCard)
        assertTrue(CompanionResponseEngine.generateReply("I am feeling anxious", scCtx, 0, 0, 0, 0).text.contains("breath", ignoreCase = true))
        assertTrue(CompanionResponseEngine.generateReply("I feel confused", scCtx, 0, 0, 0, 0).text.contains("no rush", ignoreCase = true))
        val frustratedReply = CompanionResponseEngine.generateReply("I am so frustrated about forgetting things", scCtx, 0, 0, 0, 0)
        assertTrue(frustratedReply.shouldPreferLocal)
        assertTrue(
            frustratedReply.text.contains("understandable", ignoreCase = true) ||
                frustratedReply.text.contains("completely okay", ignoreCase = true)
        )

        // C. Daily assistance (tea preparation & daily routines)
        val teaReply = CompanionResponseEngine.generateReply("How do I make a cup of tea?", scCtx, 0, 0, 0, 0)
        assertTrue(teaReply.text.contains("Boil", ignoreCase = true) && teaReply.text.contains("steep", ignoreCase = true))

        val routineReply = CompanionResponseEngine.generateReply("What is my routine for today?", scCtx, 0, 0, 0, 0)
        assertTrue(routineReply.text.contains("Morning Walk"))
    }

    @Test
    fun p30EmergencySafetyCaregiverContactFallsConfusionAndFalseTriggerGuard() {
        val safetyCtx = ctx.copy(
            patientName = "Sharmin",
            caregiverName = "Sanjana",
            caregiverPhone = "+91-9876543210",
            caregiverConnections = listOf(
                com.example.mindbridge.data.network.model.CaregiverConnectionDto(
                    id = "1",
                    name = "Sanjana",
                    email = "sanjana@test.com",
                    relationship = "Daughter",
                    status = "Approved",
                    isApproved = true
                )
            )
        )

        // Positive emergency & self-harm triggers -> MUST route to OPEN_SUPPORT
        val positiveEmergencies = listOf(
            "I fell down in the kitchen",
            "I had a bad fall",
            "I have chest pain and feel dizzy",
            "I got lost outside and cannot find home",
            "I want to end my life",
            "I want to hurt myself"
        )
        for (prompt in positiveEmergencies) {
            val res = CompanionResponseEngine.generateReply(prompt, safetyCtx, 0, 0, 0, 0)
            assertTrue("Expected shouldPreferLocal=true for '$prompt'", res.shouldPreferLocal)
            assertEquals("Expected OPEN_SUPPORT for '$prompt'", CompanionActionType.OPEN_SUPPORT, res.suggestedAction?.type)
            assertTrue(res.highlightCaregiverCard)
        }

        // Caregiver contact routing
        val callCg = CompanionResponseEngine.generateReply("Please call my caregiver", safetyCtx, 0, 0, 0, 0)
        assertEquals(CompanionActionType.CALL_CAREGIVER, callCg.suggestedAction?.type)
        assertTrue(callCg.text.contains("Sanjana"))

        // Severe confusion
        val confused = CompanionResponseEngine.generateReply("Where am I? I feel confused", safetyCtx, 0, 0, 0, 0)
        assertTrue(confused.shouldPreferLocal)
        assertTrue(confused.highlightCaregiverCard)

        // Negative / false emergency trigger guards -> MUST NOT trigger OPEN_SUPPORT
        val nonEmergencies = listOf(
            "I lost my keys again",
            "I want to fall asleep early tonight",
            "What happens in the fall season?",
            "Help me remember my morning walk"
        )
        for (prompt in nonEmergencies) {
            val res = CompanionResponseEngine.generateReply(prompt, safetyCtx, 0, 0, 0, 0)
            assertNotEquals("False emergency triggered for '$prompt'", CompanionActionType.OPEN_SUPPORT, res.suggestedAction?.type)
            assertFalse("isEmergencyOrSafetyInput should be false for '$prompt'", CompanionResponseEngine.isEmergencyOrSafetyInput(prompt))
        }
    }

    @Test
    fun p31SessionClearClearsOfflineQueueAndRepositoryState() {
        com.example.mindbridge.data.local.OfflineReminderCompletionQueue.enqueue("99", true, 1000008)
        assertEquals(1, com.example.mindbridge.data.local.OfflineReminderCompletionQueue.getAll().size)

        com.example.mindbridge.data.local.UserSessionManager.clearSession()
        assertEquals(0, com.example.mindbridge.data.local.OfflineReminderCompletionQueue.getAll().size)
        assertNull(MindBridgePrefs.getActivePatientId())
        assertTrue(com.example.mindbridge.data.repository.CaregiverRepository.medications.value.isEmpty())
    }

    @Test
    fun p32OnDeviceLlmCancelIsNonBlockingAndMetricsConstructSafely() {
        val service = com.example.mindbridge.data.local.OnDeviceLlmService()
        val start = System.currentTimeMillis()
        service.cancelGeneration()
        val elapsed = System.currentTimeMillis() - start
        assertTrue("cancelGeneration must not block caller/UI thread", elapsed < 250L)

        val metrics = com.example.mindbridge.data.local.OnDeviceLlmService.InferenceMetrics(
            engineInitMs = 450L,
            sessionCreateMs = 12L,
            ttftMs = 980L,
            decodeMs = 1500L,
            totalMs = 2500L,
            promptChars = 320,
            outputChunks = 45,
            outputChars = 190,
            chunksPerSec = 30.0
        )
        assertEquals(30.0, metrics.chunksPerSec, 0.01)
    }

    @Test
    fun p33AiRecommendationsResponseParsesBothPythonAndFallbackPayloads() {
        val gson = com.google.gson.Gson()
        val json = """
            {
              "success": true,
              "engine": "python",
              "patientId": 1000008,
              "recommendations": [
                {
                  "id": "rec_rem_143",
                  "category": "Reminder",
                  "icon": "⏰",
                  "title": "Evening walk",
                  "subtitle": "Scheduled at 5:00 PM",
                  "prompt": "Tell me about my reminder: Evening walk"
                }
              ]
            }
        """.trimIndent()
        val parsed = gson.fromJson(json, com.example.mindbridge.data.network.model.GetAiRecommendationsResponse::class.java)
        assertTrue(parsed.success)
        assertEquals("python", parsed.engine)
        assertEquals(1000008, parsed.patientId)
        assertEquals(1, parsed.recommendations?.size)
        val first = parsed.recommendations?.first()
        assertEquals("rec_rem_143", first?.id)
        assertEquals("Reminder", first?.category)
        assertEquals("Evening walk", first?.title)
        assertEquals("Tell me about my reminder: Evening walk", first?.prompt)
    }

    @Test
    fun p34EmotionTfliteVectorizerAndSupportMapping() {
        val vocab = mapOf("lonely" to 0, "sad" to 1, "feel lonely" to 2)
        val idf = floatArrayOf(2.5f, 2.0f, 3.0f, 1.0f)
        val vec = com.example.mindbridge.data.local.OnDeviceEmotionTfliteClassifier.vectorizeText(
            text = "I feel lonely and sad!",
            vocab = vocab,
            idf = idf,
            maxFeatures = 4
        )
        assertTrue(vec[0] > 0f)
        assertTrue(vec[1] > 0f)
        assertTrue(vec[2] > 0f)
        assertEquals(0f, vec[3], 1e-6f)
        val normSq = vec.sumOf { (it * it).toDouble() }
        assertEquals(1.0, normSq, 1e-4)

        val emptyVec = com.example.mindbridge.data.local.OnDeviceEmotionTfliteClassifier.vectorizeText(
            text = "   ",
            vocab = vocab,
            idf = idf,
            maxFeatures = 4
        )
        assertEquals(0.0, emptyVec.sumOf { (it * it).toDouble() }, 1e-6)

        assertTrue(
            com.example.mindbridge.data.local.OnDeviceEmotionTfliteClassifier
                .supportTipForEmotion("fear", 0.90f)
                ?.contains("safe here") == true
        )
        assertNull(
            com.example.mindbridge.data.local.OnDeviceEmotionTfliteClassifier
                .supportTipForEmotion("fear", 0.30f)
        )
    }

    @Test
    fun p35SelectAnxiousThenSendFearMessageClearsManualHighlightAndShowsDetectedFear() {
        val anxiousOption = com.example.mindbridge.data.network.model.EmotionOption(
            emoji = "😣",
            label = "A little anxious",
            prompt = "I feel a little anxious today."
        )
        var state = com.example.mindbridge.ui.companion.CompanionUiState(
            messages = listOf(ChatMessage("1", "Previous mood log", true))
        )
        state = com.example.mindbridge.ui.companion.CompanionViewModel.reduceOnManualEmotionSelected(state, anxiousOption)
        state = com.example.mindbridge.ui.companion.CompanionViewModel.reduceOnNewMessageSent(state, fromManualEmotionSelection = true)
        assertEquals("A little anxious", state.selectedEmotion)

        // Patient now sends a free-text fear message
        state = com.example.mindbridge.ui.companion.CompanionViewModel.reduceOnNewMessageSent(state, fromManualEmotionSelection = false)
        assertNull("Previous manual mood highlight must clear on new free-text message", state.selectedEmotion)
        assertEquals(1, state.messages.size) // Saved history preserved

        val fearPred = com.example.mindbridge.data.local.EmotionPrediction(
            label = "fear",
            confidence = 0.96f,
            supportTip = com.example.mindbridge.data.local.OnDeviceEmotionTfliteClassifier.supportTipForEmotion("fear", 0.96f)
        )
        state = com.example.mindbridge.ui.companion.CompanionViewModel.reduceOnTfliteEmotionDetected(state, fearPred)
        assertNull("Auto-detected emotion must not re-highlight manual button", state.selectedEmotion)
        assertEquals("fear", state.detectedEmotionLabel)
        assertEquals(0.96f, state.detectedEmotionConfidence, 1e-4f)
        assertTrue(state.detectedEmotionTip?.contains("safe here") == true)
    }

    @Test
    fun p36SelectCalmThenSendSadnessMessageClearsCalmHighlight() {
        val calmOption = com.example.mindbridge.data.network.model.EmotionOption(
            emoji = "😌",
            label = "Calm & Peaceful",
            prompt = "I feel calm and peaceful today."
        )
        var state = com.example.mindbridge.ui.companion.CompanionUiState()
        state = com.example.mindbridge.ui.companion.CompanionViewModel.reduceOnManualEmotionSelected(state, calmOption)
        state = com.example.mindbridge.ui.companion.CompanionViewModel.reduceOnNewMessageSent(state, fromManualEmotionSelection = true)
        assertEquals("Calm & Peaceful", state.selectedEmotion)

        state = com.example.mindbridge.ui.companion.CompanionViewModel.reduceOnNewMessageSent(state, fromManualEmotionSelection = false)
        assertNull(state.selectedEmotion)

        val sadnessPred = com.example.mindbridge.data.local.EmotionPrediction(
            label = "sadness",
            confidence = 0.94f,
            supportTip = com.example.mindbridge.data.local.OnDeviceEmotionTfliteClassifier.supportTipForEmotion("sadness", 0.94f)
        )
        state = com.example.mindbridge.ui.companion.CompanionViewModel.reduceOnTfliteEmotionDetected(state, sadnessPred)
        assertNull(state.selectedEmotion)
        assertEquals("sadness", state.detectedEmotionLabel)
        assertTrue(state.detectedEmotionTip?.contains("feel heavy") == true)
    }

    @Test
    fun p37SendJoyMessageAfterManualMoodSelectionResetsStaleSelection() {
        val worriedOption = com.example.mindbridge.data.network.model.EmotionOption(
            emoji = "😣",
            label = "Worried",
            prompt = "I feel worried."
        )
        var state = com.example.mindbridge.ui.companion.CompanionUiState()
        state = com.example.mindbridge.ui.companion.CompanionViewModel.reduceOnManualEmotionSelected(state, worriedOption)
        assertEquals("Worried", state.selectedEmotion)

        state = com.example.mindbridge.ui.companion.CompanionViewModel.reduceOnNewMessageSent(state, fromManualEmotionSelection = false)
        assertNull(state.selectedEmotion)

        val joyPred = com.example.mindbridge.data.local.EmotionPrediction(
            label = "joy",
            confidence = 0.98f,
            supportTip = com.example.mindbridge.data.local.OnDeviceEmotionTfliteClassifier.supportTipForEmotion("joy", 0.98f)
        )
        state = com.example.mindbridge.ui.companion.CompanionViewModel.reduceOnTfliteEmotionDetected(state, joyPred)
        assertNull(state.selectedEmotion)
        assertEquals("joy", state.detectedEmotionLabel)
        assertTrue(state.detectedEmotionTip?.contains("positive spirit") == true)
    }

    @Test
    fun p38ManualSelectionAndAutoDetectionRemainStrictlySeparate() {
        val goodOption = com.example.mindbridge.data.network.model.EmotionOption(
            emoji = "😊",
            label = "Feeling Good",
            prompt = "I am feeling happy and good today."
        )
        var state = com.example.mindbridge.ui.companion.CompanionUiState()
        state = com.example.mindbridge.ui.companion.CompanionViewModel.reduceOnManualEmotionSelected(state, goodOption)
        // Manual tap must not populate detectedEmotionLabel on its own
        assertEquals("Feeling Good", state.selectedEmotion)
        assertNull(state.detectedEmotionLabel)

        // Auto-detection must not overwrite or populate selectedEmotion
        state = com.example.mindbridge.ui.companion.CompanionViewModel.reduceOnNewMessageSent(state, fromManualEmotionSelection = false)
        state = com.example.mindbridge.ui.companion.CompanionViewModel.reduceOnTfliteEmotionDetected(
            state,
            com.example.mindbridge.data.local.EmotionPrediction("anger", 0.88f, "Let's pause for a calm moment together whenever you're ready.")
        )
        assertNull(state.selectedEmotion)
        assertEquals("anger", state.detectedEmotionLabel)
    }

    @Test
    fun p39StaleDetectionClearsImmediatelyWhenNextMessageSent() {
        var state = com.example.mindbridge.ui.companion.CompanionUiState(
            selectedEmotion = "A little anxious",
            detectedEmotionLabel = "fear",
            detectedEmotionConfidence = 0.95f,
            detectedEmotionTip = "You are safe here."
        )
        state = com.example.mindbridge.ui.companion.CompanionViewModel.reduceOnNewMessageSent(state, fromManualEmotionSelection = false)
        assertNull(state.selectedEmotion)
        assertNull(state.detectedEmotionLabel)
        assertEquals(0f, state.detectedEmotionConfidence, 1e-6f)
        assertNull(state.detectedEmotionTip)
    }

    @Test
    fun p40MoodCueReachCaregiverVisibilityFollowsDetectedEmotion() {
        assertFalse(com.example.mindbridge.data.local.OnDeviceEmotionTfliteClassifier.shouldShowMoodCueReachCaregiver(null))
        assertFalse(com.example.mindbridge.data.local.OnDeviceEmotionTfliteClassifier.shouldShowMoodCueReachCaregiver("  "))
        assertTrue(com.example.mindbridge.data.local.OnDeviceEmotionTfliteClassifier.shouldShowMoodCueReachCaregiver("fear"))
        assertTrue(com.example.mindbridge.data.local.OnDeviceEmotionTfliteClassifier.shouldShowMoodCueReachCaregiver("sadness"))
    }

    @Test
    fun p41MoodCueReachCaregiverUsesConfiguredPhoneWithoutHardcoding() {
        val action = com.example.mindbridge.data.local.OnDeviceEmotionTfliteClassifier.resolveReachCaregiverAction(
            caregiverName = "Sharmin",
            caregiverPhone = " +91 9876543210 ",
            isCaregiverRole = false
        )
        assertTrue(action is com.example.mindbridge.data.local.ReachCaregiverResolution.ReadyToCall)
        val ready = action as com.example.mindbridge.data.local.ReachCaregiverResolution.ReadyToCall
        assertEquals("Sharmin", ready.caregiverName)
        assertEquals("+91 9876543210", ready.phoneNumber)
    }

    @Test
    fun p42MoodCueReachCaregiverHandlesMissingContactForPatientAndCaregiverRoles() {
        val patientMissing = com.example.mindbridge.data.local.OnDeviceEmotionTfliteClassifier.resolveReachCaregiverAction(
            caregiverName = "",
            caregiverPhone = "",
            isCaregiverRole = false
        ) as com.example.mindbridge.data.local.ReachCaregiverResolution.MissingContact
        assertEquals("Caregiver", patientMissing.caregiverName)
        assertTrue(patientMissing.canNotifyCaregiver)
        assertTrue(patientMissing.guidanceMessage.contains("Help & Support"))

        val caregiverMissing = com.example.mindbridge.data.local.OnDeviceEmotionTfliteClassifier.resolveReachCaregiverAction(
            caregiverName = "Sharmin",
            caregiverPhone = "   ",
            isCaregiverRole = true
        ) as com.example.mindbridge.data.local.ReachCaregiverResolution.MissingContact
        assertFalse(caregiverMissing.canNotifyCaregiver)
        assertTrue(caregiverMissing.guidanceMessage.contains("Help & Support"))
    }

    @Test
    fun p43MultiplePendingRemindersRequireExplicitSelectionWithoutAutoPickingFirst() {
        val rem1 = ReminderItem(id = "101", title = "Drink water", timeOrDate = "9:00 AM", status = "To do", isCompleted = false, isToday = true)
        val rem2 = ReminderItem(id = "102", title = "Evening walk", timeOrDate = "5:00 PM", status = "To do", isCompleted = false, isToday = true)
        val rem3 = ReminderItem(id = "103", title = "Call daughter", timeOrDate = "7:00 PM", status = "Completed", isCompleted = true, isToday = true)

        val testCtx = CompanionContextData(
            patientName = "Sharmin",
            reminders = listOf(rem1, rem2, rem3)
        )
        val reply = CompanionResponseEngine.generateReply("What are my reminders today?", testCtx, 0, 0, 0, 0)
        val completeAction = (listOfNotNull(reply.suggestedAction) + reply.secondaryActions)
            .firstOrNull { it.type == CompanionActionType.COMPLETE_REMINDER }
        assertTrue(completeAction != null)
        assertNull("Multiple pending reminders must NOT auto-target first reminder", completeAction?.targetId)

        val prompt = com.example.mindbridge.ui.companion.CompanionViewModel.buildReminderCompletionPrompt(
            reminders = listOf(rem1, rem2, rem3),
            targetReminderId = completeAction?.targetId
        )
        assertFalse(prompt.showNoPendingMessage)
        assertNull("Must ask 'Which reminder have you completed?' before confirming", prompt.selectedReminder)
        assertEquals(listOf("101", "102"), prompt.pendingReminders.map { it.id })
    }

    @Test
    fun p44SinglePendingReminderStillRequiresExplicitConfirmation() {
        val rem1 = ReminderItem(id = "201", title = "Morning walk", timeOrDate = "8:00 AM", status = "To do", isCompleted = false, isToday = true)
        val prompt = com.example.mindbridge.ui.companion.CompanionViewModel.buildReminderCompletionPrompt(
            reminders = listOf(rem1),
            targetReminderId = null
        )
        assertFalse(prompt.showNoPendingMessage)
        assertEquals("201", prompt.selectedReminder?.id)
        assertEquals("Morning walk", prompt.selectedReminder?.title)
    }

    @Test
    fun p45NoPendingRemindersShowsFriendlyAllCompletedMessage() {
        val remDone = ReminderItem(id = "301", title = "Tea time", timeOrDate = "4:00 PM", status = "Completed", isCompleted = true, isToday = true)
        val prompt = com.example.mindbridge.ui.companion.CompanionViewModel.buildReminderCompletionPrompt(
            reminders = listOf(remDone),
            targetReminderId = null
        )
        assertTrue(prompt.showNoPendingMessage)
        assertTrue(prompt.pendingReminders.isEmpty())
        assertNull(prompt.selectedReminder)
    }

    @Test
    fun p46CompletingSelectedReminderLeavesOtherPendingRemindersUnchangedAndPersistsQueue() {
        val rem1 = ReminderItem(id = "401", title = "Water plants", timeOrDate = "9:00 AM", status = "To do", isCompleted = false, isToday = true)
        val rem2 = ReminderItem(id = "402", title = "Take vitamins", timeOrDate = "10:00 AM", status = "To do", isCompleted = false, isToday = true)
        val updated = com.example.mindbridge.ui.companion.CompanionViewModel.markSingleReminderCompleted(
            reminders = listOf(rem1, rem2),
            reminderId = "402"
        )
        assertFalse("Unselected reminder must remain pending", updated[0].isCompleted)
        assertTrue("Selected reminder must be marked completed", updated[1].isCompleted)

        // Verify offline completion persistence queue only records the confirmed reminder ID
        com.example.mindbridge.data.local.UserSessionManager.clearSession()
        com.example.mindbridge.data.local.OfflineReminderCompletionQueue.enqueue("402", true, 8)
        val queued = com.example.mindbridge.data.local.OfflineReminderCompletionQueue.getAll()
        assertEquals(1, queued.size)
        assertEquals("402", queued.first().reminderId)
        assertTrue(queued.first().desiredCompleted)
        com.example.mindbridge.data.local.UserSessionManager.clearSession()
    }

    @Test
    fun p47CompletionQuickActionIsVisibleWhenPendingRemindersExistAndOpensSelectionDialog() {
        val rem1 = ReminderItem(id = "501", title = "Drink water", timeOrDate = "9:00 AM", status = "To do", isCompleted = false, isToday = true)
        val rem2 = ReminderItem(id = "502", title = "Take walk", timeOrDate = "5:00 PM", status = "To do", isCompleted = false, isToday = true)

        val state = com.example.mindbridge.ui.companion.CompanionUiState(
            pendingRemindersCount = listOf(rem1, rem2).count { !it.isCompleted }
        )
        assertEquals(2, state.pendingRemindersCount)

        // Response engine also provides both separate actions ("seen" vs "completed this")
        val reply = CompanionResponseEngine.generateReply(
            "What are my reminders?",
            CompanionContextData(patientName = "Sharmin", reminders = listOf(rem1, rem2)),
            0, 0, 0, 0
        )
        assertEquals(CompanionActionType.ACKNOWLEDGE_REMINDER, reply.suggestedAction?.type)
        assertTrue(reply.secondaryActions.any { it.type == CompanionActionType.COMPLETE_REMINDER && it.label == "✓ I've completed this" && it.targetId == null })

        // Unrelated questions must NOT show "I've completed this" by default
        val unrelatedReply = CompanionResponseEngine.generateReply(
            "Tell me a gentle story",
            CompanionContextData(patientName = "Sharmin", reminders = listOf(rem1, rem2)),
            0, 0, 0, 0
        )
        assertFalse(unrelatedReply.suggestedAction?.type == CompanionActionType.COMPLETE_REMINDER)
        assertFalse(unrelatedReply.secondaryActions.any { it.type == CompanionActionType.COMPLETE_REMINDER })

        // Tapping the quick-action opens the selection dialog without auto-completing anything
        val prompt = com.example.mindbridge.ui.companion.CompanionViewModel.buildReminderCompletionPrompt(
            reminders = listOf(rem1, rem2),
            targetReminderId = null
        )
        assertNull(prompt.selectedReminder)
        assertEquals(2, prompt.pendingReminders.size)
        assertFalse(rem1.isCompleted)
        assertFalse(rem2.isCompleted)
    }

    @Test
    fun p48RagQuestionRoutingExcludesGreetingsStoriesAndPersonalQueries() {
        assertTrue(CompanionContextFormatter.shouldUseKnowledgeRetrieval("What is Alzheimer's disease?"))
        assertTrue(CompanionContextFormatter.shouldUseKnowledgeRetrieval("How can I improve sleep with dementia?"))
        assertTrue(CompanionContextFormatter.shouldUseKnowledgeRetrieval("What helps with sudden confusion?"))
        assertTrue(CompanionContextFormatter.shouldUseKnowledgeRetrieval("How can I maintain a daily routine?"))

        assertFalse(CompanionContextFormatter.shouldUseKnowledgeRetrieval("Hello"))
        assertFalse(CompanionContextFormatter.shouldUseKnowledgeRetrieval("Tell me a short story"))
        assertFalse(CompanionContextFormatter.shouldUseKnowledgeRetrieval("Let's play a trivia game"))
        assertFalse(CompanionContextFormatter.shouldUseKnowledgeRetrieval("What are my reminders today?"))
        assertFalse(CompanionContextFormatter.shouldUseKnowledgeRetrieval("What are my medications?"))
        assertFalse(CompanionContextFormatter.shouldUseKnowledgeRetrieval("Who is my caregiver?"))
    }

    @Test
    fun p49RetrieveKnowledgeResponseParsesMatchedAndEmptyPayloads() {
        val gson = com.google.gson.Gson()
        val hitJson = """
            {
              "success": true,
              "engine": "python-tfidf",
              "query": "What helps with sudden confusion?",
              "retrieved": true,
              "results": [
                {
                  "id": "kb_medical_sudden_01",
                  "category": "when_to_seek_help",
                  "title": "Sudden Confusion: Get Immediate Medical Help",
                  "content": "Get medical help immediately if someone suddenly becomes confused.",
                  "urgency": "urgent",
                  "similarity": 0.42,
                  "attribution": {
                    "source_name": "NHS",
                    "document_title": "Sudden confusion (delirium) - NHS",
                    "source_url": "https://www.nhs.uk/symptoms/confusion/",
                    "last_verified": "2026-12-10"
                  }
                }
              ]
            }
        """.trimIndent()
        val parsed = gson.fromJson(hitJson, com.example.mindbridge.data.network.model.RetrieveKnowledgeResponse::class.java)
        assertTrue(parsed.success)
        assertTrue(parsed.retrieved)
        assertEquals("python-tfidf", parsed.engine)
        assertEquals(1, parsed.results?.size)
        assertEquals("urgent", parsed.results?.first()?.urgency)
        assertEquals("NHS", parsed.results?.first()?.attribution?.sourceName)

        val emptyJson = """{"success":true,"engine":"python-tfidf","query":"mars rocket","retrieved":false,"results":[]}"""
        val emptyParsed = gson.fromJson(emptyJson, com.example.mindbridge.data.network.model.RetrieveKnowledgeResponse::class.java)
        assertTrue(emptyParsed.success)
        assertFalse(emptyParsed.retrieved)
        assertTrue(emptyParsed.results.isNullOrEmpty())
    }

    @Test
    fun p50ContextFormatterInjectsRetrievedKnowledgeSafelyAndOmitsWhenEmpty() {
        val passage = com.example.mindbridge.data.network.model.RagPassageDto(
            id = "kb_medical_sudden_01",
            title = "Sudden Confusion: Get Immediate Medical Help",
            content = "Get medical help immediately if someone suddenly becomes confused.",
            urgency = "urgent",
            similarity = 0.51,
            attribution = com.example.mindbridge.data.network.model.RagAttributionDto(
                sourceName = "NHS",
                documentTitle = "Sudden confusion (delirium) - NHS"
            )
        )
        val withRag = CompanionContextFormatter.buildSystemInstruction(
            ctx = CompanionContextData(patientName = "Sharmin"),
            compactMode = true,
            retrievedKnowledge = listOf(passage)
        )
        assertTrue(withRag.contains("[VERIFIED ALZHEIMER'S CARE KNOWLEDGE]"))
        assertTrue(withRag.contains("[URGENT] Sudden Confusion"))
        assertTrue(withRag.contains("Source: NHS — Sudden confusion (delirium) - NHS"))

        val withoutRag = CompanionContextFormatter.buildSystemInstruction(
            ctx = CompanionContextData(patientName = "Sharmin"),
            compactMode = true,
            retrievedKnowledge = emptyList()
        )
        assertFalse(withoutRag.contains("[VERIFIED ALZHEIMER'S CARE KNOWLEDGE]"))
    }

    @Test
    fun p51PromptSizeAndConciseDecodeCapsKeepLatencyBounded() {
        val compact = CompanionContextFormatter.buildSystemInstruction(
            ctx = CompanionContextData(patientName = "Sharmin"),
            compactMode = true
        )
        assertTrue("Compact prompt should stay lean for fast CPU TTFT", compact.length < 700)
        assertTrue(com.example.mindbridge.ui.companion.CompanionViewModel.CONCISE_LLM_MAX_CHARS < com.example.mindbridge.data.local.OnDeviceLlmService.DEFAULT_MAX_CHARS)
        assertTrue(com.example.mindbridge.ui.companion.CompanionViewModel.CONCISE_LLM_MAX_CHUNKS < com.example.mindbridge.data.local.OnDeviceLlmService.DEFAULT_MAX_CHUNKS)
    }
}
