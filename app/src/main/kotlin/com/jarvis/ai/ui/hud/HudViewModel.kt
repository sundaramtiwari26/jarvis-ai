package com.jarvis.ai.ui.hud

import android.Manifest
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.jarvis.ai.core.data.permissions.PermissionInspector
import com.jarvis.ai.core.data.preferences.UserPreferencesRepository
import com.jarvis.ai.core.model.AssistantStatus
import com.jarvis.ai.core.model.ChatMessage
import com.jarvis.ai.core.model.MessageRole
import com.jarvis.ai.core.model.PermissionState
import com.jarvis.ai.core.model.QuickActionShortcut
import com.jarvis.ai.core.model.UserPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.util.UUID

data class HudUiState(
    val status: AssistantStatus = AssistantStatus.IDLE,
    val preferences: UserPreferences = UserPreferences(),
    val messages: List<ChatMessage> = emptyList(),
    val permissions: List<PermissionState> = emptyList(),
    val shortcuts: List<QuickActionShortcut> = defaultShortcuts,
    val selectedUpcomingShortcut: QuickActionShortcut? = null
) {
    val grantedPermissionsCount: Int get() = permissions.count { it.isGranted }
    val totalPermissionsCount: Int get() = permissions.size
}

private val defaultShortcuts = listOf(
    QuickActionShortcut(
        id = "permissions",
        title = "Permissions",
        subtitle = "Inspect & manage Android permissions",
        targetPhase = 1,
        availableNow = true
    ),
    QuickActionShortcut(
        id = "voice",
        title = "Voice Engine",
        subtitle = "SpeechRecognizer & TextToSpeech (EN/HI/Hinglish)",
        targetPhase = 2,
        availableNow = false,
        requiredPermissions = listOf(Manifest.permission.RECORD_AUDIO)
    ),
    QuickActionShortcut(
        id = "call",
        title = "Call Contact",
        subtitle = "Contact lookup with explicit confirmation before dialing",
        targetPhase = 4,
        availableNow = false,
        requiredPermissions = listOf(
            Manifest.permission.READ_CONTACTS,
            Manifest.permission.CALL_PHONE
        )
    ),
    QuickActionShortcut(
        id = "search",
        title = "Web & YouTube",
        subtitle = "Google search & YouTube query intents",
        targetPhase = 5,
        availableNow = false
    ),
    QuickActionShortcut(
        id = "learning",
        title = "Learning Mode",
        subtitle = "Interactive Python, DSA, AI & Math tutor",
        targetPhase = 8,
        availableNow = false
    ),
    QuickActionShortcut(
        id = "creator",
        title = "Creator Lab",
        subtitle = "App architecture, scripts & experiment blueprints",
        targetPhase = 8,
        availableNow = false
    )
)

