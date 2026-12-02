package com.gymfiik.app.repository

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.gymfiik.app.ui.theme.AccentOptions
import com.gymfiik.app.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

data class PrivacySettings(
    val blockScreenCapture: Boolean,
    val blockOnLaunch: Boolean,
)

/** Local-only UI preferences and managed profile-image paths. */
class SettingsRepository(private val context: Context) {

    private val accentKey = intPreferencesKey("accent_argb")
    private val themeModeKey = intPreferencesKey("theme_mode")
    private val lastSeenReleaseNotesKey = intPreferencesKey("last_seen_release_notes_version")
    private val profilePhotoPathKey = stringPreferencesKey("profile_photo_path")
    private val profileBannerPathKey = stringPreferencesKey("profile_banner_path")
    private val blockScreenCaptureKey = booleanPreferencesKey("block_screen_capture")
    private val blockOnLaunchKey = booleanPreferencesKey("block_on_launch")

    val accentArgb: Flow<Int> = context.appSettingsDataStore.data
        .map { prefs -> prefs[accentKey] ?: AccentOptions.GRAFITE.argb }

    val themeMode: Flow<ThemeMode> = context.appSettingsDataStore.data
        .map { prefs -> ThemeMode.fromValue(prefs[themeModeKey] ?: ThemeMode.LIGHT.storageValue) }

    val lastSeenReleaseNotesVersion: Flow<Int?> = context.appSettingsDataStore.data
        .map { prefs -> prefs[lastSeenReleaseNotesKey] }

    val profilePhotoPath: Flow<String?> = context.appSettingsDataStore.data
        .map { prefs -> prefs[profilePhotoPathKey] }

    val profileBannerPath: Flow<String?> = context.appSettingsDataStore.data
        .map { prefs -> prefs[profileBannerPathKey] }

    val blockScreenCapture: Flow<Boolean> = context.appSettingsDataStore.data
        .map { prefs -> prefs[blockScreenCaptureKey] ?: DEFAULT_BLOCK_SCREEN_CAPTURE }

    val blockOnLaunch: Flow<Boolean> = context.appSettingsDataStore.data
        .map { prefs -> prefs[blockOnLaunchKey] ?: DEFAULT_BLOCK_ON_LAUNCH }

    suspend fun privacySnapshot(): PrivacySettings = context.appSettingsDataStore.data
        .map { prefs ->
            PrivacySettings(
                blockScreenCapture = prefs[blockScreenCaptureKey] ?: DEFAULT_BLOCK_SCREEN_CAPTURE,
                blockOnLaunch = prefs[blockOnLaunchKey] ?: DEFAULT_BLOCK_ON_LAUNCH,
            )
        }
        .first()

    suspend fun setAccentArgb(argb: Int) {
        context.appSettingsDataStore.edit { prefs -> prefs[accentKey] = argb }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.appSettingsDataStore.edit { prefs -> prefs[themeModeKey] = mode.storageValue }
    }

    suspend fun setLastSeenReleaseNotesVersion(version: Int) {
        context.appSettingsDataStore.edit { prefs -> prefs[lastSeenReleaseNotesKey] = version }
    }

    suspend fun setProfilePhotoPath(path: String?) {
        context.appSettingsDataStore.edit { prefs ->
            if (path == null) prefs.remove(profilePhotoPathKey) else prefs[profilePhotoPathKey] = path
        }
    }

    suspend fun setProfileBannerPath(path: String?) {
        context.appSettingsDataStore.edit { prefs ->
            if (path == null) prefs.remove(profileBannerPathKey) else prefs[profileBannerPathKey] = path
        }
    }

    suspend fun setBlockScreenCapture(enabled: Boolean) {
        context.appSettingsDataStore.edit { prefs -> prefs[blockScreenCaptureKey] = enabled }
    }

    suspend fun setBlockOnLaunch(enabled: Boolean) {
        context.appSettingsDataStore.edit { prefs -> prefs[blockOnLaunchKey] = enabled }
    }

    companion object {
        const val DEFAULT_BLOCK_SCREEN_CAPTURE = false
        const val DEFAULT_BLOCK_ON_LAUNCH = false
    }
}
