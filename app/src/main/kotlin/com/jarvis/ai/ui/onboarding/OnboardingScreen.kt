package com.jarvis.ai.ui.onboarding

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jarvis.ai.core.designsystem.component.JarvisArcVisualizer
import com.jarvis.ai.core.designsystem.component.JarvisHudBackground
import com.jarvis.ai.core.designsystem.component.JarvisHudCard
import com.jarvis.ai.core.designsystem.theme.JarvisColors
import com.jarvis.ai.core.model.AssistantLanguage
import com.jarvis.ai.core.model.AssistantStatus
import com.jarvis.ai.core.model.PermissionState

@Composable
fun OnboardingScreen(
    viewModel: OnboardingViewModel,
    onFinished: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshPermissions()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    JarvisHudBackground(showGrid = state.preferences.hudGridEnabled) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "SETUP // STEP ${state.currentStep + 1} OF ${state.totalSteps}",
                    style = MaterialTheme.typography.labelMedium
                )
                if (state.currentStep < 2) {
                    TextButton(onClick = { viewModel.completeOnboarding(onFinished) }) {
                        Text("Skip to HUD", color = JarvisColors.TextSecondary)
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { (state.currentStep + 1).toFloat() / state.totalSteps.toFloat() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp),
                color = JarvisColors.CyanGlow,
                trackColor = JarvisColors.NavyElevated
            )

            Spacer(modifier = Modifier.height(20.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                when (state.currentStep) {
                    0 -> WelcomeStep()
                    1 -> LanguageAndHudStep(
                        selectedLanguage = state.preferences.preferredLanguage,
                        hudGridEnabled = state.preferences.hudGridEnabled,
                        onSelectLanguage = viewModel::selectLanguage,
                        onToggleGrid = viewModel::setHudGridEnabled
                    )
                    else -> PermissionWizardStep(
                        permissions = state.permissions,
                        onRequestPermission = { permission ->
                            permissionLauncher.launch(permission)
                        },
                        onOpenAppSettings = {
                            val intent = Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.fromParts("package", context.packageName, null)
                            )
                            context.startActivity(intent)
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (state.currentStep > 0) {
                    OutlinedButton(
                        onClick = viewModel::previousStep,
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, JarvisColors.HudBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = JarvisColors.TextPrimary
                        )
                    ) {
                        Text("Back")
                    }
                }

                Button(
                    onClick = {
                        if (state.currentStep < 2) {
                            viewModel.nextStep()
                        } else {
                            viewModel.completeOnboarding(onFinished)
                        }
                    },
                    modifier = Modifier.weight(1.4f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = JarvisColors.CyanGlow,
                        contentColor = JarvisColors.VoidBlack
                    )
                ) {
                    Text(
                        text = if (state.currentStep < 2) "Continue" else "Enter JARVIS HUD",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun WelcomeStep() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth()
    ) {
        JarvisArcVisualizer(
            status = AssistantStatus.IDLE,
            onMicClick = {},
            size = 176.dp
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "JARVIS AI",
            style = MaterialTheme.typography.displaySmall
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Your Personal AI Assistant",
            color = JarvisColors.CyanGlow,
            fontSize = 14.sp,
            fontFamily = FontFamily.Monospace
        )
    }

    JarvisHudCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.Shield,
                contentDescription = null,
                tint = JarvisColors.CyanGlow,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "Privacy & Security Pledge",
                style = MaterialTheme.typography.titleMedium
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        PledgeBullet("Permissions are strictly optional and requested only with clear explanations.")
        PledgeBullet("Sensitive phone actions (calls, messages) always ask for your confirmation.")
        PledgeBullet("No hidden microphone recording, no stealth background access, no hardcoded keys.")
        PledgeBullet("Phase 1 establishes the core architecture, futuristic HUD, preferences, and permission wizard.")
    }
}

@Composable
private fun PledgeBullet(text: String) {
    Row(
        modifier = Modifier.padding(vertical = 4.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = Icons.Rounded.Lock,
            contentDescription = null,
            tint = JarvisColors.ElectricBlue,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(14.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = JarvisColors.TextSecondary
        )
    }
}

@Composable
private fun LanguageAndHudStep(
    selectedLanguage: AssistantLanguage,
    hudGridEnabled: Boolean,
    onSelectLanguage: (AssistantLanguage) -> Unit,
    onToggleGrid: (Boolean) -> Unit
) {
    JarvisHudCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.Language,
                contentDescription = null,
                tint = JarvisColors.CyanGlow
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "Preferred Language",
                style = MaterialTheme.typography.titleMedium
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Saved locally in DataStore for voice recognition and AI responses across upcoming phases.",
            style = MaterialTheme.typography.bodyMedium,
            color = JarvisColors.TextSecondary
        )
        Spacer(modifier = Modifier.height(12.dp))

        AssistantLanguage.entries.forEach { language ->
            val selected = language == selectedLanguage
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clickable { onSelectLanguage(language) },
                shape = RoundedCornerShape(12.dp),
                color = if (selected) JarvisColors.NavyElevated else JarvisColors.DeepNavy,
                border = BorderStroke(
                    1.dp,
                    if (selected) JarvisColors.CyanGlow else JarvisColors.HudBorder
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = selected,
                        onClick = { onSelectLanguage(language) },
                        colors = RadioButtonDefaults.colors(
                            selectedColor = JarvisColors.CyanGlow,
                            unselectedColor = JarvisColors.TextMuted
                        )
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = language.displayName,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Locale: ${language.localeTag}",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
        }
    }

    JarvisHudCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Tactical HUD Grid",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "Render subtle coordinate lines behind the JARVIS interface.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = JarvisColors.TextSecondary
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Switch(
                checked = hudGridEnabled,
                onCheckedChange = onToggleGrid,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = JarvisColors.VoidBlack,
                    checkedTrackColor = JarvisColors.CyanGlow
                )
            )
        }
    }
}

