package com.jarvis.ai.core.model

/**
 * Describes an Android runtime permission used by JARVIS AI,
 * why it is needed, and which phase activates it.
 */
data class PermissionSpec(
    val permission: String,
    val title: String,
    val rationale: String,
    val introducedInPhase: Int,
    val isCoreVoice: Boolean = false
)

/**
 * Live state of a permission inspected on the user's device.
 */
data class PermissionState(
    val spec: PermissionSpec,
    val isGranted: Boolean
)
