package com.gymfiik.app.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * Mistura [a] com [b] na proporção [ratio] (0 = só [a], 1 = só [b]).
 * Usada para derivar os containers do tema a partir do acento escolhido.
 */
internal fun mixColors(a: Color, b: Color, ratio: Float): Color {
    val t = ratio.coerceIn(0f, 1f)
    return Color(
        red = a.red + (b.red - a.red) * t,
        green = a.green + (b.green - a.green) * t,
        blue = a.blue + (b.blue - a.blue) * t,
        alpha = a.alpha + (b.alpha - a.alpha) * t,
    )
}

/** Luminância relativa WCAG de uma cor. */
internal fun relativeLuminance(color: Color): Double {
    fun channel(value: Float): Double {
        val c = value.toDouble()
        return if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
    }
    return 0.2126 * channel(color.red) + 0.7152 * channel(color.green) + 0.0722 * channel(color.blue)
}

/** Razão de contraste WCAG entre duas cores. */
internal fun contrastRatio(a: Color, b: Color): Double {
    val first = relativeLuminance(a)
    val second = relativeLuminance(b)
    return (max(first, second) + 0.05) / (min(first, second) + 0.05)
}

/** Cor de texto legível sobre [background] (branco ou grafite). */
internal fun contentColorFor(background: Color): Color =
    if (contrastRatio(background, Color.White) >= contrastRatio(background, GymOnSurface)) {
        Color.White
    } else {
        GymOnSurface
    }

/**
 * Deriva o esquema do tema a partir do acento escolhido em "Cor do app".
 *
 * O acento define `primary` (botões, seleção da navegação, links) e,
 * por Mischura com a superfície, os containers usados nos cards: o
 * `primaryContainer` é a versão do acento afastada do fundo, para o hero
 * do treino continuar legível com qualquer cor. As cores semânticas
 * (erro, sucesso e aviso) não mudam com o acento.
 */
internal fun accentColorScheme(base: ColorScheme, accent: Color, dark: Boolean): ColorScheme {
    val isDarkAccent = relativeLuminance(accent) < 0.35
    return if (dark) {
        val primary = if (isDarkAccent) mixColors(accent, Color.White, 0.45f) else accent
        val primaryContainer = if (isDarkAccent) {
            mixColors(accent, Color.White, 0.14f)
        } else {
            mixColors(accent, Color.Black, 0.35f)
        }
        val onPrimaryContainer = if (isDarkAccent) {
            contentColorFor(primaryContainer)
        } else {
            mixColors(accent, Color.White, 0.80f)
        }
        val secondary = mixColors(accent, base.onSurface, 0.45f)
        val secondaryContainer = mixColors(accent, base.surfaceContainerHigh, 0.35f)
        base.copy(
            primary = primary,
            onPrimary = contentColorFor(primary),
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = secondary,
            onSecondary = contentColorFor(secondary),
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = mixColors(accent, Color.White, 0.80f),
        )
    } else {
        val primaryContainer = if (isDarkAccent) {
            mixColors(accent, Color.White, 0.14f)
        } else {
            mixColors(accent, Color.Black, 0.22f)
        }
        val onPrimaryContainer = if (isDarkAccent) {
            contentColorFor(primaryContainer)
        } else {
            Color.White
        }
        val secondary = mixColors(accent, base.onSurface, 0.30f)
        val secondaryContainer = mixColors(accent, base.surface, 0.88f)
        base.copy(
            primary = accent,
            onPrimary = contentColorFor(accent),
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = secondary,
            onSecondary = contentColorFor(secondary),
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = mixColors(accent, base.onSurface, 0.55f),
        )
    }
}
