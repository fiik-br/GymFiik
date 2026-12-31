package com.gymfiik.app.ui.screens.tabs

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.gymfiik.app.GymFiikApplication
import com.gymfiik.app.R
import com.gymfiik.app.domain.model.BodyMetricEntry
import com.gymfiik.app.domain.model.Sex
import com.gymfiik.app.domain.model.RankingProgress
import com.gymfiik.app.domain.model.SessionVolumePoint
import com.gymfiik.app.domain.model.rankingProgress
import com.gymfiik.app.domain.model.WorkoutSession
import com.gymfiik.app.domain.model.WorkoutTemplate
import com.gymfiik.app.repository.BodyMetricsRepository
import com.gymfiik.app.repository.WorkoutRepository
import com.gymfiik.app.repository.SettingsRepository
import com.gymfiik.app.ui.components.formatDateTime
import com.gymfiik.app.ui.screens.history.sessionDurationLabel
import com.gymfiik.app.ui.screens.home.lastSessionSummary
import com.gymfiik.app.ui.screens.home.ongoingSession
import com.gymfiik.app.ui.screens.home.sessionTitle
import com.gymfiik.app.ui.theme.AccentOptions
import com.gymfiik.app.ui.theme.ThemeMode
import com.gymfiik.app.ui.util.localizedString
import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.TemporalAdjusters
import kotlin.math.ceil
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Period selector of the profile volume chart. */
enum class ChartPeriod(val label: String) {
    DIA("Dia"),
    SEMANA("Semana"),
    MES("Mês"),
    ANO("Ano"),
}

data class ChartBucket(
    val label: String,
    val valueKg: Double,
)

/**
 * Buckets logged-set volume (weightKg × reps) of finished sessions for the
 * chart: 6 four-hour blocks for the day, 7 weekdays for the current week,
 * week blocks for the current month and 12 months for the current year.
 * Timestamps are interpreted in [zone] using the session start moment.
 */
internal fun bucketVolume(
    points: List<SessionVolumePoint>,
    period: ChartPeriod,
    now: ZonedDateTime,
    zone: ZoneId = now.zone,
): List<ChartBucket> {
    data class MutableBucket(val label: String, var value: Double)

    val time = { millis: Long -> Instant.ofEpochMilli(millis).atZone(zone) }
    return when (period) {
        ChartPeriod.DIA -> {
            val labels = listOf("0h", "4h", "8h", "12h", "16h", "20h")
            val buckets = labels.map { MutableBucket(it, 0.0) }
            val dayStart = now.toLocalDate().atStartOfDay(zone)
            points.forEach { point ->
                val t = time(point.startedAt)
                if (!t.isBefore(dayStart) && t.isBefore(dayStart.plusDays(1))) {
                    buckets[t.hour / 4].value += point.weightKg * point.reps
                }
            }
            buckets
        }
        ChartPeriod.SEMANA -> {
            val labels = listOf("Seg", "Ter", "Qua", "Qui", "Sex", "Sáb", "Dom")
            val buckets = labels.map { MutableBucket(it, 0.0) }
            val weekStart = now.toLocalDate()
                .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                .atStartOfDay(zone)
            val weekEnd = weekStart.plusDays(7)
            points.forEach { point ->
                val t = time(point.startedAt)
                if (!t.isBefore(weekStart) && t.isBefore(weekEnd)) {
                    val index = (t.dayOfWeek.value - DayOfWeek.MONDAY.value)
                    buckets[index].value += point.weightKg * point.reps
                }
            }
            buckets
        }
        ChartPeriod.MES -> {
            val monthStart = now.toLocalDate().withDayOfMonth(1).atStartOfDay(zone)
            val monthEnd = monthStart.plusMonths(1)
            val bucketCount = ceil(now.toLocalDate().lengthOfMonth() / 7.0).toInt()
            val buckets = (1..bucketCount).map { MutableBucket("Sem $it", 0.0) }
            points.forEach { point ->
                val t = time(point.startedAt)
                if (!t.isBefore(monthStart) && t.isBefore(monthEnd)) {
                    buckets[(t.dayOfMonth - 1) / 7].value += point.weightKg * point.reps
                }
            }
            buckets
        }
        ChartPeriod.ANO -> {
            val labels = listOf("Jan", "Fev", "Mar", "Abr", "Mai", "Jun", "Jul", "Ago", "Set", "Out", "Nov", "Dez")
            val buckets = labels.map { MutableBucket(it, 0.0) }
            val yearStart = now.toLocalDate().withDayOfYear(1).atStartOfDay(zone)
            val yearEnd = yearStart.plusYears(1)
            points.forEach { point ->
                val t = time(point.startedAt)
                if (!t.isBefore(yearStart) && t.isBefore(yearEnd)) {
                    buckets[t.monthValue - 1].value += point.weightKg * point.reps
                }
            }
            buckets
        }
    }.map { ChartBucket(it.label, it.value) }
}

