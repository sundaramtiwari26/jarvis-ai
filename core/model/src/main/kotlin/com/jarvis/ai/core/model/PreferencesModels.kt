package com.jarvis.ai.core.model

/**
 * Supported conversation & recognition language modes.
 */
enum class AssistantLanguage(val displayName: String, val localeTag: String) {
    ENGLISH("English", "en-IN"),
    HINDI("Hindi", "hi-IN"),
    HINGLISH("Hinglish (English + Hindi)", "en-IN")
}

/**
 * Persistent user preferences stored locally via Jetpack DataStore.
 */
data class UserPreferences(
    val onboardingCompleted: Boolean = false,
    val preferredLanguage: AssistantLanguage = AssistantLanguage.ENGLISH,
    val speechSpeed: Float = 1.0f,
    val wakeWordEnabled: Boolean = false,
    val hudGridEnabled: Boolean = true,
    val ttsVoiceName: String? = null
)
