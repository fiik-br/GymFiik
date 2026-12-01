package com.gymfiik.app.ui.theme

/**
 * Modo de tema do app: claro, escuro ou seguir o dispositivo.
 * Persistido em [com.gymfiik.app.repository.SettingsRepository].
 */
enum class ThemeMode(val label: String, val storageValue: Int) {
    SYSTEM("Dispositivo", 0),
    LIGHT("Branco", 1),
    DARK("Escuro", 2);

    companion object {
        fun fromValue(value: Int): ThemeMode =
            entries.firstOrNull { it.storageValue == value } ?: SYSTEM
    }
}
