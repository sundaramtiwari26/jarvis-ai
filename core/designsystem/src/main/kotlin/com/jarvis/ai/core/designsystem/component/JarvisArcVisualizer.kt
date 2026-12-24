package com.jarvis.ai.core.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jarvis.ai.core.designsystem.theme.JarvisColors
import com.jarvis.ai.core.model.AssistantStatus
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Animated circular JARVIS voice visualizer inspired by Iron Man's Arc Reactor HUD,
 * enclosing the central microphone activation core.
 */
@Composable
fun JarvisArcVisualizer(
    status: AssistantStatus,
    onMicClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 228.dp,
    voiceLevel: Float = 0f
) {
    val clampedVoice = voiceLevel.coerceIn(0f, 1f)
    val accentColor by animateColorAsState(
        targetValue = when (status) {
            AssistantStatus.IDLE -> JarvisColors.CyanGlow
            AssistantStatus.LISTENING -> JarvisColors.CyanSoft
            AssistantStatus.THINKING -> JarvisColors.VioletThink
            AssistantStatus.SPEAKING -> JarvisColors.ElectricBlue
            AssistantStatus.EXECUTING -> JarvisColors.AmberExecute
        },
        animationSpec = tween(durationMillis = 350),
        label = "accentColor"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "jarvisArc")

    val outerRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (status) {
                    AssistantStatus.IDLE -> 16000
                    AssistantStatus.LISTENING -> 6000
                    AssistantStatus.THINKING -> 3600
                    AssistantStatus.SPEAKING -> 7000
                    AssistantStatus.EXECUTING -> 4200
                },
                easing = LinearEasing
            )
        ),
        label = "outerRotation"
    )

    val innerRotation by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (status) {
                    AssistantStatus.IDLE -> 12000
                    AssistantStatus.LISTENING -> 4500
                    AssistantStatus.THINKING -> 2800
                    AssistantStatus.SPEAKING -> 5000
                    AssistantStatus.EXECUTING -> 3400
                },
                easing = LinearEasing
            )
        ),
        label = "innerRotation"
    )

    val pulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (status) {
                    AssistantStatus.IDLE -> 2400
                    AssistantStatus.LISTENING -> 900
                    AssistantStatus.THINKING -> 1100
                    AssistantStatus.SPEAKING -> 700
                    AssistantStatus.EXECUTING -> 850
                }
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(size)
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val maxRadius = this.size.minDimension / 2f

            // Ambient radial halo
            val haloAlpha = when (status) {
                AssistantStatus.IDLE -> 0.14f + (pulse * 0.06f)
                AssistantStatus.LISTENING -> 0.24f + (clampedVoice * 0.24f) + (pulse * 0.08f)
                else -> 0.24f + (pulse * 0.14f)
            }
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accentColor.copy(alpha = haloAlpha.coerceAtMost(0.65f)),
                        accentColor.copy(alpha = 0.05f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = maxRadius
                ),
                center = center,
                radius = maxRadius
            )

            // Outer segmented telemetry arcs
            val outerArcRadius = maxRadius * 0.88f
            val arcStroke = 3.dp.toPx()
            val arcTopLeft = Offset(center.x - outerArcRadius, center.y - outerArcRadius)
            val arcSize = Size(outerArcRadius * 2f, outerArcRadius * 2f)

            for (i in 0 until 4) {
                drawArc(
                    color = accentColor.copy(alpha = 0.72f),
                    startAngle = outerRotation + (i * 90f) + 8f,
                    sweepAngle = 56f,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = arcStroke, cap = StrokeCap.Round)
                )
            }

            // Counter-rotating dashed orbital ring
            val midRadius = maxRadius * 0.75f
            val midTopLeft = Offset(center.x - midRadius, center.y - midRadius)
            val midSize = Size(midRadius * 2f, midRadius * 2f)
            for (i in 0 until 6) {
                drawArc(
                    color = JarvisColors.ElectricBlue.copy(alpha = 0.60f),
                    startAngle = innerRotation + (i * 60f) + 6f,
                    sweepAngle = 36f,
                    useCenter = false,
                    topLeft = midTopLeft,
                    size = midSize,
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Harmonic frequency ticks around the inner core
            val tickCount = 36
            val tickBaseRadius = maxRadius * 0.57f
            val activeAmplitude = when (status) {
                AssistantStatus.IDLE -> 4.dp.toPx() * pulse
                AssistantStatus.LISTENING -> 6.dp.toPx() + (16.dp.toPx() * maxOf(clampedVoice, pulse * 0.55f))
                AssistantStatus.SPEAKING -> 12.dp.toPx() * (0.3f + 0.7f * pulse)
                AssistantStatus.THINKING -> 8.dp.toPx()
                AssistantStatus.EXECUTING -> 10.dp.toPx()
            }

            for (i in 0 until tickCount) {
                val angleRad = ((i * (360.0 / tickCount)) + (outerRotation * 0.25)) * PI / 180.0
                val wave = 0.45f + 0.55f * sin((i * 0.65) + (pulse * PI * 2.0)).toFloat().let {
                    (it + 1f) / 2f
                }
                val tickLength = 4.dp.toPx() + (activeAmplitude * wave)
                val start = Offset(
                    x = center.x + (tickBaseRadius * cos(angleRad)).toFloat(),
                    y = center.y + (tickBaseRadius * sin(angleRad)).toFloat()
                )
                val end = Offset(
                    x = center.x + ((tickBaseRadius + tickLength) * cos(angleRad)).toFloat(),
                    y = center.y + ((tickBaseRadius + tickLength) * sin(angleRad)).toFloat()
                )
                drawLine(
                    color = accentColor.copy(alpha = 0.45f + 0.45f * wave),
                    start = start,
                    end = end,
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }

        // Central interactive microphone core
        val coreSize = size * 0.42f
        val coreIcon = when (status) {
            AssistantStatus.IDLE, AssistantStatus.LISTENING -> Icons.Rounded.Mic
            AssistantStatus.THINKING -> Icons.Rounded.Psychology
            AssistantStatus.SPEAKING -> Icons.Rounded.GraphicEq
            AssistantStatus.EXECUTING -> Icons.Rounded.Terminal
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(coreSize)
                .shadow(elevation = 16.dp, shape = CircleShape, spotColor = accentColor)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            JarvisColors.NavyElevated,
                            JarvisColors.DeepNavy
                        )
                    )
                )
                .border(
                    width = 2.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(accentColor, JarvisColors.ElectricBlue)
                    ),
                    shape = CircleShape
                )
                .semantics {
                    contentDescription = "JARVIS microphone button, current state ${status.label}"
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Button,
                    onClick = onMicClick
                )
        ) {
            Icon(
                imageVector = coreIcon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(coreSize * 0.44f)
            )
        }
    }
}
