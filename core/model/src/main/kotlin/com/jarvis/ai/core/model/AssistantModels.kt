package com.jarvis.ai.core.model

/**
 * Represents the operational lifecycle of the JARVIS assistant HUD.
 */
enum class AssistantStatus(val label: String) {
    IDLE("Idle"),
    LISTENING("Listening"),
    THINKING("Thinking"),
    SPEAKING("Speaking"),
    EXECUTING("Executing")
}

/**
 * Sender role for entries in the real-time conversation panel.
 */
enum class MessageRole {
    USER,
    JARVIS,
    SYSTEM
}

/**
 * A single message or event displayed in the JARVIS conversation stream.
 */
data class ChatMessage(
    val id: String,
    val role: MessageRole,
    val content: String,
    val timestampMillis: Long,
    val tag: String? = null
)

/**
 * Quick-action shortcut displayed on the main HUD.
 *
 * [availableInPhase] indicates whether the shortcut executes a live feature now
 * or opens the roadmap/permission preview for an upcoming phase.
 */
data class QuickActionShortcut(
    val id: String,
    val title: String,
    val subtitle: String,
    val targetPhase: Int,
    val availableNow: Boolean,
    val requiredPermissions: List<String> = emptyList()
)
