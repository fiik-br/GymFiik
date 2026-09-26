package com.gymfiik.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color

private val GymFiikDarkColorScheme = darkColorScheme(
    primary = GymPrimary,
    onPrimary = GymPrimaryDark,
    secondary = GymSuccess,
    onSecondary = GymPrimaryDark,
    background = GymBackgroundBottom,
    onBackground = GymOnSurface,
    surface = GymSurface,
    onSurface = GymOnSurface,
    surfaceVariant = GymSurfaceGlass,
    onSurfaceVariant = GymOnSurfaceMuted,
    outline = GymSurfaceStroke,
    error = GymError,
)

@Composable
fun GymFiikTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    accentColor: Color = GymPrimary,
    content: @Composable () -> Unit,
) {
    // The approved product direction is a dark premium UI; the system
    // flag is kept as an input so Compose semantics stay standard, but the
    // app deliberately presents a stable dark brand experience in v1.
    // The accent (user-selectable, persisted in SettingsRepository) flows
    // both through the Material colorScheme and [LocalAccentColor].
    MaterialTheme(
        colorScheme = GymFiikDarkColorScheme.copy(primary = accentColor),
        typography = GymFiikTypography,
    ) {
        CompositionLocalProvider(LocalAccentColor provides accentColor) {
            content()
        }
    }
}
