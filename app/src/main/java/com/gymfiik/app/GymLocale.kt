package com.gymfiik.app

import android.content.Context
import android.content.res.Configuration
import androidx.core.content.edit
import com.gymfiik.app.ui.theme.AppLanguage

/**
 * Idioma do app aplicado ao próprio processo, não só ao Compose.
 *
 * A troca de idioma grava a escolha no DataStore (via
 * [com.gymfiik.app.repository.SettingsRepository]) e espelha um valor
 * síncrono em SharedPreferences — porque `attachBaseContext` roda
 * antes de qualquer coroutine. Cada [MainActivity] (e o próprio
 * Application, para Toasts/log) embrulha seu contexto com o locale
 * escolhido; assim `stringResource`, diálogos do sistema, Toasts e
 * pickers de data seguem o idioma em **todas** as telas, não só nas
 * formatações de data/número.
 *
 * Sem escolha manual, o app segue o idioma do sistema (AUTO).
 */
object GymLocale {
    private const val PREFS_NAME = "gymfiik_locale"
    private const val KEY_LANGUAGE = "language"

    /** Espelho síncrono da escolha, lido no `attachBaseContext`. */
    fun save(context: Context, language: AppLanguage) {
        // commit (não apply): o valor precisa estar no disco antes de
        // um eventual reinício do processo ler o espelho.
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit(commit = true) {
                putString(KEY_LANGUAGE, language.storageValue)
            }
    }

    /** Escolha salva; `null` quando o app nunca gravou um idioma. */
    fun stored(context: Context): AppLanguage? =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LANGUAGE, null)
            ?.let { AppLanguage.fromStorage(it) }

    /** Contexto com o locale do app aplicado (AUTO = idioma do sistema). */
    fun wrap(context: Context): Context {
        val choice = stored(context) ?: return context
        // AUTO segue o sistema: o locale do aparelho já está aplicado.
        if (choice == AppLanguage.AUTO) return context
        val locale = choice.effectiveLocale()
        val current = context.resources.configuration.locales[0]
        if (locale.language == current.language && locale.country == current.country) {
            return context
        }
        val configuration = Configuration(context.resources.configuration)
        @Suppress("DEPRECATION")
        configuration.setLocale(locale)
        return context.createConfigurationContext(configuration)
    }
}
