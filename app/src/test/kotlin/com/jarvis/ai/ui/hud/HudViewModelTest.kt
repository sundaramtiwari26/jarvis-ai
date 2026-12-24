package com.jarvis.ai.ui.hud

import android.Manifest
import com.jarvis.ai.core.data.permissions.PermissionInspector
import com.jarvis.ai.core.data.preferences.UserPreferencesRepository
import com.jarvis.ai.core.model.AssistantLanguage
import com.jarvis.ai.core.model.AssistantStatus
import com.jarvis.ai.core.model.MessageRole
import com.jarvis.ai.core.model.PermissionSpec
import com.jarvis.ai.core.model.PermissionState
import com.jarvis.ai.core.model.UserPreferences
import com.jarvis.ai.di.WakeWordServiceController
import com.jarvis.ai.feature.voice.SpeechRecognitionEngine
import com.jarvis.ai.feature.voice.SpeechRecognitionEvent
import com.jarvis.ai.feature.voice.TextToSpeechEngine
import com.jarvis.ai.feature.voice.TtsEvent
import com.jarvis.ai.feature.voice.TtsVoiceOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HudViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `emergencyStop cancels recognition, stops TTS, stops wake service, and resets to IDLE`() = runTest {
        val speechEngine = FakeSpeechRecognitionEngine()
        val ttsEngine = FakeTextToSpeechEngine()
        val wakeController = FakeWakeWordController()
        val viewModel = HudViewModel(
            preferencesRepository = FakeUserPreferencesRepository(),
            permissionInspector = FakePermissionInspector(setOf(Manifest.permission.RECORD_AUDIO)),
            speechRecognitionEngine = speechEngine,
            textToSpeechEngine = ttsEngine,
            wakeWordServiceController = wakeController,
            clock = { 1_700_000_000_000L }
        )

        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.submitTextInput("status")
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(AssistantStatus.SPEAKING, viewModel.uiState.value.status)

        viewModel.emergencyStop()
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(AssistantStatus.IDLE, viewModel.uiState.value.status)
        assertTrue(speechEngine.cancelCalled)
        assertTrue(ttsEngine.stopCalled)
        assertTrue(wakeController.stopCalled)
        assertEquals("EMERGENCY STOP", viewModel.uiState.value.messages.last().tag)
    }

    @Test
    fun `microphone tap requests RECORD_AUDIO when permission missing`() = runTest {
        val speechEngine = FakeSpeechRecognitionEngine()
        val viewModel = HudViewModel(
            preferencesRepository = FakeUserPreferencesRepository(),
            permissionInspector = FakePermissionInspector(granted = emptySet()),
            speechRecognitionEngine = speechEngine,
            textToSpeechEngine = FakeTextToSpeechEngine(),
            wakeWordServiceController = FakeWakeWordController(),
            clock = { 1_700_000_000_000L }
        )

        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }
        testDispatcher.scheduler.advanceUntilIdle()

        var requested = false
        viewModel.onMicrophoneButtonTapped { requested = true }
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(requested)
        assertFalse(speechEngine.startCalled)
        assertEquals("PERMISSION", viewModel.uiState.value.messages.last().tag)
    }

    @Test
    fun `microphone tap starts speech recognition when RECORD_AUDIO granted`() = runTest {
        val speechEngine = FakeSpeechRecognitionEngine()
        val viewModel = HudViewModel(
            preferencesRepository = FakeUserPreferencesRepository(),
            permissionInspector = FakePermissionInspector(setOf(Manifest.permission.RECORD_AUDIO)),
            speechRecognitionEngine = speechEngine,
            textToSpeechEngine = FakeTextToSpeechEngine(),
            wakeWordServiceController = FakeWakeWordController(),
            clock = { 1_700_000_000_000L }
        )

        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }
        testDispatcher.scheduler.advanceUntilIdle()

        var requested = false
        viewModel.onMicrophoneButtonTapped { requested = true }
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(requested)
        assertTrue(speechEngine.startCalled)
        assertEquals(AssistantStatus.LISTENING, viewModel.uiState.value.status)
    }

    @Test
    fun `tapping mic while speaking interrupts TTS and starts listening`() = runTest {
        val speechEngine = FakeSpeechRecognitionEngine()
        val ttsEngine = FakeTextToSpeechEngine()
        val viewModel = HudViewModel(
            preferencesRepository = FakeUserPreferencesRepository(),
            permissionInspector = FakePermissionInspector(setOf(Manifest.permission.RECORD_AUDIO)),
            speechRecognitionEngine = speechEngine,
            textToSpeechEngine = ttsEngine,
            wakeWordServiceController = FakeWakeWordController(),
            clock = { 1_700_000_000_000L }
        )

        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.submitTextInput("hello")
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(AssistantStatus.SPEAKING, viewModel.uiState.value.status)

        viewModel.onMicrophoneButtonTapped { }
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(ttsEngine.stopCalled)
        assertTrue(speechEngine.startCalled)
        assertEquals(AssistantStatus.LISTENING, viewModel.uiState.value.status)
    }

    @Test
    fun `submitTextInput in Hinglish speaks localized response`() = runTest {
        val prefsRepo = FakeUserPreferencesRepository().apply {
            setPreferredLanguage(AssistantLanguage.HINGLISH)
        }
        val ttsEngine = FakeTextToSpeechEngine()
        val viewModel = HudViewModel(
            preferencesRepository = prefsRepo,
            permissionInspector = FakePermissionInspector(setOf(Manifest.permission.RECORD_AUDIO)),
            speechRecognitionEngine = FakeSpeechRecognitionEngine(),
            textToSpeechEngine = ttsEngine,
            wakeWordServiceController = FakeWakeWordController(),
            clock = { 1_700_000_000_000L }
        )

        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.submitTextInput("status")
        testDispatcher.scheduler.advanceUntilIdle()

        val last = viewModel.uiState.value.messages.last()
        assertEquals(MessageRole.JARVIS, last.role)
        assertTrue(last.content.contains("Hinglish"))
        assertEquals(last.content, ttsEngine.lastSpokenText)
    }
}

