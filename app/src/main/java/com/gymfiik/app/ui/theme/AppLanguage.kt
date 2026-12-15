package com.gymfiik.app.ui.theme

import java.util.Locale

/**
 * Idiomas suportados pelo app. `AUTO` = seguir o sistema a cada abertura
 * até a pessoa escolher manualmente; sem suporte detectado, inglês.
 */
enum class AppLanguage(
    val storageValue: String,
    val nativeLabel: String,
    val bcp47: String?,
) {
    AUTO("auto", "Automático (sistema)", null),
    ENGLISH("en", "English", "en"),
    PORTUGUESE("pt", "Português", "pt-BR"),
    SPANISH("es", "Español", "es"),
    FRENCH("fr", "Français", "fr"),
    GERMAN("de", "Deutsch", "de"),
    ITALIAN("it", "Italiano", "it"),
    JAPANESE("ja", "日本語", "ja");

    /** Locale efetivo desta escolha (AUTO resolve pelo sistema). */
    fun effectiveLocale(system: Locale = Locale.getDefault()): Locale =
        when (this) {
            AUTO -> resolveSystemLocale(system)
            else -> Locale.forLanguageTag(bcp47!!)
        }

    companion object {
        /** Escolhas manuais oferecidas nas telas (sem o AUTO). */
        val MANUAL_OPTIONS: List<AppLanguage> =
            entries.filter { it != AUTO }

        fun fromStorage(value: String?): AppLanguage =
            entries.firstOrNull { it.storageValue.equals(value, ignoreCase = true) } ?: AUTO

        /** Idioma do sistema, se suportado; senão, inglês (padrão global). */
        fun resolveSystemLocale(system: Locale): Locale {
            val language = system.language.lowercase(Locale.ROOT)
            val tag = system.toLanguageTag().lowercase(Locale.ROOT)
            val match = MANUAL_OPTIONS.firstOrNull { option ->
                val base = option.bcp47!!
                tag == base.lowercase(Locale.ROOT) ||
                    language == base.substringBefore('-').lowercase(Locale.ROOT)
            }
            return Locale.forLanguageTag(match?.bcp47 ?: ENGLISH.bcp47!!)
        }

        /** Idioma efetivo: escolha manual tem prioridade; AUTO segue o sistema. */
        fun effectiveLocale(
            choice: AppLanguage,
            system: Locale = Locale.getDefault(),
        ): Locale = choice.effectiveLocale(system)
    }
}
