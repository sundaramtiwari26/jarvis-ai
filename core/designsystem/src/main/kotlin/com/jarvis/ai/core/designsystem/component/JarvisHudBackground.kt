package com.jarvis.ai.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.jarvis.ai.core.designsystem.theme.JarvisColors

/**
 * Full-screen futuristic black-and-navy backdrop with an optional subtle HUD coordinate grid
 * and radial arc-reactor ambient glow.
 */
@Composable
fun JarvisHudBackground(
    showGrid: Boolean = true,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        JarvisColors.VoidBlack,
                        JarvisColors.DeepNavy,
                        JarvisColors.VoidBlack
                    )
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Subtle radial HUD glow behind the upper-center visualizer area
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        JarvisColors.ElectricBlue.copy(alpha = 0.14f),
                        JarvisColors.CyanGlow.copy(alpha = 0.04f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.30f),
                    radius = size.minDimension * 0.65f
                ),
                center = Offset(size.width * 0.5f, size.height * 0.30f),
                radius = size.minDimension * 0.65f
            )

            if (showGrid) {
                val spacing = 36.dp.toPx()
                val gridColor = JarvisColors.CyanGlow.copy(alpha = 0.035f)
                var x = 0f
                while (x <= size.width) {
                    drawLine(
                        color = gridColor,
                        start = Offset(x, 0f),
                        end = Offset(x, size.height),
                        strokeWidth = 1f
                    )
                    x += spacing
                }
                var y = 0f
                while (y <= size.height) {
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1f
                    )
                    y += spacing
                }
            }
        }
        content()
    }
}