private class FakeSpeechRecognitionEngine : SpeechRecognitionEngine {
    override val events = MutableSharedFlow<SpeechRecognitionEvent>(extraBufferCapacity = 16)
    var startCalled = false
    var stopCalled = false
    var cancelCalled = false

    override fun isRecognitionAvailable(): Boolean = true
    override fun diagnosticsSummary(): String = "System available=true, providers=[fake]"
    override fun createSystemVoicePromptIntent(language: AssistantLanguage): android.content.Intent =
        android.content.Intent()

    override fun startListening(language: AssistantLanguage, preferOffline: Boolean) {
        startCalled = true
    }

    override fun stopListening() {
        stopCalled = true
    }

    override fun cancel() {
        cancelCalled = true
    }

    override fun destroy() = Unit
}

private class FakeTextToSpeechEngine : TextToSpeechEngine {
    override val events = MutableSharedFlow<TtsEvent>(extraBufferCapacity = 16)
    var lastSpokenText: String? = null
    var stopCalled = false

    override fun speak(
        text: String,
        language: AssistantLanguage,
        speechRate: Float,
        preferredVoiceName: String?
    ) {
        lastSpokenText = text
    }

    override fun stop() {
        stopCalled = true
    }

    override fun availableVoices(language: AssistantLanguage?): List<TtsVoiceOption> = emptyList()
    override fun destroy() = Unit
}

private class FakeWakeWordController : WakeWordServiceController {
    override val isRunning: StateFlow<Boolean> = MutableStateFlow(false)
    override val statusMessage: StateFlow<String?> = MutableStateFlow(null)
    override val wakeCommands = MutableSharedFlow<String>(extraBufferCapacity = 8)
    var stopCalled = false

    override fun start(language: AssistantLanguage) = Unit
    override fun stop() {
        stopCalled = true
    }
}

private class FakeUserPreferencesRepository : UserPreferencesRepository {
    private val state = MutableStateFlow(UserPreferences())
    override val preferences: Flow<UserPreferences> = state

    override suspend fun setOnboardingCompleted(completed: Boolean) {
        state.value = state.value.copy(onboardingCompleted = completed)
    }

    override suspend fun setPreferredLanguage(language: AssistantLanguage) {
        state.value = state.value.copy(preferredLanguage = language)
    }

    override suspend fun setSpeechSpeed(speed: Float) {
        state.value = state.value.copy(speechSpeed = speed)
    }

    override suspend fun setWakeWordEnabled(enabled: Boolean) {
        state.value = state.value.copy(wakeWordEnabled = enabled)
    }

    override suspend fun setHudGridEnabled(enabled: Boolean) {
        state.value = state.value.copy(hudGridEnabled = enabled)
    }

    override suspend fun setTtsVoiceName(voiceName: String?) {
        state.value = state.value.copy(ttsVoiceName = voiceName)
    }
}

private class FakePermissionInspector(
    private val granted: Set<String>
) : PermissionInspector {
    private val specs = listOf(
        PermissionSpec(
            permission = Manifest.permission.RECORD_AUDIO,
            title = "Microphone Access",
            rationale = "Voice recognition",
            introducedInPhase = 2
        ),
        PermissionSpec(
            permission = Manifest.permission.READ_CONTACTS,
            title = "Contacts Access",
            rationale = "Contact lookup",
            introducedInPhase = 4
        )
    )

    override fun inspectAll(): List<PermissionState> =
        specs.map { PermissionState(it, it.permission in granted) }

    override fun isGranted(permission: String): Boolean = permission in granted
}
