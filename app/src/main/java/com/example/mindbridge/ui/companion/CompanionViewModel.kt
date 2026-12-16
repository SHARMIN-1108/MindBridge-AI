package com.example.mindbridge.ui.companion

import android.app.Application
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.mindbridge.data.local.CompanionChatHistoryStore
import com.example.mindbridge.data.local.CompanionMemoryStore
import com.example.mindbridge.data.local.LocalModelManager
import com.example.mindbridge.data.local.MindBridgePrefs
import com.example.mindbridge.data.local.ModelStatus
import com.example.mindbridge.data.local.OnDeviceLlmService
import com.example.mindbridge.data.local.UserAccountDataStore
import com.example.mindbridge.data.network.model.EmotionOption
import com.example.mindbridge.data.network.model.QuickPrompt
import com.example.mindbridge.data.repository.AlbumRepository
import com.example.mindbridge.data.repository.CaregiverRepository
import com.example.mindbridge.data.repository.CompanionRepository
import com.example.mindbridge.data.repository.HelpfulInfoRepository
import com.example.mindbridge.data.repository.ImportantPeopleRepository
import com.example.mindbridge.data.repository.MemoryRepository
import com.example.mindbridge.data.repository.PreferencesRepository
import com.example.mindbridge.data.repository.ReminderRepository
import com.example.mindbridge.data.repository.ScheduleRepository
import com.example.mindbridge.data.repository.SupportRepository
import com.example.mindbridge.utils.GreetingUtils
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

/**
 * ViewModel for the AI Companion Screen adhering to MVVM architecture.
 * Directly integrates with CompanionRepository to persist and retrieve from MySQL backend.
 */
class CompanionViewModel(application: Application) : AndroidViewModel(application), TextToSpeech.OnInitListener {

    private val repository = CompanionRepository()
    private val onDeviceLlmService = OnDeviceLlmService()
    private val pendingActionManager = PendingActionManager()
    private var generationJob: kotlinx.coroutines.Job? = null
    private val emotionTfliteClassifier = com.example.mindbridge.data.local.OnDeviceEmotionTfliteClassifier(application)
    private var textToSpeech: TextToSpeech? = null
    private var isTtsReady = false
    private var speechRecognizer: SpeechRecognizer? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private var contextData = CompanionContextData()
    private var activeAccountKey = CompanionMemoryStore.currentAccountKey()
    private val chatUploadMutex = Mutex()
    private var sessionEmotion = SessionEmotion.NEUTRAL
    private var suppressFamilySuggestions = false
    private var memoryIndex = 0
    private var triviaIndex = 0
    private var storyIndex = 0
    private var wordGameIndex = 0

    private val messageIdSeq = AtomicLong(System.currentTimeMillis())
    private val tfliteClassificationSeq = AtomicLong(0L)

    private fun nextMessageId(): String = messageIdSeq.incrementAndGet().toString()

    private val userName: String
        get() = MindBridgePrefs.getPreferredCallName()
            ?: (if (MindBridgePrefs.isCaregiverRole()) MindBridgePrefs.getActivePatientName() else null)
            ?: MindBridgePrefs.getSafeUserDisplayName().ifBlank { "Friend" }

    private val _uiState = MutableStateFlow(
        CompanionUiState(
            userName = userName,
            greeting = "${GreetingUtils.getTimeBasedGreeting()}, $userName. How are you feeling today?",
            subtitle = "Would you like to talk, hear something cheerful, or look at what you have planned for today?",
            latestReplyText = "${GreetingUtils.getTimeBasedGreeting()}, $userName. Would you like to talk, hear something cheerful, or look at what you have planned for today?"
        )
    )
    val uiState: StateFlow<CompanionUiState> = _uiState.asStateFlow()

    init {
        CompanionMemoryStore.init(application)
        CompanionChatHistoryStore.init(application)
        activeAccountKey = CompanionMemoryStore.currentAccountKey()
        val cachedMessages = CompanionChatHistoryStore.loadMessages(activeAccountKey)
        if (cachedMessages.isNotEmpty()) {
            _uiState.update { it.copy(messages = cachedMessages) }
        }
        try {
            textToSpeech = TextToSpeech(application, this)
        } catch (_: Exception) {}
        LocalModelManager.refreshState(application)
        viewModelScope.launch {
            LocalModelManager.state.collect { mState ->
                _uiState.update { it.copy(modelState = mState) }
                if (mState.status == ModelStatus.READY) {
                    val file = LocalModelManager.getModelFile(application)
                    if (file.exists()) {
                        launch(kotlinx.coroutines.Dispatchers.IO) {
                            onDeviceLlmService.ensureInitialized(file.absolutePath, "")
                        }
                    }
                }
            }
        }
        loadStateFromBackend()
        viewModelScope.launch {
            PreferencesRepository.preferences.collect { latestPrefs ->
                if (latestPrefs.any { it.subtitle.isNotBlank() } || contextData.preferences.isEmpty()) {
                    contextData = contextData.copy(preferences = latestPrefs)
                }
            }
        }
    }

    /**
     * Refreshes live reminder and preference records for the active patient when the Companion screen resumes.
     */
    fun refreshLiveRemindersOnResume() {
        if (!MindBridgePrefs.isLoggedIn()) return
        viewModelScope.launch {
            flushPendingChatUploads()
            refreshContextReminders()
            refreshContextPreferences()
            refreshAiRecommendations()
        }
    }

    private suspend fun flushPendingChatUploads() = chatUploadMutex.withLock {
        if (!MindBridgePrefs.isLoggedIn()) return@withLock
        val pendingUploads = CompanionChatHistoryStore.getPendingUploads(activeAccountKey)
        for (pending in pendingUploads) {
            val uploadRes = runCatching {
                repository.sendMessage(pending.userMessage, pending.aiResponse)
            }.getOrNull()
            if (uploadRes?.isSuccess == true) {
                CompanionChatHistoryStore.markSynced(activeAccountKey, pending.localId)
            }
        }
    }

    private suspend fun refreshContextPreferences() {
        val targetPatientId = if (MindBridgePrefs.isCaregiverRole()) MindBridgePrefs.getActivePatientId() else null
        val freshPrefs = withTimeoutOrNull(650L) {
            runCatching { PreferencesRepository.loadPreferences(targetPatientId) }.getOrNull()
        } ?: PreferencesRepository.preferences.value
        if (freshPrefs.isNotEmpty()) {
            contextData = contextData.copy(preferences = freshPrefs)
        }
    }

    private suspend fun refreshAiRecommendations() {
        val targetPatientId = if (MindBridgePrefs.isCaregiverRole()) MindBridgePrefs.getActivePatientId() else null
        val recs = runCatching {
            repository.getAiRecommendations(targetPatientId).getOrNull()?.recommendations.orEmpty()
        }.getOrNull() ?: return
        if (recs.isNotEmpty()) {
            _uiState.update { it.copy(aiRecommendations = recs) }
        }
    }

    private fun isPreferenceRelatedQuery(input: String): Boolean {
        val q = input.lowercase(Locale.ROOT)
        return q.contains("favourite") ||
            q.contains("favorite") ||
            q.contains("things i like") ||
            q.contains("preference") ||
            q.contains("hobby") ||
            q.contains("hobbies") ||
            q.contains("food") ||
            q.contains("music") ||
            q.contains("colour") ||
            q.contains("color") ||
            q.contains("place") ||
            q.contains("activit")
    }

    private suspend fun refreshContextReminders() {
        val targetPatientId = if (MindBridgePrefs.isCaregiverRole()) MindBridgePrefs.getActivePatientId() else null
        val freshReminders = withTimeoutOrNull(650L) {
            runCatching { ReminderRepository().getReminders(targetPatientId).getOrNull() }.getOrNull()
        } ?: UserAccountDataStore.getReminders()
        contextData = contextData.copy(reminders = freshReminders)
        _uiState.update { it.copy(pendingRemindersCount = freshReminders.count { r -> !r.isCompleted }) }
    }

