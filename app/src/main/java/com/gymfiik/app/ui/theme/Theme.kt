package com.gymfiik.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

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
    content: @Composable () -> Unit,
) {
    // The approved product direction is a dark premium UI; the system
    // flag is kept as an input so Compose semantics stay standard, but the
    // app deliberately presents a stable dark brand experience in v1.
    MaterialTheme(
        colorScheme = GymFiikDarkColorScheme,
        typography = GymFiikTypography,
        content = content,
    )
}
