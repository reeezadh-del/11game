package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val ViceDarkColorScheme = darkColorScheme(
    primary = ViceMagenta,
    onPrimary = ViceOnDark,
    primaryContainer = ViceSurfaceElevated,
    onPrimaryContainer = ViceOnDark,
    secondary = ViceCyan,
    onSecondary = ViceObsidian,
    secondaryContainer = ViceSurface,
    onSecondaryContainer = ViceCyan,
    tertiary = ViceGold,
    onTertiary = ViceObsidian,
    background = ViceObsidian,
    onBackground = ViceOnDark,
    surface = ViceSurface,
    onSurface = ViceOnDark,
    surfaceVariant = ViceSurfaceElevated,
    onSurfaceVariant = ViceOnMuted,
    error = ViceCrimson,
    onError = ViceOnDark
)

@Composable
fun ViceHorizonTheme(
    isPersian: Boolean = true,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ViceDarkColorScheme,
        typography = createViceTypography(isPersian = isPersian),
        content = content
    )
}
