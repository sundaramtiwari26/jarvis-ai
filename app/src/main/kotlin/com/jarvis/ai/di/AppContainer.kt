package com.jarvis.ai.di

import android.content.Context
import com.jarvis.ai.core.data.permissions.AndroidPermissionInspector
import com.jarvis.ai.core.data.permissions.PermissionInspector
import com.jarvis.ai.core.data.preferences.DataStoreUserPreferencesRepository
import com.jarvis.ai.core.data.preferences.UserPreferencesRepository
import com.jarvis.ai.core.model.AssistantLanguage
import com.jarvis.ai.feature.voice.AndroidSpeechRecognizerEngine
import com.jarvis.ai.feature.voice.AndroidTextToSpeechEngine
import com.jarvis.ai.feature.voice.JarvisVoiceForegroundService
import com.jarvis.ai.feature.voice.SpeechRecognitionEngine
import com.jarvis.ai.feature.voice.TextToSpeechEngine
import com.jarvis.ai.feature.voice.WakeWordServiceBus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface WakeWordServiceController {
    val isRunning: StateFlow<Boolean>
    val statusMessage: StateFlow<String?>
    val wakeCommands: Flow<String>
    fun start(language: AssistantLanguage)
    fun stop()
}

class AndroidWakeWordServiceController(
    private val context: Context
) : WakeWordServiceController {
    private val appContext = context.applicationContext

    override val isRunning: StateFlow<Boolean> = WakeWordServiceBus.isRunning
    override val statusMessage: StateFlow<String?> = WakeWordServiceBus.statusMessage
    override val wakeCommands: Flow<String> = WakeWordServiceBus.wakeCommands

    override fun start(language: AssistantLanguage) {
        JarvisVoiceForegroundService.start(appContext, language)
    }

    override fun stop() {
        if (isRunning.value) {
            JarvisVoiceForegroundService.stop(appContext)
        }
    }
}

interface AppContainer {
    val userPreferencesRepository: UserPreferencesRepository
    val permissionInspector: PermissionInspector
    val speechRecognitionEngine: SpeechRecognitionEngine
    val textToSpeechEngine: TextToSpeechEngine
    val wakeWordServiceController: WakeWordServiceController
}

class DefaultAppContainer(context: Context) : AppContainer {
    private val appContext = context.applicationContext

    override val userPreferencesRepository: UserPreferencesRepository by lazy {
        DataStoreUserPreferencesRepository(appContext)
    }

    override val permissionInspector: PermissionInspector by lazy {
        AndroidPermissionInspector(appContext)
    }

    override val speechRecognitionEngine: SpeechRecognitionEngine by lazy {
        AndroidSpeechRecognizerEngine(appContext)
    }

    override val textToSpeechEngine: TextToSpeechEngine by lazy {
        AndroidTextToSpeechEngine(appContext)
    }

    override val wakeWordServiceController: WakeWordServiceController by lazy {
        AndroidWakeWordServiceController(appContext)
    }
}
