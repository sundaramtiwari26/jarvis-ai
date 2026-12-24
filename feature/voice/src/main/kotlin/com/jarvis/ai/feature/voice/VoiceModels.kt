package com.jarvis.ai.feature.voice

/**
 * Available voice option exposed by Android TextToSpeech.
 */
data class TtsVoiceOption(
    val name: String,
    val localeTag: String,
    val requiresNetwork: Boolean
)

/**
 * Events emitted by the speech recognition engine.
 */
sealed interface SpeechRecognitionEvent {
    data object ReadyForSpeech : SpeechRecognitionEvent
    data object SpeechStarted : SpeechRecognitionEvent
    data class RmsChanged(val normalizedLevel: Float) : SpeechRecognitionEvent
    data class PartialResult(val text: String) : SpeechRecognitionEvent
    data class FinalResult(val text: String) : SpeechRecognitionEvent
    data class Error(val code: Int, val message: String, val isNoMatchOrTimeout: Boolean) : SpeechRecognitionEvent
    data object Stopped : SpeechRecognitionEvent
}

/**
 * Events emitted by the TextToSpeech engine.
 */
sealed interface TtsEvent {
    data class Initialized(val ready: Boolean, val voices: List<TtsVoiceOption>) : TtsEvent
    data object SpeechStarted : TtsEvent
    data object SpeechCompleted : TtsEvent
    data class SpeechError(val message: String) : TtsEvent
}
