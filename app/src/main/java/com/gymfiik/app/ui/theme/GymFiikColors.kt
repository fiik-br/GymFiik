package com.gymfiik.app.ui.theme

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * User-selectable accent presets shown in the "Cor do app" picker (Mini
 * blocos → engrenagem). The chosen one is persisted via SettingsRepository
 * and drives buttons, highlights, the volume chart and the aurora
 * background through [LocalAccentColor].
 *
 * Em testes unitários e pontos sem acesso ao DataStore, o padrão é o ciano
 * original da marca.
 */
enum class AccentOptions(val label: String, val argb: Int) {
    CYAN("Ciano", 0xFF48C7FF.toInt()),
    VIOLET("Violeta", 0xFFB18CFF.toInt()),
    GREEN("Verde", 0xFF5DFFBF.toInt()),
    ORANGE("Laranja", 0xFFFFB56B.toInt()),
    PINK("Rosa", 0xFFFF7AB8.toInt()),
    BLUE("Azul", 0xFF6AA8FF.toInt());

    val color: Color get() = Color(argb)

    companion object {
        /** Preset matching [argb], or [CYAN] when the stored value is unknown. */
        fun resolve(argb: Int): AccentOptions =
            entries.firstOrNull { it.argb == argb } ?: CYAN
    }
}

/**
 * Current accent color of the app. Defaults to the original brand cyan so
 * previews and tests render identically to v1.
 */
val LocalAccentColor = compositionLocalOf { GymPrimary }
