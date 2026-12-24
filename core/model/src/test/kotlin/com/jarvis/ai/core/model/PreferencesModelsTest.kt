package com.jarvis.ai.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class PreferencesModelsTest {

    @Test
    fun `assistant statuses expose all expected HUD labels`() {
        val labels = AssistantStatus.entries.map { it.label }
        assertEquals(
            listOf("Idle", "Listening", "Thinking", "Speaking", "Executing"),
            labels
        )
    }

    @Test
    fun `assistant languages include English, Hindi, and Hinglish`() {
        val languages = AssistantLanguage.entries
        assertEquals(3, languages.size)
        assertEquals("hi-IN", AssistantLanguage.HINDI.localeTag)
    }
}
