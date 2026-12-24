package com.jarvis.ai.core.designsystem.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val JarvisDarkColorScheme = darkColorScheme(
    primary = JarvisColors.CyanGlow,
    onPrimary = JarvisColors.VoidBlack,
    primaryContainer = JarvisColors.NavyElevated,
    onPrimaryContainer = JarvisColors.CyanSoft,
    secondary = JarvisColors.ElectricBlue,
    onSecondary = JarvisColors.TextPrimary,
    secondaryContainer = JarvisColors.NavySurface,
    onSecondaryContainer = JarvisColors.TextPrimary,
    tertiary = JarvisColors.AmberExecute,
    background = JarvisColors.VoidBlack,
    onBackground = JarvisColors.TextPrimary,
    surface = JarvisColors.DeepNavy,
    onSurface = JarvisColors.TextPrimary,
    surfaceVariant = JarvisColors.NavySurface,
    onSurfaceVariant = JarvisColors.TextSecondary,
    outline = JarvisColors.HudBorder,
    error = JarvisColors.CrimsonAlert,
    onError = JarvisColors.TextPrimary
)

private val JarvisTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        letterSpacing = 3.sp,
        color = JarvisColors.TextPrimary
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        letterSpacing = 1.5.sp,
        color = JarvisColors.TextPrimary
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        letterSpacing = 0.6.sp,
        color = JarvisColors.TextPrimary
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = JarvisColors.TextPrimary
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        letterSpacing = 1.sp,
        color = JarvisColors.CyanGlow
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Normal,
        fontSize = 10.sp,
        letterSpacing = 0.8.sp,
        color = JarvisColors.TextSecondary
    )
)

@Composable
fun JarvisTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = JarvisDarkColorScheme,
        typography = JarvisTypography,
        content = content
    )
}