/** Finished sessions that fall inside the same window the chart shows. */
internal fun countSessionsInPeriod(
    sessions: List<WorkoutSession>,
    period: ChartPeriod,
    now: ZonedDateTime,
): Int {
    val zone = now.zone
    val (start, end) = periodWindow(period, now)
    return sessions.count { session ->
        session.finishedAt != null &&
            !Instant.ofEpochMilli(session.startedAt).atZone(zone).isBefore(start) &&
            Instant.ofEpochMilli(session.startedAt).atZone(zone).isBefore(end)
    }
}

/**
 * Start (inclusive) and end (exclusive) of the window a [ChartPeriod]
 * covers, in the zone of [now].
 */
internal fun periodWindow(
    period: ChartPeriod,
    now: ZonedDateTime,
): Pair<ZonedDateTime, ZonedDateTime> {
    val zone = now.zone
    return when (period) {
        ChartPeriod.DIA -> now.toLocalDate().atStartOfDay(zone) to
            now.toLocalDate().plusDays(1).atStartOfDay(zone)
        ChartPeriod.SEMANA -> {
            val weekStart = now.toLocalDate()
                .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                .atStartOfDay(zone)
            weekStart to weekStart.plusDays(7)
        }
        ChartPeriod.MES -> {
            val monthStart = now.toLocalDate().withDayOfMonth(1).atStartOfDay(zone)
            monthStart to monthStart.plusMonths(1)
        }
        ChartPeriod.ANO -> {
            val yearStart = now.toLocalDate().withDayOfYear(1).atStartOfDay(zone)
            yearStart to yearStart.plusYears(1)
        }
    }
}

/** One finished session of the period, summarized for the details sheet. */
data class SessionDetailLine(
    val sessionId: Long,
    val title: String,
    val dateLabel: String,
    val durationLabel: String,
    val volumeKg: Double,
)

/** Everything the chart details sheet shows about the selected period. */
data class PeriodDetail(
    val totalVolumeKg: Double,
    val sessionCount: Int,
    val avgSessionMinutes: Double,
    val bestBucket: ChartBucket?,
    val topExercises: List<Pair<String, Double>>,
    val sessions: List<SessionDetailLine>,
)

/**
 * Full breakdown of the selected period: totals, average session
 * duration, the strongest bucket, the top exercises by volume and the
 * session-by-session list. Sessions count only when finished inside the
 * window; volume comes from the logged sets of those sessions.
 */
