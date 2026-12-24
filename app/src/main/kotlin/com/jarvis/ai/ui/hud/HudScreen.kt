package com.jarvis.ai.ui.hud

import android.Manifest
import android.app.Activity
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jarvis.ai.core.designsystem.component.AssistantStatusBadge
import com.jarvis.ai.core.designsystem.component.JarvisArcVisualizer
import com.jarvis.ai.core.designsystem.component.JarvisHudBackground
import com.jarvis.ai.core.designsystem.component.JarvisHudCard
import com.jarvis.ai.core.designsystem.theme.JarvisColors
import com.jarvis.ai.core.model.AssistantStatus
import com.jarvis.ai.core.model.ChatMessage
import com.jarvis.ai.core.model.MessageRole
import com.jarvis.ai.core.model.QuickActionShortcut
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HudScreen(
    viewModel: HudViewModel,
    onOpenSettings: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var inputText by rememberSaveable { mutableStateOf("") }
    val listState = rememberLazyListState()
    val lifecycleOwner = LocalLifecycleOwner.current

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.onRecordAudioPermissionResult(granted)
    }

    val systemVoiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            viewModel.onSystemVoicePromptResult(matches?.firstOrNull())
        }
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

    LaunchedEffect(state.messages.size) {
        if (state.messages.isNotEmpty()) {
            listState.animateScrollToItem(state.messages.lastIndex)
        }
    }

    JarvisHudBackground(showGrid = state.preferences.hudGridEnabled) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            // Top HUD Header
            HudTopHeader(
                status = state.status,
                grantedCount = state.grantedPermissionsCount,
                totalCount = state.totalPermissionsCount,
                onEmergencyStop = viewModel::emergencyStop,
                onOpenSettings = onOpenSettings
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Central Arc Reactor Visualizer & Live Voice Activity
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                JarvisArcVisualizer(
                    status = state.status,
                    voiceLevel = state.voiceLevel,
                    onMicClick = {
                        viewModel.onMicrophoneButtonTapped {
                            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    size = 196.dp
                )

                Spacer(modifier = Modifier.height(6.dp))

                val voiceHint = when {
                    state.status == AssistantStatus.LISTENING && state.liveTranscript.isNotEmpty() ->
                        "\"${state.liveTranscript}\""
                    state.status == AssistantStatus.LISTENING ->
                        "Listening (${state.preferences.preferredLanguage.displayName})... tap mic to finish"
                    state.status == AssistantStatus.SPEAKING ->
                        "Speaking... tap mic to interrupt or STOP to silence"
                    state.isWakeWordRunning ->
                        "Hands-free active: say \"Hey Jarvis\" · Lang: ${state.preferences.preferredLanguage.name}"
                    !state.isSpeechRecognizerAvailable ->
                        "Device SpeechRecognizer unavailable · Text mode active"
                    else ->
                        "Tap mic to speak (${state.preferences.preferredLanguage.name} · ${"%.1f".format(state.preferences.speechSpeed)}x)"
                }

                Text(
                    text = voiceHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (state.status == AssistantStatus.LISTENING) JarvisColors.CyanGlow else JarvisColors.TextSecondary,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Phase 2 Real Voice Controls: Voice Output, Hands-Free Wake Word & System Voice Prompt
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = state.voiceReplyEnabled,
                        onClick = viewModel::toggleVoiceReply,
                        leadingIcon = {
                            Icon(
                                imageVector = if (state.voiceReplyEnabled) {
                                    Icons.AutoMirrored.Rounded.VolumeUp
                                } else {
                                    Icons.AutoMirrored.Rounded.VolumeOff
                                },
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text(
                                text = if (state.voiceReplyEnabled) "TTS ON" else "TTS MUTED",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = JarvisColors.NavySurface,
                            labelColor = JarvisColors.TextSecondary,
                            selectedContainerColor = JarvisColors.CyanGlow.copy(alpha = 0.18f),
                            selectedLabelColor = JarvisColors.CyanGlow,
                            selectedLeadingIconColor = JarvisColors.CyanGlow
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = state.voiceReplyEnabled,
                            borderColor = JarvisColors.HudBorder,
                            selectedBorderColor = JarvisColors.CyanGlow
                        )
                    )

                    FilterChip(
                        selected = state.isWakeWordRunning,
                        onClick = {
                            viewModel.toggleWakeWord {
                                audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Hearing,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text(
                                text = if (state.isWakeWordRunning) "HEY JARVIS: ON" else "HEY JARVIS: OFF",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = JarvisColors.NavySurface,
                            labelColor = JarvisColors.TextSecondary,
                            selectedContainerColor = JarvisColors.EmeraldReady.copy(alpha = 0.18f),
                            selectedLabelColor = JarvisColors.EmeraldReady,
                            selectedLeadingIconColor = JarvisColors.EmeraldReady
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = state.isWakeWordRunning,
                            borderColor = JarvisColors.HudBorder,
                            selectedBorderColor = JarvisColors.EmeraldReady
                        )
                    )

                    FilterChip(
                        selected = false,
                        onClick = {
                            runCatching {
                                systemVoiceLauncher.launch(viewModel.createSystemVoicePromptIntent())
                            }.onFailure {
                                viewModel.onSystemVoicePromptResult(null)
                            }
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.RecordVoiceOver,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text(
                                text = "SYSTEM VOICE",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = JarvisColors.NavySurface,
                            labelColor = JarvisColors.CyanSoft,
                            iconColor = JarvisColors.CyanSoft
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = false,
                            borderColor = JarvisColors.HudBorder
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Quick-Action Shortcuts
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                items(state.shortcuts, key = { it.id }) { shortcut ->
                    QuickShortcutChip(
                        shortcut = shortcut,
                        onClick = {
                            when (shortcut.id) {
                                "permissions" -> onOpenSettings()
                                "voice" -> viewModel.onMicrophoneButtonTapped {
                                    audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                                else -> viewModel.openShortcutDetails(shortcut)
                            }
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Conversation & Telemetry Panel
            JarvisHudCard(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "CONVERSATION STREAM",
                        style = MaterialTheme.typography.labelMedium
                    )
                    IconButton(
                        onClick = viewModel::clearLog,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteSweep,
                            contentDescription = "Clear conversation log",
                            tint = JarvisColors.TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(state.messages, key = { it.id }) { message ->
                        HudMessageBubble(message = message)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Command Input Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    modifier = Modifier.weight(1f),
                    placeholder = {
                        Text(
                            text = "Speak or type ('Hey Jarvis', 'time', 'status')...",
                            color = JarvisColors.TextMuted,
                            fontSize = 13.sp
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            viewModel.submitTextInput(inputText)
                            inputText = ""
                        }
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = JarvisColors.CyanGlow,
                        unfocusedBorderColor = JarvisColors.HudBorder,
                        focusedTextColor = JarvisColors.TextPrimary,
                        unfocusedTextColor = JarvisColors.TextPrimary,
                        focusedContainerColor = JarvisColors.NavySurface,
                        unfocusedContainerColor = JarvisColors.DeepNavy
                    )
                )

                Surface(
                    shape = CircleShape,
                    color = JarvisColors.CyanGlow,
                    modifier = Modifier.size(48.dp)
                ) {
                    IconButton(
                        onClick = {
                            viewModel.submitTextInput(inputText)
                            inputText = ""
                        }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Send command",
                            tint = JarvisColors.VoidBlack
                        )
                    }
                }
            }
        }
    }

    val selectedShortcut = state.selectedUpcomingShortcut
    if (selectedShortcut != null) {
        ModalBottomSheet(
            onDismissRequest = viewModel::dismissShortcutDetails,
            containerColor = JarvisColors.DeepNavy,
            contentColor = JarvisColors.TextPrimary
        ) {
            ShortcutRoadmapSheet(
                shortcut = selectedShortcut,
                permissions = state.permissions.filter {
                    it.spec.permission in selectedShortcut.requiredPermissions
                }.map { it.spec.title to it.isGranted },
                onOpenPermissions = {
                    viewModel.dismissShortcutDetails()
                    onOpenSettings()
                },
                onClose = viewModel::dismissShortcutDetails
            )
        }
    }
}

@Composable
private fun HudTopHeader(
    status: AssistantStatus,
    grantedCount: Int,
    totalCount: Int,
    onEmergencyStop: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "JARVIS AI",
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                text = "Your Personal AI Assistant",
                style = MaterialTheme.typography.labelSmall,
                color = JarvisColors.CyanGlow
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AssistantStatusBadge(status = status)

            Surface(
                shape = RoundedCornerShape(50),
                color = JarvisColors.CrimsonAlert.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, JarvisColors.CrimsonAlert.copy(alpha = 0.65f)),
                modifier = Modifier.clickable(onClick = onEmergencyStop)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.StopCircle,
                        contentDescription = "Emergency stop",
                        tint = JarvisColors.CrimsonAlert,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "STOP",
                        color = JarvisColors.CrimsonAlert,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }
            }

            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = "Settings and permissions ($grantedCount of $totalCount granted)",
                        tint = JarvisColors.CyanGlow
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickShortcutChip(
    shortcut: QuickActionShortcut,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (shortcut.availableNow) JarvisColors.NavyElevated else JarvisColors.NavySurface,
        border = BorderStroke(
            1.dp,
            if (shortcut.availableNow) JarvisColors.CyanGlow.copy(alpha = 0.7f) else JarvisColors.HudBorder
        ),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (shortcut.availableNow) {
                Icon(
                    imageVector = if (shortcut.id == "voice") Icons.Rounded.Mic else Icons.Rounded.Security,
                    contentDescription = null,
                    tint = JarvisColors.CyanGlow,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = shortcut.title,
                color = if (shortcut.availableNow) JarvisColors.CyanSoft else JarvisColors.TextPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
            if (!shortcut.availableNow) {
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "P${shortcut.targetPhase}",
                    color = JarvisColors.TextMuted,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp
                )
            }
        }
    }
}

@Composable
private fun HudMessageBubble(message: ChatMessage) {
    val accent = when (message.role) {
        MessageRole.USER -> JarvisColors.ElectricBlue
        MessageRole.JARVIS -> JarvisColors.CyanGlow
        MessageRole.SYSTEM -> JarvisColors.AmberExecute
    }
    val roleLabel = when (message.role) {
        MessageRole.USER -> "YOU"
        MessageRole.JARVIS -> "JARVIS"
        MessageRole.SYSTEM -> "SYSTEM"
    }
    val timeText = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
        .format(Date(message.timestampMillis))

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = accent.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.30f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val header = if (message.tag != null) "$roleLabel · ${message.tag}" else roleLabel
                Text(
                    text = header,
                    color = accent,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp
                )
                Text(
                    text = timeText,
                    color = JarvisColors.TextMuted,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = message.content,
                style = MaterialTheme.typography.bodyMedium,
                color = JarvisColors.TextPrimary
            )
        }
    }
}

@Composable
private fun ShortcutRoadmapSheet(
    shortcut: QuickActionShortcut,
    permissions: List<Pair<String, Boolean>>,
    onOpenPermissions: () -> Unit,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "${shortcut.title} · Phase ${shortcut.targetPhase}",
            style = MaterialTheme.typography.headlineSmall,
            color = JarvisColors.CyanGlow
        )
        Text(
            text = shortcut.subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = JarvisColors.TextSecondary
        )
        Text(
            text = "This capability is scheduled for Phase ${shortcut.targetPhase} of our incremental build so every permission, confirmation rule, and Android API integration is implemented safely.",
            style = MaterialTheme.typography.bodyMedium
        )

        if (permissions.isNotEmpty()) {
            JarvisHudCard {
                Text(
                    text = "REQUIRED PERMISSIONS",
                    style = MaterialTheme.typography.labelMedium
                )
                Spacer(modifier = Modifier.height(6.dp))
                permissions.forEach { (title, granted) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(title, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = if (granted) "GRANTED" else "NOT GRANTED",
                            color = if (granted) JarvisColors.EmeraldReady else JarvisColors.AmberExecute,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TextButton(
                onClick = onClose,
                modifier = Modifier.weight(1f)
            ) {
                Text("Close", color = JarvisColors.TextSecondary)
            }
            Button(
                onClick = onOpenPermissions,
                modifier = Modifier.weight(1.4f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = JarvisColors.CyanGlow,
                    contentColor = JarvisColors.VoidBlack
                )
            ) {
                Text("Manage Permissions", fontWeight = FontWeight.Bold)
            }
        }
    }
}
