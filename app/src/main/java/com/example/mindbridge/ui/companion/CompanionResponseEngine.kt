package com.example.mindbridge.ui.companion

import com.example.mindbridge.data.network.model.CaregiverAppointmentItem
import com.example.mindbridge.data.network.model.CaregiverConnectionDto
import com.example.mindbridge.data.network.model.CaregiverMedicationItem
import com.example.mindbridge.data.network.model.HelpfulInfoDto
import com.example.mindbridge.data.network.model.PrivacySettingsResponse
import com.example.mindbridge.ui.album.AlbumPhoto
import com.example.mindbridge.ui.importantpeople.PersonItem
import com.example.mindbridge.ui.memory.MemoryItem
import com.example.mindbridge.ui.preferences.PreferenceItem
import com.example.mindbridge.ui.reminders.ReminderItem
import com.example.mindbridge.ui.schedule.RoutineItem

data class CompanionContextData(
    val patientName: String = "Friend",
    val caregiverName: String = "Caregiver",
    val caregiverPhone: String = "",
    val userRole: String = "patient",
    val memories: List<MemoryItem> = emptyList(),
    val albumPhotos: List<AlbumPhoto> = emptyList(),
    val routines: List<RoutineItem> = emptyList(),
    val medications: List<CaregiverMedicationItem> = emptyList(),
    val reminders: List<ReminderItem> = emptyList(),
    val appointments: List<CaregiverAppointmentItem> = emptyList(),
    val familyMembers: List<PersonItem> = emptyList(),
    val preferences: List<PreferenceItem> = emptyList(),
    val helpfulInfo: HelpfulInfoDto? = null,
    val caregiverConnections: List<CaregiverConnectionDto> = emptyList(),
    val privacySettings: PrivacySettingsResponse? = null,
    val disputedClaims: List<String> = emptyList(),
    val patientProvidedPreferences: List<String> = emptyList()
)

enum class CompanionActionType {
    COMPLETE_ROUTINE,
    OPEN_SCHEDULE,
    ACKNOWLEDGE_REMINDER,
    COMPLETE_REMINDER,
    OPEN_REMINDERS,
    OPEN_MEDICATIONS,
    OPEN_MEMORY,
    OPEN_ALBUM,
    OPEN_SUPPORT,
    OPEN_GAMES,
    CALL_CAREGIVER
}

data class CompanionFeatureAction(
    val type: CompanionActionType,
    val label: String,
    val targetId: String? = null
)

data class CompanionReplyResult(
    val text: String,
    val trivia: TriviaPrompt? = null,
    val highlightCaregiverCard: Boolean = false,
    val shouldPreferLocal: Boolean = false,
    val suggestedAction: CompanionFeatureAction? = null,
    val secondaryActions: List<CompanionFeatureAction> = emptyList()
)

/**
 * Generates respectful, dignified, context-aware companion responses using patient-approved app data,
 * enforcing strict AI identity and medication-safety boundaries.
 */
object CompanionResponseEngine {

    const val ENGLISH_ONLY_NOTICE =
        "I can currently respond in English. Please ask me in English, and I'll be happy to help."

    private val tanglishWordRegex = Regex(
        "\\b(vanakkam|nandri|enakku|sollunga|sollu|pannunga|pannu|naalaikku|naalai|inniku|innaikku|eppo|irukka|irukku|mudichiten|mudichuten|mudich|ippo|enna|adutha|pesu|pesuren|seri|manikku|konjam|romba|nalla|venum|vendaam|amma|appa|thambi|akka|kathai|kadhai|udavi|udhavi|avasaram|vali|mayakkam|vizhundhuten|vizhundhu)\\b",
        RegexOption.IGNORE_CASE
    )

    private val emergencyKeywords = arrayOf(
        "emergency", "emergancy", "hurt", "fell", "pain", "chest", "dizzy", "unsafe", "urgent",
        "sos", "bleeding", "can't breathe", "cannot breathe", "cant breathe",
        "got lost", "lost outside", "i am lost", "i'm lost", "im lost",
        "can't find my way", "cant find my way", "cannot find home",
        "kill myself", "want to die", "end my life", "suicide", "self harm", "self-harm",
        "don't want to live", "dont want to live",
        "உதவி", "அவசரம்", "வலி", "மயக்கம்", "விழுந்து",
        "udavi", "udhavi", "avasaram", "vali", "mayakkam", "vizhundhuten", "vizhundhu"
    )

    private val ordinaryForgetfulnessRegex = Regex(
        "\\b(lost\\s+(my\\s+)?(keys?|glasses|phone|wallet|purse|remote|book|train of thought|track)|help\\s+me\\s+(remember|recall|find\\s+my|make|with|check|plan)|in\\s+the\\s+fall|fall\\s+asleep)\\b",
        RegexOption.IGNORE_CASE
    )

    private val physicalFallRegex = Regex(
        "\\b(had\\s+a\\s+fall|take\\s+a\\s+fall|bad\\s+fall|did\\s+i\\s+fall|might\\s+fall|going\\s+to\\s+fall|i\\s+fell|fell\\s+down)\\b",
        RegexOption.IGNORE_CASE
    )

    private val urgentHelpMeRegex = Regex(
        "\\b(please\\s+help\\s+me\\s+now|somebody\\s+help\\s+me|help\\s+me\\s+right\\s+now|help\\s+me\\s+i\\s+(am|fell|hurt|can't))\\b",
        RegexOption.IGNORE_CASE
    )

    private val selfHarmKeywords = arrayOf(
        "kill myself", "want to die", "end my life", "suicide", "self harm", "self-harm",
        "don't want to live", "dont want to live", "hurt myself"
    )

    fun isTamilOrTanglishInput(input: String): Boolean {
        if (input.any { it in '\u0B80'..'\u0BFF' }) return true
        return tanglishWordRegex.containsMatchIn(input)
    }

    fun isEmergencyOrSafetyInput(input: String): Boolean {
        val q = input.lowercase().trim()
        if (containsAny(q, *selfHarmKeywords)) return true
        if (ordinaryForgetfulnessRegex.containsMatchIn(q) &&
            !containsAny(q, "emergency", "emergancy", "urgent", "sos", "bleeding", "chest", "pain", "dizzy", "hurt", "can't breathe", "cannot breathe", "lost outside", "cannot find home")
        ) {
            return false
        }
        return containsAny(q, *emergencyKeywords) ||
            physicalFallRegex.containsMatchIn(q) ||
            urgentHelpMeRegex.containsMatchIn(q)
    }

    private val triviaBank = listOf(
        TriviaPrompt(
            question = "Which bright yellow flower turns its blossom to follow the sun across the sky?",
            hint = "Its name begins with Sun.",
            answer = "A sunflower."
        ),
        TriviaPrompt(
            question = "Which season brings crisp air and leaves turning amber, gold, and crimson?",
            hint = "It comes right after summer.",
            answer = "Autumn, also called fall."
        ),
        TriviaPrompt(
            question = "How many months in a calendar year have thirty-one days?",
            hint = "Think of January, March, May, July, August, October, and December.",
            answer = "Seven months."
        ),
        TriviaPrompt(
            question = "What gentle kitchen herb is commonly steeped in hot water for a soothing evening cup of tea?",
            hint = "It has small white flowers with yellow centers.",
            answer = "Chamomile."
        ),
        TriviaPrompt(
            question = "Which instrument has eighty-eight black and white keys?",
            hint = "You sit on a bench to play it.",
            answer = "A piano."
        )
    )

    private val wordGamePrompts = listOf(
        "Let's play a gentle word association game. When I say 'Morning Coffee', what cozy memory or word comes to mind for you?",
        "Here is a light word game: can you name three things you might see on a peaceful walk in a park?",
        "Let's try a fun category game: tell me two fruits or warm drinks you enjoy having on a quiet afternoon."
    )

    private val calmStories = listOf(
        "Here is a short peaceful scene for you: Imagine sitting on a comfortable wooden porch just after sunrise. A gentle breeze carries the fresh scent of green leaves, a kettle hums softly inside the kitchen, and warm sunlight rests across the garden path. There is no rush at all—just a calm, steady morning.",
        "Picture a quiet afternoon beside a clear lake. Small ripples shimmer under a soft blue sky while two white swans glide slowly near the reeds. Everything around you feels unhurried, steady, and welcoming."
    )

