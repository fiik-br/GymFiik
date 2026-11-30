package com.gymfiik.app.repository

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.gymfiik.app.ui.theme.AccentOptions
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "gymfiik_settings")

/** Local-only UI preferences and managed profile-image paths. */
class SettingsRepository(private val context: Context) {

    private val accentKey = intPreferencesKey("accent_argb")
    private val lastSeenReleaseNotesKey = intPreferencesKey("last_seen_release_notes_version")
    private val profilePhotoPathKey = stringPreferencesKey("profile_photo_path")
    private val profileBannerPathKey = stringPreferencesKey("profile_banner_path")

    val accentArgb: Flow<Int> = context.settingsDataStore.data
        .map { prefs -> prefs[accentKey] ?: AccentOptions.FORJA.argb }

    val lastSeenReleaseNotesVersion: Flow<Int?> = context.settingsDataStore.data
        .map { prefs -> prefs[lastSeenReleaseNotesKey] }

    val profilePhotoPath: Flow<String?> = context.settingsDataStore.data
        .map { prefs -> prefs[profilePhotoPathKey] }

    val profileBannerPath: Flow<String?> = context.settingsDataStore.data
        .map { prefs -> prefs[profileBannerPathKey] }

    suspend fun setAccentArgb(argb: Int) {
        context.settingsDataStore.edit { prefs -> prefs[accentKey] = argb }
    }

    suspend fun setLastSeenReleaseNotesVersion(version: Int) {
        context.settingsDataStore.edit { prefs -> prefs[lastSeenReleaseNotesKey] = version }
    }

    suspend fun setProfilePhotoPath(path: String?) {
        context.settingsDataStore.edit { prefs ->
            if (path == null) prefs.remove(profilePhotoPathKey) else prefs[profilePhotoPathKey] = path
        }
    }

    suspend fun setProfileBannerPath(path: String?) {
        context.settingsDataStore.edit { prefs ->
            if (path == null) prefs.remove(profileBannerPathKey) else prefs[profileBannerPathKey] = path
        }
    }
}