internal fun computePeriodDetail(
    points: List<SessionVolumePoint>,
    sessions: List<WorkoutSession>,
    templatesById: Map<Long, WorkoutTemplate>,
    period: ChartPeriod,
    now: ZonedDateTime,
): PeriodDetail {
    val zone = now.zone
    val (start, end) = periodWindow(period, now)
    fun inWindow(millis: Long): Boolean {
        val t = Instant.ofEpochMilli(millis).atZone(zone)
        return !t.isBefore(start) && t.isBefore(end)
    }

    val windowPoints = points.filter { inWindow(it.startedAt) }
    val volumeBySession = windowPoints
        .groupBy { it.sessionId }
        .mapValues { (_, pts) -> pts.sumOf { it.weightKg * it.reps } }
    val windowSessions = sessions
        .filter { it.finishedAt != null && inWindow(it.startedAt) }
        .sortedByDescending { it.startedAt }

    val topExercises = windowPoints
        .groupBy { it.exerciseName ?: "Exercício removido" }
        .map { (name, pts) -> name to pts.sumOf { it.weightKg * it.reps } }
        .sortedByDescending { it.second }
        .take(5)

    val avgMinutes = windowSessions
        .mapNotNull { s -> s.finishedAt?.let { (it - s.startedAt) / 60_000.0 } }
        .takeIf { it.isNotEmpty() }
        ?.average() ?: 0.0

    val lines = windowSessions.map { session ->
        SessionDetailLine(
            sessionId = session.id,
            title = sessionTitle(session, templatesById),
            dateLabel = formatDateTime(session.startedAt),
            durationLabel = sessionDurationLabel(session.startedAt, session.finishedAt) ?: "—",
            volumeKg = volumeBySession[session.id] ?: 0.0,
        )
    }

    return PeriodDetail(
        totalVolumeKg = windowPoints.sumOf { it.weightKg * it.reps },
        sessionCount = windowSessions.size,
        avgSessionMinutes = avgMinutes,
        bestBucket = bucketVolume(points, period, now).maxByOrNull { it.valueKg }
            ?.takeIf { it.valueKg > 0 },
        topExercises = topExercises,
        sessions = lines,
    )
}

data class ProfileUiState(
    val loaded: Boolean = false,
    val ongoing: WorkoutSession? = null,
    val lastSession: WorkoutSession? = null,
    val lastSessionTitle: String? = null,
    val activeTemplates: List<WorkoutTemplate> = emptyList(),
    val latestBodyMetric: BodyMetricEntry? = null,
    val sessions: List<WorkoutSession> = emptyList(),
    val volumePoints: List<SessionVolumePoint> = emptyList(),
    val ranking: RankingProgress = rankingProgress(0),
    val achievements: List<com.gymfiik.app.domain.model.Achievement> = emptyList(),
    val monthlyRecap: com.gymfiik.app.domain.model.MonthlyRecap? = null,
)

/**
 * Profile screen state: same local data the rest of the app uses (no
 * backend), plus the volume points feeding the training chart and the
 * persisted accent color selected in "Cor do app".
 */
