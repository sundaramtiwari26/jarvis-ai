package com.jarvis.ai.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.jarvis.ai.core.designsystem.component.JarvisHudBackground
import com.jarvis.ai.core.designsystem.theme.JarvisColors
import com.jarvis.ai.di.AppContainer
import com.jarvis.ai.ui.hud.HudScreen
import com.jarvis.ai.ui.hud.HudViewModel
import com.jarvis.ai.ui.onboarding.OnboardingScreen
import com.jarvis.ai.ui.onboarding.OnboardingViewModel
import com.jarvis.ai.ui.settings.SettingsScreen
import com.jarvis.ai.ui.settings.SettingsViewModel
import kotlinx.coroutines.flow.map

object JarvisRoutes {
    const val ONBOARDING = "onboarding"
    const val HUD = "hud"
    const val SETTINGS = "settings"
}

@Composable
fun JarvisNavHost(container: AppContainer) {
    val onboardingCompletedState by container.userPreferencesRepository.preferences
        .map { it.onboardingCompleted as Boolean? }
        .collectAsStateWithLifecycle(initialValue = null)

    val completed = onboardingCompletedState
    if (completed == null) {
        JarvisHudBackground {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = JarvisColors.CyanGlow)
            }
        }
        return
    }

    val navController = rememberNavController()
    val startDestination = if (completed) JarvisRoutes.HUD else JarvisRoutes.ONBOARDING

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(JarvisRoutes.ONBOARDING) {
            val viewModel: OnboardingViewModel = viewModel(
                factory = OnboardingViewModel.factory(
                    preferencesRepository = container.userPreferencesRepository,
                    permissionInspector = container.permissionInspector
                )
            )
            OnboardingScreen(
                viewModel = viewModel,
                onFinished = {
                    navController.navigate(JarvisRoutes.HUD) {
                        popUpTo(JarvisRoutes.ONBOARDING) { inclusive = true }
                    }
                }
            )
        }

        composable(JarvisRoutes.HUD) {
            val viewModel: HudViewModel = viewModel(
                factory = HudViewModel.factory(
                    preferencesRepository = container.userPreferencesRepository,
                    permissionInspector = container.permissionInspector,
                    speechRecognitionEngine = container.speechRecognitionEngine,
                    textToSpeechEngine = container.textToSpeechEngine,
                    wakeWordServiceController = container.wakeWordServiceController
                )
            )
            HudScreen(
                viewModel = viewModel,
                onOpenSettings = {
                    navController.navigate(JarvisRoutes.SETTINGS)
                }
            )
        }

        composable(JarvisRoutes.SETTINGS) {
            val viewModel: SettingsViewModel = viewModel(
                factory = SettingsViewModel.factory(
                    preferencesRepository = container.userPreferencesRepository,
                    permissionInspector = container.permissionInspector,
                    speechRecognitionEngine = container.speechRecognitionEngine,
                    textToSpeechEngine = container.textToSpeechEngine,
                    wakeWordServiceController = container.wakeWordServiceController
                )
            )
            SettingsScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onRerunOnboarding = {
                    navController.navigate(JarvisRoutes.ONBOARDING) {
                        popUpTo(JarvisRoutes.HUD) { inclusive = true }
                    }
                }
            )
        }
    }
}