class HudViewModel(
    preferencesRepository: UserPreferencesRepository,
    private val permissionInspector: PermissionInspector,
    private val clock: () -> Long = { System.currentTimeMillis() }
) : ViewModel() {

    private val statusFlow = MutableStateFlow(AssistantStatus.IDLE)
    private val permissionsFlow = MutableStateFlow(permissionInspector.inspectAll())
    private val selectedShortcutFlow = MutableStateFlow<QuickActionShortcut?>(null)
    private val messagesFlow = MutableStateFlow(
        listOf(
            ChatMessage(
                id = "welcome-1",
                role = MessageRole.JARVIS,
                content = "Systems online. Phase 1 HUD, DataStore preferences, and Android permission diagnostics are active.",
                timestampMillis = clock(),
                tag = "PHASE 1"
            ),
            ChatMessage(
                id = "welcome-2",
                role = MessageRole.SYSTEM,
                content = "Type 'status' or 'permissions' below, tap the mic to verify audio readiness, or use Visualizer Test chips to inspect HUD states.",
                timestampMillis = clock(),
                tag = "INFO"
            )
        )
    )

    val uiState: StateFlow<HudUiState> = combine(
        statusFlow,
        preferencesRepository.preferences,
        messagesFlow,
        permissionsFlow,
        selectedShortcutFlow
    ) { status, prefs, messages, permissions, selectedShortcut ->
        HudUiState(
            status = status,
            preferences = prefs,
            messages = messages,
            permissions = permissions,
            selectedUpcomingShortcut = selectedShortcut
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HudUiState(
            permissions = permissionsFlow.value,
            messages = messagesFlow.value
        )
    )

    fun refreshPermissions() {
        permissionsFlow.value = permissionInspector.inspectAll()
    }

    fun previewHudStatus(status: AssistantStatus) {
        statusFlow.value = status
    }

    fun emergencyStop() {
        statusFlow.value = AssistantStatus.IDLE
        selectedShortcutFlow.value = null
        appendMessage(
            role = MessageRole.SYSTEM,
            content = "Emergency stop activated. All HUD activity halted and status reset to Idle.",
            tag = "EMERGENCY STOP"
        )
    }

    fun onMicrophoneButtonTapped(onRequestRecordAudio: () -> Unit) {
        refreshPermissions()
        val micGranted = permissionInspector.isGranted(Manifest.permission.RECORD_AUDIO)
        if (!micGranted) {
            appendMessage(
                role = MessageRole.SYSTEM,
                content = "Microphone permission is not granted yet. Requesting RECORD_AUDIO from Android so Phase 2 voice capture will be ready.",
                tag = "PERMISSION"
            )
            onRequestRecordAudio()
        } else {
            appendMessage(
                role = MessageRole.JARVIS,
                content = "Microphone permission is granted and verified. Live SpeechRecognizer + TextToSpeech pipeline will be connected in Phase 2.",
                tag = "AUDIO READY"
            )
        }
    }

    fun onRecordAudioPermissionResult(granted: Boolean) {
        refreshPermissions()
        appendMessage(
            role = MessageRole.SYSTEM,
            content = if (granted) {
                "RECORD_AUDIO granted. Audio subsystem ready for Phase 2 voice recognition."
            } else {
                "RECORD_AUDIO denied. You can continue using text input or grant microphone access later in Settings."
            },
            tag = "PERMISSION"
        )
    }

    fun submitTextInput(rawInput: String) {
        val text = rawInput.trim()
        if (text.isEmpty()) return

        appendMessage(role = MessageRole.USER, content = text)

        val lower = text.lowercase()
        val currentPrefs = uiState.value.preferences
        val perms = permissionInspector.inspectAll()
        permissionsFlow.value = perms

        val reply = when {
            lower == "status" || lower.contains("status") -> {
                val granted = perms.count { it.isGranted }
                "Phase 1 Diagnostics: HUD is ${statusFlow.value.label}, preferred language is ${currentPrefs.preferredLanguage.displayName}, speech speed is ${"%.1f".format(currentPrefs.speechSpeed)}x, and $granted/${perms.size} optional permissions are granted."
            }
            lower.contains("permission") -> {
                val summary = perms.joinToString("\n") {
                    "- ${it.spec.title}: ${if (it.isGranted) "Granted" else "Not Granted"} (Phase ${it.spec.introducedInPhase})"
                }
                "Current Android permission status:\n$summary"
            }
            lower == "help" || lower.contains("help") -> {
                "Phase 1 commands available locally: 'status', 'permissions', 'help'. Live voice (Phase 2), AI Brain (Phase 3), and Android action tools (Phases 4-7) will unlock in upcoming phases."
            }
            else -> {
                "Command logged locally (\"$text\"). In Phase 1, no external AI provider is connected yet; Phase 3 will route commands through the modular AI Brain & validated tool registry."
            }
        }

        appendMessage(
            role = MessageRole.JARVIS,
            content = reply,
            tag = "LOCAL DIAGNOSTIC"
        )
    }

    fun openShortcutDetails(shortcut: QuickActionShortcut) {
        refreshPermissions()
        selectedShortcutFlow.value = shortcut
    }

    fun dismissShortcutDetails() {
        selectedShortcutFlow.value = null
    }

    fun clearLog() {
        messagesFlow.value = listOf(
            ChatMessage(
                id = UUID.randomUUID().toString(),
                role = MessageRole.SYSTEM,
                content = "Conversation log cleared.",
                timestampMillis = clock(),
                tag = "SYSTEM"
            )
        )
    }

    private fun appendMessage(role: MessageRole, content: String, tag: String? = null) {
        messagesFlow.update { current ->
            current + ChatMessage(
                id = UUID.randomUUID().toString(),
                role = role,
                content = content,
                timestampMillis = clock(),
                tag = tag
            )
        }
    }

    companion object {
        fun factory(
            preferencesRepository: UserPreferencesRepository,
            permissionInspector: PermissionInspector
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return HudViewModel(preferencesRepository, permissionInspector) as T
            }
        }
    }
}
