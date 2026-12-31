package com.gymfiik.app.repository

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.gymfiik.app.data.update.CachedUpdate
import com.gymfiik.app.data.update.UpdateStore
import com.gymfiik.app.domain.model.Sex
import com.gymfiik.app.ui.theme.AccentOptions
import com.gymfiik.app.ui.theme.AppLanguage
import com.gymfiik.app.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

data class PrivacySettings(
    val blockScreenCapture: Boolean,
    val blockOnLaunch: Boolean,
)

/** Local-only UI preferences and managed profile-image paths. */
class SettingsRepository(private val context: Context) : UpdateStore {

    private val accentKey = intPreferencesKey("accent_argb")
    private val themeModeKey = intPreferencesKey("theme_mode")
    private val lastSeenReleaseNotesKey = intPreferencesKey("last_seen_release_notes_version")
    private val profilePhotoPathKey = stringPreferencesKey("profile_photo_path")
    private val profileBannerPathKey = stringPreferencesKey("profile_banner_path")
    private val blockScreenCaptureKey = booleanPreferencesKey("block_screen_capture")
    private val blockOnLaunchKey = booleanPreferencesKey("block_on_launch")

    private val displayNameKey = stringPreferencesKey("profile_display_name")
    private val profileAgeKey = intPreferencesKey("profile_age")
    private val profileSexKey = stringPreferencesKey("profile_sex")
    private val profileFrameTierKey = intPreferencesKey("profile_frame_tier")
    private val profileTitleKey = stringPreferencesKey("profile_title")
    private val featuredMedalLevelKey = intPreferencesKey("featured_medal_level")
    private val weeklyGoalKey = intPreferencesKey("weekly_goal_sessions")
    private val warmupSetsCountForRankingKey = booleanPreferencesKey("warmup_sets_count_for_ranking")
    private val trainingWeekdaysMaskKey = intPreferencesKey("training_weekdays_mask")
    private val petOffsetXKey = floatPreferencesKey("pet_offset_x")
    private val petOffsetYKey = floatPreferencesKey("pet_offset_y")
    private val appLanguageKey = stringPreferencesKey("app_language")
    private val onboardingCompletedVersionKey = intPreferencesKey("onboarding_completed_version")
    private val onboardingCompletedKey = booleanPreferencesKey("onboarding_completed")

    private val updateChecksEnabledKey = booleanPreferencesKey("update_checks_enabled")
    private val lastUpdateCheckAtKey = longPreferencesKey("last_update_check_at")
    private val dismissedUpdateVersionKey = stringPreferencesKey("dismissed_update_version")
    private val availableUpdateVersionKey = stringPreferencesKey("available_update_version")
    private val availableUpdateDownloadUrlKey = stringPreferencesKey("available_update_download_url")
    private val availableUpdateHtmlUrlKey = stringPreferencesKey("available_update_html_url")
    private val availableUpdateNotesKey = stringPreferencesKey("available_update_notes")
    private val availableUpdateSizeKey = longPreferencesKey("available_update_size")

    private val workoutRemindersEnabledKey = booleanPreferencesKey("workout_reminders_enabled")
    private val backupReminderEnabledKey = booleanPreferencesKey("backup_reminder_enabled")
    private val lastBackupAtKey = longPreferencesKey("last_backup_at")
    private val firstLaunchAtKey = longPreferencesKey("first_launch_at")
    private val workoutReminderLastNotifiedEpochDayKey =
        longPreferencesKey("workout_reminder_last_notified_epoch_day")
    private val backupReminderLastNotifiedAtKey =
        longPreferencesKey("backup_reminder_last_notified_at")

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

    /** Nome de exibição escolhido pelo usuário (vazio = não informado). */
    val displayName: Flow<String> = context.appSettingsDataStore.data
        .map { prefs -> prefs[displayNameKey] ?: "" }

    /** Idade em anos; null = não informada. */
    val age: Flow<Int?> = context.appSettingsDataStore.data
        .map { prefs -> prefs[profileAgeKey] }

    /** Moldura de perfil escolhida (índice da faixa); null = sem moldura. */
    val profileFrameTier: Flow<Int?> = context.appSettingsDataStore.data
        .map { prefs -> prefs[profileFrameTierKey] }

    /** Título de perfil escolhido; null = nenhum. */
    val profileTitle: Flow<String?> = context.appSettingsDataStore.data
        .map { prefs -> prefs[profileTitleKey] }

