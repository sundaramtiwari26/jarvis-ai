package com.jarvis.ai.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.jarvis.ai.core.data.permissions.PermissionInspector
import com.jarvis.ai.core.data.preferences.UserPreferencesRepository
import com.jarvis.ai.core.model.AssistantLanguage
import com.jarvis.ai.core.model.PermissionState
import com.jarvis.ai.core.model.UserPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val preferences: UserPreferences = UserPreferences(),
    val permissions: List<PermissionState> = emptyList()
)

class SettingsViewModel(
    private val preferencesRepository: UserPreferencesRepository,
    private val permissionInspector: PermissionInspector
) : ViewModel() {

    private val permissionsFlow = MutableStateFlow(permissionInspector.inspectAll())

    val uiState: StateFlow<SettingsUiState> = combine(
        preferencesRepository.preferences,
        permissionsFlow
    ) { prefs, perms ->
        SettingsUiState(
            preferences = prefs,
            permissions = perms
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState(permissions = permissionsFlow.value)
    )

    fun refreshPermissions() {
        permissionsFlow.value = permissionInspector.inspectAll()
    }

    fun selectLanguage(language: AssistantLanguage) {
        viewModelScope.launch {
            preferencesRepository.setPreferredLanguage(language)
        }
    }

    fun setSpeechSpeed(speed: Float) {
        viewModelScope.launch {
            preferencesRepository.setSpeechSpeed(speed)
        }
    }

    fun setHudGridEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setHudGridEnabled(enabled)
        }
    }

    fun resetOnboarding(onReset: () -> Unit) {
        viewModelScope.launch {
            preferencesRepository.setOnboardingCompleted(false)
            onReset()
        }
    }

    companion object {
        fun factory(
            preferencesRepository: UserPreferencesRepository,
            permissionInspector: PermissionInspector
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return SettingsViewModel(preferencesRepository, permissionInspector) as T
            }
        }
    }
}
