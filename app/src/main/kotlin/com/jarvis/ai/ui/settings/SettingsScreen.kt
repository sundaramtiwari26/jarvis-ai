package com.jarvis.ai.ui.settings

import android.Manifest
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import com.jarvis.ai.core.designsystem.component.JarvisHudBackground
import com.jarvis.ai.core.designsystem.component.JarvisHudCard
import com.jarvis.ai.core.designsystem.theme.JarvisColors
import com.jarvis.ai.core.model.AssistantLanguage
import com.jarvis.ai.core.model.PermissionState

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
    onRerunOnboarding: () -> Unit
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

    fun openAndroidPermissionSettings() {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null)
        )
        context.startActivity(intent)
    }

    JarvisHudBackground(showGrid = state.preferences.hudGridEnabled) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back to HUD",
                        tint = JarvisColors.CyanGlow
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Column {
                    Text(
                        text = "SETTINGS & PERMISSIONS",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = "VOICE ENGINE // SECURITY DASHBOARD",
                        style = MaterialTheme.typography.labelSmall,
                        color = JarvisColors.CyanGlow
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Language Preferences
                JarvisHudCard {
                    Text(
                        text = "PREFERRED LANGUAGE",
                        style = MaterialTheme.typography.labelMedium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    AssistantLanguage.entries.forEach { language ->
                        val selected = language == state.preferences.preferredLanguage
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .clickable { viewModel.selectLanguage(language) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) JarvisColors.NavyElevated else JarvisColors.DeepNavy,
                            border = BorderStroke(
                                1.dp,
                                if (selected) JarvisColors.CyanGlow else JarvisColors.HudBorder
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = selected,
                                    onClick = { viewModel.selectLanguage(language) },
                                    colors = RadioButtonDefaults.colors(
                                        selectedColor = JarvisColors.CyanGlow,
                                        unselectedColor = JarvisColors.TextMuted
                                    )
                                )
                                Text(
                                    text = language.displayName,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }

                // Voice Configuration & Wake Word Foreground Service
                JarvisHudCard {
                    Text(
                        text = "VOICE & WAKE-WORD CONFIGURATION",
                        style = MaterialTheme.typography.labelMedium
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "TTS Speech Speed",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = "${"%.1f".format(state.preferences.speechSpeed)}x",
                            color = JarvisColors.CyanGlow,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    Slider(
                        value = state.preferences.speechSpeed,
                        onValueChange = viewModel::setSpeechSpeed,
                        valueRange = 0.6f..1.6f,
                        colors = SliderDefaults.colors(
                            thumbColor = JarvisColors.CyanGlow,
                            activeTrackColor = JarvisColors.CyanGlow,
                            inactiveTrackColor = JarvisColors.NavyElevated
                        )
                    )

                    Button(
                        onClick = viewModel::testVoice,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = JarvisColors.ElectricBlue,
                            contentColor = JarvisColors.TextPrimary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Test JARVIS Voice")
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Hands-Free \"Hey Jarvis\"",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Runs an explicit Android foreground microphone service with a visible ongoing notification.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = JarvisColors.TextSecondary
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(
                            checked = state.isWakeWordRunning,
                            onCheckedChange = {
                                viewModel.toggleWakeWord {
                                    permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = JarvisColors.VoidBlack,
                                checkedTrackColor = JarvisColors.EmeraldReady
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Tactical HUD Coordinate Grid",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Switch(
                            checked = state.preferences.hudGridEnabled,
                            onCheckedChange = viewModel::setHudGridEnabled,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = JarvisColors.VoidBlack,
                                checkedTrackColor = JarvisColors.CyanGlow
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Speech Service: ${state.speechDiagnostics}",
                        style = MaterialTheme.typography.labelSmall,
                        color = JarvisColors.TextMuted
                    )
                }

                // Assistant Voice Picker
                if (state.availableVoices.isNotEmpty()) {
                    JarvisHudCard {
                        Text(
                            text = "ASSISTANT TTS VOICE",
                            style = MaterialTheme.typography.labelMedium
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        VoiceChoiceRow(
                            label = "System Default Voice",
                            sublabel = "Automatic locale voice",
                            selected = state.preferences.ttsVoiceName == null,
                            onClick = { viewModel.selectTtsVoice(null) }
                        )
                        state.availableVoices.take(6).forEach { voice ->
                            VoiceChoiceRow(
                                label = voice.name.substringAfterLast('#').take(32),
                                sublabel = "${voice.localeTag} · ${if (voice.requiresNetwork) "Network" else "Offline"}",
                                selected = state.preferences.ttsVoiceName == voice.name,
                                onClick = { viewModel.selectTtsVoice(voice.name) }
                            )
                        }
                    }
                }

                // Permission Dashboard
                JarvisHudCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Security,
                            contentDescription = null,
                            tint = JarvisColors.CyanGlow,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "ANDROID PERMISSION DASHBOARD",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Android allows granting permissions here and revoking them anytime in System App Settings.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = JarvisColors.TextSecondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    state.permissions.forEach { perm ->
                        PermissionDashboardRow(
                            state = perm,
                            onGrant = { permissionLauncher.launch(perm.spec.permission) },
                            onManageInSystem = ::openAndroidPermissionSettings
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }

                OutlinedButton(
                    onClick = { viewModel.resetOnboarding(onRerunOnboarding) },
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, JarvisColors.HudBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = JarvisColors.CyanSoft)
                ) {
                    Text("Launch Onboarding & Permission Wizard")
                }
            }
        }
    }
}

@Composable
private fun VoiceChoiceRow(
    label: String,
    sublabel: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) JarvisColors.NavyElevated else JarvisColors.DeepNavy,
        border = BorderStroke(
            1.dp,
            if (selected) JarvisColors.CyanGlow else JarvisColors.HudBorder
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(
                selected = selected,
                onClick = onClick,
                colors = RadioButtonDefaults.colors(
                    selectedColor = JarvisColors.CyanGlow,
                    unselectedColor = JarvisColors.TextMuted
                )
            )
            Column {
                Text(label, style = MaterialTheme.typography.bodyMedium)
                Text(sublabel, style = MaterialTheme.typography.labelSmall, color = JarvisColors.TextMuted)
            }
        }
    }
}

@Composable
private fun PermissionDashboardRow(
    state: PermissionState,
    onGrant: () -> Unit,
    onManageInSystem: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = JarvisColors.DeepNavy,
        border = BorderStroke(
            1.dp,
            if (state.isGranted) JarvisColors.EmeraldReady.copy(alpha = 0.45f)
            else JarvisColors.HudBorder
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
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
                        text = "PHASE ${state.spec.introducedInPhase} · ${state.spec.permission.substringAfterLast('.')}",
                        style = MaterialTheme.typography.labelSmall,
                        color = JarvisColors.TextMuted
                    )
                }

                if (state.isGranted) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = JarvisColors.EmeraldReady,
                            modifier = Modifier.size(16.dp)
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
                    Text(
                        text = "NOT GRANTED",
                        color = JarvisColors.AmberExecute,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = state.spec.rationale,
                style = MaterialTheme.typography.bodyMedium,
                color = JarvisColors.TextSecondary
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!state.isGranted) {
                    Button(
                        onClick = onGrant,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = JarvisColors.ElectricBlue,
                            contentColor = JarvisColors.TextPrimary
                        )
                    ) {
                        Text("Grant")
                    }
                }
                OutlinedButton(
                    onClick = onManageInSystem,
                    border = BorderStroke(1.dp, JarvisColors.HudBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = JarvisColors.TextSecondary)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (state.isGranted) "Revoke in System" else "App Settings")
                }
            }
        }
    }
}
