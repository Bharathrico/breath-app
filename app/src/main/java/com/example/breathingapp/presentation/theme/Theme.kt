package com.example.breathingapp.presentation.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.wear.compose.material3.ColorScheme
import androidx.wear.compose.material3.MaterialTheme

/** Dark blue tint over a black background (black keeps the OLED screen off and saves battery). */
internal val BreathingColors = ColorScheme(
    primary = Color(0xFF2B4687),
    primaryDim = Color(0xFF223A72),
    primaryContainer = Color(0xFF1B2D5C),
    onPrimary = Color(0xFFE3EAFF),
    onPrimaryContainer = Color(0xFFD6E3FF),
    secondary = Color(0xFF8FB0E8),
    secondaryDim = Color(0xFF7494CC),
    secondaryContainer = Color(0xFF16264D),
    onSecondary = Color(0xFF0A1A40),
    onSecondaryContainer = Color(0xFFD0DEFA),
    tertiary = Color(0xFFA9C4F5),
    tertiaryDim = Color(0xFF8DA8DC),
    tertiaryContainer = Color(0xFF1F3466),
    onTertiary = Color(0xFF0A1A40),
    onTertiaryContainer = Color(0xFFD6E3FF),
    surfaceContainerLow = Color(0xFF0B1226),
    surfaceContainer = Color(0xFF111B38),
    surfaceContainerHigh = Color(0xFF182446),
    onSurface = Color(0xFFE3EAFF),
    onSurfaceVariant = Color(0xFFA9B8DB),
    outline = Color(0xFF4C69A8),
    outlineVariant = Color(0xFF2A3D6E),
    background = Color.Black,
    onBackground = Color(0xFFE3EAFF),
)

@Composable
fun BreathingappTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = BreathingColors,
        content = content
    )
}
