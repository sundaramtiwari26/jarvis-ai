package com.jarvis.ai.core.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.jarvis.ai.core.model.AssistantLanguage
import com.jarvis.ai.core.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.jarvisDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "jarvis_preferences"
)

interface UserPreferencesRepository {
    val preferences: Flow<UserPreferences>
    suspend fun setOnboardingCompleted(completed: Boolean)
    suspend fun setPreferredLanguage(language: AssistantLanguage)
    suspend fun setSpeechSpeed(speed: Float)
    suspend fun setWakeWordEnabled(enabled: Boolean)
    suspend fun setHudGridEnabled(enabled: Boolean)
    suspend fun setTtsVoiceName(voiceName: String?)
}

class DataStoreUserPreferencesRepository(
    private val context: Context
) : UserPreferencesRepository {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val PREFERRED_LANGUAGE = stringPreferencesKey("preferred_language")
        val SPEECH_SPEED = floatPreferencesKey("speech_speed")
        val WAKE_WORD_ENABLED = booleanPreferencesKey("wake_word_enabled")
        val HUD_GRID_ENABLED = booleanPreferencesKey("hud_grid_enabled")
        val TTS_VOICE_NAME = stringPreferencesKey("tts_voice_name")
    }

    override val preferences: Flow<UserPreferences> = context.jarvisDataStore.data.map { prefs ->
        val languageName = prefs[Keys.PREFERRED_LANGUAGE]
        val language = AssistantLanguage.entries.firstOrNull { it.name == languageName }
            ?: AssistantLanguage.ENGLISH

        UserPreferences(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            preferredLanguage = language,
            speechSpeed = (prefs[Keys.SPEECH_SPEED] ?: 1.0f).coerceIn(0.6f, 1.6f),
            wakeWordEnabled = prefs[Keys.WAKE_WORD_ENABLED] ?: false,
            hudGridEnabled = prefs[Keys.HUD_GRID_ENABLED] ?: true,
            ttsVoiceName = prefs[Keys.TTS_VOICE_NAME]
        )
    }

    override suspend fun setOnboardingCompleted(completed: Boolean) {
        context.jarvisDataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_COMPLETED] = completed
        }
    }

    override suspend fun setPreferredLanguage(language: AssistantLanguage) {
        context.jarvisDataStore.edit { prefs ->
            prefs[Keys.PREFERRED_LANGUAGE] = language.name
        }
    }

    override suspend fun setSpeechSpeed(speed: Float) {
        context.jarvisDataStore.edit { prefs ->
            prefs[Keys.SPEECH_SPEED] = speed.coerceIn(0.6f, 1.6f)
        }
    }

    override suspend fun setWakeWordEnabled(enabled: Boolean) {
        context.jarvisDataStore.edit { prefs ->
            prefs[Keys.WAKE_WORD_ENABLED] = enabled
        }
    }

    override suspend fun setHudGridEnabled(enabled: Boolean) {
        context.jarvisDataStore.edit { prefs ->
            prefs[Keys.HUD_GRID_ENABLED] = enabled
        }
    }

    override suspend fun setTtsVoiceName(voiceName: String?) {
        context.jarvisDataStore.edit { prefs ->
            if (voiceName == null) {
                prefs.remove(Keys.TTS_VOICE_NAME)
            } else {
                prefs[Keys.TTS_VOICE_NAME] = voiceName
            }
        }
    }
}
