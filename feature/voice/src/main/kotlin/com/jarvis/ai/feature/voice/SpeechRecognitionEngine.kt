package com.jarvis.ai.feature.voice

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognitionService
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import com.jarvis.ai.core.model.AssistantLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

interface SpeechRecognitionEngine {
    val events: Flow<SpeechRecognitionEvent>
    fun isRecognitionAvailable(): Boolean
    fun diagnosticsSummary(): String
    fun createSystemVoicePromptIntent(language: AssistantLanguage): Intent
    fun startListening(language: AssistantLanguage, preferOffline: Boolean = false)
    fun stopListening()
    fun cancel()
    fun destroy()
}

/**
 * Main-thread-safe wrapper around Android [SpeechRecognizer] hardened for real OEM devices.
 *
 * Key device-compatibility safeguards:
 * - Always supplies [RecognizerIntent.EXTRA_CALLING_PACKAGE] (required by Google Speech Services).
 * - Avoids destroy+recreate races on the same Looper frame.
 * - Falls back to installed [RecognitionService] providers or default device locale if needed.
 * - Preserves partial transcripts if a quick utterance ends with ERROR_NO_MATCH after speech began.
 */
class AndroidSpeechRecognizerEngine(
    context: Context
) : SpeechRecognitionEngine {

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val _events = MutableSharedFlow<SpeechRecognitionEvent>(extraBufferCapacity = 64)
    override val events: Flow<SpeechRecognitionEvent> = _events.asSharedFlow()

    private var recognizer: SpeechRecognizer? = null
    private var isListening = false
    private var lastPartialTranscript: String = ""
    private var lastLanguage: AssistantLanguage = AssistantLanguage.ENGLISH
    private var retriedWithFallbackLocale = false

    override fun isRecognitionAvailable(): Boolean {
        return SpeechRecognizer.isRecognitionAvailable(appContext) ||
            discoverRecognitionServices().isNotEmpty()
    }

    override fun diagnosticsSummary(): String {
        val systemAvailable = SpeechRecognizer.isRecognitionAvailable(appContext)
        val services = discoverRecognitionServices()
        val providerNames = if (services.isEmpty()) {
            "none found"
        } else {
            services.joinToString(", ") { it.packageName }
        }
        return "System available=$systemAvailable, providers=[$providerNames]"
    }

    override fun createSystemVoicePromptIntent(language: AssistantLanguage): Intent {
        return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, language.localeTag)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, appContext.packageName)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to JARVIS (${language.displayName})")
        }
    }

    override fun startListening(language: AssistantLanguage, preferOffline: Boolean) {
        runOnMain {
            lastLanguage = language
            retriedWithFallbackLocale = false
            startListeningInternal(language.localeTag, preferOffline, useExplicitService = false)
        }
    }

    private fun startListeningInternal(
        localeTag: String,
        preferOffline: Boolean,
        useExplicitService: Boolean
    ) {
        if (!isRecognitionAvailable()) {
            _events.tryEmit(
                SpeechRecognitionEvent.Error(
                    code = SpeechRecognizer.ERROR_CLIENT,
                    message = "No Android Speech Recognition provider found on this phone. Install/enable 'Speech Recognition & Synthesis from Google' or use System Voice Prompt.",
                    isNoMatchOrTimeout = false
                )
            )
            return
        }

        lastPartialTranscript = ""

        val instance = if (useExplicitService) {
            recognizer?.destroy()
            recognizer = null
            val serviceComponent = pickPreferredRecognitionComponent()
            if (serviceComponent != null) {
                SpeechRecognizer.createSpeechRecognizer(appContext, serviceComponent)
            } else {
                SpeechRecognizer.createSpeechRecognizer(appContext)
            }
        } else {
            recognizer ?: SpeechRecognizer.createSpeechRecognizer(appContext).also {
                recognizer = it
            }
        }

        recognizer = instance
        instance.setRecognitionListener(createListener(preferOffline))

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, appContext.packageName)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, localeTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            if (preferOffline) {
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            }
        }

        try {
            if (isListening) {
                instance.cancel()
            }
            isListening = true
            instance.startListening(intent)
        } catch (t: Throwable) {
            isListening = false
            _events.tryEmit(
                SpeechRecognitionEvent.Error(
                    code = SpeechRecognizer.ERROR_CLIENT,
                    message = "Could not start SpeechRecognizer: ${t.message ?: "unknown error"}",
                    isNoMatchOrTimeout = false
                )
            )
        }
    }

    override fun stopListening() {
        runOnMain {
            if (isListening) {
                recognizer?.stopListening()
            }
        }
    }

    override fun cancel() {
        runOnMain {
            isListening = false
            lastPartialTranscript = ""
            recognizer?.cancel()
            _events.tryEmit(SpeechRecognitionEvent.Stopped)
        }
    }

    override fun destroy() {
        runOnMain {
            isListening = false
            lastPartialTranscript = ""
            recognizer?.destroy()
            recognizer = null
        }
    }

    private fun createListener(preferOffline: Boolean): RecognitionListener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            _events.tryEmit(SpeechRecognitionEvent.ReadyForSpeech)
        }

        override fun onBeginningOfSpeech() {
            _events.tryEmit(SpeechRecognitionEvent.SpeechStarted)
        }

        override fun onRmsChanged(rmsdB: Float) {
            val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
            _events.tryEmit(SpeechRecognitionEvent.RmsChanged(normalized))
        }

        override fun onBufferReceived(buffer: ByteArray?) = Unit

        override fun onEndOfSpeech() {
            isListening = false
        }

        override fun onError(error: Int) {
            isListening = false

            // If partial speech was already captured and Android finished with NO_MATCH/TIMEOUT,
            // deliver the partial transcript instead of discarding the user's speech.
            if ((error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) &&
                lastPartialTranscript.isNotBlank()
            ) {
                val captured = lastPartialTranscript
                lastPartialTranscript = ""
                _events.tryEmit(SpeechRecognitionEvent.FinalResult(captured))
                return
            }

            // Retry once with en-US if device rejected en-IN / hi-IN locale (Android 13+ codes 12/13).
            if ((error == 12 || error == 13) && !retriedWithFallbackLocale) {
                retriedWithFallbackLocale = true
                mainHandler.post {
                    startListeningInternal("en-US", preferOffline = false, useExplicitService = false)
                }
                return
            }

            // If default binder failed with ERROR_CLIENT (5), retry once against an explicit RecognitionService component.
            if (error == SpeechRecognizer.ERROR_CLIENT && !retriedWithFallbackLocale) {
                val component = pickPreferredRecognitionComponent()
                if (component != null) {
                    retriedWithFallbackLocale = true
                    mainHandler.postDelayed({
                        startListeningInternal(lastLanguage.localeTag, preferOffline, useExplicitService = true)
                    }, 120L)
                    return
                }
            }

            // Recreate cleanly after busy/client errors so the next tap starts fresh.
            if (error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY || error == SpeechRecognizer.ERROR_CLIENT) {
                recognizer?.destroy()
                recognizer = null
            }

            val isTimeoutOrNoMatch = error == SpeechRecognizer.ERROR_NO_MATCH ||
                error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT
            _events.tryEmit(
                SpeechRecognitionEvent.Error(
                    code = error,
                    message = mapErrorMessage(error),
                    isNoMatchOrTimeout = isTimeoutOrNoMatch
                )
            )
        }

        override fun onResults(results: Bundle?) {
            isListening = false
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val best = matches?.firstOrNull()?.trim().orEmpty()
            val resolved = best.ifEmpty { lastPartialTranscript.trim() }
            lastPartialTranscript = ""

            if (resolved.isNotEmpty()) {
                _events.tryEmit(SpeechRecognitionEvent.FinalResult(resolved))
            } else {
                _events.tryEmit(
                    SpeechRecognitionEvent.Error(
                        code = SpeechRecognizer.ERROR_NO_MATCH,
                        message = "Did not catch that clearly. Please speak closer to the mic or tap 'System Voice' fallback.",
                        isNoMatchOrTimeout = true
                    )
                )
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val partial = partialResults
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (partial.isNotEmpty()) {
                lastPartialTranscript = partial
                _events.tryEmit(SpeechRecognitionEvent.PartialResult(partial))
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }

    private fun discoverRecognitionServices(): List<ComponentName> {
        val intent = Intent(RecognitionService.SERVICE_INTERFACE)
        val services = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            appContext.packageManager.queryIntentServices(
                intent,
                PackageManager.ResolveInfoFlags.of(0)
            )
        } else {
            @Suppress("DEPRECATION")
            appContext.packageManager.queryIntentServices(intent, 0)
        }
        return services.mapNotNull { info ->
            info.serviceInfo?.let { ComponentName(it.packageName, it.name) }
        }
    }

    private fun pickPreferredRecognitionComponent(): ComponentName? {
        val services = discoverRecognitionServices()
        if (services.isEmpty()) return null
        return services.firstOrNull {
            it.packageName.contains("googlequicksearchbox") ||
                it.packageName.contains("com.google.android.tts") ||
                it.packageName.contains("as")
        } ?: services.first()
    }

    private fun runOnMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post(block)
        }
    }

    private fun mapErrorMessage(error: Int): String = when (error) {
        SpeechRecognizer.ERROR_AUDIO -> "Microphone audio capture error. Check if another app is using the mic."
        SpeechRecognizer.ERROR_CLIENT -> "Speech recognition client could not bind (${diagnosticsSummary()}). Try 'System Voice' fallback."
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission (RECORD_AUDIO) is required."
        SpeechRecognizer.ERROR_NETWORK -> "Network error during speech recognition. Check your internet connection."
        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Speech recognition timed out waiting for the server."
        SpeechRecognizer.ERROR_NO_MATCH -> "No speech recognized. Speak clearly right after tapping the mic, or try 'System Voice'."
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Speech recognizer was busy. Wait a moment and tap the mic again."
        SpeechRecognizer.ERROR_SERVER -> "Speech recognition service error. Try 'System Voice' fallback."
        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech detected before timeout. Tap the mic and speak right away."
        12 -> "Selected language (${lastLanguage.localeTag}) is not supported by the active speech service."
        13 -> "Speech pack for ${lastLanguage.localeTag} is not downloaded/available on this device."
        else -> "Speech recognition failed (error code $error). Try 'System Voice' fallback."
    }
}