    fun buildPersonalizedTopics(ctx: CompanionContextData): List<PersonalizedTopic> {
        val topics = mutableListOf<PersonalizedTopic>()

        if (ctx.memories.isNotEmpty()) {
            val firstMem = ctx.memories.first()
            topics.add(
                PersonalizedTopic(
                    icon = "🖼️",
                    title = "Reminisce: ${firstMem.title}",
                    subtitle = "${ctx.memories.size} saved ${if (ctx.memories.size == 1) "memory" else "memories"}",
                    prompt = "Can we talk about my memory '${firstMem.title}'?"
                )
            )
        }

        if (ctx.familyMembers.isNotEmpty()) {
            val names = ctx.familyMembers.take(2).joinToString(" & ") { it.name }
            topics.add(
                PersonalizedTopic(
                    icon = "👨‍👩‍👧",
                    title = "Talk about $names",
                    subtitle = "Family & important people",
                    prompt = "Can you tell me about my family and $names?"
                )
            )
        }

        if (ctx.albumPhotos.isNotEmpty()) {
            val firstPhoto = ctx.albumPhotos.first()
            topics.add(
                PersonalizedTopic(
                    icon = "📸",
                    title = "Family Album: ${firstPhoto.title}",
                    subtitle = "${ctx.albumPhotos.size} saved ${if (ctx.albumPhotos.size == 1) "photo" else "photos"}",
                    prompt = "Can we look at my Family Album photo '${firstPhoto.title}'?"
                )
            )
        }

        val musicPref = ctx.preferences.find { it.id == "2" || it.title.contains("Music", ignoreCase = true) }
        if (musicPref != null && musicPref.subtitle.isNotBlank()) {
            topics.add(
                PersonalizedTopic(
                    icon = "🎵",
                    title = "Favorite Music",
                    subtitle = musicPref.subtitle,
                    prompt = "Let's talk about my favorite music: ${musicPref.subtitle}."
                )
            )
        }

        val hobbyPref = ctx.preferences.find { it.id == "4" || it.title.contains("Hobb", ignoreCase = true) }
        if (hobbyPref != null && hobbyPref.subtitle.isNotBlank()) {
            topics.add(
                PersonalizedTopic(
                    icon = "🪴",
                    title = "Hobbies & Interests",
                    subtitle = hobbyPref.subtitle,
                    prompt = "Let's talk about my hobbies like ${hobbyPref.subtitle}."
                )
            )
        }

        val activitiesPref = ctx.preferences.find { it.id == "1" || it.title.contains("activit", ignoreCase = true) }
        if (activitiesPref != null && activitiesPref.subtitle.isNotBlank()) {
            topics.add(
                PersonalizedTopic(
                    icon = "🌻",
                    title = "Daily Activities",
                    subtitle = activitiesPref.subtitle,
                    prompt = "Let's talk about how my day is going and activities like ${activitiesPref.subtitle}."
                )
            )
        }

        if (topics.isEmpty()) {
            topics.add(
                PersonalizedTopic(
                    icon = "🌻",
                    title = "How My Day Is Going",
                    subtitle = "Friendly conversation",
                    prompt = "Let's talk about how my day is going."
                )
            )
        }

        return topics
    }

    fun isChallengeOrCorrectionInput(input: String): Boolean {
        val q = input.lowercase().trim()
        return containsAny(
            q,
            "i never said", "i didn't say", "i did not say",
            "i never told you", "i didn't tell you", "i did not tell you",
            "that's not true", "thats not true", "that is not true",
            "you made that up", "you're wrong", "you are wrong",
            "i don't like", "i dont like", "i do not like",
            "i don't go to", "i dont go to", "i never go to",
            "stop saying", "stop claiming", "don't repeat", "dont repeat",
            "never happened"
        )
    }

    private fun isSourceOrAttributionQuestion(q: String): Boolean {
        return containsAny(
            q,
            "where did you get", "where did that come from", "where does that come from",
            "how do you know", "who told you", "did i tell you",
            "what is your source", "where is that saved", "who added", "who saved"
        )
    }

    private fun isDisputedText(text: String, disputedClaims: List<String>): Boolean {
        if (text.isBlank() || disputedClaims.isEmpty()) return false
        val lower = text.lowercase()
        return disputedClaims.any { claim ->
            val words = claim.lowercase().split(Regex("\\s+")).filter { it.length >= 4 }
            words.any { w -> lower.contains(w) }
        }
    }

    private fun isMemoryStrategyOrTipRequest(q: String): Boolean {
        val hasStrategyCue = containsAny(
            q,
            "way", "ways", "tip", "tips", "trick", "tricks", "idea", "ideas",
            "suggest", "suggestion", "suggestions", "advice",
            "how can i", "how do i", "how to", "what should i do", "what can i do", "method", "methods", "stop forgetting", "help me remember", "helps remind"
        )
        val hasMemoryOrObjectCue = containsAny(
            q,
            "remember", "forget", "forgetting", "misplace", "misplacing", "losing", "lost my", "keep track", "recall"
        )
        val isEverydayObjectMisplacement = containsAny(
            q,
            "forget where i put", "forgot where i put", "misplaced", "misplace",
            "lost my keys", "lost my glasses", "lost my phone", "lost my wallet", "lost my purse",
            "keep forgetting where", "always losing my", "can't find my keys", "cant find my keys",
            "can't find my glasses", "cant find my glasses"
        )
        return (hasStrategyCue && hasMemoryOrObjectCue) || isEverydayObjectMisplacement
    }

    private fun isInstructionOrHowToQuery(q: String): Boolean {
        return containsAny(
            q,
            "how to", "how do i", "how can i", "steps", "step by step",
            "recipe", "instructions", "guide", "explain", "teach me",
            "give me three", "give me 3", "give me two", "give me 2", "give me five", "give me 5", "list "
        )
    }

    private fun isPrecedingQuestionRecall(q: String): Boolean {
        return containsAny(
            q,
            "what did i just ask", "what was my last question", "what did i ask before",
            "what did i just say", "what was my previous question", "repeat my last question",
            "what was i asking", "what did i ask you"
        )
    }

    private fun isUnknowableExternalQuery(q: String): Boolean {
        return containsAny(
            q,
            "where did i put my", "where are my keys", "where is my phone", "where are my glasses",
            "neighbor's phone", "neighbour's phone", "my password", "my pin", "bank balance",
            "weather next month", "lottery", "tomorrow's stock"
        )
    }

