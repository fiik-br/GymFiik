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
        // O acento exposto é o `primary` já derivado: no tema escuro
        // um acento escuro (ex.: grafite) vira legível em vez de sumir.
        CompositionLocalProvider(
            LocalAccentColor provides scheme.primary,
            LocalMonoFontFamily provides rememberForjaMonoFontFamily(),
        ) {
            content()
        }
    }
}

/** Locale efetivo do app, para formatação de datas/números nas telas. */
val LocalAppLocale = androidx.compose.runtime.staticCompositionLocalOf {
    java.util.Locale.getDefault()
}

/**
 * Envolve o conteúdo com a configuração localizada do idioma escolhido:
 * `stringResource` e os formatos passam a seguir a preferência, sem
 * reiniciar o processo. A configuração base é o contexto localizado.
 */
@Composable
fun LocalizedApp(
    language: AppLanguage,
    content: @Composable () -> Unit,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val locale = language.effectiveLocale()
    val localizedContext = rememberLocalizedContext(context, locale)
    androidx.compose.runtime.CompositionLocalProvider(
        androidx.compose.ui.platform.LocalConfiguration provides localizedContext.resources.configuration,
        LocalAppLocale provides locale,
    ) {
        androidx.compose.ui.platform.LocalContext provides localizedContext
        content()
    }
}

@Composable
private fun rememberLocalizedContext(
    context: android.content.Context,
    locale: java.util.Locale,
): android.content.Context {
    return androidx.compose.runtime.remember(context, locale) {
        val configuration = android.content.res.Configuration(context.resources.configuration)
        configuration.setLocale(locale)
        context.createConfigurationContext(configuration)
    }
}
