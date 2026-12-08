package com.gymfiik.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color

private val GymFiikLightColorScheme = lightColorScheme(
    primary = GymAccentDefault,
    onPrimary = Color.White,
    primaryContainer = GymAccentDefault,
    onPrimaryContainer = Color.White,
    secondary = GymAccentDefault,
    onSecondary = Color.White,
    secondaryContainer = GymSurfaceContainer,
    onSecondaryContainer = GymOnSurface,
    tertiary = GymTertiary,
    onTertiary = Color.White,
    tertiaryContainer = GymTertiaryContainer,
    onTertiaryContainer = GymOnTertiaryContainer,
    background = GymBackground,
    onBackground = GymOnSurface,
    surface = GymSurface,
    onSurface = GymOnSurface,
    surfaceVariant = GymSurfaceVariant,
    onSurfaceVariant = GymOnSurfaceMuted,
    surfaceBright = GymSurfaceBright,
    surfaceContainerLowest = GymSurfaceContainerLowest,
    surfaceContainerLow = GymSurfaceContainerLow,
    surfaceContainer = GymSurfaceContainer,
    surfaceContainerHigh = GymSurfaceContainerHigh,
    surfaceContainerHighest = GymSurfaceContainerHighest,
    outline = GymOutline,
    outlineVariant = GymOutlineVariant,
    inverseSurface = GymInverseSurface,
    inverseOnSurface = GymInverseOnSurface,
    error = GymError,
    onError = Color.White,
    errorContainer = GymErrorContainer,
    onErrorContainer = GymOnErrorContainer,
)

private val GymFiikDarkColorScheme = darkColorScheme(
    primary = GymAccentDefault,
    onPrimary = Color.White,
    primaryContainer = GymDarkSurfaceContainer,
    onPrimaryContainer = GymDarkOnSurface,
    secondary = GymAccentDefault,
    onSecondary = Color.White,
    secondaryContainer = GymDarkSurfaceContainerHigh,
    onSecondaryContainer = GymDarkOnSurface,
    tertiary = GymDarkTertiary,
    onTertiary = GymDarkTertiaryContainer,
    tertiaryContainer = GymDarkTertiaryContainer,
    onTertiaryContainer = GymDarkOnTertiaryContainer,
    background = GymDarkBackground,
    onBackground = GymDarkOnSurface,
    surface = GymDarkSurface,
    onSurface = GymDarkOnSurface,
    surfaceVariant = GymDarkSurfaceVariant,
    onSurfaceVariant = GymDarkOnSurfaceMuted,
    surfaceBright = GymDarkSurfaceBright,
    surfaceContainerLowest = GymDarkSurfaceContainerLowest,
    surfaceContainerLow = GymDarkSurfaceContainerLow,
    surfaceContainer = GymDarkSurfaceContainer,
    surfaceContainerHigh = GymDarkSurfaceContainerHigh,
    surfaceContainerHighest = GymDarkSurfaceContainerHighest,
    outline = GymDarkOutline,
    outlineVariant = GymDarkOutlineVariant,
    inverseSurface = GymDarkInverseSurface,
    inverseOnSurface = GymDarkInverseOnSurface,
    error = GymDarkError,
    onError = Color.White,
    errorContainer = GymDarkErrorContainer,
    onErrorContainer = GymDarkOnErrorContainer,
)

@Composable
fun GymFiikTheme(
    darkTheme: Boolean = false,
    accentColor: Color = GymAccentDefault,
    content: @Composable () -> Unit,
) {
    val base = if (darkTheme) GymFiikDarkColorScheme else GymFiikLightColorScheme
    val scheme = accentColorScheme(base, accentColor, darkTheme)
    MaterialTheme(
        colorScheme = scheme,
        typography = GymFiikTypography,
    ) {
        CompositionLocalProvider(
            // O acento exposto é o `primary` já derivado: no tema escuro
            // um acento escuro (ex.: grafite) vira legível em vez de sumir.
            LocalAccentColor provides scheme.primary,
            LocalMonoFontFamily provides rememberForjaMonoFontFamily(),
        ) {
            content()
        }
    }
}
