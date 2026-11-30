package com.gymfiik.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color

private val GymFiikLightColorScheme = lightColorScheme(
    primary = GymPrimary,
    onPrimary = GymPrimaryDark,
    secondary = GymSuccess,
    onSecondary = Color.White,
    background = GymBackgroundBottom,
    onBackground = GymOnSurface,
    surface = GymSurface,
    onSurface = GymOnSurface,
    surfaceVariant = GymSurfaceGlass,
    onSurfaceVariant = GymOnSurfaceMuted,
    outline = GymSurfaceStroke,
    error = GymError,
)

private val GymFiikDarkColorScheme = darkColorScheme(
    primary = GymPrimary,
    onPrimary = Color.White,
    secondary = Color(0xFF5DFFBF),
    background = Color(0xFF02070D),
    surface = Color(0xFF101C2C),
    onSurface = Color(0xFFEFF6FF),
    surfaceVariant = Color(0xFF142133),
    onSurfaceVariant = Color(0xFF96A8BC),
    outline = Color(0xFF3B5975),
    error = Color(0xFFFF7A8A),
)

@Composable
fun GymFiikTheme(
    darkTheme: Boolean = false,
    accentColor: Color = GymPrimary,
    content: @Composable () -> Unit,
) {
    val scheme = if (darkTheme) GymFiikDarkColorScheme else GymFiikLightColorScheme
    MaterialTheme(
        colorScheme = scheme.copy(primary = accentColor),
        typography = GymFiikTypography,
    ) {
        CompositionLocalProvider(
            LocalAccentColor provides accentColor,
            LocalMonoFontFamily provides rememberForjaMonoFontFamily(),
        ) {
            content()
        }
    }
}
