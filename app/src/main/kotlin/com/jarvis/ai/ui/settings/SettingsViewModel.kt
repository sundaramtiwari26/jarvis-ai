package com.jarvis.ai.ui.settings

import android.Manifest
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.jarvis.ai.core.data.permissions.PermissionInspector
import com.jarvis.ai.core.data.preferences.UserPreferencesRepository
import com.jarvis.ai.core.model.AssistantLanguage
import com.jarvis.ai.core.model.PermissionState
import com.jarvis.ai.core.model.UserPreferences
import com.jarvis.ai.di.WakeWordServiceController
import com.jarvis.ai.feature.voice.JarvisVoiceConversationalResponder
import com.jarvis.ai.feature.voice.SpeechRecognitionEngine
import com.jarvis.ai.feature.voice.TextToSpeechEngine
import com.jarvis.ai.feature.voice.TtsEvent
import com.jarvis.ai.feature.voice.TtsVoiceOption
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val preferences: UserPreferences = UserPreferences(),
    val permissions: List<PermissionState> = emptyList(),
    val availableVoices: List<TtsVoiceOption> = emptyList(),
    val isWakeWordRunning: Boolean = false,
    val speechDiagnostics: String = ""
)

class SettingsViewModel(
    private val preferencesRepository: UserPreferencesRepository,
    private val permissionInspector: PermissionInspector,
    private val speechRecognitionEngine: SpeechRecognitionEngine,
    private val textToSpeechEngine: TextToSpeechEngine,
    private val wakeWordServiceController: WakeWordServiceController
) : ViewModel() {

    private val permissionsFlow = MutableStateFlow(permissionInspector.inspectAll())
    private val voicesFlow = MutableStateFlow<List<TtsVoiceOption>>(emptyList())

    val uiState: StateFlow<SettingsUiState> = combine(
        preferencesRepository.preferences,
        permissionsFlow,
        voicesFlow,
        wakeWordServiceController.isRunning
    ) { prefs, perms, voices, wakeRunning ->
        SettingsUiState(
            preferences = prefs,
            permissions = perms,
            availableVoices = voices,
            isWakeWordRunning = wakeRunning,
            speechDiagnostics = speechRecognitionEngine.diagnosticsSummary()
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState(
            permissions = permissionsFlow.value,
            speechDiagnostics = speechRecognitionEngine.diagnosticsSummary()
        )
    )

    init {
        refreshVoices(uiState.value.preferences.preferredLanguage)
        viewModelScope.launch {
            textToSpeechEngine.events.collect { event ->
                if (event is TtsEvent.Initialized && event.ready) {
                    refreshVoices(uiState.value.preferences.preferredLanguage)
                }
            }
        }
    }

    fun refreshPermissions() {
        permissionsFlow.value = permissionInspector.inspectAll()
    }

    private fun refreshVoices(language: AssistantLanguage) {
        voicesFlow.value = textToSpeechEngine.availableVoices(language)
    }

    fun selectLanguage(language: AssistantLanguage) {
        viewModelScope.launch {
            preferencesRepository.setPreferredLanguage(language)
            refreshVoices(language)
        }
    }

    fun setSpeechSpeed(speed: Float) {
        viewModelScope.launch {
            preferencesRepository.setSpeechSpeed(speed)
        }
    }

    fun selectTtsVoice(voiceName: String?) {
        viewModelScope.launch {
            preferencesRepository.setTtsVoiceName(voiceName)
        }
    }

    fun testVoice() {
        val prefs = uiState.value.preferences
        val sample = JarvisVoiceConversationalResponder.greetingReply(prefs.preferredLanguage).text
        textToSpeechEngine.speak(
            text = sample,
            language = prefs.preferredLanguage,
            speechRate = prefs.speechSpeed,
            preferredVoiceName = prefs.ttsVoiceName
        )
    }

    fun toggleWakeWord(onRequestRecordAudio: () -> Unit) {
        refreshPermissions()
        if (wakeWordServiceController.isRunning.value) {
            wakeWordServiceController.stop()
            viewModelScope.launch { preferencesRepository.setWakeWordEnabled(false) }
            return
        }
        if (!permissionInspector.isGranted(Manifest.permission.RECORD_AUDIO)) {
            onRequestRecordAudio()
            return
        }
        wakeWordServiceController.start(uiState.value.preferences.preferredLanguage)
        viewModelScope.launch { preferencesRepository.setWakeWordEnabled(true) }
    }

    fun setHudGridEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setHudGridEnabled(enabled)
        }
    }

    fun resetOnboarding(onReset: () -> Unit) {
        viewModelScope.launch {
            preferencesRepository.setOnboardingCompleted(false)
            onReset()
        }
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
                return SettingsViewModel(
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