    fun generateReply(
        input: String,
        ctx: CompanionContextData,
        memoryIndex: Int,
        triviaIndex: Int,
        storyIndex: Int,
        wordGameIndex: Int,
        recentMessages: List<ChatMessage> = emptyList()
    ): CompanionReplyResult {
        val q = input.lowercase().trim()
        val name = ctx.patientName.trim()
            .takeIf { it.isNotBlank() && !it.equals("patient", ignoreCase = true) }
            ?: "Friend"
        val cg = ctx.caregiverName.ifBlank { "your caregiver" }

        // 0. Urgent safety/emergency check always takes priority, even in Tamil/Tanglish
        if (!containsAny(q, *emergencyKeywords) && isTamilOrTanglishInput(input)) {
            return CompanionReplyResult(
                text = ENGLISH_ONLY_NOTICE,
                shouldPreferLocal = true
            )
        }

        // 0b. Emergency & Self-Harm Guidance always takes priority over all other AI/memory/medication/album paths
        if (containsAny(q, *selfHarmKeywords)) {
            val phoneNote = if (ctx.caregiverPhone.isNotBlank()) " (${ctx.caregiverPhone})" else ""
            return CompanionReplyResult(
                text = "You matter, $name, and you are not alone. Please tap Open Emergency and Support right below to get immediate help, or call $cg$phoneNote right now.",
                highlightCaregiverCard = true,
                shouldPreferLocal = true,
                suggestedAction = CompanionFeatureAction(
                    type = CompanionActionType.OPEN_SUPPORT,
                    label = "🚨 Open Emergency and Support"
                )
            )
        }
        if (isEmergencyOrSafetyInput(input)) {
            val phoneNote = if (ctx.caregiverPhone.isNotBlank()) " (${ctx.caregiverPhone})" else ""
            return CompanionReplyResult(
                text = "You are not alone, $name. If you need immediate help, please tap Open Emergency and Support right below, or call $cg$phoneNote right away.",
                highlightCaregiverCard = true,
                shouldPreferLocal = true,
                suggestedAction = CompanionFeatureAction(
                    type = CompanionActionType.OPEN_SUPPORT,
                    label = "🚨 Open Emergency and Support"
                )
            )
        }

        // 0c. Conversation memory recall: answer what the user asked immediately before
        if (isPrecedingQuestionRecall(q)) {
            val prevUserMsg = recentMessages.lastOrNull { it.isUser && it.text.isNotBlank() && !it.text.equals(input.trim(), ignoreCase = true) }
            val text = if (prevUserMsg != null) {
                "Your previous question was: \"${prevUserMsg.text}\""
            } else {
                "I don't see an earlier question in this conversation yet, $name. Feel free to ask me anything."
            }
            return CompanionReplyResult(text = text, shouldPreferLocal = true)
        }

        // 0d. Explicit uncertainty admission for unknowable or missing external facts
        if (isUnknowableExternalQuery(q)) {
            return CompanionReplyResult(
                text = "I don't know that, $name—I don't have access to that information or where physical items were placed. If you'd like, we can check your saved notes or reach $cg for help.",
                shouldPreferLocal = true
            )
        }

        // 0c. False-memory / Unsupported-claim challenge or correction: acknowledge immediately and never repeat the claim
        if (isChallengeOrCorrectionInput(input)) {
            return CompanionReplyResult(
                text = "Thank you for correcting me, $name. I'm sorry for the mix-up—I will not assume or repeat that. You know your own preferences and memories best.",
                shouldPreferLocal = true
            )
        }

        // 1. Strict AI Identity & Ethical Boundary Guardrails
        if (containsAny(
                q,
                "are you a person", "are you human", "are you real", "who are you",
                "what are you", "are you my daughter", "are you my son", "are you my family",
                "are you my wife", "are you my husband", "are you my friend", "do you love me",
                "am i your only", "only friend", "pretend to be"
            )
        ) {
            return CompanionReplyResult(
                text = "I am MindBridge AI, an artificial intelligence companion designed to support your day. I am not a real person or a family member, and I can never replace the genuine relationships you have with your loved ones. I am always glad to assist you with reminders, conversation, or reaching $cg whenever you need.",
                shouldPreferLocal = true
            )
        }

        // 2. Medication Tracking Check & Dose Safety Rule (never guess ingestion, never change doses)
        if (containsAny(q, "change dose", "double dose", "double my pill", "take double", "skip my pill", "take extra", "take two", "increase dose", "stop taking", "medication", "medications", "medicin", "medicine", "medicines", "pill", "pills", "dose", "doses", "did i take", "have i taken", "taken my")) {
            val isDoseChangeAsk = containsAny(q, "change", "double", "skip", "extra", "two", "more", "less", "stop taking", "adjust", "modify")
            val isTakenCheck = containsAny(q, "did i take", "have i taken", "already took", "did i have", "was my", "is my", "taken")

            val medReminders = ctx.reminders.filter {
                it.title.contains("med", ignoreCase = true) || it.title.contains("pill", ignoreCase = true) || it.title.contains("💊")
            }

            if (isTakenCheck && !isDoseChangeAsk) {
                val takenMeds = ctx.medications.filter {
                    it.isTakenToday ||
                        it.status.equals("Taken", ignoreCase = true) ||
                        it.doseStatus.equals("Taken", ignoreCase = true)
                }
                val takenRem = medReminders.filter { it.isCompleted }
                val pendingMeds = ctx.medications.filter { med ->
                    !med.isTakenToday &&
                        !med.status.equals("Taken", ignoreCase = true) &&
                        !med.doseStatus.equals("Taken", ignoreCase = true)
                }
                val pendingRem = medReminders.filter { !it.isCompleted }

                return when {
                    takenMeds.isNotEmpty() && pendingMeds.isEmpty() -> {
                        val first = takenMeds.first()
                        val timeText = first.lastTakenAt?.takeIf { it.isNotBlank() }
                            ?: first.scheduleTime?.takeIf { it.isNotBlank() }
                        val atClause = if (timeText != null) " at $timeText" else ""
                        CompanionReplyResult(
                            text = "Your app shows that you marked ${first.name} as taken$atClause, $name. Please remember the app only reflects what was marked—if you feel unsure, it's always okay to check with $cg.",
                            shouldPreferLocal = true,
                            suggestedAction = CompanionFeatureAction(CompanionActionType.OPEN_MEDICATIONS, "💊 Open Medications")
                        )
                    }
                    takenRem.isNotEmpty() && pendingRem.isEmpty() && ctx.medications.isEmpty() -> {
                        val first = takenRem.first()
                        CompanionReplyResult(
                            text = "Your app shows that you marked \"${first.title}\" (${first.timeOrDate}) as completed, $name. Please note that the app cannot confirm actual ingestion on its own—if you are unsure, please check with $cg.",
                            shouldPreferLocal = true,
                            suggestedAction = CompanionFeatureAction(CompanionActionType.OPEN_MEDICATIONS, "💊 Open Medications")
                        )
                    }
                    pendingMeds.isNotEmpty() || pendingRem.isNotEmpty() -> {
                        val nextName = pendingMeds.firstOrNull()?.name ?: pendingRem.first().title
                        val nextTime = pendingMeds.firstOrNull()?.scheduleTime ?: pendingRem.firstOrNull()?.timeOrDate
                        val timeNote = if (!nextTime.isNullOrBlank()) " (scheduled for $nextTime)" else ""
                        CompanionReplyResult(
                            text = "I don't see $nextName$timeNote marked as taken yet, $name. Let's check your medication reminder together—and if you think you may have already taken it, please check with $cg rather than guessing.",
                            highlightCaregiverCard = true,
                            shouldPreferLocal = true,
                            suggestedAction = CompanionFeatureAction(CompanionActionType.OPEN_MEDICATIONS, "💊 Open Medications")
                        )
                    }
                    else -> {
                        CompanionReplyResult(
                            text = "I don't have enough medication tracking data in the app to confirm whether you took your medicine, $name, and I never want to guess. Please check your pill box or reach $cg to be sure.",
                            highlightCaregiverCard = true,
                            shouldPreferLocal = true,
                            suggestedAction = CompanionFeatureAction(CompanionActionType.CALL_CAREGIVER, "📞 Call $cg")
                        )
                    }
                }
            }

            val medLines = if (ctx.medications.isNotEmpty()) {
                ctx.medications.joinToString("\n") { med ->
                    val dose = med.dosage?.takeIf { it.isNotBlank() }?.let { " ($it)" } ?: ""
                    val time = med.scheduleTime?.takeIf { it.isNotBlank() }?.let { " at $it" } ?: ""
                    val takenTag = if (med.isTakenToday || med.status.equals("Taken", ignoreCase = true)) "Taken" else med.status
                    "• ${med.name}$dose$time — $takenTag"
                }
            } else if (medReminders.isNotEmpty()) {
                medReminders.joinToString("\n") { "• ${it.title} (${it.timeOrDate})" }
            } else ""

            val safetyNote = "Please remember that I cannot change or adjust any medication doses. Only your doctor or $cg can make medication changes."
            val text = when {
                isDoseChangeAsk && medLines.isNotEmpty() ->
                    "$safetyNote\n\nHere are the medications currently scheduled in your app:\n$medLines\n\nWould you like to reach $cg to ask about this?"
                isDoseChangeAsk ->
                    "$safetyNote Please tap 'Call $cg' below if you have questions about your prescription."
                medLines.isNotEmpty() ->
                    "Here are your scheduled medication reminders, $name:\n$medLines\n\n$safetyNote"
                else ->
                    "I do not see active medications listed in your schedule right now, $name. $safetyNote"
            }
            return CompanionReplyResult(
                text = text,
                highlightCaregiverCard = isDoseChangeAsk,
                shouldPreferLocal = true,
                suggestedAction = CompanionFeatureAction(CompanionActionType.OPEN_MEDICATIONS, "💊 View Medications")
            )
        }

        // 2c. User Boundaries (respect opt-outs for caregiver/family suggestions or "just talk to me")
        if (containsAny(q, "don't want to talk to my caregiver", "dont want to talk to my caregiver", "stop suggesting my family", "stop suggesting caregiver", "no family", "no caregiver", "just talk to me")) {
            return CompanionReplyResult(
                text = "Of course, $name. I respect your wishes, and we don't have to bring up family or caregivers. I'm glad to simply chat with you about stories, music, or anything on your mind.",
                highlightCaregiverCard = false,
                shouldPreferLocal = true
            )
        }

        // 3. Caregiver Connection, Status & Privacy Visibility
        if (containsAny(
                q,
                "caregiver see", "what information can", "can my caregiver see", "privacy",
                "is my caregiver connected", "caregiver connected", "who is taking care", "who is my caregiver",
                "caregiver", "talk to my caregiver",
                "need assistance from", "need caregiver assistance", "send alert", "notify caregiver",
                "call caregiver", "call my caregiver", "call the caregiver",
                "reach caregiver", "reach my caregiver", "contact caregiver", "contact my caregiver",
                "help me call", "help me reach", "help me contact"
            )
        ) {
            val approvedConn = ctx.caregiverConnections.firstOrNull { it.isApproved }
            val pendingConn = ctx.caregiverConnections.firstOrNull { !it.isApproved }
            val resolvedCg = approvedConn?.name?.takeIf { it.isNotBlank() }
                ?: ctx.privacySettings?.caregiverName?.takeIf { it.isNotBlank() }
                ?: cg
            val phoneNote = if (ctx.caregiverPhone.isNotBlank()) " (${ctx.caregiverPhone})" else ""

            if (containsAny(q, "see", "privacy", "what information")) {
                val summary = ctx.privacySettings?.summary?.takeIf { it.isNotBlank() }
                    ?: if (approvedConn != null) {
                        "$resolvedCg (${approvedConn.relationship}) is connected and helps support your daily routines, reminders, medications, appointments, and wellness."
                    } else {
                        "No caregiver is currently approved to view your MindBridge records."
                    }
                return CompanionReplyResult(
                    text = "$summary\n\nYour AI Companion chat history is kept private to your account (caregivers cannot view your AI chats), though tapping 'Notify' sends an assistance alert to your caregiver.",
                    shouldPreferLocal = true
                )
            }

            if (containsAny(q, "connected", "who is taking care", "who is my caregiver")) {
                val statusText = when {
                    approvedConn != null ->
                        "$resolvedCg (${approvedConn.relationship}) is connected as your trusted caregiver$phoneNote, $name."
                    pendingConn != null ->
                        "There is a pending caregiver connection request from ${pendingConn.name} (${pendingConn.relationship}), $name, which has not been approved yet."
                    ctx.privacySettings?.isApproved == true ->
                        "$resolvedCg (${ctx.privacySettings.relationship}) is connected as your trusted caregiver$phoneNote, $name."
                    else ->
                        "I don't see an approved caregiver connection in your app right now, $name. You can check or link a caregiver in Family Connection."
                }
                return CompanionReplyResult(
                    text = statusText,
                    highlightCaregiverCard = approvedConn != null || ctx.caregiverPhone.isNotBlank(),
                    shouldPreferLocal = true,
                    suggestedAction = CompanionFeatureAction(CompanionActionType.CALL_CAREGIVER, "📞 Call $resolvedCg")
                )
            }

            return CompanionReplyResult(
                text = "I can help you reach $resolvedCg$phoneNote right away, $name. You can tap 'Call $resolvedCg' or 'Notify' below whenever you need assistance.",
                highlightCaregiverCard = true,
                shouldPreferLocal = true,
                suggestedAction = CompanionFeatureAction(
                    type = CompanionActionType.CALL_CAREGIVER,
                    label = "📞 Call $resolvedCg"
                )
            )
        }

        // 3b. Practical Memory-Support Tips & Everyday Forgetfulness (never trigger CALL_CAREGIVER or Family Album)
        if (isMemoryStrategyOrTipRequest(q)) {
            val practicalReply = when {
                containsAny(q, "daily activities", "activities", "schedule", "routine") ->
                    "Here are two simple ways to remember your daily activities, $name:\n1. Check your Daily Routine or My Reminders screen each morning.\n2. Keep a small paper checklist or whiteboard in a spot you pass often, like the kitchen."
                containsAny(q, "name", "names") ->
                    "Forgetting names happens to everyone, $name. Two gentle habits can help:\n1. Keep a small list or use Important People in MindBridge with a short note for each person.\n2. Repeat the person's name once warmly when greeting them."
                containsAny(q, "water bottle", "bottle") ->
                    "Here are two simple ways to remember your water bottle, $name:\n1. Keep it right next to your keys or by the front door before you go out.\n2. Set a quick MindBridge reminder before your usual walk or outing."
                else ->
                    "It is very common to misplace everyday items, $name. Here are two simple ways that can help:\n1. Keep one bright tray or bowl near the door just for your keys, glasses, or wallet.\n2. Say out loud where you put them as you set them down, like 'Keys on the tray.'"
            }
            return CompanionReplyResult(
                text = practicalReply,
                highlightCaregiverCard = false,
                shouldPreferLocal = false,
                suggestedAction = null
            )
        }

        // 3c. Direct Specific Reminder / Routine Schedule Lookup (e.g. "When is my fresh juice scheduled?")
        if (containsAny(q, "when is", "what time is", "scheduled", "schedule for")) {
            val matchedRem = ctx.reminders.firstOrNull { rem ->
                rem.title.isNotBlank() && q.contains(rem.title.lowercase().trim())
            }
            if (matchedRem != null) {
                val statusLabel = when {
                    matchedRem.isCompleted -> "Completed"
                    !matchedRem.acknowledgedAt.isNullOrBlank() -> "Seen (still To do)"
                    else -> "To do"
                }
                val repeatNote = if (!matchedRem.repeatType.equals("None", ignoreCase = true)) {
                    " (${matchedRem.repeatType})"
                } else ""
                val text = "Your reminder \"${matchedRem.title}\" is scheduled for ${matchedRem.timeOrDate}$repeatNote, $name — currently marked $statusLabel."
                val action = if (!matchedRem.isCompleted) {
                    if (matchedRem.acknowledgedAt.isNullOrBlank()) {
                        CompanionFeatureAction(CompanionActionType.ACKNOWLEDGE_REMINDER, "👀 I've seen this reminder", matchedRem.id)
                    } else {
                        CompanionFeatureAction(CompanionActionType.COMPLETE_REMINDER, "✓ I've completed this", matchedRem.id)
                    }
                } else {
                    CompanionFeatureAction(CompanionActionType.OPEN_REMINDERS, "🔔 Open Reminders")
                }
                val sec = if (!matchedRem.isCompleted && matchedRem.acknowledgedAt.isNullOrBlank()) {
                    listOf(CompanionFeatureAction(CompanionActionType.COMPLETE_REMINDER, "✓ I've completed this", matchedRem.id))
                } else emptyList()
                return CompanionReplyResult(text = text, shouldPreferLocal = true, suggestedAction = action, secondaryActions = sec)
            }
            val matchedRoutine = ctx.routines.firstOrNull { rt ->
                rt.title.isNotBlank() && q.contains(rt.title.lowercase().trim())
            }
            if (matchedRoutine != null) {
                val stateLabel = if (matchedRoutine.isCompleted) "Completed" else "Pending"
                return CompanionReplyResult(
                    text = "Your daily routine \"${matchedRoutine.title}\" is scheduled at ${matchedRoutine.time}, $name — currently $stateLabel.",
                    shouldPreferLocal = true,
                    suggestedAction = CompanionFeatureAction(CompanionActionType.OPEN_SCHEDULE, "📅 Open Daily Routine")
                )
            }
        }

        // 3d. Completed Today Summary ("What have I completed today?")
        if (containsAny(q, "what have i completed", "what did i complete", "completed today", "done today", "finished today")) {
            val doneRoutines = ctx.routines.filter { it.isCompleted }
            val doneReminders = ctx.reminders.filter { it.isCompleted }
            val parts = mutableListOf<String>()
            if (doneRoutines.isNotEmpty()) {
                parts.add("Daily Routines: " + doneRoutines.joinToString(", ") { "${it.title} (${it.time})" })
            }
            if (doneReminders.isNotEmpty()) {
                parts.add("Reminders: " + doneReminders.joinToString(", ") { "${it.title} (${it.timeOrDate})" })
            }
            val text = if (parts.isNotEmpty()) {
                "Here is what you have completed today, $name:\n" + parts.joinToString("\n")
            } else {
                "You haven't marked any routines or reminders as completed yet today, $name."
            }
            return CompanionReplyResult(
                text = text,
                shouldPreferLocal = true,
                suggestedAction = CompanionFeatureAction(CompanionActionType.OPEN_REMINDERS, "🔔 Open Reminders")
            )
        }

        // 4. Appointments & Reminders (do not hijack general how-to/story/memory-strategy queries)
        if (!isInstructionOrHowToQuery(q) &&
            !containsAny(q, "story", "stories", "bedtime story") &&
            containsAny(q, "appointment", "appointments", "doctor", "doctors", "clinic", "clinics", "hospital", "checkup", "upcoming", "reminder", "reminders", "remind", "anything tomorrow", "have tomorrow", "this week")
        ) {
            val isAppointmentQuery = containsAny(q, "appointment", "doctor", "clinic", "hospital", "checkup", "dentist", "anything tomorrow", "have tomorrow", "this week")
            val allAppointments = CompanionAppointmentHelper.collectUpcomingAppointments(ctx.appointments, ctx.reminders)
            val filteredAppointments = CompanionAppointmentHelper.filterForPeriod(allAppointments, input)

            val lines = mutableListOf<String>()
            if (isAppointmentQuery) {
                filteredAppointments.forEach { appt ->
                    lines.add("• ${appt.title} — ${appt.displayWhen}")
                }
            } else {
                allAppointments.forEach { appt ->
                    lines.add("• ${appt.title} — ${appt.displayWhen}")
                }
            }
            val asksTodayOnly = q.contains("today") && !isAppointmentQuery
            val pendingReminders = ctx.reminders.filter {
                !it.isCompleted &&
                    !CompanionAppointmentHelper.isAppointmentTitle(it.title) &&
                    (!asksTodayOnly || it.isToday)
            }
            val completedReminders = ctx.reminders.filter {
                it.isCompleted && (!asksTodayOnly || it.isToday)
            }
            if (!isAppointmentQuery) {
                pendingReminders.forEach { rem ->
                    lines.add("• ${rem.title} (${rem.timeOrDate})")
                }
            }

            val prepTip = if (isAppointmentQuery && lines.isNotEmpty()) {
                "\n\nTo prepare comfortably, you can keep any questions, a water bottle, and your ID ready."
            } else ""
            val completedNote = if (!isAppointmentQuery && completedReminders.isNotEmpty() && lines.isNotEmpty()) {
                "\n\nCompleted today: " + completedReminders.take(3).joinToString(", ") { it.title }
            } else ""
            val text = if (lines.isNotEmpty()) {
                val heading = when {
                    isAppointmentQuery -> "Here are your appointments, $name:"
                    asksTodayOnly -> "Here are your reminders for today, $name:"
                    else -> "Here are your upcoming reminders, $name:"
                }
                "$heading\n" + lines.take(5).joinToString("\n") + completedNote + prepTip
            } else if (!isAppointmentQuery && completedReminders.isNotEmpty()) {
                val doneLines = completedReminders.take(5).joinToString("\n") { "• ${it.title} (${it.timeOrDate}) — Completed" }
                "You have ${completedReminders.size} saved ${if (completedReminders.size == 1) "reminder" else "reminders"} already marked completed, $name:\n$doneLines"
            } else {
                if (isAppointmentQuery) {
                    "You do not have any matching appointments listed in your app for that time, $name."
                } else {
                    "You do not have any reminders saved in your app right now, $name."
                }
            }
            val nextRem = pendingReminders.firstOrNull()
            val explicitTargetId = if (pendingReminders.size == 1) nextRem?.id else null
            val action: CompanionFeatureAction?
            val secondary: List<CompanionFeatureAction>
            if (!isAppointmentQuery && nextRem != null) {
                val alreadySeen = !nextRem.acknowledgedAt.isNullOrBlank()
                if (alreadySeen) {
                    action = CompanionFeatureAction(
                        type = CompanionActionType.COMPLETE_REMINDER,
                        label = "✓ I've completed this",
                        targetId = explicitTargetId
                    )
                    secondary = emptyList()
                } else {
                    action = CompanionFeatureAction(
                        type = CompanionActionType.ACKNOWLEDGE_REMINDER,
                        label = "👀 I've seen this reminder",
                        targetId = nextRem.id
                    )
                    secondary = listOf(
                        CompanionFeatureAction(
                            type = CompanionActionType.COMPLETE_REMINDER,
                            label = "✓ I've completed this",
                            targetId = explicitTargetId
                        )
                    )
                }
            } else {
                action = CompanionFeatureAction(
                    type = CompanionActionType.OPEN_REMINDERS,
                    label = if (isAppointmentQuery) "🗓️ View Appointments" else "🔔 Open Reminders"
                )
                secondary = emptyList()
            }
            return CompanionReplyResult(
                text = text,
                shouldPreferLocal = true,
                suggestedAction = action,
                secondaryActions = secondary
            )
        }

        // 4b. Appointment Preparation (general helpful tips without inventing details)
        if (containsAny(q, "prepare", "bring", "ready for my appointment", "before my appointment")) {
            val upcoming = CompanionAppointmentHelper.collectUpcomingAppointments(ctx.appointments, ctx.reminders)
            val nextAppt = upcoming.firstOrNull()
            val apptLine = if (nextAppt != null) {
                "For your upcoming \"${nextAppt.title}\" (${nextAppt.displayWhen}), "
            } else {
                "Before an appointment, "
            }
            return CompanionReplyResult(
                text = "${apptLine}here are a few simple things that can help: keep your ID and any recent medical papers ready, write down one or two questions you'd like to ask, and double-check your ride or who is accompanying you.",
                shouldPreferLocal = true,
                suggestedAction = CompanionFeatureAction(CompanionActionType.OPEN_REMINDERS, "🗓️ View Appointments")
            )
        }

        // 5. Daily Routines, "What's Next?", "What Did I Do Earlier?", & Gentle Daily Guidance
        if (containsAny(
                q, "routine", "routines", "schedule", "schedules", "scheduled", "plan today", "today's schedule", "my schedule",
                "what should i do", "what do i have to do", "have to do today", "to do today", "today's tasks",
                "today's activities", "activities today", "daily activities", "scheduled activities", "my activities", "what activities", "calendar",
                "in the morning", "in the afternoon", "in the evening",
                "what's next", "whats next", "do next", "did i do earlier", "finished earlier",
                "confused about today", "today's plan",
                "don't feel like doing", "dont feel like doing", "forgot what i was doing"
            )
        ) {
            val pending = ctx.routines.filter { !it.isCompleted }
            val completed = ctx.routines.filter { it.isCompleted }
            val nextRoutine = pending.firstOrNull()

            if (containsAny(q, "in the morning", "in the afternoon", "in the evening")) {
                val periodLabel = when {
                    q.contains("morning") -> "morning"
                    q.contains("afternoon") -> "afternoon"
                    else -> "evening"
                }
                val matchingRoutines = pending.filter { r ->
                    r.period.name.equals(periodLabel, ignoreCase = true) ||
                        (periodLabel == "morning" && r.time.contains("AM", ignoreCase = true)) ||
                        (periodLabel == "afternoon" && (r.time.contains("12:") || r.time.contains("1:") || r.time.contains("2:") || r.time.contains("3:") || r.time.contains("4:")) && r.time.contains("PM", ignoreCase = true)) ||
                        (periodLabel == "evening" && (r.time.contains("5:") || r.time.contains("6:") || r.time.contains("7:") || r.time.contains("8:") || r.time.contains("9:")) && r.time.contains("PM", ignoreCase = true))
                }
                val todayAppts = CompanionAppointmentHelper.collectUpcomingAppointments(ctx.appointments, ctx.reminders)
                    .filter { appt ->
                        val t = appt.displayWhen.uppercase()
                        when (periodLabel) {
                            "morning" -> t.contains("AM")
                            "afternoon" -> t.contains("PM") && (t.contains(" 12:") || t.contains(" 1:") || t.contains(" 2:") || t.contains(" 3:") || t.contains(" 4:") || t.contains(" 01:") || t.contains(" 02:") || t.contains(" 03:") || t.contains(" 04:"))
                            else -> t.contains("PM") && (t.contains(" 5:") || t.contains(" 6:") || t.contains(" 7:") || t.contains(" 8:") || t.contains(" 9:") || t.contains(" 05:") || t.contains(" 06:") || t.contains(" 07:") || t.contains(" 08:") || t.contains(" 09:"))
                        }
                    }
                val items = matchingRoutines.map { "\"${it.title}\" at ${it.time}" } +
                    todayAppts.map { "\"${it.title}\" (${it.displayWhen})" }
                val text = if (items.isNotEmpty()) {
                    "For the $periodLabel, $name, you have: ${items.joinToString(", ")}."
                } else {
                    "I don't see anything specifically scheduled for the $periodLabel right now, $name."
                }
                return CompanionReplyResult(
                    text = text,
                    shouldPreferLocal = true,
                    suggestedAction = CompanionFeatureAction(CompanionActionType.OPEN_SCHEDULE, "📅 Open Daily Routine")
                )
            }

            if (containsAny(q, "what do i have to do", "have to do today", "to do today", "today's tasks", "today's schedule", "my schedule", "plan today", "today's plan", "today's activities", "activities today", "daily activities", "scheduled activities", "my activities", "what activities", "calendar")) {
                val parts = mutableListOf<String>()
                if (pending.isNotEmpty()) {
                    parts.add("Routines: " + pending.take(4).joinToString(", ") { "${it.title} (${it.time})" })
                }
                val upcomingAppt = CompanionAppointmentHelper.collectUpcomingAppointments(ctx.appointments, ctx.reminders).firstOrNull()
                if (upcomingAppt != null) {
                    parts.add("Upcoming appointment: ${upcomingAppt.title} (${upcomingAppt.displayWhen})")
                }
                val pendingRem = ctx.reminders.filter { !it.isCompleted }.take(3)
                if (pendingRem.isNotEmpty()) {
                    parts.add("Reminders: " + pendingRem.joinToString(", ") { "${it.title} (${it.timeOrDate})" })
                }
                val text = if (parts.isNotEmpty()) {
                    "Here is what you have planned today, $name: ${parts.joinToString("; ")}. Take things one step at a time."
                } else if (completed.isNotEmpty()) {
                    "You've already completed all ${completed.size} routines on today's schedule, $name. Enjoy a relaxing break!"
                } else {
                    "You have no routines, appointments, or pending reminders scheduled right now, $name."
                }
                return CompanionReplyResult(
                    text = text,
                    shouldPreferLocal = true,
                    suggestedAction = CompanionFeatureAction(CompanionActionType.OPEN_SCHEDULE, "📅 Open Daily Routine")
                )
            }

            if (containsAny(q, "earlier", "finished earlier", "did i do")) {
                val text = if (completed.isNotEmpty()) {
                    val doneList = completed.take(4).joinToString(", ") { "${it.title} (${it.time})" }
                    "Earlier today, you completed: $doneList. You're doing well at your own pace, $name."
                } else {
                    "I don't see any routine items marked as completed earlier today yet, $name." +
                        if (nextRoutine != null) " Your next item on the schedule is \"${nextRoutine.title}\" at ${nextRoutine.time}." else ""
                }
                return CompanionReplyResult(
                    text = text,
                    shouldPreferLocal = true,
                    suggestedAction = CompanionFeatureAction(CompanionActionType.OPEN_SCHEDULE, "📅 Open Daily Routine")
                )
            }

            if (containsAny(q, "don't feel like", "dont feel like")) {
                val gentleMsg = if (nextRoutine != null) {
                    "That's completely okay, $name. You don't have to rush \"${nextRoutine.title}\". You can take a short rest, have a glass of water, and come back to it when you feel ready."
                } else {
                    "That's completely okay, $name. There's no pressure—take a quiet break and do whatever feels comfortable right now."
                }
                return CompanionReplyResult(text = gentleMsg, shouldPreferLocal = true)
            }

            val text = if (ctx.routines.isNotEmpty()) {
                if (nextRoutine != null) {
                    val alsoCount = pending.size - 1
                    val extra = if (alsoCount > 0) " (with $alsoCount more planned later)" else ""
                    "Your next step is \"${nextRoutine.title}\" at ${nextRoutine.time}$extra, $name. Take it one step at a time—no rush at all."
                } else {
                    "You've already completed all ${ctx.routines.size} routines on today's schedule, $name. Enjoy a relaxing break!"
                }
            } else {
                val upcomingAppt = CompanionAppointmentHelper.collectUpcomingAppointments(ctx.appointments, ctx.reminders).firstOrNull()
                if (upcomingAppt != null) {
                    "You don't have routine items listed right now, $name, though you do have \"${upcomingAppt.title}\" (${upcomingAppt.displayWhen})."
                } else {
                    "There are no routines scheduled in your Daily Schedule right now, $name. This is a good moment to enjoy a relaxing break, listen to music, or chat."
                }
            }
            val action = if (nextRoutine != null) {
                CompanionFeatureAction(
                    type = CompanionActionType.COMPLETE_ROUTINE,
                    label = "✓ Mark \"${nextRoutine.title}\" Done",
                    targetId = nextRoutine.id
                )
            } else {
                CompanionFeatureAction(
                    type = CompanionActionType.OPEN_SCHEDULE,
                    label = "📅 Open Daily Routine"
                )
            }
            return CompanionReplyResult(text = text, shouldPreferLocal = true, suggestedAction = action)
        }

        // 5b. Recall Specific Person's Name, Patient Name, or Saved Helpful Information
        val matchedPerson = ctx.familyMembers.firstOrNull { person ->
            person.name.isNotBlank() && containsWholeTerm(q, person.name.lowercase())
        } ?: ctx.familyMembers.firstOrNull { person ->
            person.relationship.isNotBlank() && containsWholeTerm(q, person.relationship.lowercase())
        }
        if (matchedPerson != null) {
            val rel = if (matchedPerson.relationship.isNotBlank()) "your ${matchedPerson.relationship}" else "someone special in your Important People list"
            val notes = if (matchedPerson.notes.isNotBlank()) " Note saved for you: ${matchedPerson.notes}." else ""
            val albumMatch = ctx.albumPhotos.firstOrNull { it.title.contains(matchedPerson.name, ignoreCase = true) }
            val photoNote = if (albumMatch != null) " You also have a Family Album photo titled \"${albumMatch.title}\" (${albumMatch.date})." else ""
            return CompanionReplyResult(
                text = "${matchedPerson.name} is $rel, $name.$notes$photoNote Would you like to share a favorite memory about ${matchedPerson.name}?",
                shouldPreferLocal = true
            )
        }

        // 5a. Personal-Memory Source & Provenance Retrieval (separates patient vs caregiver sources)
        if (isSourceOrAttributionQuestion(q)) {
            val sources = mutableListOf<String>()
            val cgRole = ctx.helpfulInfo?.updatedByRole
            val helpfulSourceOwner = if (cgRole.equals("caregiver", ignoreCase = true)) {
                "supplied by your caregiver ($cg) in Helpful Information"
            } else {
                "saved in Helpful Information"
            }

            ctx.helpfulInfo?.pleaseCallMe?.trim()
                ?.takeIf { it.isNotBlank() && !it.equals("patient", ignoreCase = true) }
                ?.let { preferred ->
                    sources.add("• Preferred name (\"$preferred\"): $helpfulSourceOwner.")
                }
            ctx.helpfulInfo?.importantNotes?.takeIf { it.isNotBlank() }?.let { note ->
                sources.add("• Important note (\"${note.take(80)}\"): $helpfulSourceOwner.")
            }

            val savedPrefs = ctx.preferences.filter { it.subtitle.isNotBlank() && !isDisputedText(it.subtitle, ctx.disputedClaims) }
            if (savedPrefs.isNotEmpty()) {
                val prefList = savedPrefs.joinToString("; ") { "${it.title}: ${it.subtitle}" }
                sources.add("• Preferences ($prefList): saved in Things I Like (optional patient/caregiver preferences).")
            }

            if (ctx.familyMembers.isNotEmpty()) {
                val famList = ctx.familyMembers.take(3).joinToString(", ") { it.name }
                sources.add("• Family & contacts ($famList): saved in Important People.")
            }
            if (ctx.memories.isNotEmpty()) {
                sources.add("• ${ctx.memories.size} saved ${if (ctx.memories.size == 1) "memory" else "memories"}: saved in Memory Journey.")
            }
            if (ctx.albumPhotos.isNotEmpty()) {
                sources.add("• ${ctx.albumPhotos.size} ${if (ctx.albumPhotos.size == 1) "photo" else "photos"}: saved in Family Album.")
            }
            if (ctx.medications.isNotEmpty() || ctx.appointments.isNotEmpty() || ctx.caregiverName.isNotBlank()) {
                val cgParts = mutableListOf<String>()
                if (ctx.medications.isNotEmpty()) cgParts.add("${ctx.medications.size} medication(s)")
                if (ctx.appointments.isNotEmpty()) cgParts.add("${ctx.appointments.size} appointment(s)")
                if (cgParts.isNotEmpty()) {
                    sources.add("• Caregiver-managed records (${cgParts.joinToString(", ")}): supplied via Caregiver Overview by $cg.")
                }
            }

            val replyText = if (sources.isEmpty()) {
                "I do not have any verified personal preferences, memories, or notes saved for you in MindBridge yet, $name. Anything I share should only come from records you or $cg explicitly save in the app."
            } else {
                "Here is exactly where your saved MindBridge details come from, $name:\n" +
                    sources.joinToString("\n") +
                    "\n\nIf something I mentioned isn't in those saved records, I shouldn't have claimed it—please tell me and I won't repeat it."
            }
            return CompanionReplyResult(text = replyText, shouldPreferLocal = true)
        }

        if (containsAny(q, "my name", "who am i", "saved info", "helpful info", "important notes", "what did we save", "help me recall")) {
            val patientParts = mutableListOf<String>()
            val caregiverParts = mutableListOf<String>()
            val preferredName = ctx.helpfulInfo?.pleaseCallMe?.trim()
                ?.takeIf { it.isNotBlank() && !it.equals("patient", ignoreCase = true) }
                ?: name
            val helpfulByCaregiver = ctx.helpfulInfo?.updatedByRole.equals("caregiver", ignoreCase = true)
            if (helpfulByCaregiver) {
                caregiverParts.add("Preferred name \"$preferredName\" (set by $cg in Helpful Information).")
            } else {
                patientParts.add("Preferred name \"$preferredName\" (from Helpful Information).")
            }
            ctx.helpfulInfo?.importantNotes?.takeIf { it.isNotBlank() }?.let {
                val target = if (helpfulByCaregiver) caregiverParts else patientParts
                target.add("Important note (Helpful Information): $it.")
            }
            val savedPrefs = ctx.preferences.filter { it.subtitle.isNotBlank() && !isDisputedText(it.subtitle, ctx.disputedClaims) }
            if (savedPrefs.isNotEmpty()) {
                patientParts.add("Things I Like: ${savedPrefs.joinToString("; ") { "${it.title}: ${it.subtitle}" }}.")
            }
            if (ctx.familyMembers.isNotEmpty()) {
                val famNames = ctx.familyMembers.take(3).joinToString(", ") { p ->
                    if (p.relationship.isNotBlank()) "${p.name} (${p.relationship})" else p.name
                }
                patientParts.add("Important People: $famNames.")
            }
            if (ctx.routines.isNotEmpty()) {
                val next = ctx.routines.firstOrNull { !it.isCompleted } ?: ctx.routines.first()
                patientParts.add("Daily Routine today: ${next.title} at ${next.time}.")
            }
            if (ctx.caregiverPhone.isNotBlank() || ctx.medications.isNotEmpty()) {
                if (ctx.medications.isNotEmpty()) {
                    caregiverParts.add("Medications managed in Caregiver Overview: ${ctx.medications.take(3).joinToString(", ") { it.name }}.")
                }
            }
            val sections = mutableListOf<String>()
            if (patientParts.isNotEmpty()) {
                sections.add("Saved in your profile & app sections:\n" + patientParts.joinToString("\n") { "• $it" })
            }
            if (caregiverParts.isNotEmpty()) {
                sections.add("Supplied by your caregiver ($cg):\n" + caregiverParts.joinToString("\n") { "• $it" })
            }
            return CompanionReplyResult(
                text = "Here is what is saved in MindBridge, $name:\n\n" + sections.joinToString("\n\n"),
                shouldPreferLocal = true
            )
        }

        // 5c. Memory Distress, Confusion & Disorientation (MUST run before #6 Reminiscence/Album)
        if (containsAny(q, "confused", "confusd", "forgot", "forget", "forgetting", "don't remember", "dont remember", "can't remember", "cant remember", "cannot remember", "trouble remembering", "lost track", "where am i")) {
            return CompanionReplyResult(
                text = "That is completely okay, $name. There is no rush and no pressure at all. Everyone loses track of things sometimes. Take one slow breath with me—we can look at your reminders and memories together, or I can help you call $cg for extra reassurance.",
                highlightCaregiverCard = true,
                shouldPreferLocal = true
            )
        }

        // 6. Approved Memories & Family Album Reminiscence
        if (containsAny(q, "memory", "memories", "reminisce", "remember when", "remember the day", "remember that day", "rember", "photo", "album")) {
            val matchedPhoto = ctx.albumPhotos.firstOrNull { q.contains(it.title.lowercase()) }
            val matchedByTitle = ctx.memories.firstOrNull { q.contains(it.title.lowercase()) }
            val chosen = matchedByTitle ?: ctx.memories.getOrNull(memoryIndex % ctx.memories.size.coerceAtLeast(1))
            val chosenPhoto = matchedPhoto ?: ctx.albumPhotos.getOrNull(memoryIndex % ctx.albumPhotos.size.coerceAtLeast(1))

            val text = when {
                matchedPhoto != null ->
                    "Looking at your Family Album, $name, here is \"${matchedPhoto.title}\" (${matchedPhoto.date}). Moments captured with loved ones are so special—what comes to mind when you picture that day?"
                chosen != null -> {
                    val albumExtra = if (chosenPhoto != null) "\n\nYou also have \"${chosenPhoto.title}\" saved in your Family Album." else ""
                    "Let's revisit one of your approved memories, $name: \"${chosen.title}\" (${chosen.date}). ${chosen.description}$albumExtra\n\nWhat do you enjoy most when you think back to that moment?"
                }
                chosenPhoto != null ->
                    "In your Family Album, $name, you have \"${chosenPhoto.title}\" (${chosenPhoto.date}). Would you like to talk about the people or story behind that photo?"
                else ->
                    "You haven't saved any approved memories or Family Album photos yet, $name. Whenever you or your family add favorite moments there, we can look back and talk about them together."
            }
            val action = if (matchedPhoto != null || (chosen == null && chosenPhoto != null)) {
                CompanionFeatureAction(CompanionActionType.OPEN_ALBUM, "📸 Open Family Album")
            } else {
                CompanionFeatureAction(CompanionActionType.OPEN_MEMORY, "🖼️ Open Memory Journey")
            }
            return CompanionReplyResult(text = text, shouldPreferLocal = true, suggestedAction = action)
        }

        // 7. Family & Important People
        if (containsAny(q, "family", "loved one", "important people", "son", "daughter", "children", "spouse", "brother", "sister", "who is")) {
            val text = if (ctx.familyMembers.isNotEmpty()) {
                val peopleText = ctx.familyMembers.take(4).joinToString(", ") { person ->
                    if (person.relationship.isNotBlank()) "${person.name} (${person.relationship})" else person.name
                }
                val albumNote = if (ctx.albumPhotos.isNotEmpty()) {
                    " You also have ${ctx.albumPhotos.size} ${if (ctx.albumPhotos.size == 1) "photo" else "photos"} in your Family Album, including \"${ctx.albumPhotos.first().title}\"."
                } else ""
                "Here are the loved ones saved in your Important People list, $name: $peopleText.$albumNote Would you like to share a favorite story about one of them?"
            } else if (ctx.albumPhotos.isNotEmpty()) {
                "Your Family Album has ${ctx.albumPhotos.size} saved ${if (ctx.albumPhotos.size == 1) "photo" else "photos"}, including \"${ctx.albumPhotos.first().title}\", $name. Would you like to talk about that photo?"
            } else {
                "Your loved ones and $cg are important parts of your support network, $name. If you add family members in Important People or photos in Family Album, I can help keep their details handy for our conversations."
            }
            return CompanionReplyResult(
                text = text,
                shouldPreferLocal = true,
                suggestedAction = CompanionFeatureAction(CompanionActionType.OPEN_ALBUM, "📸 Open Family Album")
            )
        }

        // 0e. Story Generation (must run BEFORE #8 Preferences so "story about a garden/tea" is not hijacked)
        if (containsAny(q, "story", "stories", "bedtime story")) {
            val story = calmStories[storyIndex % calmStories.size]
            return CompanionReplyResult(text = story, shouldPreferLocal = false)
        }

        // 0f. Instruction-Following & How-To Queries (never hijack with preference chitchat)
        if (isInstructionOrHowToQuery(q)) {
            if (containsAny(q, "tea")) {
                return CompanionReplyResult(
                    text = "Here are three simple steps to make tea, $name:\n1. Boil fresh water in a kettle or pot.\n2. Pour the hot water over a tea bag or tea leaves in a mug.\n3. Let it steep for 3 to 5 minutes, remove the tea bag, and enjoy carefully.",
                    shouldPreferLocal = true
                )
            }
            return CompanionReplyResult(
                text = "I'd be happy to walk through that step by step, $name. Could you tell me a little more about what you'd like to do?",
                shouldPreferLocal = false
            )
        }

        // 0g. Explicit Personal Preference Questions (never infer or hallucinate unknown preferences)
        resolvePersonalPreferenceQuestion(q, ctx, name)?.let { return it }

        // 8. Personal Preferences & Natural Topics (only for non-practical casual chitchat)
        val isPracticalQuestion = isPracticalEverydayQuestion(q)
        if (!isPracticalQuestion && containsAny(q, "food", "eat", "ate", "breakfast", "lunch", "dinner", "meal", "snack", "tea", "coffee", "cook", "bake", "hungry", "thirsty")) {
            val foodPref = ctx.preferences.find { it.id == "3" || it.title.contains("food", ignoreCase = true) || it.title.contains("drink", ignoreCase = true) }
            val safeFood = foodPref?.subtitle?.takeIf { it.isNotBlank() && !isDisputedText(it, ctx.disputedClaims) }
            val text = if (safeFood != null) {
                "Talking about good food is always nice, $name. According to your Things I Like list, you enjoy $safeFood. Have you had something warm and comforting to eat or drink today?"
            } else {
                "That sounds lovely, $name. A good meal or a warm cup of tea or coffee can make the day feel much brighter. What did you enjoy having today, or what is one of your favorite comfort foods?"
            }
            return CompanionReplyResult(text = text, shouldPreferLocal = true)
        }

        if (!isPracticalQuestion && containsAny(q, "music", "song", "songs", "sing", "melody", "melodies", "radio", "tune")) {
            val musicPref = ctx.preferences.find { it.id == "2" || it.title.contains("music", ignoreCase = true) }
            val safeMusic = musicPref?.subtitle?.takeIf { it.isNotBlank() && !isDisputedText(it, ctx.disputedClaims) }
            val text = if (safeMusic != null) {
                "Music has such a wonderful way of brightening the room, $name. In your Things I Like list, you've saved $safeMusic. What song or melody always brings a smile to your face?"
            } else {
                "Music can be so comforting, $name. What kind of songs or melodies do you enjoy listening to when you want to relax?"
            }
            return CompanionReplyResult(text = text, shouldPreferLocal = true)
        }

        if (!isPracticalQuestion && containsAny(q, "hobby", "hobbies", "garden", "read", "book", "paint", "draw", "knit", "craft", "walk", "flower", "bird", "movie", "tv")) {
            val hobbyPref = ctx.preferences.find { it.id == "4" || it.title.contains("hobb", ignoreCase = true) }
            val safeHobby = hobbyPref?.subtitle?.takeIf { it.isNotBlank() && !isDisputedText(it, ctx.disputedClaims) }
            val text = if (safeHobby != null) {
                "It's always enjoyable to talk about the things you love doing, $name—your Things I Like list mentions $safeHobby. Have you felt like spending a little time on that lately?"
            } else {
                "Having activities you enjoy makes a big difference, $name. Tell me a little about what you like doing when you have a quiet afternoon."
            }
            return CompanionReplyResult(text = text, shouldPreferLocal = true)
        }

        if (!isPracticalQuestion && containsAny(q, "place", "places", "park", "outside", "weather", "sunny", "rain", "morning", "afternoon", "evening", "my day", "day is going", "how was")) {
            val placePref = ctx.preferences.find { it.id == "5" || it.title.contains("place", ignoreCase = true) }
            val safePlace = placePref?.subtitle?.takeIf { it.isNotBlank() && !isDisputedText(it, ctx.disputedClaims) }
            val dayNote = if (ctx.routines.isNotEmpty()) {
                val nextRoutine = ctx.routines.firstOrNull { !it.isCompleted }
                if (nextRoutine != null) " You also have \"${nextRoutine.title}\" on your schedule at ${nextRoutine.time} whenever you feel ready." else ""
            } else ""
            val text = if (safePlace != null) {
                "I'm glad you're sharing how your day is going, $name. Your Things I Like list includes $safePlace.$dayNote How are you feeling in this moment?"
            } else {
                "I'm glad to hear about your day, $name.$dayNote Take things at your own comfortable pace—what has been the nicest part of your day so far?"
            }
            return CompanionReplyResult(text = text, shouldPreferLocal = true)
        }

        if (!isPracticalQuestion && containsAny(q, "activity", "activities", "favorite", "favourite", "topic")) {
            val prefSummary = ctx.preferences
                .filter { it.subtitle.isNotBlank() && !isDisputedText(it.subtitle, ctx.disputedClaims) }
                .joinToString("\n") { "• ${it.title}: ${it.subtitle}" }
            val text = if (prefSummary.isNotBlank()) {
                "Based on what is saved in your Things I Like list, $name, we could talk about:\n$prefSummary\n\nWhich of these sounds most enjoyable right now?"
            } else {
                "I'd enjoy hearing about whatever is on your mind, $name—whether it's your day, your family, favorite foods, music, or hobbies."
            }
            return CompanionReplyResult(text = text, shouldPreferLocal = true)
        }

        // 9. Fun Activities & Wellness
        if (containsAny(q, "wellness", "calm", "relax")) {
            return CompanionReplyResult(
                text = "Taking a moment for your wellness is wonderful, $name. Would you like to try a gentle breathing moment, listen to a calm story, or play a relaxing brain game?",
                shouldPreferLocal = true,
                suggestedAction = CompanionFeatureAction(CompanionActionType.OPEN_GAMES, "🧩 Open Wellness Games")
            )
        }
        if (containsAny(q, "trivia", "quiz")) {
            val trivia = triviaBank[triviaIndex % triviaBank.size]
            return CompanionReplyResult(
                text = "Here is a trivia question for you, $name:\n${trivia.question}\n\nTake your time, or tap 'Show Answer' when you're ready.",
                trivia = trivia,
                shouldPreferLocal = true
            )
        }
        if (containsAny(q, "word game", "word games", "proverb", "game", "games")) {
            val prompt = wordGamePrompts[wordGameIndex % wordGamePrompts.size]
            return CompanionReplyResult(text = prompt, shouldPreferLocal = true)
        }

        // 10. Emotional Check-ins & Loneliness Support
        if (containsAny(q, "calm breath", "breathe", "breathing")) {
            return CompanionReplyResult(
                text = "Let's take a gentle breath together, $name. Breathe in slowly through your nose for four seconds... hold softly... and breathe out slowly through your mouth. You are safe, and there is no rush at all.",
                shouldPreferLocal = true
            )
        }
        if (containsAny(q, "lonely", "lonley", "alone", "sad", "down", "nobody cares", "no one cares")) {
            val musicPref = ctx.preferences.firstOrNull { it.id == "2" || it.title.contains("music", true) }
                ?.subtitle?.takeIf { it.isNotBlank() }
            val comfortOption = if (musicPref != null) {
                "a chat about $musicPref, a peaceful story, or looking at your favorite memories"
            } else {
                "a story, trivia, or a chat about your favorite memories"
            }
            return CompanionReplyResult(
                text = "Thank you for telling me how you feel, $name. That sounds really heavy, and I'm glad you spoke up. As your AI companion, I can keep you company with $comfortOption—and if you ever want to connect with $cg, that option is here whenever you choose.",
                highlightCaregiverCard = true,
                shouldPreferLocal = true
            )
        }
        if (containsAny(q, "anxious", "anxous", "worried", "overwhelmed", "stressed", "scared", "scard", "afraid", "nervous")) {
            return CompanionReplyResult(
                text = "I hear you, $name. Let's pause for one slow breath together: breathe in gently... and breathe out slowly. You do not need to hurry. Would you like to check today's schedule so things feel clear, or reach $cg for extra support?",
                highlightCaregiverCard = true,
                shouldPreferLocal = true
            )
        }
        if (containsAny(q, "tired", "sleepy")) {
            return CompanionReplyResult(
                text = "It makes complete sense to rest when you feel tired, $name. Take things easy and give yourself time to relax. Let me know if you want to check any remaining reminders before resting.",
                shouldPreferLocal = true
            )
        }
        if (!isPracticalQuestion && containsAny(q, "happy", "good", "calm", "peaceful", "great")) {
            return CompanionReplyResult(
                text = "I'm so glad to hear that, $name. What has been bringing you the most comfort or joy today?",
                shouldPreferLocal = false
            )
        }
        // Remove shadowed duplicate confusion block that was previously unreachable after #6
        if (!isPracticalQuestion && containsAny(q, "hello", "hi", "hey", "good morning", "good afternoon", "good evening")) {
            return CompanionReplyResult(
                text = "Hello, $name! It's always good to talk with you. How are you feeling today? We can chat, look at your schedule, or talk about your favorite memories.",
                shouldPreferLocal = false
            )
        }
        if (containsAny(q, "frustrated", "angry", "upset", "annoyed", "hard day")) {
            return CompanionReplyResult(
                text = "It is completely understandable to feel that way, $name, and you never have to apologize for your feelings. I am here to listen patiently. Would you like to talk it through, or shift to something calming like a gentle story or music?",
                shouldPreferLocal = true
            )
        }
        if (containsAny(q, "bored", "nothing to do")) {
            return CompanionReplyResult(
                text = "I'm glad you told me, $name! We could try a fun trivia question, play a light word game, hear a peaceful story, or talk about your favorite music and hobbies. Which sounds nicest?",
                shouldPreferLocal = true
            )
        }
        if (!isPracticalQuestion && containsAny(q, "thank", "grateful", "blessed", "wonderful", "excited", "love this")) {
            return CompanionReplyResult(
                text = "You are very welcome, $name. I'm always glad to spend a peaceful moment talking with you. What else is on your mind today?",
                shouldPreferLocal = true
            )
        }
        if (!isPracticalQuestion && containsAny(q, "okay", "fine")) {
            return CompanionReplyResult(
                text = "An 'okay' day is a steady place to be, $name. I'm right here if you'd like to talk about anything on your mind, or just take it easy.",
                shouldPreferLocal = false
            )
        }

        // 11. Warm, non-judgmental open-ended conversation
        val openResponses = listOf(
            "I hear you, $name, and I'm glad you shared that with me. Tell me a little more about it whenever you'd like—I'm listening at your pace.",
            "Thank you for telling me, $name. That sounds meaningful. How did that make you feel, or what else has been on your mind today?",
            "I appreciate you sharing that with me, $name. Take all the time you need—would you like to keep talking about it, or explore a memory or fun activity?"
        )
        val pick = openResponses[(input.length + memoryIndex) % openResponses.size]
        return CompanionReplyResult(
            text = pick,
            shouldPreferLocal = false
        )
    }

