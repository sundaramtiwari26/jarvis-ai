package com.jarvis.ai.feature.voice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WakeWordMatcherTest {

    @Test
    fun `matches hey jarvis with trailing command`() {
        val result = WakeWordMatcher.match("Hey Jarvis, what is the time?")
        assertTrue(result.detected)
        assertEquals("what is the time", result.trailingCommand)
    }

    @Test
    fun `matches bare wake word without trailing command`() {
        val result = WakeWordMatcher.match("Namaste Jarvis!")
        assertTrue(result.detected)
        assertEquals("", result.trailingCommand)
    }

    @Test
    fun `does not trigger when wake phrase absent`() {
        val result = WakeWordMatcher.match("Search Python tutorials")
        assertFalse(result.detected)
        assertEquals("Search Python tutorials", result.trailingCommand)
    }
}
