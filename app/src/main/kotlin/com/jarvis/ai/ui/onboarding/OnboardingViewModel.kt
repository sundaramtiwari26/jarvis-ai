package com.jarvis.ai.ui.onboarding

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

data class OnboardingUiState(
    val currentStep: Int = 0,
    val preferences: UserPreferences = UserPreferences(),
    val permissions: List<PermissionState> = emptyList()
) {
    val totalSteps: Int get() = 3
}

class OnboardingViewModel(
    private val preferencesRepository: UserPreferencesRepository,
    private val permissionInspector: PermissionInspector
) : ViewModel() {

    private val currentStep = MutableStateFlow(0)
    private val permissionsState = MutableStateFlow(permissionInspector.inspectAll())

    val uiState: StateFlow<OnboardingUiState> = combine(
        currentStep,
        preferencesRepository.preferences,
        permissionsState
    ) { step, prefs, perms ->
        OnboardingUiState(
            currentStep = step,
            preferences = prefs,
            permissions = perms
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = OnboardingUiState(permissions = permissionsState.value)
    )

    fun nextStep() {
        currentStep.value = (currentStep.value + 1).coerceAtMost(2)
    }

    fun previousStep() {
        currentStep.value = (currentStep.value - 1).coerceAtLeast(0)
    }

    fun selectLanguage(language: AssistantLanguage) {
        viewModelScope.launch {
            preferencesRepository.setPreferredLanguage(language)
        }
    }

    fun setHudGridEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setHudGridEnabled(enabled)
        }
    }

    fun refreshPermissions() {
        permissionsState.value = permissionInspector.inspectAll()
    }

    fun completeOnboarding(onDone: () -> Unit) {
        viewModelScope.launch {
            preferencesRepository.setOnboardingCompleted(true)
            onDone()
        }
    }

    companion object {
        fun factory(
            preferencesRepository: UserPreferencesRepository,
            permissionInspector: PermissionInspector
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return OnboardingViewModel(preferencesRepository, permissionInspector) as T
            }
        }
    }
}