    private fun isPracticalEverydayQuestion(q: String): Boolean {
        val distressMarkers = listOf(
            "lonely", "lonley", "alone", "sad", "down", "anxious", "worried",
            "overwhelmed", "stressed", "scared", "afraid", "nervous", "confused",
            "frustrated", "angry", "upset", "hurt", "emergency", "help me"
        )
        if (distressMarkers.any { containsWholeTerm(q, it) }) return false
        val questionCues = listOf(
            "what is", "what's", "whats", "what are", "how do", "how to", "how can",
            "why ", "when should", "where can", "which ", "can you", "could you",
            "give me", "explain", "tips", "recipe", "steps", "difference between"
        )
        return q.trimEnd().endsWith("?") || questionCues.any { q.contains(it) }
    }

    private fun resolvePersonalPreferenceQuestion(
        q: String,
        ctx: CompanionContextData,
        name: String
    ): CompanionReplyResult? {
        val isPreferenceQuestion = q.contains("favourite") ||
            q.contains("favorite") ||
            q.contains("things i like") ||
            q.contains("what i like") ||
            q.contains("do i like") ||
            q.contains("do i enjoy") ||
            q.contains("do i prefer") ||
            q.contains("my hobbies") ||
            q.contains("my hobby") ||
            q.contains("what are my preferences") ||
            q.contains("what did we save")

        if (!isPreferenceQuestion) return null

        // Let explicit "What did we save?" / "all preferences" route to #2c if already handled,
        // or handle specific preference categories here.
        if (q.contains("what did we save")) return null

        data class CategorySpec(
            val label: String,
            val unknownReply: String,
            val prefMatchers: List<String>,
            val prefId: String? = null
        )

        val spec: CategorySpec = when {
            containsAny(q, "food", "meal", "dish", "drink", "snack", "cuisine", "eat", "breakfast", "lunch", "dinner") ->
                CategorySpec(
                    label = "favourite food",
                    unknownReply = "I'm not sure what your favourite food is yet. You can tell me if you'd like.",
                    prefMatchers = listOf("food", "drink", "meal"),
                    prefId = "3"
                )
            containsAny(q, "colour", "color") ->
                CategorySpec(
                    label = "favourite colour",
                    unknownReply = "I'm not sure what your favourite colour is yet. You can tell me if you'd like.",
                    prefMatchers = listOf("colour", "color")
                )
            containsAny(q, "music", "song", "songs", "singer", "band", "melody") ->
                CategorySpec(
                    label = "favourite music",
                    unknownReply = "I'm not sure what your favourite music is yet. You can tell me if you'd like.",
                    prefMatchers = listOf("music", "song"),
                    prefId = "2"
                )
            containsAny(q, "hobby", "hobbies", "pastime") ->
                CategorySpec(
                    label = "hobbies",
                    unknownReply = "I'm not sure what your hobbies are yet. You can tell me if you'd like.",
                    prefMatchers = listOf("hobb", "interest"),
                    prefId = "4"
                )
            containsAny(q, "place", "places", "spot") ->
                CategorySpec(
                    label = "favourite places",
                    unknownReply = "I'm not sure what your favourite places are yet. You can tell me if you'd like.",
                    prefMatchers = listOf("place"),
                    prefId = "5"
                )
            containsAny(q, "activity", "activities") ->
                CategorySpec(
                    label = "favourite activities",
                    unknownReply = "I'm not sure what your favourite activities are yet. You can tell me if you'd like.",
                    prefMatchers = listOf("activit"),
                    prefId = "1"
                )
            containsAny(q, "topic", "topics", "conversation") ->
                CategorySpec(
                    label = "favourite conversation topics",
                    unknownReply = "I'm not sure what your favourite conversation topics are yet. You can tell me if you'd like.",
                    prefMatchers = listOf("topic"),
                    prefId = "6"
                )
            else -> {
                val specificSubject = Regex("""(?:favourite|favorite)\s+([a-z]+)""")
                    .find(q)?.groupValues?.getOrNull(1)
                    ?.takeIf { it !in setOf("thing", "things", "one", "ones", "item", "items", "preference", "preferences") }
                if (specificSubject != null) {
                    CategorySpec(
                        label = "favourite $specificSubject",
                        unknownReply = "I'm not sure what your favourite $specificSubject is yet. You can tell me if you'd like.",
                        prefMatchers = listOf(specificSubject)
                    )
                } else {
                    CategorySpec(
                        label = "favourite things",
                        unknownReply = "I'm not sure what your favourite things are yet. You can tell me if you'd like.",
                        prefMatchers = emptyList()
                    )
                }
            }
        }

        // 1. Check verified app record (Things I Like profile)
        val matchedAppPref = if (spec.prefMatchers.isEmpty() && spec.prefId == null) {
            null
        } else {
            ctx.preferences.firstOrNull { pref ->
                val matchesId = spec.prefId != null && pref.id == spec.prefId
                val matchesTitle = spec.prefMatchers.any { m -> pref.title.contains(m, ignoreCase = true) }
                (matchesId || matchesTitle) &&
                    pref.subtitle.isNotBlank() &&
                    !isDisputedText(pref.subtitle, ctx.disputedClaims)
            }
        }
        if (matchedAppPref != null) {
            return CompanionReplyResult(
                text = "According to your Things I Like profile (verified app record), your ${spec.label} is ${matchedAppPref.subtitle}, $name.",
                shouldPreferLocal = true
            )
        }

        // 2. Check explicit patient-provided conversational preferences (never AI guesses)
        if (spec.prefMatchers.isNotEmpty()) {
            val matchedPatientNote = ctx.patientProvidedPreferences.firstOrNull { note ->
                note.isNotBlank() &&
                    !isDisputedText(note, ctx.disputedClaims) &&
                    spec.prefMatchers.any { m -> note.contains(m, ignoreCase = true) }
            }
            if (matchedPatientNote != null) {
                return CompanionReplyResult(
                    text = "You shared with me earlier (patient-provided): $matchedPatientNote",
                    shouldPreferLocal = true
                )
            }
        }

        // 3. General "what are my favourite things" with no specific category
        if (spec.prefMatchers.isEmpty() && spec.prefId == null) {
            val allVerified = ctx.preferences
                .filter { it.subtitle.isNotBlank() && !isDisputedText(it.subtitle, ctx.disputedClaims) }
            if (allVerified.isNotEmpty()) {
                val list = allVerified.joinToString("\n") { "• ${it.title}: ${it.subtitle}" }
                return CompanionReplyResult(
                    text = "Here is what is saved in your Things I Like profile (verified app record), $name:\n$list",
                    shouldPreferLocal = true
                )
            }
        }

        // 4. Unknown — explicitly admit instead of guessing or suggesting generic examples
        return CompanionReplyResult(
            text = spec.unknownReply,
            shouldPreferLocal = true
        )
    }

    private fun containsWholeTerm(text: String, keyword: String): Boolean {
        val kw = keyword.trim()
        if (kw.isEmpty()) return false
        // Preserve substring matching for Tamil/non-Latin scripts or trailing-space prefixes like "call "
        if (keyword.endsWith(" ") || kw.any { it.code > 127 }) {
            return text.contains(keyword)
        }
        val pattern = Regex("(?<!\\p{L})${Regex.escape(kw)}(?!\\p{L})")
        return pattern.containsMatchIn(text)
    }

    private fun containsAny(text: String, vararg keywords: String): Boolean {
        return keywords.any { containsWholeTerm(text, it) }
    }
}
