package com.jarvis.ai.feature.voice

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.jarvis.ai.core.model.AssistantLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import java.util.Locale
import java.util.UUID

interface TextToSpeechEngine {
    val events: Flow<TtsEvent>
    fun speak(
        text: String,
        language: AssistantLanguage,
        speechRate: Float,
        preferredVoiceName: String? = null
    )
    fun stop()
    fun availableVoices(language: AssistantLanguage? = null): List<TtsVoiceOption>
    fun destroy()
}

class AndroidTextToSpeechEngine(
    context: Context
) : TextToSpeechEngine {

    private val appContext = context.applicationContext
    private val _events = MutableSharedFlow<TtsEvent>(extraBufferCapacity = 32)
    override val events: Flow<TtsEvent> = _events.asSharedFlow()

    @Volatile
    private var isReady = false

    private var pendingSpeech: PendingSpeech? = null
    private var tts: TextToSpeech? = null

    private data class PendingSpeech(
        val text: String,
        val language: AssistantLanguage,
        val speechRate: Float,
        val preferredVoiceName: String?
    )

    init {
        tts = TextToSpeech(appContext) { status ->
            val initialized = status == TextToSpeech.SUCCESS
            isReady = initialized
            if (initialized) {
                configureListener()
            }
            _events.tryEmit(
                TtsEvent.Initialized(
                    ready = initialized,
                    voices = if (initialized) availableVoices() else emptyList()
                )
            )
            if (initialized) {
                pendingSpeech?.let { queued ->
                    pendingSpeech = null
                    speak(
                        text = queued.text,
                        language = queued.language,
                        speechRate = queued.speechRate,
                        preferredVoiceName = queued.preferredVoiceName
                    )
                }
            }
        }
    }

    private fun configureListener() {
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                _events.tryEmit(TtsEvent.SpeechStarted)
            }

            override fun onDone(utteranceId: String?) {
                _events.tryEmit(TtsEvent.SpeechCompleted)
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                _events.tryEmit(TtsEvent.SpeechError("Text-to-speech playback failed."))
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                _events.tryEmit(TtsEvent.SpeechError("Text-to-speech error ($errorCode)."))
            }

            override fun onStop(utteranceId: String?, interrupted: Boolean) {
                _events.tryEmit(TtsEvent.SpeechCompleted)
            }
        })
    }

    override fun speak(
        text: String,
        language: AssistantLanguage,
        speechRate: Float,
        preferredVoiceName: String?
    ) {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return

        val engine = tts ?: return
        if (!isReady) {
            pendingSpeech = PendingSpeech(cleaned, language, speechRate, preferredVoiceName)
            return
        }

        val targetLocale = Locale.forLanguageTag(language.localeTag)
        val langResult = engine.setLanguage(targetLocale)
        if (langResult == TextToSpeech.LANG_MISSING_DATA ||
            langResult == TextToSpeech.LANG_NOT_SUPPORTED
        ) {
            engine.setLanguage(Locale.US)
        }

        if (preferredVoiceName != null) {
            val matchedVoice = engine.voices?.firstOrNull { it.name == preferredVoiceName }
            if (matchedVoice != null) {
                engine.voice = matchedVoice
            }
        }

        engine.setSpeechRate(speechRate.coerceIn(0.6f, 1.6f))
        val utteranceId = UUID.randomUUID().toString()
        engine.speak(cleaned, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
    }

    override fun stop() {
        pendingSpeech = null
        tts?.stop()
        _events.tryEmit(TtsEvent.SpeechCompleted)
    }

    override fun availableVoices(language: AssistantLanguage?): List<TtsVoiceOption> {
        val engine = tts ?: return emptyList()
        if (!isReady) return emptyList()
        val voices = engine.voices ?: return emptyList()
        val targetLangPrefix = language?.localeTag?.substringBefore('-')?.lowercase()

        return voices
            .asSequence()
            .filter { voice ->
                if (targetLangPrefix == null) true
                else {
                    val vLang = voice.locale.language.lowercase()
                    vLang == targetLangPrefix || (language == AssistantLanguage.HINGLISH && vLang in listOf("en", "hi"))
                }
            }
            .sortedWith(compareBy({ it.isNetworkConnectionRequired }, { it.locale.toLanguageTag() }, { it.name }))
            .map { voice ->
                TtsVoiceOption(
                    name = voice.name,
                    localeTag = voice.locale.toLanguageTag(),
                    requiresNetwork = voice.isNetworkConnectionRequired
                )
            }
            .distinctBy { it.name }
            .take(20)
            .toList()
    }

    override fun destroy() {
        pendingSpeech = null
        tts?.stop()
        tts?.shutdown()
        tts = null
        isReady = false
    }
}
