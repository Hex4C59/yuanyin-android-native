package com.yuanyin.children.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColors =
    lightColorScheme(
        primary = SagePrimary,
        onPrimary = SageOnPrimary,
        primaryContainer = SagePrimaryContainer,
        onPrimaryContainer = SageOnPrimaryContainer,
        secondary = TerracottaSecondary,
        onSecondary = TerracottaOnSecondary,
        secondaryContainer = TerracottaSecondaryContainer,
        onSecondaryContainer = TerracottaOnSecondaryContainer,
        tertiary = WarmTertiary,
        onTertiary = WarmOnTertiary,
        tertiaryContainer = WarmTertiaryContainer,
        onTertiaryContainer = WarmOnTertiaryContainer,
        error = WarmError,
        onError = WarmOnError,
        errorContainer = WarmErrorContainer,
        onErrorContainer = WarmOnErrorContainer,
        background = OatSurface,
        onBackground = OatOnSurface,
        surface = OatSurface,
        onSurface = OatOnSurface,
        surfaceVariant = SageSurfaceVariant,
        onSurfaceVariant = SageOnSurfaceVariant,
        surfaceDim = OatSurfaceDim,
        surfaceBright = OatSurface,
        surfaceContainerLowest = OatSurfaceContainerLowest,
        surfaceContainerLow = OatSurfaceContainerLow,
        surfaceContainer = OatSurfaceContainer,
        surfaceContainerHigh = OatSurfaceContainerHigh,
        surfaceContainerHighest = OatSurfaceContainerHighest,
        outline = SageOutline,
        outlineVariant = SageOutlineVariant,
        inverseSurface = OatInverseSurface,
        inverseOnSurface = OatInverseOnSurface,
        inversePrimary = SageInversePrimary,
    )

private val DarkColors =
    darkColorScheme(
        primary = DarkPrimary,
        onPrimary = DarkOnPrimary,
        primaryContainer = DarkPrimaryContainer,
        onPrimaryContainer = DarkOnPrimaryContainer,
        secondary = DarkSecondary,
        onSecondary = DarkOnSecondary,
        secondaryContainer = DarkSecondaryContainer,
        onSecondaryContainer = DarkOnSecondaryContainer,
        tertiary = DarkTertiary,
        onTertiary = DarkOnTertiary,
        tertiaryContainer = DarkTertiaryContainer,
        onTertiaryContainer = DarkOnTertiaryContainer,
        error = DarkError,
        onError = DarkOnError,
        errorContainer = DarkErrorContainer,
        onErrorContainer = DarkOnErrorContainer,
        background = DarkSurface,
        onBackground = DarkOnSurface,
        surface = DarkSurface,
        onSurface = DarkOnSurface,
        surfaceVariant = DarkSurfaceVariant,
        onSurfaceVariant = DarkOnSurfaceVariant,
        surfaceDim = DarkSurface,
        surfaceBright = DarkSurfaceBright,
        surfaceContainerLowest = DarkSurfaceContainerLowest,
        surfaceContainerLow = DarkSurfaceContainerLow,
        surfaceContainer = DarkSurfaceContainer,
        surfaceContainerHigh = DarkSurfaceContainerHigh,
        surfaceContainerHighest = DarkSurfaceContainerHighest,
        outline = DarkOutline,
        outlineVariant = DarkOutlineVariant,
        inverseSurface = DarkOnSurface,
        inverseOnSurface = OatInverseSurface,
        inversePrimary = SuccessGreen,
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
