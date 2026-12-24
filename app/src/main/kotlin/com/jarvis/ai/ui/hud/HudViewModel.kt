package com.jarvis.ai.ui.hud

import android.Manifest
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.jarvis.ai.core.data.permissions.PermissionInspector
import com.jarvis.ai.core.data.preferences.UserPreferencesRepository
import com.jarvis.ai.core.model.AssistantStatus
import com.jarvis.ai.core.model.ChatMessage
import com.jarvis.ai.core.model.MessageRole
import com.jarvis.ai.core.model.PermissionState
import com.jarvis.ai.core.model.QuickActionShortcut
import com.jarvis.ai.core.model.UserPreferences
import com.jarvis.ai.di.WakeWordServiceController
import com.jarvis.ai.feature.voice.JarvisVoiceConversationalResponder
import com.jarvis.ai.feature.voice.SpeechRecognitionEngine
import com.jarvis.ai.feature.voice.SpeechRecognitionEvent
import com.jarvis.ai.feature.voice.TextToSpeechEngine
import com.jarvis.ai.feature.voice.TtsEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class HudUiState(
    val status: AssistantStatus = AssistantStatus.IDLE,
    val preferences: UserPreferences = UserPreferences(),
    val messages: List<ChatMessage> = emptyList(),
    val permissions: List<PermissionState> = emptyList(),
    val shortcuts: List<QuickActionShortcut> = defaultShortcuts,
    val selectedUpcomingShortcut: QuickActionShortcut? = null,
    val voiceLevel: Float = 0f,
    val liveTranscript: String = "",
    val voiceReplyEnabled: Boolean = true,
    val isWakeWordRunning: Boolean = false,
    val isSpeechRecognizerAvailable: Boolean = true
) {
    val grantedPermissionsCount: Int get() = permissions.count { it.isGranted }
    val totalPermissionsCount: Int get() = permissions.size
}

private val defaultShortcuts = listOf(
    QuickActionShortcut(
        id = "voice",
        title = "Push to Talk",
        subtitle = "Start or stop live voice recognition",
        targetPhase = 2,
        availableNow = true,
        requiredPermissions = listOf(Manifest.permission.RECORD_AUDIO)
    ),
    QuickActionShortcut(
        id = "permissions",
        title = "Permissions",
        subtitle = "Inspect & manage Android permissions",
        targetPhase = 1,
        availableNow = true
    ),
    QuickActionShortcut(
        id = "call",
        title = "Call Contact",
        subtitle = "Contact lookup with explicit confirmation before dialing",
        targetPhase = 4,
        availableNow = false,
        requiredPermissions = listOf(
            Manifest.permission.READ_CONTACTS,
            Manifest.permission.CALL_PHONE
        )
    ),
    QuickActionShortcut(
        id = "search",
        title = "Web & YouTube",
        subtitle = "Google search & YouTube query intents",
        targetPhase = 5,
        availableNow = false
    ),
    QuickActionShortcut(
        id = "learning",
        title = "Learning Mode",
        subtitle = "Interactive Python, DSA, AI & Math tutor",
        targetPhase = 8,
        availableNow = false
    ),
    QuickActionShortcut(
        id = "creator",
        title = "Creator Lab",
        subtitle = "App architecture, scripts & experiment blueprints",
        targetPhase = 8,
        availableNow = false
    )
)

