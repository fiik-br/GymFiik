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
    private val lastSeenReleaseNotesKey = intPreferencesKey("last_seen_release_notes_version")

    val accentArgb: Flow<Int> = context.settingsDataStore.data
        .map { prefs -> prefs[accentKey] ?: AccentOptions.CYAN.argb }

    val lastSeenReleaseNotesVersion: Flow<Int?> = context.settingsDataStore.data
        .map { prefs -> prefs[lastSeenReleaseNotesKey] }

    suspend fun setAccentArgb(argb: Int) {
        context.settingsDataStore.edit { prefs -> prefs[accentKey] = argb }
    }

    suspend fun setLastSeenReleaseNotesVersion(version: Int) {
        context.settingsDataStore.edit { prefs -> prefs[lastSeenReleaseNotesKey] = version }
    }
}
