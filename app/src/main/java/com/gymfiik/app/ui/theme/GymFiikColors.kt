package com.gymfiik.app.ui.theme

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * User-selectable accent presets shown in the "Cor do app" picker in
 * Configurações. The chosen one is persisted via SettingsRepository
 * and drives the buttons, highlights, cards and charts through
 * [LocalAccentColor] and the derived [androidx.compose.material3.ColorScheme].
 *
 * Em testes unitários e pontos sem acesso ao DataStore, o padrão é o
 * grafite (cinza quase preto).
 */
enum class AccentOptions(val label: String, val argb: Int) {
    GRAFITE("Cinza Grafite", 0xFF1A1B23.toInt()),
    FORJA("Laranja FORJA", 0xFFEE6735.toInt()),
    CYAN("Ciano", 0xFF48C7FF.toInt()),
    VIOLET("Violeta", 0xFFB18CFF.toInt()),
    GREEN("Verde", 0xFF5DFFBF.toInt()),
    ORANGE("Laranja", 0xFFFFB56B.toInt()),
    PINK("Rosa", 0xFFFF7AB8.toInt()),
    BLUE("Azul", 0xFF6AA8FF.toInt());

    val color: Color get() = Color(argb)

    companion object {
        /** Preset matching [argb], or [GRAFITE] when the stored value is unknown. */
        fun resolve(argb: Int): AccentOptions =
            entries.firstOrNull { it.argb == argb } ?: GRAFITE
    }
}

/**
 * Current accent color of the app. Defaults to the graphite accent.
 */
val LocalAccentColor = compositionLocalOf { GymAccentDefault }
