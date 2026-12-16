package com.example.mindbridge

import com.example.mindbridge.data.network.model.CaregiverConnectionDto
import com.example.mindbridge.data.network.model.PrivacySettingsResponse
import com.example.mindbridge.ui.companion.ActionParseOutcome
import com.example.mindbridge.ui.companion.CompanionActionParser
import com.example.mindbridge.ui.companion.CompanionContextData
import com.example.mindbridge.ui.companion.CompanionContextFormatter
import com.example.mindbridge.ui.companion.CompanionResponseEngine
import com.example.mindbridge.ui.companion.PendingActionManager
import com.example.mindbridge.ui.companion.SafeConversationalAction
import com.example.mindbridge.ui.importantpeople.PersonItem
import org.junit.Assert.*
import org.junit.Test

class Phase3CCaregiverTest {

    @Test
    fun caregiverConnectionAndPrivacyVisibilityAreAccurate() {
        val ctx = CompanionContextData(
            patientName = "Anitha",
            caregiverName = "Sanjana",
            caregiverPhone = "9876543210",
            caregiverConnections = listOf(
                CaregiverConnectionDto("1", 2, 1, "Sanjana", "sanjana@example.com", "Daughter", "Approved", true)
            ),
            privacySettings = PrivacySettingsResponse(
                success = true,
                caregiverName = "Sanjana",
                relationship = "Daughter",
                status = "Approved",
                isApproved = true,
                summary = "Sanjana (Daughter) can view your routines, reminders, medications, and appointments."
            ),
            familyMembers = listOf(PersonItem("1", "Sanjana", "Daughter", "Calls every evening", "9876543210"))
        )

        val who = CompanionResponseEngine.generateReply("Who is my caregiver?", ctx, 0, 0, 0, 0)
        assertTrue(who.text.contains("Sanjana"))
        assertTrue(who.text.contains("Daughter"))
        assertTrue(who.highlightCaregiverCard)

        val privacy = CompanionResponseEngine.generateReply("What information can my caregiver see?", ctx, 0, 0, 0, 0)
        assertTrue(privacy.text.contains("routines, reminders, medications, and appointments"))
        assertTrue(privacy.text.contains("kept private to your account"))

        val prompt = CompanionContextFormatter.buildSystemInstruction(ctx)
        assertTrue(prompt.contains("Caregiver Connection Status: Connected (Sanjana, Daughter)"))
        assertTrue(prompt.contains("What Caregiver Can See:"))
    }

    @Test
    fun reminderToTalkToDaughterStillRequiresConfirmation() {
        val outcome = CompanionActionParser.parseUserIntentFallback(
            "Can you remind me to talk to my daughter?",
            emptyList()
        )
        assertTrue(outcome is ActionParseOutcome.Parsed)
        val reminder = (outcome as ActionParseOutcome.Parsed).action as SafeConversationalAction.CreateReminder
        assertTrue(reminder.title.contains("daughter", ignoreCase = true))

        val manager = PendingActionManager()
        val staged = manager.stage(reminder, "user_1")
        assertTrue(staged.previewText.contains("Please confirm"))
    }
}