    /** Medalha fixada no topo da vitrine (índice do nível); null = automática. */
    val featuredMedalLevel: Flow<Int?> = context.appSettingsDataStore.data
        .map { prefs -> prefs[featuredMedalLevelKey] }

    /** Sexo escolhido; `UNSPECIFIED` quando não informado. */
    val sex: Flow<Sex> = context.appSettingsDataStore.data
        .map { prefs -> Sex.fromStorage(prefs[profileSexKey]) }

    /**
     * Idioma escolhido pela pessoa. `AUTO` segue o sistema a cada
     * abertura; uma escolha manual (EN/PT/ES/FR/DE/IT/JA) é definitiva.
     */
    val appLanguage: Flow<AppLanguage> = context.appSettingsDataStore.data
        .map { prefs -> AppLanguage.fromStorage(prefs[appLanguageKey]) }

    /** Meta semanal de sessões concluídas (padrão 3, opções 2–5). */
    val weeklyGoalSessions: Flow<Int> = context.appSettingsDataStore.data
        .map { prefs -> prefs[weeklyGoalKey] ?: DEFAULT_WEEKLY_GOAL }

    /**
     * Séries marcadas como aquecimento contam para ranking, XP, volume,
     * recordes e progresso? Padrão: não (a meta semanal continua contando
     * o treino concluído).
     */
    val warmupSetsCountForRanking: Flow<Boolean> = context.appSettingsDataStore.data
        .map { prefs -> prefs[warmupSetsCountForRankingKey] ?: DEFAULT_WARMUP_SETS_COUNT_FOR_RANKING }

    /**
     * Posição normalizada (0..1) do pet da sessão dentro da área livre.
     * Padrão bottom-right (1, 1); fica salva entre treinos.
     */
    val petOffset: Flow<Pair<Float, Float>> = context.appSettingsDataStore.data
        .map { prefs ->
            val x = (prefs[petOffsetXKey] ?: DEFAULT_PET_OFFSET_X).coerceIn(0f, 1f)
            val y = (prefs[petOffsetYKey] ?: DEFAULT_PET_OFFSET_Y).coerceIn(0f, 1f)
            x to y
        }

    /** Máscara de bits dos dias de treino (0 = não escolhida). */
    val trainingWeekdaysMask: Flow<Int> = context.appSettingsDataStore.data
        .map { prefs -> prefs[trainingWeekdaysMaskKey] ?: 0 }

    /** Lembretes locais de treino nos dias da ficha (opt-in, offline). */
    val workoutRemindersEnabled: Flow<Boolean> = context.appSettingsDataStore.data
        .map { prefs -> prefs[workoutRemindersEnabledKey] ?: false }

    /** Aviso local quando o último backup fica atrasado (opt-in, offline). */
    val backupReminderEnabled: Flow<Boolean> = context.appSettingsDataStore.data
        .map { prefs -> prefs[backupReminderEnabledKey] ?: false }

    /** Momento do último backup manual salvo com sucesso; null = nunca. */
    val lastBackupAt: Flow<Long?> = context.appSettingsDataStore.data
        .map { prefs -> prefs[lastBackupAtKey] }

    /** Primeiro uso registrado (referência para avisar quando nunca houve backup). */
    val firstLaunchAt: Flow<Long?> = context.appSettingsDataStore.data
        .map { prefs -> prefs[firstLaunchAtKey] }

    /** Dia (epochDay) do último lembrete de treino exibido. */
    val workoutReminderLastNotifiedEpochDay: Flow<Long?> = context.appSettingsDataStore.data
        .map { prefs -> prefs[workoutReminderLastNotifiedEpochDayKey] }

    /** Momento do último aviso de backup atrasado exibido. */
    val backupReminderLastNotifiedAt: Flow<Long?> = context.appSettingsDataStore.data
        .map { prefs -> prefs[backupReminderLastNotifiedAtKey] }

    /** Última versão (versionCode) que concluiu a configuração inicial. */
    val onboardingCompletedVersion: Flow<Int> = context.appSettingsDataStore.data
        .map { prefs -> prefs[onboardingCompletedVersionKey] ?: 0 }

    /**
     * A configuração inicial já foi concluída (ou pulada) alguma vez?
     * É uma vez só na vida do aparelho: atualizar o app nunca reabre.
     */
    val onboardingCompleted: Flow<Boolean> = context.appSettingsDataStore.data
        .map { prefs -> prefs[onboardingCompletedKey] ?: false }

