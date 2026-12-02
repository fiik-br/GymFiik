package com.gymfiik.app.data.backup

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.gymfiik.app.repository.appSettingsDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** Configuração e último resultado do backup automático no DataStore do app. */
class AutoBackupPreferences(private val context: Context) : AutoBackupSettingsStore {

    private val enabledKey = booleanPreferencesKey("auto_backup_enabled")
    private val folderUriKey = stringPreferencesKey("auto_backup_folder_uri")
    private val intervalDaysKey = intPreferencesKey("auto_backup_interval_days")
    private val lastRunAtKey = longPreferencesKey("auto_backup_last_run_at")
    private val lastFileNameKey = stringPreferencesKey("auto_backup_last_file_name")
    private val lastOutcomeKey = stringPreferencesKey("auto_backup_last_outcome")
    private val lastDetailKey = stringPreferencesKey("auto_backup_last_detail")

    override val config: Flow<AutoBackupConfig> = context.appSettingsDataStore.data.map { prefs ->
        AutoBackupConfig(
            enabled = prefs[enabledKey] ?: false,
            folderUri = prefs[folderUriKey],
            intervalDays = prefs[intervalDaysKey] ?: AutoBackupConfig.DEFAULT_INTERVAL_DAYS,
        )
    }

    override val lastRun: Flow<AutoBackupRun?> = context.appSettingsDataStore.data.map { prefs ->
        val at = prefs[lastRunAtKey] ?: return@map null
        val outcome = runCatching {
            AutoBackupOutcome.valueOf(prefs[lastOutcomeKey] ?: AutoBackupOutcome.FAILED.name)
        }.getOrDefault(AutoBackupOutcome.FAILED)
        AutoBackupRun(at, prefs[lastFileNameKey] ?: "", outcome, prefs[lastDetailKey])
    }

    override suspend fun snapshot(): AutoBackupConfig = config.first()

    override suspend fun setEnabled(enabled: Boolean) {
        context.appSettingsDataStore.edit { prefs -> prefs[enabledKey] = enabled }
    }

    override suspend fun setFolderUri(uri: String?) {
        context.appSettingsDataStore.edit { prefs ->
            if (uri == null) prefs.remove(folderUriKey) else prefs[folderUriKey] = uri
        }
    }

    override suspend fun setIntervalDays(days: Int) {
        require(days > 0) { "O intervalo deve ser positivo" }
        context.appSettingsDataStore.edit { prefs -> prefs[intervalDaysKey] = days }
    }

    override suspend fun recordRun(run: AutoBackupRun) {
        context.appSettingsDataStore.edit { prefs ->
            prefs[lastRunAtKey] = run.at
            prefs[lastFileNameKey] = run.fileName
            prefs[lastOutcomeKey] = run.outcome.name
            if (run.detail == null) prefs.remove(lastDetailKey) else prefs[lastDetailKey] = run.detail
        }
    }
}
