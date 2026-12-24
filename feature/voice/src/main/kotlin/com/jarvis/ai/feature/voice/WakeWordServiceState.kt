package com.jarvis.ai.feature.voice

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Shared state bus between [JarvisVoiceForegroundService] and the HUD/Settings UI.
 */
object WakeWordServiceBus {
    private val _isRunning = MutableStateFlow(false)
    val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _wakeCommands = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val wakeCommands: SharedFlow<String> = _wakeCommands.asSharedFlow()

    internal fun setRunning(running: Boolean, message: String? = null) {
        _isRunning.value = running
        _statusMessage.value = message
    }

    internal fun emitWakeCommand(command: String) {
        _wakeCommands.tryEmit(command)
    }
}
