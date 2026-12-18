package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val StrikeDarkColorScheme = darkColorScheme(
    primary = HlAmberGold,
    onPrimary = TacticalBackground,
    primaryContainer = HlAmberDim,
    onPrimaryContainer = TextPrimary,
    secondary = CtPoliceBlue,
    onSecondary = TacticalBackground,
    secondaryContainer = CtNavyDeep,
    onSecondaryContainer = TextPrimary,
    tertiary = TerroristCrimson,
    onTertiary = TextPrimary,
    background = TacticalBackground,
    onBackground = TextPrimary,
    surface = TacticalSurface,
    onSurface = TextPrimary,
    surfaceVariant = TacticalSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = TacticalSurfaceBorder,
    error = DangerRed,
    onError = TextPrimary
)

@Composable
fun StrikeClassicTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = StrikeDarkColorScheme,
        typography = StrikeTypography,
        content = content
    )
}