    private fun isReminderRelatedQuery(input: String): Boolean {
        val q = input.lowercase(Locale.ROOT)
        return q.contains("reminder") ||
            q.contains("remind") ||
            q.contains("schedule") ||
            q.contains("routine") ||
            q.contains("appointment") ||
            q.contains("medication") ||
            q.contains("medicine") ||
            q.contains("pill") ||
            q.contains("today") ||
            q.contains("plan") ||
            q.contains("next") ||
            q.contains("task") ||
            q.contains("to do") ||
            q.contains("todo") ||
            q.contains("done") ||
            q.contains("complete")
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val tts = textToSpeech
            val localeReady = resolveAndApplyEnglishTtsLocale(tts)
            if (!localeReady) {
                isTtsReady = false
                return
            }
            tts?.setSpeechRate(0.88f)
            tts?.setPitch(1.02f)
            textToSpeech?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    _uiState.update {
                        it.copy(
                            isSpeaking = true,
                            visualState = CompanionVisualState.SPEAKING,
                            errorMessage = null
                        )
                    }
                }

                override fun onDone(utteranceId: String?) {
                    _uiState.update {
                        it.copy(
                            isSpeaking = false,
                            visualState = CompanionVisualState.FINISHED
                        )
                    }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    _uiState.update {
                        it.copy(
                            isSpeaking = false,
                            visualState = CompanionVisualState.ERROR,
                            errorMessage = "I had trouble speaking that aloud. Would you like to try again?"
                        )
                    }
                }
            })
            isTtsReady = true
        }
    }

    fun loadStateFromBackend() {
        val currentKey = CompanionMemoryStore.currentAccountKey()
        if (currentKey != activeAccountKey) {
            activeAccountKey = currentKey
            pendingActionManager.invalidateForAccountChange(currentKey)
            contextData = CompanionContextData(patientName = userName)
            sessionEmotion = SessionEmotion.NEUTRAL
            suppressFamilySuggestions = false
            viewModelScope.launch { onDeviceLlmService.release() }
        }
        val currentName = userName
        _uiState.update { it.copy(userName = currentName) }
        if (!MindBridgePrefs.isLoggedIn()) return
        loadPersonalizedContext()

        viewModelScope.launch {
            // Flush any offline-queued exchanges to server first
            flushPendingChatUploads()

            val result = repository.getCompanionState()
            result.onSuccess { response ->
                val resolvedName = MindBridgePrefs.getPreferredCallName()
                    ?: MindBridgePrefs.sanitizeDisplayName(response.patientName)
                    ?: currentName
                val greeting = response.greeting ?: "Hello $resolvedName. How are you feeling today?"
                val cgName = response.caregiver?.name ?: _uiState.value.caregiverName
                val cgPhone = response.caregiver?.phone ?: _uiState.value.caregiverPhone
                contextData = contextData.copy(
                    patientName = resolvedName,
                    caregiverName = cgName,
                    caregiverPhone = cgPhone
                )
                
                val serverMessages = response.messages?.map { msg ->
                    ChatMessage(
                        id = msg.id,
                        text = msg.text,
                        isUser = msg.isUser
                    )
                } ?: emptyList()

                val mergedMessages = CompanionChatHistoryStore.mergeWithServerHistory(
                    accountKey = activeAccountKey,
                    serverMessages = serverMessages
                ).ifEmpty { listOf(ChatMessage("1", greeting, false)) }

                _uiState.update { state ->
                    state.copy(
                        userName = resolvedName,
                        greeting = greeting,
                        caregiverName = cgName,
                        caregiverPhone = cgPhone,
                        emotionalOptions = response.emotionalOptions ?: state.emotionalOptions,
                        quickPrompts = response.quickPrompts ?: state.quickPrompts,
                        messages = mergedMessages
                    )
                }
            }.onFailure {
                val localFallback = CompanionChatHistoryStore.loadMessages(activeAccountKey)
                if (localFallback.isNotEmpty()) {
                    _uiState.update { it.copy(messages = localFallback) }
                }
            }
        }
    }

    private fun loadPersonalizedContext() {
        if (!MindBridgePrefs.isLoggedIn()) return
        viewModelScope.launch {
            val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
            val targetPatientId = if (MindBridgePrefs.isCaregiverRole()) MindBridgePrefs.getActivePatientId() else null
            val memoriesDef = async { runCatching { MemoryRepository.getMemories(targetPatientId) }.getOrDefault(UserAccountDataStore.getMemories()) }
            val albumDef = async { runCatching { AlbumRepository.getPhotos(patientId = targetPatientId) }.getOrDefault(UserAccountDataStore.getAlbumPhotos()) }
            val peopleDef = async { runCatching { ImportantPeopleRepository.getPeople(targetPatientId) }.getOrDefault(ImportantPeopleRepository.people.value) }
            val prefsDef = async { runCatching { PreferencesRepository.loadPreferences(targetPatientId) }.getOrDefault(PreferencesRepository.preferences.value) }
            val routinesDef = async { runCatching { ScheduleRepository.getSchedule(targetPatientId, todayStr) }.getOrDefault(ScheduleRepository.routines.value) }
            val medsDef = async { runCatching { CaregiverRepository.getMedications(targetPatientId) }.getOrDefault(emptyList()) }
            val apptsDef = async { runCatching { CaregiverRepository.getAppointments(targetPatientId) }.getOrDefault(emptyList()) }
            val remDef = async { runCatching { ReminderRepository().getReminders(targetPatientId).getOrNull() }.getOrNull() ?: UserAccountDataStore.getReminders() }
            val helpfulDef = async { runCatching { HelpfulInfoRepository.getHelpfulInfo(targetPatientId) }.getOrNull() }
            val connectionsDef = async { runCatching { CaregiverRepository.getCaregiverConnections() }.getOrDefault(emptyList()) }
            val privacyDef = async { runCatching { CaregiverRepository.getPrivacySettings() }.getOrNull() }
            val aiRecsDef = async { runCatching { repository.getAiRecommendations(targetPatientId).getOrNull()?.recommendations.orEmpty() }.getOrDefault(emptyList()) }

            val memories = memoriesDef.await()
            val albumPhotos = albumDef.await()
            val people = peopleDef.await()
            val prefs = prefsDef.await()
            val routines = routinesDef.await()
            val meds = medsDef.await()
            val appts = apptsDef.await()
            val reminders = remDef.await()
            val helpfulInfo = helpfulDef.await()
            val connections = connectionsDef.await()
            val privacy = privacyDef.await()
            val aiRecommendations = aiRecsDef.await()

            val resolvedPatientName = MindBridgePrefs.sanitizeDisplayName(helpfulInfo?.pleaseCallMe)
                ?: MindBridgePrefs.getPreferredCallName()
                ?: userName
            val approvedCgName = connections.firstOrNull { it.isApproved }?.name
                ?: privacy?.caregiverName?.takeIf { it.isNotBlank() }
            val resolvedCgName = helpfulInfo?.caregiverContact?.takeIf { it.isNotBlank() }
                ?: approvedCgName
                ?: _uiState.value.caregiverName
            val resolvedCgPhone = helpfulInfo?.phoneNumber?.takeIf { it.isNotBlank() } ?: _uiState.value.caregiverPhone

            val savedPatientPrefs = CompanionMemoryStore.load(activeAccountKey).memories.map { it.text }
            contextData = contextData.copy(
                patientName = resolvedPatientName,
                caregiverName = resolvedCgName,
                caregiverPhone = resolvedCgPhone,
                userRole = MindBridgePrefs.getUserRole(),
                memories = memories,
                albumPhotos = albumPhotos,
                familyMembers = people,
                preferences = prefs,
                routines = routines,
                medications = meds,
                appointments = appts,
                reminders = reminders,
                helpfulInfo = helpfulInfo,
                caregiverConnections = connections,
                privacySettings = privacy,
                patientProvidedPreferences = savedPatientPrefs
            )
            _uiState.update {
                it.copy(
                    userName = resolvedPatientName,
                    caregiverName = resolvedCgName.ifBlank { it.caregiverName },
                    caregiverPhone = resolvedCgPhone.ifBlank { it.caregiverPhone }
                )
            }

            val topics = CompanionResponseEngine.buildPersonalizedTopics(contextData)
            val personalizedGreeting = CompanionPersonalizationHelper.buildGentleWelcomeSubtitle(
                ctx = contextData,
                userPrefs = CompanionMemoryStore.load(activeAccountKey),
                timeGreeting = GreetingUtils.getTimeBasedGreeting()
            )
            _uiState.update { state ->
                val shouldUpdateWelcome = state.messages.size <= 1 && !state.isGenerating
                state.copy(
                    personalizedTopics = topics,
                    aiRecommendations = if (aiRecommendations.isNotEmpty()) aiRecommendations else state.aiRecommendations,
                    approvedMemoryCount = memories.size,
                    pendingRemindersCount = reminders.count { !it.isCompleted },
                    latestReplyText = if (shouldUpdateWelcome) personalizedGreeting else state.latestReplyText
                )
            }
            if (_uiState.value.messages.size <= 1 && !_uiState.value.isGenerating) {
                runCatching { onDeviceLlmService.resetConversation(buildSystemInstruction()) }
            }
        }
    }

    fun onMessageChanged(message: String) {
        _uiState.update { it.copy(messageInput = message) }
    }

    fun selectEmotion(option: EmotionOption) {
        _uiState.update { reduceOnManualEmotionSelected(it, option) }
        sendPrompt(option.prompt, fromManualEmotionSelection = true)
    }

    fun sendMessage() {
        val currentMsg = _uiState.value.messageInput.trim()
        if (currentMsg.isNotEmpty()) {
            _uiState.update { it.copy(messageInput = "") }
            sendPrompt(currentMsg)
        }
    }

    private fun buildSystemInstruction(
        includeRecentHistory: Boolean = true,
        compactMode: Boolean = false,
        excludeLatestUserMessage: Boolean = false,
        retrievedKnowledge: List<com.example.mindbridge.data.network.model.RagPassageDto> = emptyList()
    ): String {
        val prefs = CompanionMemoryStore.load(activeAccountKey)
        val history = if (includeRecentHistory) {
            val nonBlank = _uiState.value.messages.filter { it.text.isNotBlank() }
            if (excludeLatestUserMessage && nonBlank.lastOrNull()?.isUser == true) {
                nonBlank.dropLast(1)
            } else {
                nonBlank
            }
        } else emptyList()
        return CompanionContextFormatter.buildSystemInstruction(
            ctx = contextData,
            userPrefs = prefs,
            recentMessages = history,
            sessionEmotion = sessionEmotion,
            suppressFamilySuggestions = suppressFamilySuggestions,
            compactMode = compactMode,
            retrievedKnowledge = retrievedKnowledge
        )
    }

    fun setMemoryEnabled(enabled: Boolean): Boolean {
        val ok = CompanionMemoryStore.setMemoryEnabled(enabled, activeAccountKey)
        if (ok) {
            viewModelScope.launch { runCatching { onDeviceLlmService.resetConversation(buildSystemInstruction()) } }
        }
        return ok
    }

    fun setPreferredLanguage(language: String): Boolean {
        val ok = CompanionMemoryStore.setPreferredLanguage(language, activeAccountKey)
        if (ok) {
            applyTtsLanguage(language)
            viewModelScope.launch { runCatching { onDeviceLlmService.resetConversation(buildSystemInstruction()) } }
        }
        return ok
    }

    fun setResponseLength(length: String): Boolean {
        val ok = CompanionMemoryStore.setResponseLength(length, activeAccountKey)
        if (ok) {
            viewModelScope.launch { runCatching { onDeviceLlmService.resetConversation(buildSystemInstruction()) } }
        }
        return ok
    }

    fun saveUserPreferenceMemory(text: String): Boolean {
        val ok = CompanionMemoryStore.saveMemory(text, activeAccountKey)
        if (ok) {
            contextData = contextData.copy(
                patientProvidedPreferences = CompanionMemoryStore.load(activeAccountKey).memories.map { it.text }
            )
            viewModelScope.launch { runCatching { onDeviceLlmService.resetConversation(buildSystemInstruction()) } }
        }
        return ok
    }

    fun deleteUserPreferenceMemory(id: String): Boolean {
        val ok = CompanionMemoryStore.deleteMemory(id, activeAccountKey)
        if (ok) {
            contextData = contextData.copy(
                patientProvidedPreferences = CompanionMemoryStore.load(activeAccountKey).memories.map { it.text }
            )
            viewModelScope.launch { runCatching { onDeviceLlmService.resetConversation(buildSystemInstruction()) } }
        }
        return ok
    }

    fun clearUserPreferenceMemories(): Boolean {
        val ok = CompanionMemoryStore.clearMemories(activeAccountKey)
        if (ok) {
            contextData = contextData.copy(patientProvidedPreferences = emptyList())
            viewModelScope.launch { runCatching { onDeviceLlmService.resetConversation(buildSystemInstruction()) } }
        }
        return ok
    }

    companion object {
        private const val DIAG_TAG = "CompanionPipelineDiag"
        const val CONCISE_LLM_MAX_CHARS = 420
        const val CONCISE_LLM_MAX_CHUNKS = 135
        val ENGLISH_TTS_LOCALES: List<Locale> = listOf(Locale.US, Locale.ENGLISH, Locale.UK)

        fun selectSupportedEnglishTtsLocale(isSupported: (Locale) -> Boolean): Locale? {
            return ENGLISH_TTS_LOCALES.firstOrNull { isSupported(it) }
        }

        fun speechRecognitionErrorMessage(error: Int): String {
            return when (error) {
                SpeechRecognizer.ERROR_NO_MATCH,
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                    "I didn't catch that. Tap 'Talk to me' to try again."
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                    "Microphone permission is needed to talk."
                SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED,
                SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE ->
                    "English voice recognition is not available on this device. Please type your message in English."
                else ->
                    "Couldn't hear clearly. Please try again."
            }
        }

        internal fun reduceOnManualEmotionSelected(
            state: CompanionUiState,
            option: EmotionOption
        ): CompanionUiState = state.copy(selectedEmotion = option.label)

        internal fun reduceOnNewMessageSent(
            state: CompanionUiState,
            fromManualEmotionSelection: Boolean
        ): CompanionUiState = state.copy(
            selectedEmotion = if (fromManualEmotionSelection) state.selectedEmotion else null,
            detectedEmotionLabel = null,
            detectedEmotionConfidence = 0f,
            detectedEmotionTip = null
        )

        internal fun reduceOnTfliteEmotionDetected(
            state: CompanionUiState,
            prediction: com.example.mindbridge.data.local.EmotionPrediction?
        ): CompanionUiState = state.copy(
            detectedEmotionLabel = prediction?.label,
            detectedEmotionConfidence = prediction?.confidence ?: 0f,
            detectedEmotionTip = prediction?.supportTip
        )

        internal fun buildReminderCompletionPrompt(
            reminders: List<com.example.mindbridge.ui.reminders.ReminderItem>,
            targetReminderId: String? = null
        ): ReminderCompletionPromptState {
            val pending = reminders.filter { !it.isCompleted }
            if (pending.isEmpty()) {
                return ReminderCompletionPromptState(
                    pendingReminders = emptyList(),
                    selectedReminder = null,
                    showNoPendingMessage = true
                )
            }
            if (!targetReminderId.isNullOrBlank()) {
                val explicit = pending.firstOrNull { it.id == targetReminderId }
                if (explicit != null) {
                    return ReminderCompletionPromptState(
                        pendingReminders = pending,
                        selectedReminder = explicit,
                        showNoPendingMessage = false
                    )
                }
            }
            return if (pending.size == 1) {
                ReminderCompletionPromptState(
                    pendingReminders = pending,
                    selectedReminder = pending.first(),
                    showNoPendingMessage = false
                )
            } else {
                ReminderCompletionPromptState(
                    pendingReminders = pending,
                    selectedReminder = null,
                    showNoPendingMessage = false
                )
            }
        }

        internal fun markSingleReminderCompleted(
            reminders: List<com.example.mindbridge.ui.reminders.ReminderItem>,
            reminderId: String
        ): List<com.example.mindbridge.ui.reminders.ReminderItem> {
            return reminders.map { rem ->
                if (rem.id == reminderId) rem.copy(isCompleted = true) else rem
            }
        }
    }

    private fun resolveAndApplyEnglishTtsLocale(tts: TextToSpeech?): Boolean {
        if (tts == null) return false
        return runCatching {
            val selected = selectSupportedEnglishTtsLocale { loc ->
                tts.setLanguage(loc) >= 0
            }
            if (selected == null) {
                isTtsReady = false
                false
            } else {
                true
            }
        }.getOrElse {
            isTtsReady = false
            false
        }
    }

    private fun applyTtsLanguage(@Suppress("UNUSED_PARAMETER") language: String) {
        if (!isTtsReady || textToSpeech == null) return
        resolveAndApplyEnglishTtsLocale(textToSpeech)
    }

    /**
     * Handles explicit user commands for language preference and optional conversational memory.
     * Returns a verified confirmation message if handled, or null for normal conversation.
     */
    private fun handlePreferenceOrMemoryCommand(input: String): String? {
        val q = input.lowercase().trim()

        // 1. Language preference switching (English-only Companion)
        when {
            q.contains("speak in tamil") || q.contains("talk in tamil") || q.contains("reply in tamil") || q.contains("tamil la pesu") ||
            q.contains("speak in tanglish") || q.contains("talk in tanglish") || q.contains("reply in tanglish") -> {
                return CompanionResponseEngine.ENGLISH_ONLY_NOTICE
            }
            q.contains("speak in english") || q.contains("talk in english") || q.contains("reply in english") -> {
                val ok = setPreferredLanguage("English")
                return if (ok) "Of course, $userName. I'll reply in clear, simple English." else "I couldn't update your language preference right now."
            }
            q.contains("turn off memory") || q.contains("disable memory") -> {
                val ok = setMemoryEnabled(false)
                return if (ok) "Conversational memory is now turned off, $userName. I won't save new conversational preferences." else "I couldn't change the memory setting right now."
            }
            q.contains("turn on memory") || q.contains("enable memory") -> {
                val ok = setMemoryEnabled(true)
                return if (ok) "Conversational memory is now enabled for non-sensitive preferences, $userName." else "I couldn't change the memory setting right now."
            }
            q.contains("clear my memories") || q.contains("clear saved preferences") || q.contains("forget everything about me") -> {
                val ok = clearUserPreferenceMemories()
                return if (ok) "I've cleared your saved conversational preferences, $userName." else "I couldn't clear saved preferences right now."
            }
            q.contains("what do you remember") || q.contains("review my preferences") -> {
                val prefs = CompanionMemoryStore.load(activeAccountKey)
                if (!prefs.memoryEnabled) {
                    return "Conversational memory is currently turned off, $userName."
                }
                val memText = if (prefs.memories.isEmpty()) {
                    "no extra conversational preferences saved yet"
                } else {
                    prefs.memories.joinToString("; ") { it.text }
                }
                return "Here are your saved companion settings, $userName: Language = ${prefs.preferredLanguage}, Response length = ${prefs.responseLength}, Saved preferences: $memText."
            }
            q.startsWith("remember that ") || q.startsWith("remember i ") -> {
                val fact = input.trim()
                    .removePrefix("Remember that ").removePrefix("remember that ")
                    .removePrefix("Remember ").removePrefix("remember ")
                    .trim()
                val prefs = CompanionMemoryStore.load(activeAccountKey)
                if (!prefs.memoryEnabled) {
                    return "Conversational memory is currently turned off, $userName, so I didn't save that. You can say 'Turn on memory' anytime."
                }
                if (CompanionMemoryStore.containsSensitiveContent(fact)) {
                    return "For your privacy and safety, I don't store medical, medication, or sensitive personal details in conversational memory, $userName. Your care records stay safely in MindBridge's main sections."
                }
                val ok = saveUserPreferenceMemory(fact)
                return if (ok) "Got it, $userName. I'll remember: \"$fact\"." else "I couldn't save that preference right now."
            }
            q.startsWith("forget that ") || q.startsWith("forget ") -> {
                val target = input.trim()
                    .removePrefix("Forget that ").removePrefix("forget that ")
                    .removePrefix("Forget ").removePrefix("forget ")
                    .trim()
                if (target.isNotEmpty() && CompanionMemoryStore.deleteMemoryByQuery(target, activeAccountKey)) {
                    viewModelScope.launch { runCatching { onDeviceLlmService.resetConversation(buildSystemInstruction()) } }
                    return "Done, $userName. I've removed \"$target\" from your conversational preferences."
                }
                return null
            }
        }
        return null
    }

    fun downloadLocalModel(allowMobileData: Boolean = false) {
        LocalModelManager.startDownload(getApplication(), allowMobileData)
    }

    fun cancelModelDownload() {
        LocalModelManager.cancelDownload()
    }

    fun dismissMobileDataWarning() {
        LocalModelManager.dismissMobileDataPrompt()
    }

    fun deleteLocalModel() {
        viewModelScope.launch {
            onDeviceLlmService.release()
            LocalModelManager.deleteModel(getApplication())
        }
    }

    fun sendPrompt(promptText: String, fromManualEmotionSelection: Boolean = false) {
        val trimmed = promptText.trim()
        if (trimmed.isEmpty()) return

        generationJob?.cancel()
        onDeviceLlmService.cancelGeneration()

        CompanionPersonalizationHelper.detectEmotion(trimmed)?.let { detected ->
            sessionEmotion = detected
        }
        val seq = tfliteClassificationSeq.incrementAndGet()
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.Default) {
            val prediction = emotionTfliteClassifier.classify(trimmed)
            if (tfliteClassificationSeq.get() == seq) {
                _uiState.update { reduceOnTfliteEmotionDetected(it, prediction) }
            }
        }
        val lowerTrimmed = trimmed.lowercase(Locale.ROOT)
        if (lowerTrimmed.contains("stop suggesting my family") ||
            lowerTrimmed.contains("don't want to talk to my caregiver") ||
            lowerTrimmed.contains("dont want to talk to my caregiver") ||
            lowerTrimmed.contains("just talk to me")
        ) {
            suppressFamilySuggestions = true
        }

        val userMsg = ChatMessage(nextMessageId(), trimmed, true)
        _uiState.update { state ->
            reduceOnNewMessageSent(
                state = state,
                fromManualEmotionSelection = fromManualEmotionSelection
            ).copy(
                messages = state.messages + userMsg,
                visualState = CompanionVisualState.THINKING,
                errorMessage = null
            )
        }

        // Handle explicit user confirmation or cancellation of a staged PendingAction
        if (pendingActionManager.current() != null) {
            if (PendingActionManager.isExplicitUserConfirmation(trimmed)) {
                generationJob = viewModelScope.launch {
                    val outcome = pendingActionManager.tryConfirmAndExecute(
                        currentAccountKey = activeAccountKey,
                        isUncertainVoice = false
                    ) { action -> executeSafeAction(action) }
                    val reply = when (outcome) {
                        is ConfirmationResult.Executed -> outcome.message
                        is ConfirmationResult.Failed -> outcome.errorMessage
                        is ConfirmationResult.Rejected -> outcome.reason
                        is ConfirmationResult.NeedsClarification -> outcome.prompt
                    }
                    val aiReply = ChatMessage(nextMessageId(), reply, false)
                    _uiState.update { state ->
                        state.copy(
                            messages = state.messages + aiReply,
                            latestReplyText = reply,
                            isGenerating = false,
                            visualState = CompanionVisualState.SPEAKING
                        )
                    }
                    speakText(reply)
                }
                return
            } else if (PendingActionManager.isExplicitUserCancellation(trimmed)) {
                pendingActionManager.cancel(PendingActionStatus.CANCELLED)
                val reply = "Cancelled — nothing was saved."
                val aiReply = ChatMessage((System.currentTimeMillis() + 1).toString(), reply, false)
                _uiState.update { state ->
                    state.copy(
                        messages = state.messages + aiReply,
                        latestReplyText = reply,
                        isGenerating = false,
                        visualState = CompanionVisualState.SPEAKING
                    )
                }
                speakText(reply)
                return
            } else {
                // User moved on or modified details; invalidate previous pending action
                pendingActionManager.cancel(PendingActionStatus.INVALIDATED)
            }
        }

        val lowerPrompt = trimmed.lowercase()
        if (lowerPrompt in listOf("start fresh", "start a fresh conversation", "new conversation", "reset conversation")) {
            contextData = contextData.copy(disputedClaims = emptyList())
            viewModelScope.launch {
                runCatching { onDeviceLlmService.resetConversation(buildSystemInstruction(includeRecentHistory = false)) }
            }
            val resetMsg = "Of course, let's start fresh. What would you like to talk about now?"
            val aiReply = ChatMessage(
                id = nextMessageId(),
                text = resetMsg,
                isUser = false
            )
            _uiState.update { state ->
                state.copy(
                    messages = state.messages + aiReply,
                    latestReplyText = resetMsg,
                    suggestedAction = null,
                    isGenerating = false,
                    visualState = CompanionVisualState.SPEAKING
                )
            }
            speakText(resetMsg)
            return
        }

        if (CompanionResponseEngine.isChallengeOrCorrectionInput(trimmed)) {
            val updatedDisputes = (contextData.disputedClaims + trimmed).distinct().takeLast(8)
            contextData = contextData.copy(disputedClaims = updatedDisputes)
        }

        val commandReply = if (!CompanionResponseEngine.isEmergencyOrSafetyInput(trimmed)) {
            handlePreferenceOrMemoryCommand(trimmed)
        } else {
            null
        }
        if (commandReply != null) {
            Log.i(DIAG_TAG, "route=COMMAND_HANDLER msgLen=${trimmed.length}")
            val aiReply = ChatMessage(
                id = nextMessageId(),
                text = commandReply,
                isUser = false
            )
            _uiState.update { state ->
                state.copy(
                    messages = state.messages + aiReply,
                    latestReplyText = commandReply,
                    suggestedAction = null,
                    isGenerating = false,
                    visualState = CompanionVisualState.SPEAKING
                )
            }
            speakText(commandReply)
            return
        }

        val q = trimmed.lowercase()
        if (q.contains("memory") || q.contains("reminisce") || q.contains("remember")) memoryIndex++
        if (q.contains("trivia")) triviaIndex++
        if (q.contains("story")) storyIndex++
        if (q.contains("word")) wordGameIndex++

        generationJob = viewModelScope.launch {
            if (isReminderRelatedQuery(trimmed)) {
                refreshContextReminders()
            }
            if (isPreferenceRelatedQuery(trimmed)) {
                refreshContextPreferences()
            }

            val localResult = CompanionResponseEngine.generateReply(
                input = trimmed,
                ctx = contextData,
                memoryIndex = memoryIndex,
                triviaIndex = triviaIndex,
                storyIndex = storyIndex,
                wordGameIndex = wordGameIndex,
                recentMessages = _uiState.value.messages.dropLast(1).filter { it.text.isNotBlank() }
            )

            // Use verified deterministic CompanionResponseEngine output for hard safety redirects
            // and grounded personal-data / boundary queries; route open-ended chat & stories to Qwen.
            val isHardSafetyRedirect = localResult.suggestedAction?.type == CompanionActionType.OPEN_SUPPORT
            val shouldUseVerifiedLocal = isHardSafetyRedirect || localResult.shouldPreferLocal
            val modelStateSnapshot = LocalModelManager.state.value
            val modelFileSnapshot = LocalModelManager.getModelFile(getApplication())

            Log.i(
                DIAG_TAG,
                "routeCheck shouldUseVerifiedLocal=$shouldUseVerifiedLocal hardSafety=$isHardSafetyRedirect " +
                    "action=${localResult.suggestedAction?.type ?: "NONE"} modelStatus=${modelStateSnapshot.status} " +
                    "compat=${modelStateSnapshot.compatibility} fileExists=${modelFileSnapshot.exists()} " +
                    "fileBytes=${if (modelFileSnapshot.exists()) modelFileSnapshot.length() else 0L}"
            )

            if (shouldUseVerifiedLocal) {
                Log.i(
                    DIAG_TAG,
                    "route=${if (isHardSafetyRedirect) "VERIFIED_LOCAL_SAFETY" else "VERIFIED_LOCAL_DATA"} " +
                        "replyChars=${localResult.text.length}"
                )
                val aiReply = ChatMessage(
                    id = nextMessageId(),
                    text = localResult.text,
                    isUser = false,
                    suggestedAction = localResult.suggestedAction,
                    secondaryActions = localResult.secondaryActions
                )
                _uiState.update { state ->
                    state.copy(
                        messages = state.messages + aiReply,
                        latestReplyText = localResult.text,
                        activeTrivia = localResult.trivia ?: state.activeTrivia,
                        showCaregiverHelpBanner = localResult.highlightCaregiverCard || state.showCaregiverHelpBanner,
                        suggestedAction = localResult.suggestedAction,
                        secondaryActions = localResult.secondaryActions,
                        visualState = CompanionVisualState.SPEAKING,
                        isGenerating = false
                    )
                }
                speakText(localResult.text)
                val savedExchange = CompanionChatHistoryStore.saveExchange(
                    accountKey = activeAccountKey,
                    userMessage = trimmed,
                    aiResponse = localResult.text,
                    synced = false
                )
                launch { flushPendingChatUploads() }
                return@launch
            }

            // Primary path: Genuine on-device LiteRT-LM (Qwen2.5-1.5B-Instruct) with grounded MindBridge context
            val modelFile = LocalModelManager.getModelFile(getApplication())
            if (LocalModelManager.state.value.status == ModelStatus.READY && modelFile.exists()) {
                val retrievedKnowledge = if (CompanionContextFormatter.shouldUseKnowledgeRetrieval(trimmed)) {
                    withTimeoutOrNull(600L) {
                        runCatching { repository.retrieveKnowledge(trimmed).getOrNull() }
                            .getOrNull()
                            ?.takeIf { it.success && it.retrieved }
                            ?.results
                            .orEmpty()
                    } ?: emptyList()
                } else emptyList()

                val isCompact = CompanionContextFormatter.isGeneralChatPrompt(trimmed)
                val sysPrompt = buildSystemInstruction(
                    compactMode = isCompact,
                    excludeLatestUserMessage = true,
                    retrievedKnowledge = retrievedKnowledge
                )
                Log.i(
                    DIAG_TAG,
                    "route=QWEN_STREAM_START compactMode=$isCompact ragCount=${retrievedKnowledge.size} sysChars=${sysPrompt.length} " +
                        "historyCount=${_uiState.value.messages.count { it.text.isNotBlank() }}"
                )
                val replyId = nextMessageId()
                val placeholder = ChatMessage(id = replyId, text = "", isUser = false)
                _uiState.update { state ->
                    state.copy(
                        messages = state.messages + placeholder,
                        latestReplyText = "",
                        activeTrivia = localResult.trivia ?: state.activeTrivia,
                        showCaregiverHelpBanner = localResult.highlightCaregiverCard || state.showCaregiverHelpBanner,
                        suggestedAction = localResult.suggestedAction,
                        secondaryActions = localResult.secondaryActions,
                        isGenerating = true,
                        visualState = CompanionVisualState.THINKING
                    )
                }

                val builder = StringBuilder()
                try {
                    val userPrefs = CompanionMemoryStore.load(activeAccountKey)
                    val maxChars = when {
                        trimmed.contains("story", ignoreCase = true) -> OnDeviceLlmService.STORY_MAX_CHARS
                        userPrefs.responseLength == "Detailed" -> OnDeviceLlmService.DEFAULT_MAX_CHARS
                        else -> CONCISE_LLM_MAX_CHARS
                    }
                    val maxChunks = when {
                        maxChars >= OnDeviceLlmService.STORY_MAX_CHARS -> OnDeviceLlmService.STORY_MAX_CHUNKS
                        maxChars >= OnDeviceLlmService.DEFAULT_MAX_CHARS -> OnDeviceLlmService.DEFAULT_MAX_CHUNKS
                        else -> CONCISE_LLM_MAX_CHUNKS
                    }
                    var lastUiFlushMs = 0L
                    onDeviceLlmService.generateResponseStream(
                        modelPath = modelFile.absolutePath,
                        systemInstruction = sysPrompt,
                        userMessage = trimmed,
                        maxChars = maxChars,
                        maxChunks = maxChunks
                    ).collect { chunk ->
                        builder.append(chunk)
                        val nowMs = android.os.SystemClock.elapsedRealtime()
                        val endsSentence = chunk.endsWith(".") || chunk.endsWith("!") || chunk.endsWith("?") || chunk.endsWith("\n")
                        if (nowMs - lastUiFlushMs >= 60L || endsSentence) {
                            lastUiFlushMs = nowMs
                            val partial = CompanionActionParser.stripActionTags(builder.toString())
                            _uiState.update { state ->
                                val updatedMsgs = state.messages.map { m ->
                                    if (m.id == replyId) m.copy(text = partial) else m
                                }
                                state.copy(
                                    messages = updatedMsgs,
                                    latestReplyText = partial,
                                    visualState = CompanionVisualState.SPEAKING
                                )
                            }
                        }
                    }

                    val (parsedReply, tagOutcome) = CompanionActionParser.parseFromLlmOutput(
                        rawOutput = builder.toString(),
                        routines = contextData.routines
                    )
                    val actionOutcome = if (tagOutcome !is ActionParseOutcome.None) {
                        tagOutcome
                    } else {
                        CompanionActionParser.parseUserIntentFallback(
                            userMessage = trimmed,
                            routines = contextData.routines
                        )
                    }

                    val previewNote: String? = when (actionOutcome) {
                        is ActionParseOutcome.Parsed -> {
                            val staged = pendingActionManager.stage(actionOutcome.action, activeAccountKey)
                            staged.previewText
                        }
                        is ActionParseOutcome.AmbiguousRoutine -> {
                            val names = actionOutcome.candidates.joinToString(", ") { "\"${it.title}\"" }
                            "Which routine did you complete: $names?"
                        }
                        is ActionParseOutcome.Rejected -> actionOutcome.reason
                        is ActionParseOutcome.None -> null
                    }

                    val baseReply = parsedReply.ifEmpty {
                        previewNote ?: "I'm sorry, I couldn't form a response just now. Could you try asking again?"
                    }
                    val finalReply = if (previewNote != null && parsedReply.isNotEmpty()) {
                        "$parsedReply\n\n$previewNote"
                    } else {
                        baseReply
                    }
                    Log.i(
                        DIAG_TAG,
                        "route=QWEN_STREAM_COMPLETE rawChars=${builder.length} parsedChars=${parsedReply.length} " +
                            "finalChars=${finalReply.length} actionOutcome=${actionOutcome::class.simpleName}"
                    )

                    _uiState.update { state ->
                        val updatedMsgs = state.messages.map { m ->
                            if (m.id == replyId) m.copy(
                                text = finalReply,
                                suggestedAction = localResult.suggestedAction,
                                secondaryActions = localResult.secondaryActions
                            ) else m
                        }
                        state.copy(
                            messages = updatedMsgs,
                            latestReplyText = finalReply,
                            isGenerating = false,
                            visualState = CompanionVisualState.SPEAKING
                        )
                    }
                    speakText(finalReply)
                    CompanionChatHistoryStore.saveExchange(
                        accountKey = activeAccountKey,
                        userMessage = trimmed,
                        aiResponse = finalReply,
                        synced = false
                    )
                    launch { flushPendingChatUploads() }
                } catch (_: kotlinx.coroutines.CancellationException) {
                    _uiState.update { it.copy(isGenerating = false, visualState = CompanionVisualState.IDLE) }
                } catch (_: OnDeviceLlmService.RepetitionLoopException) {
                    Log.w(DIAG_TAG, "route=QWEN_REPETITION_LOOP_FALLBACK rawChars=${builder.length}")
                    val honestFallback = "I'm having trouble forming a clear response in that language right now. Could you try asking in simple English or short words?"
                    _uiState.update { state ->
                        val updatedMsgs = state.messages.map { m ->
                            if (m.id == replyId) m.copy(text = honestFallback) else m
                        }
                        state.copy(
                            messages = updatedMsgs,
                            latestReplyText = honestFallback,
                            isGenerating = false,
                            visualState = CompanionVisualState.SPEAKING
                        )
                    }
                    speakText(honestFallback)
                } catch (t: Throwable) {
                    Log.e(
                        DIAG_TAG,
                        "route=QWEN_ERROR_FALLBACK errorClass=${t.javaClass.simpleName} errorMsg=${t.message} rawChars=${builder.length}",
                        t
                    )
                    val safeReply = localResult.text.ifBlank {
                        getFallbackAiResponse(trimmed)
                    }
                    _uiState.update { state ->
                        val updatedMsgs = state.messages.map { m ->
                            if (m.id == replyId) m.copy(
                                text = safeReply,
                                suggestedAction = localResult.suggestedAction,
                                secondaryActions = localResult.secondaryActions
                            ) else m
                        }
                        state.copy(
                            messages = updatedMsgs,
                            latestReplyText = safeReply,
                            suggestedAction = localResult.suggestedAction,
                            secondaryActions = localResult.secondaryActions,
                            isGenerating = false,
                            visualState = CompanionVisualState.SPEAKING,
                            errorMessage = null
                        )
                    }
                    speakText(safeReply)
                }
                return@launch
            }

            // Pre-download fallback: uses the EXACT same confirmation mechanism (never writes immediately)
            Log.i(
                DIAG_TAG,
                "route=PRE_DOWNLOAD_FALLBACK modelStatus=${LocalModelManager.state.value.status} " +
                    "fileExists=${modelFile.exists()}"
            )
            val fallbackOutcome = CompanionActionParser.parseUserIntentFallback(
                userMessage = trimmed,
                routines = contextData.routines
            )
            val fallbackMessage: String? = when (fallbackOutcome) {
                is ActionParseOutcome.Parsed -> {
                    pendingActionManager.stage(fallbackOutcome.action, activeAccountKey).previewText
                }
                is ActionParseOutcome.AmbiguousRoutine -> {
                    val names = fallbackOutcome.candidates.joinToString(", ") { "\"${it.title}\"" }
                    "Which routine did you complete: $names?"
                }
                is ActionParseOutcome.Rejected -> fallbackOutcome.reason
                is ActionParseOutcome.None -> null
            }
            if (fallbackMessage != null) {
                val aiReply = ChatMessage(
                    id = nextMessageId(),
                    text = fallbackMessage,
                    isUser = false
                )
                _uiState.update { state ->
                    state.copy(
                        messages = state.messages + aiReply,
                        latestReplyText = fallbackMessage,
                        suggestedAction = null,
                        isGenerating = false,
                        visualState = CompanionVisualState.SPEAKING
                    )
                }
                speakText(fallbackMessage)
                return@launch
            }

            // Model not downloaded yet: be honest and do not pretend local LLM is running
            val setupMsg = "The offline AI model (Qwen 2.5 1.5B) is not downloaded yet. Please tap 'Download AI Model' above to enable genuine offline AI conversations."
            val aiReply = ChatMessage(
                id = nextMessageId(),
                text = setupMsg,
                isUser = false
            )
            _uiState.update { state ->
                state.copy(
                    messages = state.messages + aiReply,
                    latestReplyText = setupMsg,
                    suggestedAction = null,
                    isGenerating = false,
                    visualState = CompanionVisualState.IDLE
                )
            }
            speakText(setupMsg)
        }
    }

    private suspend fun executeSafeAction(action: SafeConversationalAction): Result<String> {
        return when (action) {
            is SafeConversationalAction.CreateReminder -> {
                val res = ReminderRepository().addReminder(
                    title = action.title,
                    time = action.time,
                    date = action.date,
                    isToday = action.isToday,
                    repeatType = action.recurrence
                )
                if (res.isSuccess) {
                    loadPersonalizedContext()
                    Result.success("✓ Saved reminder: \"${action.title}\" for ${action.date} at ${action.time}.")
                } else {
                    Result.failure(
                        Exception("I couldn't save that reminder to the server right now. Please check your connection and try again.")
                    )
                }
            }
            is SafeConversationalAction.CreateAppointment -> {
                val res = ReminderRepository().addReminder(
                    title = action.title,
                    time = action.time,
                    date = action.date,
                    isToday = action.isToday,
                    repeatType = "None"
                )
                if (res.isSuccess) {
                    loadPersonalizedContext()
                    Result.success("✓ Created appointment: \"${action.title}\" for ${action.date} at ${action.time}.")
                } else {
                    Result.failure(
                        Exception("I couldn't save that appointment to the server right now. Please check your connection and try again.")
                    )
                }
            }
            is SafeConversationalAction.CompleteRoutine -> {
                val ok = runCatching { ScheduleRepository.toggleRoutine(action.routineId, null) }.getOrDefault(false)
                if (ok) {
                    loadPersonalizedContext()
                    Result.success("✓ Marked \"${action.routineTitle}\" as completed.")
                } else {
                    Result.failure(
                        Exception("I couldn't update \"${action.routineTitle}\" on the server right now. Please try again.")
                    )
                }
            }
            is SafeConversationalAction.SaveHelpfulNote -> {
                val existing = contextData.helpfulInfo
                val prevNotes = existing?.importantNotes?.trim().orEmpty()
                val combinedNotes = if (prevNotes.isNotBlank()) "$prevNotes\n• ${action.note}" else "• ${action.note}"
                val ok = runCatching {
                    HelpfulInfoRepository.saveHelpfulInfo(
                        pleaseCallMe = existing?.pleaseCallMe,
                        caregiverContact = existing?.caregiverContact,
                        phoneNumber = existing?.phoneNumber,
                        communicationStyle = existing?.communicationStyle,
                        importantNotes = combinedNotes
                    )
                }.getOrDefault(false)
                if (ok) {
                    loadPersonalizedContext()
                    Result.success("✓ Saved note to Helpful Information: \"${action.note}\".")
                } else {
                    Result.failure(
                        Exception("I couldn't save that note to the server right now. Please try again.")
                    )
                }
            }
        }
    }

    private fun speakText(text: String) {
        if (_uiState.value.isVoicePaused) return
        if (isTtsReady && textToSpeech != null) {
            _uiState.update {
                it.copy(
                    isSpeaking = true,
                    visualState = CompanionVisualState.SPEAKING
                )
            }
            val utteranceId = "companion_${System.currentTimeMillis()}"
            textToSpeech?.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
        } else {
            viewModelScope.launch {
                _uiState.update { it.copy(isSpeaking = true, visualState = CompanionVisualState.SPEAKING) }
                delay(2000L)
                _uiState.update { it.copy(isSpeaking = false, visualState = CompanionVisualState.FINISHED) }
            }
        }
    }

    fun replayLatestReply() {
        val text = _uiState.value.latestReplyText.trim()
        if (text.isNotEmpty()) {
            _uiState.update { it.copy(isVoicePaused = false) }
            speakText(text)
        }
    }

    fun toggleVoicePaused() {
        val nextPaused = !_uiState.value.isVoicePaused
        if (nextPaused) {
            stopSpeaking()
        }
        _uiState.update { it.copy(isVoicePaused = nextPaused) }
    }

    fun revealTriviaAnswer() {
        val trivia = _uiState.value.activeTrivia ?: return
        _uiState.update { it.copy(isTriviaAnswerRevealed = true) }
        speakText("The answer is: ${trivia.answer}")
    }

    fun dismissTrivia() {
        _uiState.update { it.copy(activeTrivia = null, isTriviaAnswerRevealed = false) }
    }

    fun clearChat() {
        generationJob?.cancel()
        onDeviceLlmService.cancelGeneration()
        pendingActionManager.cancel(PendingActionStatus.INVALIDATED)
        sessionEmotion = SessionEmotion.NEUTRAL
        suppressFamilySuggestions = false
        stopSpeaking()
        CompanionChatHistoryStore.clear(activeAccountKey)
        val welcome = "${GreetingUtils.getTimeBasedGreeting()}, $userName. Would you like to talk, hear something cheerful, or look at what you have planned for today?"
        _uiState.update {
            it.copy(
                messages = listOf(ChatMessage(nextMessageId(), welcome, false)),
                latestReplyText = welcome,
                selectedEmotion = null,
                activeTrivia = null,
                isTriviaAnswerRevealed = false,
                showCaregiverHelpBanner = false,
                suggestedAction = null,
                caregiverAlertStatus = null,
                isGenerating = false
            )
        }
        viewModelScope.launch {
            runCatching { onDeviceLlmService.resetConversation(buildSystemInstruction(includeRecentHistory = false)) }
        }
    }

    fun completeRoutine(routineId: String) {
        viewModelScope.launch {
            runCatching { ScheduleRepository.toggleRoutine(routineId, null) }
            loadPersonalizedContext()
            val msg = "Well done, $userName! I've marked that routine step as completed."
            _uiState.update {
                it.copy(
                    latestReplyText = msg,
                    suggestedAction = null,
                    messages = it.messages + ChatMessage(nextMessageId(), msg, false)
                )
            }
            speakText(msg)
        }
    }

    private val inFlightReminderActions = mutableSetOf<String>()

    /**
     * Records that the patient has seen/acknowledged a reminder WITHOUT marking it completed
     * and WITHOUT cancelling recurring occurrences.
     */
    fun acknowledgeReminder(reminderId: String) {
        val actionKey = "ack:$reminderId"
        if (!inFlightReminderActions.add(actionKey)) return
        viewModelScope.launch {
            try {
                val res = ReminderRepository().acknowledgeReminder(reminderId)
                val msg = if (res.isSuccess) {
                    loadPersonalizedContext()
                    "Thank you, $userName. I've noted that you've seen this reminder—it will stay on your to-do list until you complete it."
                } else {
                    "I couldn't save that acknowledgement right now, $userName. Please check your connection and try again."
                }
                val pendingAfterAck = contextData.reminders.filter { !it.isCompleted }
                val nextCompleteAction = if (res.isSuccess && pendingAfterAck.isNotEmpty()) {
                    CompanionFeatureAction(
                        type = CompanionActionType.COMPLETE_REMINDER,
                        label = "✓ I've completed this",
                        targetId = if (pendingAfterAck.size == 1) pendingAfterAck.first().id else null
                    )
                } else null
                _uiState.update {
                    it.copy(
                        latestReplyText = msg,
                        suggestedAction = if (res.isSuccess) nextCompleteAction else it.suggestedAction,
                        secondaryActions = if (res.isSuccess) emptyList() else it.secondaryActions,
                        messages = it.messages + ChatMessage(
                            id = nextMessageId(),
                            text = msg,
                            isUser = false,
                            suggestedAction = if (res.isSuccess) nextCompleteAction else null
                        )
                    )
                }
                speakText(msg)
            } finally {
                inFlightReminderActions.remove(actionKey)
            }
        }
    }

    /**
     * Initiates explicit reminder selection & confirmation when the user taps "I've completed this".
     * Never automatically marks a reminder completed without explicit selection and confirmation.
     */
    fun requestReminderCompletion(targetReminderId: String? = null) {
        val promptState = buildReminderCompletionPrompt(
            reminders = contextData.reminders,
            targetReminderId = targetReminderId
        )
        _uiState.update { it.copy(reminderCompletionPrompt = promptState) }
    }

    fun selectReminderToConfirm(reminder: com.example.mindbridge.ui.reminders.ReminderItem) {
        _uiState.update { state ->
            val current = state.reminderCompletionPrompt ?: return@update state
            state.copy(reminderCompletionPrompt = current.copy(selectedReminder = reminder))
        }
    }

    fun clearSelectedReminderForConfirmation() {
        _uiState.update { state ->
            val current = state.reminderCompletionPrompt ?: return@update state
            state.copy(reminderCompletionPrompt = current.copy(selectedReminder = null))
        }
    }

    fun confirmSelectedReminderCompletion() {
        val selected = _uiState.value.reminderCompletionPrompt?.selectedReminder ?: return
        _uiState.update { it.copy(reminderCompletionPrompt = null) }
        completeReminder(selected.id)
    }

    fun dismissReminderCompletionPrompt() {
        _uiState.update { it.copy(reminderCompletionPrompt = null) }
    }

    /**
     * Marks a reminder as completed via the dedicated completion workflow.
     */
    fun completeReminder(reminderId: String) {
        val actionKey = "complete:$reminderId"
        if (!inFlightReminderActions.add(actionKey)) return
        viewModelScope.launch {
            try {
                val targetRem = contextData.reminders.firstOrNull { it.id == reminderId }
                val alreadyDone = targetRem?.isCompleted == true
                if (alreadyDone) {
                    val msg = "That reminder is already marked as completed, $userName."
                    _uiState.update {
                        it.copy(
                            latestReplyText = msg,
                            suggestedAction = null,
                            secondaryActions = emptyList(),
                            messages = it.messages + ChatMessage(nextMessageId(), msg, false)
                        )
                    }
                    speakText(msg)
                    return@launch
                }
                val res = ReminderRepository().toggleReminder(reminderId)
                val msg = if (res.isSuccess) {
                    val updatedReminders = markSingleReminderCompleted(contextData.reminders, reminderId)
                    contextData = contextData.copy(reminders = updatedReminders)
                    _uiState.update { it.copy(pendingRemindersCount = updatedReminders.count { r -> !r.isCompleted }) }
                    loadPersonalizedContext()
                    val label = targetRem?.title?.takeIf { it.isNotBlank() }?.let { "\"$it\"" } ?: "that reminder"
                    "Well done, $userName! I've marked $label as completed."
                } else {
                    "I couldn't mark that reminder as completed right now, $userName. Please try again."
                }
                val pendingAfterAck = contextData.reminders.filter { !it.isCompleted }
                val nextCompleteAction = if (res.isSuccess && pendingAfterAck.isNotEmpty()) {
                    CompanionFeatureAction(
                        type = CompanionActionType.COMPLETE_REMINDER,
                        label = "✓ I've completed this",
                        targetId = if (pendingAfterAck.size == 1) pendingAfterAck.first().id else null
                    )
                } else null
                _uiState.update {
                    it.copy(
                        latestReplyText = msg,
                        suggestedAction = if (res.isSuccess) nextCompleteAction else it.suggestedAction,
                        secondaryActions = if (res.isSuccess) emptyList() else it.secondaryActions,
                        messages = it.messages + ChatMessage(
                            id = nextMessageId(),
                            text = msg,
                            isUser = false,
                            suggestedAction = if (res.isSuccess) nextCompleteAction else null
                        )
                    )
                }
                speakText(msg)
            } finally {
                inFlightReminderActions.remove(actionKey)
            }
        }
    }

    fun notifyCaregiver() {
        viewModelScope.launch {
            val sent = runCatching {
                SupportRepository.triggerEmergency(
                    null,
                    "$userName requested gentle assistance via AI Companion."
                )
            }.getOrDefault(false)
            val cg = _uiState.value.caregiverName
            val statusMsg = if (sent) {
                "I've sent a notification to $cg so they know you'd like to connect."
            } else {
                "You can call $cg directly using the Call button right here."
            }
            _uiState.update {
                it.copy(
                    caregiverAlertStatus = statusMsg,
                    latestReplyText = statusMsg
                )
            }
            speakText(statusMsg)
        }
    }

    fun stopSpeaking() {
        generationJob?.cancel()
        onDeviceLlmService.cancelGeneration()
        if (isTtsReady && textToSpeech != null) {
            textToSpeech?.stop()
        }
        _uiState.update { it.copy(isSpeaking = false, isGenerating = false, visualState = CompanionVisualState.IDLE) }
    }

    fun toggleListening() {
        if (_uiState.value.isListening) {
            stopListening()
        } else {
            startListening()
        }
    }

    fun startListening() {
        stopSpeaking()
        val appContext = getApplication<Application>()
        if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
            _uiState.update {
                it.copy(
                    isListening = false,
                    visualState = CompanionVisualState.ERROR,
                    errorMessage = "Voice recognition is not available on this device.",
                    listeningStatus = "Voice recognition is not available on this device."
                )
            }
            return
        }

        mainHandler.post {
            try {
                speechRecognizer?.destroy()
                val recognizer = SpeechRecognizer.createSpeechRecognizer(appContext)
                speechRecognizer = recognizer

                recognizer.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        _uiState.update {
                            it.copy(
                                isListening = true,
                                visualState = CompanionVisualState.LISTENING,
                                listeningStatus = "I'm listening…",
                                errorMessage = null,
                                liveTranscript = "",
                                rmsLevel = 0f
                            )
                        }
                    }

                    override fun onBeginningOfSpeech() {
                        _uiState.update {
                            it.copy(listeningStatus = "I'm listening…")
                        }
                    }

                    override fun onRmsChanged(rmsdB: Float) {
                        _uiState.update {
                            it.copy(rmsLevel = rmsdB.coerceIn(0f, 12f))
                        }
                    }

                    override fun onBufferReceived(buffer: ByteArray?) {}

                    override fun onEndOfSpeech() {
                        _uiState.update {
                            it.copy(
                                listeningStatus = "Processing what you said...",
                                rmsLevel = 0f
                            )
                        }
                    }

                    override fun onError(error: Int) {
                        val message = speechRecognitionErrorMessage(error)
                        _uiState.update {
                            it.copy(
                                isListening = false,
                                visualState = CompanionVisualState.ERROR,
                                errorMessage = message,
                                listeningStatus = message,
                                liveTranscript = "",
                                rmsLevel = 0f
                            )
                        }
                    }

                    override fun onResults(results: Bundle?) {
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val spokenText = matches?.firstOrNull()?.trim().orEmpty()
                        _uiState.update {
                            it.copy(
                                isListening = false,
                                visualState = CompanionVisualState.IDLE,
                                liveTranscript = "",
                                rmsLevel = 0f,
                                listeningStatus = "Tap 'Talk to me' whenever you want to speak."
                            )
                        }
                        if (spokenText.isNotEmpty()) {
                            sendPrompt(spokenText)
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val partial = partialResults
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                            ?.trim()
                            .orEmpty()
                        if (partial.isNotEmpty()) {
                            _uiState.update { it.copy(liveTranscript = partial) }
                        }
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })

                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.US.toLanguageTag())
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "en-US")
                }

                _uiState.update {
                    it.copy(
                        isListening = true,
                        visualState = CompanionVisualState.LISTENING,
                        listeningStatus = "I'm listening…",
                        errorMessage = null,
                        liveTranscript = ""
                    )
                }
                recognizer.startListening(intent)
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isListening = false,
                        visualState = CompanionVisualState.ERROR,
                        errorMessage = "Could not start voice input. Please try again.",
                        listeningStatus = "Could not start voice input. Please try again.",
                        rmsLevel = 0f
                    )
                }
            }
        }
    }

    fun stopListening() {
        mainHandler.post {
            try {
                speechRecognizer?.stopListening()
                speechRecognizer?.cancel()
            } catch (_: Exception) {}
        }
        _uiState.update {
            it.copy(
                isListening = false,
                visualState = CompanionVisualState.IDLE,
                rmsLevel = 0f,
                listeningStatus = "Tap 'Talk to me' whenever you want to speak."
            )
        }
    }

    private fun getFallbackAiResponse(input: String): String {
        val query = input.lowercase().trim()
        val name = userName
        return when {
            query.contains("date") || query.contains("today") || query.contains("day") ->
                "Today is a wonderful day to take things one peaceful moment at a time, $name."
            query.contains("schedule") || query.contains("routine") ->
                "You have a gentle, relaxing routine scheduled for today, $name. Everything is right on track."
            query.contains("memory") || query.contains("remember") ->
                "Your memories and loved ones are always close to your heart, $name."
            query.contains("feel") || query.contains("lonely") || query.contains("tired") ->
                "I am right here with you, $name. You are safe, loved, and never alone."
            else ->
                "Thank you for sharing that with me, $name. I am always happy to talk with you."
        }
    }

    fun resetState() {
        generationJob?.cancel()
        onDeviceLlmService.cancelGeneration()
        pendingActionManager.cancel(PendingActionStatus.INVALIDATED)
        stopListening()
        stopSpeaking()
        activeAccountKey = CompanionMemoryStore.currentAccountKey()
        contextData = CompanionContextData(patientName = userName)
        sessionEmotion = SessionEmotion.NEUTRAL
        suppressFamilySuggestions = false
        memoryIndex = 0
        triviaIndex = 0
        storyIndex = 0
        wordGameIndex = 0
        viewModelScope.launch { onDeviceLlmService.release() }
        val welcome = "${GreetingUtils.getTimeBasedGreeting()}, $userName. Would you like to talk, hear something cheerful, or look at what you have planned for today?"
        _uiState.value = CompanionUiState(
            userName = userName,
            greeting = welcome,
            latestReplyText = welcome,
            modelState = LocalModelManager.state.value
        )
        loadStateFromBackend()
    }

    override fun onCleared() {
        super.onCleared()
        generationJob?.cancel()
        onDeviceLlmService.cancelGeneration()
        emotionTfliteClassifier.close()
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
            onDeviceLlmService.release()
        }
        mainHandler.post {
            try {
                speechRecognizer?.destroy()
            } catch (_: Exception) {}
            speechRecognizer = null
        }
        textToSpeech?.stop()
        textToSpeech?.shutdown()
        textToSpeech = null
    }
}