class HudViewModel(
    private val preferencesRepository: UserPreferencesRepository,
    private val permissionInspector: PermissionInspector,
    private val speechRecognitionEngine: SpeechRecognitionEngine,
    private val textToSpeechEngine: TextToSpeechEngine,
    private val wakeWordServiceController: WakeWordServiceController,
    private val clock: () -> Long = { System.currentTimeMillis() }
) : ViewModel() {

    private data class VoiceHudTransient(
        val status: AssistantStatus = AssistantStatus.IDLE,
        val voiceLevel: Float = 0f,
        val liveTranscript: String = "",
        val voiceReplyEnabled: Boolean = true,
        val selectedShortcut: QuickActionShortcut? = null
    )

    private val transientFlow = MutableStateFlow(VoiceHudTransient())
    private val permissionsFlow = MutableStateFlow(permissionInspector.inspectAll())
    private val messagesFlow = MutableStateFlow(
        listOf(
            ChatMessage(
                id = "welcome-1",
                role = MessageRole.JARVIS,
                content = "Phase 2 Voice Engine online. Tap the microphone to speak in English, Hindi, or Hinglish — or type a command below.",
                timestampMillis = clock(),
                tag = "PHASE 2"
            )
        )
    )

    val uiState: StateFlow<HudUiState> = combine(
        transientFlow,
        preferencesRepository.preferences,
        messagesFlow,
        permissionsFlow,
        wakeWordServiceController.isRunning
    ) { transient, prefs, messages, permissions, wakeRunning ->
        HudUiState(
            status = transient.status,
            preferences = prefs,
            messages = messages,
            permissions = permissions,
            selectedUpcomingShortcut = transient.selectedShortcut,
            voiceLevel = transient.voiceLevel,
            liveTranscript = transient.liveTranscript,
            voiceReplyEnabled = transient.voiceReplyEnabled,
            isWakeWordRunning = wakeRunning,
            isSpeechRecognizerAvailable = speechRecognitionEngine.isRecognitionAvailable()
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HudUiState(
            permissions = permissionsFlow.value,
            messages = messagesFlow.value,
            isSpeechRecognizerAvailable = speechRecognitionEngine.isRecognitionAvailable()
        )
    )

    init {
        observeSpeechEvents()
        observeTtsEvents()
        observeWakeCommands()
    }

    private fun observeSpeechEvents() {
        viewModelScope.launch {
            speechRecognitionEngine.events.collect { event ->
                when (event) {
                    SpeechRecognitionEvent.ReadyForSpeech,
                    SpeechRecognitionEvent.SpeechStarted -> {
                        transientFlow.update {
                            it.copy(status = AssistantStatus.LISTENING)
                        }
                    }

                    is SpeechRecognitionEvent.RmsChanged -> {
                        transientFlow.update {
                            if (it.status == AssistantStatus.LISTENING) {
                                it.copy(voiceLevel = event.normalizedLevel)
                            } else {
                                it
                            }
                        }
                    }

                    is SpeechRecognitionEvent.PartialResult -> {
                        transientFlow.update {
                            it.copy(liveTranscript = event.text)
                        }
                    }

                    is SpeechRecognitionEvent.FinalResult -> {
                        transientFlow.update {
                            it.copy(
                                status = AssistantStatus.THINKING,
                                voiceLevel = 0f,
                                liveTranscript = ""
                            )
                        }
                        handleUserInput(event.text, viaVoice = true)
                    }

                    is SpeechRecognitionEvent.Error -> {
                        transientFlow.update {
                            it.copy(
                                status = AssistantStatus.IDLE,
                                voiceLevel = 0f,
                                liveTranscript = ""
                            )
                        }
                        appendMessage(
                            role = MessageRole.SYSTEM,
                            content = event.message,
                            tag = "VOICE"
                        )
                    }

                    SpeechRecognitionEvent.Stopped -> {
                        transientFlow.update {
                            if (it.status == AssistantStatus.LISTENING) {
                                it.copy(
                                    status = AssistantStatus.IDLE,
                                    voiceLevel = 0f,
                                    liveTranscript = ""
                                )
                            } else {
                                it
                            }
                        }
                    }
                }
            }
        }
    }

    private fun observeTtsEvents() {
        viewModelScope.launch {
            textToSpeechEngine.events.collect { event ->
                when (event) {
                    is TtsEvent.Initialized -> {
                        if (!event.ready) {
                            appendMessage(
                                role = MessageRole.SYSTEM,
                                content = "Android TextToSpeech engine did not initialize. Voice responses will remain text-only.",
                                tag = "TTS"
                            )
                        }
                    }

                    TtsEvent.SpeechStarted -> {
                        transientFlow.update { it.copy(status = AssistantStatus.SPEAKING) }
                    }

                    TtsEvent.SpeechCompleted -> {
                        transientFlow.update {
                            if (it.status == AssistantStatus.SPEAKING) {
                                it.copy(status = AssistantStatus.IDLE)
                            } else {
                                it
                            }
                        }
                    }

                    is TtsEvent.SpeechError -> {
                        transientFlow.update {
                            if (it.status == AssistantStatus.SPEAKING) {
                                it.copy(status = AssistantStatus.IDLE)
                            } else {
                                it
                            }
                        }
                        appendMessage(
                            role = MessageRole.SYSTEM,
                            content = event.message,
                            tag = "TTS"
                        )
                    }
                }
            }
        }
    }

    private fun observeWakeCommands() {
        viewModelScope.launch {
            wakeWordServiceController.wakeCommands.collect { command ->
                if (command.isEmpty()) {
                    val reply = JarvisVoiceConversationalResponder.greetingReply(
                        uiState.value.preferences.preferredLanguage
                    )
                    appendMessage(MessageRole.JARVIS, reply.text, tag = "WAKE WORD")
                    speakIfEnabled(reply.text)
                } else {
                    handleUserInput(command, viaVoice = true)
                }
            }
        }
    }

    fun refreshPermissions() {
        permissionsFlow.value = permissionInspector.inspectAll()
    }

    fun toggleVoiceReply() {
        val nextEnabled = !transientFlow.value.voiceReplyEnabled
        if (!nextEnabled) {
            textToSpeechEngine.stop()
        }
        transientFlow.update {
            it.copy(
                voiceReplyEnabled = nextEnabled,
                status = if (!nextEnabled && it.status == AssistantStatus.SPEAKING) {
                    AssistantStatus.IDLE
                } else {
                    it.status
                }
            )
        }
    }

    fun toggleWakeWord(onRequestRecordAudio: () -> Unit) {
        refreshPermissions()
        val currentlyRunning = wakeWordServiceController.isRunning.value
        if (currentlyRunning) {
            wakeWordServiceController.stop()
            viewModelScope.launch { preferencesRepository.setWakeWordEnabled(false) }
            appendMessage(
                role = MessageRole.SYSTEM,
                content = "Foreground wake-word listener stopped.",
                tag = "WAKE WORD"
            )
            return
        }

        if (!permissionInspector.isGranted(Manifest.permission.RECORD_AUDIO)) {
            appendMessage(
                role = MessageRole.SYSTEM,
                content = "Microphone permission is required before starting foreground wake-word listening.",
                tag = "PERMISSION"
            )
            onRequestRecordAudio()
            return
        }

        if (!speechRecognitionEngine.isRecognitionAvailable()) {
            appendMessage(
                role = MessageRole.SYSTEM,
                content = "Speech recognition service is unavailable on this device. Use manual text commands instead.",
                tag = "VOICE"
            )
            return
        }

        val lang = uiState.value.preferences.preferredLanguage
        wakeWordServiceController.start(lang)
        viewModelScope.launch { preferencesRepository.setWakeWordEnabled(true) }
        appendMessage(
            role = MessageRole.SYSTEM,
            content = "Foreground wake-word mode started with an active Android microphone notification. Say \"Hey Jarvis\" or tap STOP anytime.",
            tag = "WAKE WORD"
        )
    }

    fun emergencyStop() {
        speechRecognitionEngine.cancel()
        textToSpeechEngine.stop()
        wakeWordServiceController.stop()
        viewModelScope.launch { preferencesRepository.setWakeWordEnabled(false) }
        transientFlow.update {
            it.copy(
                status = AssistantStatus.IDLE,
                voiceLevel = 0f,
                liveTranscript = "",
                selectedShortcut = null
            )
        }
        appendMessage(
            role = MessageRole.SYSTEM,
            content = "Emergency stop activated. Voice capture, speech playback, and wake-word listener halted.",
            tag = "EMERGENCY STOP"
        )
    }

    fun onMicrophoneButtonTapped(onRequestRecordAudio: () -> Unit) {
        refreshPermissions()
        val currentStatus = transientFlow.value.status

        if (currentStatus == AssistantStatus.LISTENING) {
            speechRecognitionEngine.stopListening()
            return
        }

        if (currentStatus == AssistantStatus.SPEAKING) {
            // Interrupt ongoing speech immediately, then begin listening if permitted.
            textToSpeechEngine.stop()
            transientFlow.update { it.copy(status = AssistantStatus.IDLE) }
        }

        if (!permissionInspector.isGranted(Manifest.permission.RECORD_AUDIO)) {
            appendMessage(
                role = MessageRole.SYSTEM,
                content = "Microphone permission is required to listen. Requesting RECORD_AUDIO...",
                tag = "PERMISSION"
            )
            onRequestRecordAudio()
            return
        }

        startPushToTalkListening()
    }

    private fun startPushToTalkListening() {
        if (!speechRecognitionEngine.isRecognitionAvailable()) {
            appendMessage(
                role = MessageRole.SYSTEM,
                content = "No inline Speech Recognition service detected (${speechRecognitionEngine.diagnosticsSummary()}). Tap 'SYSTEM VOICE' or type commands below.",
                tag = "VOICE"
            )
            return
        }

        val wasWakeWordRunning = wakeWordServiceController.isRunning.value
        if (wasWakeWordRunning) {
            wakeWordServiceController.stop()
        }

        transientFlow.update {
            it.copy(
                status = AssistantStatus.LISTENING,
                liveTranscript = "",
                voiceLevel = 0f
            )
        }

        if (wasWakeWordRunning) {
            viewModelScope.launch {
                kotlinx.coroutines.delay(350L)
                speechRecognitionEngine.startListening(uiState.value.preferences.preferredLanguage)
            }
        } else {
            speechRecognitionEngine.startListening(uiState.value.preferences.preferredLanguage)
        }
    }

    fun createSystemVoicePromptIntent() =
        speechRecognitionEngine.createSystemVoicePromptIntent(
            uiState.value.preferences.preferredLanguage
        )

    fun onSystemVoicePromptResult(spokenText: String?) {
        val cleaned = spokenText?.trim().orEmpty()
        if (cleaned.isEmpty()) {
            appendMessage(
                role = MessageRole.SYSTEM,
                content = "No speech captured from System Voice dialog.",
                tag = "VOICE"
            )
            return
        }
        handleUserInput(cleaned, viaVoice = true)
    }

    fun onRecordAudioPermissionResult(granted: Boolean) {
        refreshPermissions()
        if (granted) {
            appendMessage(
                role = MessageRole.SYSTEM,
                content = "RECORD_AUDIO granted. Listening now...",
                tag = "PERMISSION"
            )
            startPushToTalkListening()
        } else {
            appendMessage(
                role = MessageRole.SYSTEM,
                content = "RECORD_AUDIO denied. You can use text commands or grant microphone access later in Settings.",
                tag = "PERMISSION"
            )
        }
    }

    fun submitTextInput(rawInput: String) {
        val text = rawInput.trim()
        if (text.isEmpty()) return
        handleUserInput(text, viaVoice = false)
    }

    private fun handleUserInput(text: String, viaVoice: Boolean) {
        appendMessage(
            role = MessageRole.USER,
            content = text,
            tag = if (viaVoice) "VOICE" else null
        )

        val perms = permissionInspector.inspectAll()
        permissionsFlow.value = perms
        val prefs = uiState.value.preferences

        val reply = JarvisVoiceConversationalResponder.respond(
            input = text,
            preferences = prefs,
            hudStatus = transientFlow.value.status,
            permissions = perms,
            nowMillis = clock()
        )

        appendMessage(
            role = MessageRole.JARVIS,
            content = reply.text,
            tag = reply.tag
        )

        if (reply.shouldSpeak && transientFlow.value.voiceReplyEnabled) {
            transientFlow.update { it.copy(status = AssistantStatus.SPEAKING) }
            textToSpeechEngine.speak(
                text = reply.text,
                language = prefs.preferredLanguage,
                speechRate = prefs.speechSpeed,
                preferredVoiceName = prefs.ttsVoiceName
            )
        } else {
            transientFlow.update { it.copy(status = AssistantStatus.IDLE) }
        }
    }

    fun openShortcutDetails(shortcut: QuickActionShortcut) {
        refreshPermissions()
        transientFlow.update { it.copy(selectedShortcut = shortcut) }
    }

    fun dismissShortcutDetails() {
        transientFlow.update { it.copy(selectedShortcut = null) }
    }

    fun clearLog() {
        messagesFlow.value = listOf(
            ChatMessage(
                id = UUID.randomUUID().toString(),
                role = MessageRole.SYSTEM,
                content = "Conversation log cleared.",
                timestampMillis = clock(),
                tag = "SYSTEM"
            )
        )
    }

    private fun speakIfEnabled(text: String) {
        if (!transientFlow.value.voiceReplyEnabled) return
        val prefs = uiState.value.preferences
        transientFlow.update { it.copy(status = AssistantStatus.SPEAKING) }
        textToSpeechEngine.speak(
            text = text,
            language = prefs.preferredLanguage,
            speechRate = prefs.speechSpeed,
            preferredVoiceName = prefs.ttsVoiceName
        )
    }

    private fun appendMessage(role: MessageRole, content: String, tag: String? = null) {
        messagesFlow.update { current ->
            current + ChatMessage(
                id = UUID.randomUUID().toString(),
                role = role,
                content = content,
                timestampMillis = clock(),
                tag = tag
            )
        }
    }

    override fun onCleared() {
        speechRecognitionEngine.cancel()
        super.onCleared()
    }

    companion object {
        fun factory(
            preferencesRepository: UserPreferencesRepository,
            permissionInspector: PermissionInspector,
            speechRecognitionEngine: SpeechRecognitionEngine,
            textToSpeechEngine: TextToSpeechEngine,
            wakeWordServiceController: WakeWordServiceController
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return HudViewModel(
                    preferencesRepository = preferencesRepository,
                    permissionInspector = permissionInspector,
                    speechRecognitionEngine = speechRecognitionEngine,
                    textToSpeechEngine = textToSpeechEngine,
                    wakeWordServiceController = wakeWordServiceController
                ) as T
            }
        }
    }
}
