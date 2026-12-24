package com.jarvis.ai.feature.voice

/**
 * Result of matching a spoken transcript against supported JARVIS wake phrases.
 */
data class WakeWordMatchResult(
    val detected: Boolean,
    val trailingCommand: String
)

/**
 * Matches English, Hindi, and Hinglish wake phrases and extracts any inline command.
 */
object WakeWordMatcher {

    private val wakePrefixes = listOf(
        "hey jarvis",
        "ok jarvis",
        "okay jarvis",
        "hello jarvis",
        "hi jarvis",
        "namaste jarvis",
        "suno jarvis",
        "jarvis",
        "हे जार्विस",
        "नमस्ते जार्विस",
        "सुनो जार्विस",
        "जार्विस"
    )

    fun match(transcript: String): WakeWordMatchResult {
        val normalized = transcript
            .trim()
            .replace(Regex("[,!?.;:]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

        if (normalized.isEmpty()) {
            return WakeWordMatchResult(detected = false, trailingCommand = "")
        }

        val lower = normalized.lowercase()
        for (prefix in wakePrefixes) {
            if (lower == prefix) {
                return WakeWordMatchResult(detected = true, trailingCommand = "")
            }
            if (lower.startsWith("$prefix ")) {
                val remainder = normalized.substring(prefix.length).trim()
                return WakeWordMatchResult(detected = true, trailingCommand = remainder)
            }
        }

        return WakeWordMatchResult(detected = false, trailingCommand = normalized)
    }
}