    override val updateChecksEnabled: Flow<Boolean> = context.appSettingsDataStore.data
        .map { prefs -> prefs[updateChecksEnabledKey] ?: DEFAULT_UPDATE_CHECKS_ENABLED }

    override val lastUpdateCheckAt: Flow<Long> = context.appSettingsDataStore.data
        .map { prefs -> prefs[lastUpdateCheckAtKey] ?: 0L }

    override val dismissedUpdateVersion: Flow<String?> = context.appSettingsDataStore.data
        .map { prefs -> prefs[dismissedUpdateVersionKey] }

    override val availableUpdate: Flow<CachedUpdate?> = context.appSettingsDataStore.data
        .map { prefs ->
            val version = prefs[availableUpdateVersionKey]
            val url = prefs[availableUpdateDownloadUrlKey]
            if (version.isNullOrBlank() || url.isNullOrBlank()) {
                null
            } else {
                CachedUpdate(
                    versionName = version,
                    downloadUrl = url,
                    htmlUrl = prefs[availableUpdateHtmlUrlKey] ?: "",
                    notes = prefs[availableUpdateNotesKey] ?: "",
                    sizeBytes = prefs[availableUpdateSizeKey]?.takeIf { it > 0L },
                )
            }
        }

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

    suspend fun setWeeklyGoalSessions(goal: Int) {
        require(goal in WEEKLY_GOAL_OPTIONS) { "Meta semanal inválida" }
        context.appSettingsDataStore.edit { prefs -> prefs[weeklyGoalKey] = goal }
    }

    suspend fun setWarmupSetsCountForRanking(enabled: Boolean) {
        context.appSettingsDataStore.edit { prefs -> prefs[warmupSetsCountForRankingKey] = enabled }
    }

    suspend fun setPetOffset(normalizedX: Float, normalizedY: Float) {
        context.appSettingsDataStore.edit { prefs ->
            prefs[petOffsetXKey] = normalizedX.coerceIn(0f, 1f)
            prefs[petOffsetYKey] = normalizedY.coerceIn(0f, 1f)
        }
    }

    suspend fun resetPetOffset() {
        context.appSettingsDataStore.edit { prefs ->
            prefs.remove(petOffsetXKey)
            prefs.remove(petOffsetYKey)
        }
    }

    suspend fun setTrainingWeekdaysMask(mask: Int) {
        context.appSettingsDataStore.edit { prefs -> prefs[trainingWeekdaysMaskKey] = mask }
    }

    suspend fun setAppLanguage(language: AppLanguage) {
        context.appSettingsDataStore.edit { prefs -> prefs[appLanguageKey] = language.storageValue }
        // Espelho síncrono lido no attachBaseContext de cada Activity:
        // sem ele, o reinício de idioma recarregaria com o locale antigo.
        com.gymfiik.app.GymLocale.save(context, language)
    }

    suspend fun setDisplayName(name: String) {
        context.appSettingsDataStore.edit { prefs -> prefs[displayNameKey] = name }
    }

    suspend fun setAge(age: Int?) {
        context.appSettingsDataStore.edit { prefs ->
            if (age == null || age <= 0) prefs.remove(profileAgeKey) else prefs[profileAgeKey] = age
        }
    }

    suspend fun setProfileFrameTier(tierIndex: Int?) {
        context.appSettingsDataStore.edit { prefs ->
            if (tierIndex == null) prefs.remove(profileFrameTierKey)
            else prefs[profileFrameTierKey] = tierIndex
        }
    }

    suspend fun setProfileTitle(titleId: String?) {
        context.appSettingsDataStore.edit { prefs ->
            if (titleId.isNullOrBlank()) prefs.remove(profileTitleKey)
            else prefs[profileTitleKey] = titleId
        }
    }

    suspend fun setFeaturedMedalLevel(levelIndex: Int?) {
        context.appSettingsDataStore.edit { prefs ->
            if (levelIndex == null) prefs.remove(featuredMedalLevelKey)
            else prefs[featuredMedalLevelKey] = levelIndex
        }
    }

    suspend fun setSex(sex: Sex) {
        context.appSettingsDataStore.edit { prefs -> prefs[profileSexKey] = sex.name }
    }

