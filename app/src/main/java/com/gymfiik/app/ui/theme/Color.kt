package com.gymfiik.app.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Paleta FORJA do mockup HTML (tokens de cor do design). O tema do app
 * usa esses tokens como base e deriva o acento a partir da cor escolhida
 * pelo usuário em "Cor do app".
 */
object ForjaColors {
    const val Accent = "#EE6735"
    const val Background = "#FAF8FF"
    const val SurfaceContainer = "#EDEDF9"
    const val OnSurface = "#1A1B23"
    const val Success = "#15803D"
    const val Error = "#BA1A1A"
}

// ---------------------------------------------------------------------------
// Tema claro
// ---------------------------------------------------------------------------

val GymBackground = Color(0xFFFAF8FF)
val GymSurface = Color(0xFFFAF8FF)
val GymSurfaceBright = Color(0xFFFFFFFF)
val GymSurfaceContainerLowest = Color(0xFFFFFFFF)
val GymSurfaceContainerLow = Color(0xFFF3F2FE)
val GymSurfaceContainer = Color(0xFFEDEDF9)
val GymSurfaceContainerHigh = Color(0xFFE8E7F3)
val GymSurfaceContainerHighest = Color(0xFFE2E1ED)
val GymSurfaceVariant = Color(0xFFE0E1F4)
val GymOnSurface = Color(0xFF1A1B23)
val GymOnSurfaceMuted = Color(0xFF434655)
val GymOutline = Color(0xFF747686)
val GymOutlineVariant = Color(0xFFC4C5D7)
val GymInverseSurface = Color(0xFF2E3039)
val GymInverseOnSurface = Color(0xFFF0F0FB)

val GymSuccess = Color(0xFF15803D)
val GymSuccessContainer = Color(0xFFDCFCE7)
val GymOnSuccessContainer = Color(0xFF14532D)

val GymError = Color(0xFFBA1A1A)
val GymErrorContainer = Color(0xFFFFDAD6)
val GymOnErrorContainer = Color(0xFF93000A)

/** Cores semânticas de aviso (selo de sequência de treinos). */
val GymTertiary = Color(0xFFA73400)
val GymTertiaryContainer = Color(0xFFFFDBCF)
val GymOnTertiaryContainer = Color(0xFF5C1900)

// ---------------------------------------------------------------------------
// Tema escuro
// ---------------------------------------------------------------------------

val GymDarkBackground = Color(0xFF11131B)
val GymDarkSurface = Color(0xFF11131B)
val GymDarkSurfaceBright = Color(0xFF373942)
val GymDarkSurfaceContainerLowest = Color(0xFF0C0E16)
val GymDarkSurfaceContainerLow = Color(0xFF1A1B23)
val GymDarkSurfaceContainer = Color(0xFF1E1F27)
val GymDarkSurfaceContainerHigh = Color(0xFF282932)
val GymDarkSurfaceContainerHighest = Color(0xFF33343D)
val GymDarkSurfaceVariant = Color(0xFF434655)
val GymDarkOnSurface = Color(0xFFE2E1ED)
val GymDarkOnSurfaceMuted = Color(0xFFC4C5D7)
val GymDarkOutline = Color(0xFF8E90A0)
val GymDarkOutlineVariant = Color(0xFF434655)
val GymDarkInverseSurface = Color(0xFFE2E1ED)
val GymDarkInverseOnSurface = Color(0xFF2E3039)
val GymDarkSuccess = Color(0xFF4ADE80)
val GymDarkSuccessContainer = Color(0xFF14532D)
val GymDarkOnSuccessContainer = Color(0xFFDCFCE7)
val GymDarkError = Color(0xFFFFB4AB)
val GymDarkErrorContainer = Color(0xFF93000A)
val GymDarkOnErrorContainer = Color(0xFFFFDAD6)
val GymDarkTertiary = Color(0xFFFFB59C)
val GymDarkTertiaryContainer = Color(0xFFA73400)
val GymDarkOnTertiaryContainer = Color(0xFFFFDBCF)

// ---------------------------------------------------------------------------
// Aliases mantidos para o restante do app
// ---------------------------------------------------------------------------

val GymBackgroundTop = GymBackground
val GymBackgroundBottom = GymBackground
val GymSurfaceGlass = GymSurfaceContainer
val GymSurfaceStroke = GymOutlineVariant

/** Laranja FORJA da marca — não é o acento padrão do app. */
val GymPrimary = Color(0xFFEE6735)
val GymPrimaryDark = Color.White

/** Acento padrão do app: cinza quase preto. */
val GymAccentDefault = Color(0xFF1A1B23)