class ProfileViewModel(
    private val workoutRepository: WorkoutRepository,
    private val bodyMetricsRepository: BodyMetricsRepository,
    private val settingsRepository: SettingsRepository,
    private val dailyRepository: com.gymfiik.app.repository.DailyRepository? = null,
    private val challengeRepository: com.gymfiik.app.repository.ChallengeRepository? = null,
    private val application: Application? = null,
) : ViewModel() {

    /** ARGB of the accent chosen in "Cor do app". */
    val currentAccentArgb: StateFlow<Int> = settingsRepository.accentArgb
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AccentOptions.GRAFITE.argb)

    /** Modo de tema escolhido em "Cor do app". */
    val currentThemeMode: StateFlow<ThemeMode> = settingsRepository.themeMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ThemeMode.LIGHT)

    val blockScreenCapture: StateFlow<Boolean> = settingsRepository.blockScreenCapture
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            SettingsRepository.DEFAULT_BLOCK_SCREEN_CAPTURE,
        )

    val blockOnLaunch: StateFlow<Boolean> = settingsRepository.blockOnLaunch
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            SettingsRepository.DEFAULT_BLOCK_ON_LAUNCH,
        )

    /** Persists the picked accent; MainActivity applies it app-wide. */
    fun setAccent(argb: Int) {
        viewModelScope.launch { settingsRepository.setAccentArgb(argb) }
    }

    /** Persists the chosen theme mode; MainActivity applies it app-wide. */
    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    }

    /** Nome de exibição escolhido pelo usuário. */
    val displayName: StateFlow<String> = settingsRepository.displayName
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "")

    /** Idade em anos; null = não informada. */
    val age: StateFlow<Int?> = settingsRepository.age
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Sexo escolhido; `UNSPECIFIED` = não informado. */
    val sex: StateFlow<Sex> = settingsRepository.sex
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Sex.UNSPECIFIED)

    fun setDisplayName(name: String) {
        viewModelScope.launch { settingsRepository.setDisplayName(name) }
    }

    fun setAge(age: Int?) {
        viewModelScope.launch { settingsRepository.setAge(age) }
    }

    fun setSex(sex: Sex) {
        viewModelScope.launch { settingsRepository.setSex(sex) }
    }

    /** Índice da faixa da moldura de perfil escolhida; null = sem moldura. */
    val profileFrameTier: StateFlow<Int?> = settingsRepository.profileFrameTier
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Título de perfil escolhido; null = nenhum. */
    val profileTitle: StateFlow<String?> = settingsRepository.profileTitle
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Medalha fixada no topo da vitrine; null = automática (nível atual). */
    val featuredMedalLevel: StateFlow<Int?> = settingsRepository.featuredMedalLevel
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setProfileFrameTier(tierIndex: Int?) {
        viewModelScope.launch { settingsRepository.setProfileFrameTier(tierIndex) }
    }

    fun setProfileTitle(titleId: String?) {
        viewModelScope.launch { settingsRepository.setProfileTitle(titleId) }
    }

    fun setFeaturedMedalLevel(levelIndex: Int?) {
        viewModelScope.launch { settingsRepository.setFeaturedMedalLevel(levelIndex) }
    }

    /** Meta semanal de sessões concluídas (2–5). */
    val weeklyGoal: StateFlow<Int> = settingsRepository.weeklyGoalSessions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 3)

    fun weeklyGoalValue(): Int = weeklyGoal.value

    fun setWeeklyGoal(goal: Int) {
        viewModelScope.launch { settingsRepository.setWeeklyGoalSessions(goal) }
    }

    /** Séries de aquecimento contam para ranking/XP/volume/recordes/progresso? */
    val warmupSetsCountForRanking: StateFlow<Boolean> =
        settingsRepository.warmupSetsCountForRanking
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5_000),
                SettingsRepository.DEFAULT_WARMUP_SETS_COUNT_FOR_RANKING,
            )

    fun setWarmupSetsCountForRanking(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setWarmupSetsCountForRanking(enabled) }
    }

    /** Máscara de bits dos dias de treino (0 = não escolhida). */
    val trainingDaysMask: StateFlow<Int> =
        settingsRepository.trainingWeekdaysMask
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    /** Liga/desliga um dia como dia de treino (a sequência pula descansos). */
    fun toggleTrainingDay(day: java.time.DayOfWeek) {
        viewModelScope.launch {
            val current = settingsRepository.trainingWeekdaysMask.first()
            settingsRepository.setTrainingWeekdaysMask(
                com.gymfiik.app.domain.model.TrainingWeekdays.toggle(current, day),
            )
        }
    }

    /** Lembretes locais de treino nos dias da ficha (opt-in, offline). */
    val workoutRemindersEnabled: StateFlow<Boolean> = settingsRepository.workoutRemindersEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    fun setWorkoutRemindersEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setWorkoutRemindersEnabled(enabled) }
    }

    /** Aviso local de backup atrasado (opt-in, offline). */
    val backupReminderEnabled: StateFlow<Boolean> = settingsRepository.backupReminderEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    fun setBackupReminderEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setBackupReminderEnabled(enabled) }
    }

    /** Idioma do app (AUTO = seguir o sistema a cada abertura). */
    val appLanguage: StateFlow<com.gymfiik.app.ui.theme.AppLanguage> =
        settingsRepository.appLanguage
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), com.gymfiik.app.ui.theme.AppLanguage.AUTO)

    fun setAppLanguage(language: com.gymfiik.app.ui.theme.AppLanguage) {
        viewModelScope.launch { settingsRepository.setAppLanguage(language) }
    }

    fun setBlockScreenCapture(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setBlockScreenCapture(enabled) }
    }

    fun setBlockOnLaunch(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setBlockOnLaunch(enabled) }
    }

    val state: StateFlow<ProfileUiState> = combine(
        workoutRepository.observeSessions(),
        workoutRepository.observeAllTemplates(),
        bodyMetricsRepository.observeEntries(),
        workoutRepository.observeSessionVolume(),
        workoutRepository.observeRankingPoints(),
    ) { sessions, templates, entries, volume, rankingPoints ->
        val ongoing = ongoingSession(sessions)
        val last = lastSessionSummary(sessions, ongoing)
        ProfileUiState(
            loaded = true,
            ongoing = ongoing,
            lastSession = last,
            lastSessionTitle = last?.let {
                sessionTitle(
                    it,
                    templates.associateBy { template -> template.id },
                    templateFallback = { id ->
                        application.localizedString(
                            R.string.template_fallback_name,
                            "Ficha #%1\$d",
                            id,
                        )
                    },
                    freeWorkoutLabel = application.localizedString(
                        R.string.session_free_workout,
                        "Treino livre",
                    ),
                )
            },
            activeTemplates = templates.filter { it.active },
            latestBodyMetric = entries.firstOrNull(),
            sessions = sessions,
            volumePoints = volume,
            ranking = rankingProgress(rankingPoints),
        )
    }.combine(dailyRepository?.let { dailyAchievementsFlow(it) } ?: kotlinx.coroutines.flow.flowOf(emptyList())) { state, achievements ->
        state.copy(achievements = achievements)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProfileUiState())

    private fun dailyAchievementsFlow(
        daily: com.gymfiik.app.repository.DailyRepository,
    ): kotlinx.coroutines.flow.Flow<List<com.gymfiik.app.domain.model.Achievement>> =
        combine(
            workoutRepository.observeSessions(),
            workoutRepository.observeSessionVolume(),
            daily.observeCompletions(),
            daily.observeWater(java.time.LocalDate.now()),
        ) { sessions, volume, completions, _ ->
            val bySession = volume.groupBy { it.sessionId }
            val triples = sessions.map { session ->
                Triple(
                    session.startedAt,
                    session.finishedAt,
                    bySession[session.id].orEmpty().map { point ->
                        com.gymfiik.app.domain.model.WorkoutSet(
                            sessionExerciseId = point.sessionId,
                            setNumber = 1,
                            reps = point.reps,
                            weightKg = point.weightKg,
                        )
                    },
                )
            }
            val waterByDate = emptyMap<java.time.LocalDate, Int>()
            val recap = com.gymfiik.app.domain.model.buildMonthlyRecap(
                month = java.time.YearMonth.now(),
                sessions = triples,
                waterByDate = waterByDate,
                waterGoalMl = 2_000,
                tasksCompletedInMonth = completions.count {
                    java.time.YearMonth.from(it.date) == java.time.YearMonth.now()
                },
                currentPoints = 0L,
            )
            // A retrospectiva usa o total real do ranking no combine final;
            // aqui só os marcos de jornada.
            @Suppress("UNUSED_EXPRESSION")
            recap
            com.gymfiik.app.domain.model.buildAchievements(triples)
        }

    /** XP acumulado: combustível do Companheiro (tarefas, marcos, baús). */
    val totalXp: StateFlow<Int> =
        workoutRepository.observeTotalXp()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    /** Sequência semanal amigável (semanas, nunca dias corridos). */
    val weeklyStreak: StateFlow<com.gymfiik.app.domain.model.WeeklyStreakState> =
        combine(
            workoutRepository.observeSessions(),
            dailyRepository?.observeAllWater() ?: kotlinx.coroutines.flow.flowOf(emptyList()),
            dailyRepository?.observeCompletions() ?: kotlinx.coroutines.flow.flowOf(emptyList()),
            settingsRepository.weeklyGoalSessions,
        ) { sessions, water, completions, goal ->
            val dates = sessions.filter { it.finishedAt != null }
                .map { java.time.Instant.ofEpochMilli(it.startedAt).atZone(java.time.ZoneId.systemDefault()).toLocalDate() }
            val waterGoalDates = water.filter { it.ml >= 2_000 }.map { it.date }.toSet()
            com.gymfiik.app.domain.model.calculateWeeklyStreak(
                finishedSessionDates = dates,
                weeklyGoal = goal,
                today = java.time.LocalDate.now(),
                waterGoalDates = waterGoalDates,
                taskDates = completions.map { it.date },
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), com.gymfiik.app.domain.model.WeeklyStreakState())

    /** Desafios ativos e marcos já pagos. */
    val challenges: StateFlow<List<com.gymfiik.app.domain.model.ChallengeProgress>> =
        challengeRepository?.observeProgresses()
            ?.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
            ?: kotlinx.coroutines.flow.MutableStateFlow(emptyList())

    val challengeMilestones: StateFlow<List<com.gymfiik.app.domain.model.ChallengeMilestone>> =
        challengeRepository?.observeMilestones()
            ?.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
            ?: kotlinx.coroutines.flow.MutableStateFlow(emptyList())

    val weeklyChest: StateFlow<com.gymfiik.app.domain.model.WeeklyChest?> =
        challengeRepository?.observeChest()
            ?.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
            ?: kotlinx.coroutines.flow.MutableStateFlow(null)

    fun createChallenge(title: String, type: com.gymfiik.app.domain.model.ChallengeType, target: Int, durationDays: Int) {
        viewModelScope.launch {
            challengeRepository?.createChallenge(title, type, target, durationDays)
        }
    }

    fun claimChallengeMilestones(challengeId: Long) {
        viewModelScope.launch { challengeRepository?.claimReachedMilestones(challengeId) }
    }

    fun deleteChallenge(challengeId: Long) {
        viewModelScope.launch { challengeRepository?.deleteChallenge(challengeId) }
    }

    /** Remove todos os desafios pessoais de uma vez (confirmação na UI). */
    fun deleteAllChallenges() {
        viewModelScope.launch {
            val ids = challengeRepository?.observeProgresses()?.first()
                ?.map { it.challenge.id }.orEmpty()
            ids.forEach { id -> challengeRepository?.deleteChallenge(id) }
        }
    }

    /** Abre o baú se a meta semanal foi batida; devolve a recompensa (ou null). */
    suspend fun openWeeklyChest(): com.gymfiik.app.domain.model.WeeklyChest? {
        val goal = settingsRepository.weeklyGoalSessions.first()
        return challengeRepository?.openWeeklyChestIfGoalMet(goal)
    }

    /** Retrospectiva do mês atual (compartilhável). */
    val monthlyRecap: StateFlow<com.gymfiik.app.domain.model.MonthlyRecap?> =
        combine(
            workoutRepository.observeSessions(),
            workoutRepository.observeSessionVolume(),
            dailyRepository?.observeCompletions()
                ?: kotlinx.coroutines.flow.flowOf(emptyList()),
            dailyRepository?.observeAllWater()
                ?: kotlinx.coroutines.flow.flowOf(emptyList()),
            state,
        ) { sessions, volume, completions, waterLogs, profileState ->
            val bySession = volume.groupBy { it.sessionId }
            val triples = sessions.map { session ->
                Triple(
                    session.startedAt,
                    session.finishedAt,
                    bySession[session.id].orEmpty().map { point ->
                        com.gymfiik.app.domain.model.WorkoutSet(
                            sessionExerciseId = point.sessionId,
                            setNumber = 1,
                            reps = point.reps,
                            weightKg = point.weightKg,
                        )
                    },
                )
            }
            val counts = sessions.filter { it.finishedAt != null }
                .groupingBy {
                    it.templateName ?: it.templateId?.toString()
                        ?: application.localizedString(R.string.session_free_workout, "Treino livre")
                }
                .eachCount()
            val topTemplate = counts.maxByOrNull { it.value }?.key
            com.gymfiik.app.domain.model.buildMonthlyRecap(
                month = java.time.YearMonth.now(),
                sessions = triples,
                waterByDate = waterLogs.associate { it.date to it.ml },
                waterGoalMl = 2_000,
                tasksCompletedInMonth = completions.count {
                    java.time.YearMonth.from(it.date) == java.time.YearMonth.now()
                },
                currentPoints = profileState.ranking.totalPoints,
            ).copy(topTemplateName = topTemplate)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = checkNotNull(this[AndroidViewModelFactory.APPLICATION_KEY])
                val container = (application as GymFiikApplication).container
                ProfileViewModel(
                    container.workoutRepository,
                    container.bodyMetricsRepository,
                    container.settingsRepository,
                    container.dailyRepository,
                    container.challengeRepository,
                    application as Application,
                )
            }
        }
    }
}
