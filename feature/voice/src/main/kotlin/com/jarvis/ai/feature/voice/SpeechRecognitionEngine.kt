package com.jarvis.ai.feature.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import com.jarvis.ai.core.model.AssistantLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

interface SpeechRecognitionEngine {
    val events: Flow<SpeechRecognitionEvent>
    fun isRecognitionAvailable(): Boolean
    fun startListening(language: AssistantLanguage, preferOffline: Boolean = false)
    fun stopListening()
    fun cancel()
    fun destroy()
}

/**
 * Main-thread-safe wrapper around Android [SpeechRecognizer].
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

    override fun isRecognitionAvailable(): Boolean =
        SpeechRecognizer.isRecognitionAvailable(appContext)

    override fun startListening(language: AssistantLanguage, preferOffline: Boolean) {
        runOnMain {
            if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
                _events.tryEmit(
                    SpeechRecognitionEvent.Error(
                        code = SpeechRecognizer.ERROR_CLIENT,
                        message = "No Android Speech Recognition service is available on this device. You can still type commands in the HUD.",
                        isNoMatchOrTimeout = false
                    )
                )
                return@runOnMain
            }

            // Recreate recognizer cleanly if previous session left it active
            recognizer?.destroy()
            val instance = SpeechRecognizer.createSpeechRecognizer(appContext)
            recognizer = instance
            instance.setRecognitionListener(createListener())

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                )
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, language.localeTag)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, language.localeTag)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
                if (preferOffline) {
                    putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                }
            }

            isListening = true
            instance.startListening(intent)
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
            recognizer?.cancel()
            _events.tryEmit(SpeechRecognitionEvent.Stopped)
        }
    }

    override fun destroy() {
        runOnMain {
            isListening = false
            recognizer?.destroy()
            recognizer = null
        }
    }

    private fun createListener(): RecognitionListener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            _events.tryEmit(SpeechRecognitionEvent.ReadyForSpeech)
        }

        override fun onBeginningOfSpeech() {
            _events.tryEmit(SpeechRecognitionEvent.SpeechStarted)
        }

        override fun onRmsChanged(rmsdB: Float) {
            // Android SpeechRecognizer typically reports roughly -2 dB to +10 dB.
            val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
            _events.tryEmit(SpeechRecognitionEvent.RmsChanged(normalized))
        }

        override fun onBufferReceived(buffer: ByteArray?) = Unit

        override fun onEndOfSpeech() {
            isListening = false
        }

        override fun onError(error: Int) {
            isListening = false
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
            if (best.isNotEmpty()) {
                _events.tryEmit(SpeechRecognitionEvent.FinalResult(best))
            } else {
                _events.tryEmit(
                    SpeechRecognitionEvent.Error(
                        code = SpeechRecognizer.ERROR_NO_MATCH,
                        message = "Did not catch that clearly. Please try again.",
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
                _events.tryEmit(SpeechRecognitionEvent.PartialResult(partial))
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }

    private fun runOnMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post(block)
        }
    }

    private fun mapErrorMessage(error: Int): String = when (error) {
        SpeechRecognizer.ERROR_AUDIO -> "Audio recording error while capturing speech."
        SpeechRecognizer.ERROR_CLIENT -> "Speech recognizer client error."
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is required for voice recognition."
        SpeechRecognizer.ERROR_NETWORK -> "Network error during speech recognition."
        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Speech recognition network request timed out."
        SpeechRecognizer.ERROR_NO_MATCH -> "No speech recognized. Please speak clearly and try again."
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Speech recognizer is busy. Wait a moment and retry."
        SpeechRecognizer.ERROR_SERVER -> "Speech recognition service error."
        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech input detected."
        else -> "Speech recognition failed (error code $error)."
    }
}