@Composable
private fun PermissionWizardStep(
    permissions: List<PermissionState>,
    onRequestPermission: (String) -> Unit,
    onOpenAppSettings: () -> Unit
) {
    JarvisHudCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.Security,
                contentDescription = null,
                tint = JarvisColors.CyanGlow
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "Permission Setup Wizard",
                style = MaterialTheme.typography.titleMedium
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Grant only what you are comfortable with now. You can skip any permission and grant or revoke it anytime in Settings.",
            style = MaterialTheme.typography.bodyMedium,
            color = JarvisColors.TextSecondary
        )
    }

    permissions.forEach { state ->
        PermissionWizardCard(
            state = state,
            onRequest = { onRequestPermission(state.spec.permission) }
        )
    }

    OutlinedButton(
        onClick = onOpenAppSettings,
        modifier = Modifier.fillMaxWidth(),
        border = BorderStroke(1.dp, JarvisColors.HudBorder),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = JarvisColors.CyanSoft)
    ) {
        Text("Open Android App Permission Settings")
    }
}

@Composable
private fun PermissionWizardCard(
    state: PermissionState,
    onRequest: () -> Unit
) {
    JarvisHudCard(
        borderColor = if (state.isGranted) JarvisColors.EmeraldReady else JarvisColors.HudBorder
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = state.spec.title,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "ACTIVATES IN PHASE ${state.spec.introducedInPhase}",
                    style = MaterialTheme.typography.labelSmall,
                    color = JarvisColors.CyanGlow
                )
            }
            if (state.isGranted) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = JarvisColors.EmeraldReady,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "GRANTED",
                        color = JarvisColors.EmeraldReady,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                Button(
                    onClick = onRequest,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = JarvisColors.ElectricBlue,
                        contentColor = JarvisColors.TextPrimary
                    )
                ) {
                    Text("Grant")
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = state.spec.rationale,
            style = MaterialTheme.typography.bodyMedium,
            color = JarvisColors.TextSecondary
        )
    }
}
