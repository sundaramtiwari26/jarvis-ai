package com.jarvis.ai.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jarvis.ai.core.designsystem.theme.JarvisColors
import com.jarvis.ai.core.model.AssistantStatus

/**
 * Translucent navy HUD container with crisp glowing border.
 */
@Composable
fun JarvisHudCard(
    modifier: Modifier = Modifier,
    borderColor: Color = JarvisColors.HudBorder,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = JarvisColors.NavySurface.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, borderColor.copy(alpha = 0.75f))
    ) {
        Column(modifier = Modifier.padding(14.dp), content = content)
    }
}

/**
 * Live status pill displaying Idle / Listening / Thinking / Speaking / Executing.
 */
@Composable
fun AssistantStatusBadge(
    status: AssistantStatus,
    modifier: Modifier = Modifier
) {
    val dotColor = when (status) {
        AssistantStatus.IDLE -> JarvisColors.CyanGlow
        AssistantStatus.LISTENING -> JarvisColors.EmeraldReady
        AssistantStatus.THINKING -> JarvisColors.VioletThink
        AssistantStatus.SPEAKING -> JarvisColors.ElectricBlue
        AssistantStatus.EXECUTING -> JarvisColors.AmberExecute
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = dotColor.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, dotColor.copy(alpha = 0.55f))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = status.label.uppercase(),
                color = dotColor,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                letterSpacing = 1.2.sp
            )
        }
    }
}
