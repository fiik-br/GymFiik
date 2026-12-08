package com.gymfiik.app.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import kotlin.math.abs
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
    return (maxOf(first, second) + 0.05) / (minOf(first, second) + 0.05)
}

/** Cor de texto legível sobre [background] (branco ou grafite). */
internal fun contentColorFor(background: Color): Color =
    if (contrastRatio(background, Color.White) >= contrastRatio(background, GymOnSurface)) {
        Color.White
    } else {
        GymOnSurface
    }

/**
 * Ajusta a luminância de [color] até perto de [target] misturando com
 * branco (clarear) ou preto (escurecer) — preserva o matiz o suficiente
 * para cada acento continuar reconhecível nos dois temas.
 */
internal fun withLuminance(color: Color, target: Double): Color {
    val current = relativeLuminance(color)
    if (abs(current - target) < 0.005) return color
    val toward = if (target > current) Color.White else Color.Black
    var low = 0f
    var high = 1f
    repeat(24) {
        val mid = (low + high) / 2f
        val lum = relativeLuminance(mixColors(color, toward, mid))
        if (target > current) {
            if (lum < target) low = mid else high = mid
        } else {
            if (lum > target) low = mid else high = mid
        }
    }
    return mixColors(color, toward, (low + high) / 2f)
}

/**
 * Empurra [foreground] para longe de [background] (sempre para o branco
 * ou o preto, conforme o lado mais distante) até atingir [minRatio].
 */
internal fun ensureContrast(foreground: Color, background: Color, minRatio: Double = 4.5): Color {
    if (contrastRatio(foreground, background) >= minRatio) return foreground
    // O extremo (branco ou preto) que mais contrasta com o fundo; a
    // busca mantém o invariante "high já resolve" mesmo cruzando o fundo.
    val toward = if (contrastRatio(Color.White, background) >= contrastRatio(Color.Black, background)) {
        Color.White
    } else {
        Color.Black
    }
    var low = 0f
    var high = 1f
    repeat(24) {
        val mid = (low + high) / 2f
        if (contrastRatio(mixColors(foreground, toward, mid), background) >= minRatio) {
            high = mid
        } else {
            low = mid
        }
    }
    return mixColors(foreground, toward, high)
}

/**
 * Tira o acento da "zona morta" de luminância onde nem texto branco nem
 * texto grafite atinge 4.5:1 (aprox. 0.18–0.21), descendo para 0.165
 * (texto branco legível) quando cai nela.
 */
private fun outOfDeadZone(color: Color): Color {
    val lum = relativeLuminance(color)
    return if (lum in 0.175..0.215) withLuminance(color, 0.165) else color
}

/**
 * Deriva o esquema completo do tema a partir do acento escolhido.
 *
 * Cada acento ganha uma versão própria nos dois modos: no claro, o
 * acento é a cor de ação e os containers são tons pastel dele; no
 * escuro, o acento é clareado/escurecido para uma luminância segura,
 * os containers são superfícies escuras tingidas dele e as superfícies
 * recebem um toque sutil da mesma cor. Todos os pares
 * foreground/background derivados passam por [ensureContrast] (4.5:1).
 */
internal fun accentColorScheme(base: ColorScheme, accent: Color, dark: Boolean): ColorScheme {
    val isDarkAccent = relativeLuminance(accent) < 0.35
    return if (dark) {
        // Primário escuro legível sobre fundo escuro e com texto branco
        // (luminância <= 0.18) ou brilhante com texto grafite (>= 0.215).
        val basePrimary = outOfDeadZone(accent)
        val primary = if (relativeLuminance(basePrimary) < 0.17) {
            withLuminance(basePrimary, 0.17)
        } else {
            basePrimary
        }
        val primaryContainer = mixColors(base.surfaceContainerHigh, primary, 0.22f)
        val onPrimaryContainer = ensureContrast(
            mixColors(primary, Color.White, 0.82f),
            primaryContainer,
        )
        val secondary = outOfDeadZone(mixColors(primary, base.onSurface, 0.35f))
        val secondaryContainer = mixColors(base.surfaceContainerHigh, primary, 0.14f)
        val onSecondaryContainer = ensureContrast(
            mixColors(primary, Color.White, 0.78f),
            secondaryContainer,
        )
        base.copy(
            primary = primary,
            onPrimary = contentColorFor(primary),
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = secondary,
            onSecondary = contentColorFor(secondary),
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onSecondaryContainer,
            background = mixColors(base.background, primary, 0.05f),
            surface = mixColors(base.surface, primary, 0.04f),
            surfaceVariant = mixColors(base.surfaceVariant, primary, 0.10f),
            surfaceContainerLowest = mixColors(base.surfaceContainerLowest, primary, 0.05f),
            surfaceContainerLow = mixColors(base.surfaceContainerLow, primary, 0.06f),
            surfaceContainer = mixColors(base.surfaceContainer, primary, 0.07f),
            surfaceContainerHigh = mixColors(base.surfaceContainerHigh, primary, 0.08f),
            surfaceContainerHighest = mixColors(base.surfaceContainerHighest, primary, 0.09f),
            outlineVariant = mixColors(base.outlineVariant, primary, 0.12f),
        )
    } else {
        val primary = outOfDeadZone(accent)
        val primaryContainer = if (isDarkAccent) {
            mixColors(accent, Color.White, 0.14f)
        } else {
            mixColors(accent, Color.White, 0.84f)
        }
        val onPrimaryContainer = if (isDarkAccent) {
            contentColorFor(primaryContainer)
        } else {
            ensureContrast(mixColors(accent, Color.Black, 0.62f), primaryContainer)
        }
        val secondary = outOfDeadZone(mixColors(primary, base.onSurface, 0.45f))
        val secondaryContainer = mixColors(accent, Color.White, 0.88f)
        val onSecondaryContainer = ensureContrast(
            mixColors(accent, Color.Black, 0.55f),
            secondaryContainer,
        )
        base.copy(
            primary = primary,
            onPrimary = contentColorFor(primary),
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = secondary,
            onSecondary = contentColorFor(secondary),
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onSecondaryContainer,
            background = mixColors(base.background, primary, 0.04f),
            surface = mixColors(base.surface, primary, 0.03f),
            surfaceVariant = mixColors(base.surfaceVariant, primary, 0.06f),
            surfaceContainerLowest = mixColors(base.surfaceContainerLowest, primary, 0.03f),
            surfaceContainerLow = mixColors(base.surfaceContainerLow, primary, 0.04f),
            surfaceContainer = mixColors(base.surfaceContainer, primary, 0.05f),
            surfaceContainerHigh = mixColors(base.surfaceContainerHigh, primary, 0.05f),
            surfaceContainerHighest = mixColors(base.surfaceContainerHighest, primary, 0.06f),
            outlineVariant = mixColors(base.outlineVariant, primary, 0.08f),
        )
    }
}