    suspend fun setOnboardingCompletedVersion(version: Int) {
        context.appSettingsDataStore.edit { prefs -> prefs[onboardingCompletedVersionKey] = version }
    }

    suspend fun setWorkoutRemindersEnabled(enabled: Boolean) {
        val prefs = context.appSettingsDataStore.edit { p -> p[workoutRemindersEnabledKey] = enabled }
        com.gymfiik.app.data.reminder.ReminderScheduler.sync(
            context = context,
            workoutRemindersEnabled = prefs[workoutRemindersEnabledKey] ?: false,
            backupReminderEnabled = prefs[backupReminderEnabledKey] ?: false,
        )
    }

    suspend fun setBackupReminderEnabled(enabled: Boolean) {
        val prefs = context.appSettingsDataStore.edit { p -> p[backupReminderEnabledKey] = enabled }
        com.gymfiik.app.data.reminder.ReminderScheduler.sync(
            context = context,
            workoutRemindersEnabled = prefs[workoutRemindersEnabledKey] ?: false,
            backupReminderEnabled = prefs[backupReminderEnabledKey] ?: false,
        )
    }

    suspend fun setLastBackupAt(atMillis: Long) {
        context.appSettingsDataStore.edit { prefs -> prefs[lastBackupAtKey] = atMillis }
    }

    suspend fun ensureFirstLaunchAt(atMillis: Long) {
        context.appSettingsDataStore.edit { prefs ->
            if (prefs[firstLaunchAtKey] == null) prefs[firstLaunchAtKey] = atMillis
        }
    }

    suspend fun setWorkoutReminderLastNotifiedEpochDay(epochDay: Long) {
        context.appSettingsDataStore.edit { prefs ->
            prefs[workoutReminderLastNotifiedEpochDayKey] = epochDay
        }
    }

    suspend fun setBackupReminderLastNotifiedAt(atMillis: Long) {
        context.appSettingsDataStore.edit { prefs ->
            prefs[backupReminderLastNotifiedAtKey] = atMillis
        }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.appSettingsDataStore.edit { prefs -> prefs[onboardingCompletedKey] = completed }
    }

    override suspend fun setUpdateChecksEnabled(enabled: Boolean) {
        context.appSettingsDataStore.edit { prefs -> prefs[updateChecksEnabledKey] = enabled }
    }

    override suspend fun setLastUpdateCheckAt(atMillis: Long) {
        context.appSettingsDataStore.edit { prefs -> prefs[lastUpdateCheckAtKey] = atMillis }
    }

    override suspend fun setDismissedUpdateVersion(versionName: String?) {
        context.appSettingsDataStore.edit { prefs ->
            if (versionName == null) prefs.remove(dismissedUpdateVersionKey)
            else prefs[dismissedUpdateVersionKey] = versionName
        }
    }

    override suspend fun setAvailableUpdate(update: CachedUpdate?) {
        context.appSettingsDataStore.edit { prefs ->
            if (update == null) {
                prefs.remove(availableUpdateVersionKey)
                prefs.remove(availableUpdateDownloadUrlKey)
                prefs.remove(availableUpdateHtmlUrlKey)
                prefs.remove(availableUpdateNotesKey)
                prefs.remove(availableUpdateSizeKey)
            } else {
                prefs[availableUpdateVersionKey] = update.versionName
                prefs[availableUpdateDownloadUrlKey] = update.downloadUrl
                prefs[availableUpdateHtmlUrlKey] = update.htmlUrl
                prefs[availableUpdateNotesKey] = update.notes
                if (update.sizeBytes != null) {
                    prefs[availableUpdateSizeKey] = update.sizeBytes
                } else {
                    prefs.remove(availableUpdateSizeKey)
                }
            }
        }
    }

    companion object {
        const val DEFAULT_BLOCK_SCREEN_CAPTURE = false
        const val DEFAULT_BLOCK_ON_LAUNCH = false
        const val DEFAULT_UPDATE_CHECKS_ENABLED = true
        const val DEFAULT_WEEKLY_GOAL = 3
        const val DEFAULT_WARMUP_SETS_COUNT_FOR_RANKING = false
        const val DEFAULT_PET_OFFSET_X = 1f
        const val DEFAULT_PET_OFFSET_Y = 1f
        val WEEKLY_GOAL_OPTIONS = listOf(2, 3, 4, 5)
    }
}
