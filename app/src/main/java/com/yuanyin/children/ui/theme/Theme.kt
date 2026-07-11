package com.yuanyin.children.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColors =
    lightColorScheme(
        primary = TealPrimary,
        onPrimary = Paper,
        primaryContainer = TealPrimaryContainer,
        onPrimaryContainer = Ink,
        secondary = VioletSecondary,
        secondaryContainer = VioletSecondaryContainer,
        tertiary = CopperTertiary,
        tertiaryContainer = CopperTertiaryContainer,
        background = Paper,
        onBackground = Ink,
        surface = Paper,
        onSurface = Ink,
        surfaceVariant = Mist,
    )

private val DarkColors =
    darkColorScheme(
        primary = TealPrimaryContainer,
        onPrimary = Ink,
        secondary = VioletSecondaryContainer,
        tertiary = CopperTertiaryContainer,
        background = DarkSurface,
        surface = DarkSurface,
        surfaceVariant = DarkSurfaceVariant,
    )

@Composable
fun YuanyinTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = YuanyinTypography,
        shapes = YuanyinShapes,
        content = content,
    )
}
