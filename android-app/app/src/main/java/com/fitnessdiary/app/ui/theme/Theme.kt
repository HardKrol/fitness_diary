package com.fitnessdiary.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle

private val FitnessColors = darkColorScheme(
    primary = Color(0xFFFF9B4A),
    onPrimary = Color(0xFF321A08),
    primaryContainer = Color(0xFF3B285B),
    onPrimaryContainer = Color(0xFFF4F1F7),
    background = Color(0xFF101014),
    surface = Color(0xFF101014),
    surfaceContainer = Color(0xFF1B1A20),
    onSurface = Color(0xFFF4F1F7),
    onSurfaceVariant = Color(0xFFA9A5B1),
)

private val defaultTypography = Typography()
private fun androidx.compose.ui.text.TextStyle.fitnessFont() =
    copy(fontFamily = FontFamily.SansSerif, fontStyle = FontStyle.Normal)

private val FitnessTypography = defaultTypography.copy(
    displayLarge = defaultTypography.displayLarge.fitnessFont(),
    displayMedium = defaultTypography.displayMedium.fitnessFont(),
    displaySmall = defaultTypography.displaySmall.fitnessFont(),
    headlineLarge = defaultTypography.headlineLarge.fitnessFont(),
    headlineMedium = defaultTypography.headlineMedium.fitnessFont(),
    headlineSmall = defaultTypography.headlineSmall.fitnessFont(),
    titleLarge = defaultTypography.titleLarge.fitnessFont(),
    titleMedium = defaultTypography.titleMedium.fitnessFont(),
    titleSmall = defaultTypography.titleSmall.fitnessFont(),
    bodyLarge = defaultTypography.bodyLarge.fitnessFont(),
    bodyMedium = defaultTypography.bodyMedium.fitnessFont(),
    bodySmall = defaultTypography.bodySmall.fitnessFont(),
    labelLarge = defaultTypography.labelLarge.fitnessFont(),
    labelMedium = defaultTypography.labelMedium.fitnessFont(),
    labelSmall = defaultTypography.labelSmall.fitnessFont(),
)

@Composable
fun FitnessDiaryTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = FitnessColors,
        typography = FitnessTypography,
        content = content,
    )
}
