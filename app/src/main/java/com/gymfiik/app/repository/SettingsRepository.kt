package com.gymfiik.app.repository

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.gymfiik.app.ui.theme.AccentOptions
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "gymfiik_settings")

/**
 * User UI preferences — local-only like everything else in the app. Today
 * it holds only the selected accent color (Mini blocos → "Cor do app");
 * the default is the original brand cyan.
 */
class SettingsRepository(private val context: Context) {

    private val accentKey = intPreferencesKey("accent_argb")

    /** Selected accent ARGB; emits [AccentOptions.CYAN] until the user picks one. */
    val accentArgb: Flow<Int> = context.settingsDataStore.data
        .map { prefs -> prefs[accentKey] ?: AccentOptions.CYAN.argb }

    suspend fun setAccentArgb(argb: Int) {
        context.settingsDataStore.edit { prefs -> prefs[accentKey] = argb }
    }
}
