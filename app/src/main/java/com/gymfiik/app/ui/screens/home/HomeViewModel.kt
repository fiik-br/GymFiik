package com.gymfiik.app.ui.screens.home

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
import com.gymfiik.app.domain.model.SessionVolumePoint
import com.gymfiik.app.domain.model.TemplateSetProgress
import com.gymfiik.app.domain.model.WorkoutSession
import com.gymfiik.app.domain.model.WorkoutTemplate
import com.gymfiik.app.domain.model.templateForWeekday
import com.gymfiik.app.repository.BodyMetricsRepository
import com.gymfiik.app.repository.ExerciseRepository
import com.gymfiik.app.repository.SettingsRepository
import com.gymfiik.app.repository.WorkoutRepository
import com.gymfiik.app.ui.util.localizedString
import java.text.NumberFormat
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.util.Locale
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn

internal fun ongoingSession(sessions: List<WorkoutSession>): WorkoutSession? =
    sessions.firstOrNull { it.finishedAt == null }

internal fun lastSessionSummary(
    sessions: List<WorkoutSession>,
    ongoing: WorkoutSession?,
): WorkoutSession? = sessions.firstOrNull { it.id != ongoing?.id && it.finishedAt != null }

internal fun previousSessionSummary(
    sessions: List<WorkoutSession>,
    ongoing: WorkoutSession?,
    last: WorkoutSession?,
): WorkoutSession? = sessions.firstOrNull {
    it.id != ongoing?.id && it.id != last?.id && it.finishedAt != null
}

/**
 * Última sessão concluída da ficha [templateId] — base do card
 * "Última métrica" quando ela segue a ficha/dia selecionado no hero
 * (comparar perna com perna, não com o treino geral mais recente).
 */
internal fun lastSessionOfTemplate(
    sessions: List<WorkoutSession>,
    templateId: Long,
    ongoing: WorkoutSession?,
): WorkoutSession? = sessions.firstOrNull {
    it.id != ongoing?.id && it.finishedAt != null && it.templateId == templateId
}

/** Sessão concluída anterior à [last] dentro da mesma ficha. */
internal fun previousSessionOfTemplate(
    sessions: List<WorkoutSession>,
    templateId: Long,
    ongoing: WorkoutSession?,
    last: WorkoutSession?,
): WorkoutSession? = sessions.firstOrNull {
    it.id != ongoing?.id && it.id != last?.id && it.finishedAt != null && it.templateId == templateId
}

/**
 * Ficha exibida/selecionada no hero: a do treino em andamento, senão a
 * escolhida pelas setas, senão a agendada para [selectedDay].
 */
internal fun selectedHomeTemplate(
    state: HomeUiState,
    selectedDay: DayOfWeek,
    selectedTemplateId: Long?,
): WorkoutTemplate? {
    val ongoingTemplate = state.ongoing?.templateId
        ?.let { id -> state.activeTemplates.firstOrNull { it.id == id } }
    return ongoingTemplate
        ?: state.activeTemplates.firstOrNull { it.id == selectedTemplateId }
        ?: templateForWeekday(state.activeTemplates, selectedDay)
}

internal fun sessionTitle(
    session: WorkoutSession,
    templatesById: Map<Long, WorkoutTemplate>,
    templateFallback: (Long) -> String = { "Ficha #$it" },
    freeWorkoutLabel: String = "Treino livre",
): String = session.templateName
    ?: session.templateId?.let { templatesById[it]?.name ?: templateFallback(it) }
    ?: freeWorkoutLabel

internal fun trainingStreakDays(
    sessions: List<WorkoutSession>,
    today: LocalDate = LocalDate.now(),
    zone: ZoneId = ZoneId.systemDefault(),
    trainingDaysMask: Int = 0,
): Int? {
    val days = sessions
        .filter { it.finishedAt != null }
        .map { Instant.ofEpochMilli(it.startedAt).atZone(zone).toLocalDate() }
        .distinct()
        .sortedDescending()
    if (days.isEmpty()) return null
    if (trainingDaysMask == 0) {
        var expected = when (days.first()) {
            today -> today
            today.minusDays(1) -> today.minusDays(1)
            else -> return 0
        }
        var count = 0
        for (day in days) {
            if (day != expected) break
            count++
            expected = expected.minusDays(1)
        }
        return count
    }
    // Com os dias de treino escolhidos, os dias de descanso não
    // quebram a sequência: só um dia de treino pulado quebra.
    val trained = days.toSet()
    val trainingDays = com.gymfiik.app.domain.model.TrainingWeekdays.daysOf(trainingDaysMask).toSet()
    var cursor = today
    var count = 0
    var seen = false
    while (!cursor.isBefore(today.minusDays(60))) {
        if (cursor.dayOfWeek in trainingDays) {
            when {
                cursor in trained -> {
                    count++
                    seen = true
                }
                !seen && cursor == today -> Unit // ainda não treinou hoje: não quebra
                else -> break
            }
        }
        cursor = cursor.minusDays(1)
    }
    return if (seen) count else 0
}

internal fun templateProgressFraction(completedSets: Int, targetSets: Int): Float =
    if (targetSets <= 0) 0f else (completedSets.toFloat() / targetSets).coerceIn(0f, 1f)

/**
 * Volume (kg) registrado em uma sessão: soma de peso × reps das séries
 * logged. Base do card "Última métrica".
 */
internal fun sessionVolumeKg(points: List<SessionVolumePoint>, sessionId: Long): Double =
    points.filter { it.sessionId == sessionId }.sumOf { it.weightKg * it.reps }

/** Quantidade de séries registradas em uma sessão. */
internal fun sessionSetCount(points: List<SessionVolumePoint>, sessionId: Long): Int =
    points.count { it.sessionId == sessionId }

/**
 * Variação percentual do volume entre a sessão atual e a anterior.
 * `null` quando não há sessão anterior (ou volume zero) para comparar.
 */
internal fun volumeVariationPercent(current: Double, previous: Double): Double? =
    if (previous <= 0.0) null else ((current - previous) / previous) * 100.0

/** Sessões concluídas dentro do mês informado. */
internal fun sessionsInMonth(
    sessions: List<WorkoutSession>,
    month: YearMonth,
    zone: ZoneId = ZoneId.systemDefault(),
): Int = sessions.count { session ->
    if (session.finishedAt == null) return@count false
    val date = Instant.ofEpochMilli(session.startedAt).atZone(zone).toLocalDate()
    YearMonth.from(date) == month
}

/** Volume no padrão pt-BR: `14.280 kg` ou `1.234,5 kg`. */
internal fun formatVolumeKg(value: Double): String {
    val format = NumberFormat.getNumberInstance(Locale.getDefault()).apply {
        maximumFractionDigits = 1
        minimumFractionDigits = 0
    }
    return "${format.format(value)} kg"
}

/**
 * Alvo de uma linha da ficha no formato curto do design: `4 × 10`,
 * `4 × 8–12` ou apenas `4 × —` quando não há reps definidos.
 */
internal fun formatTemplateTarget(sets: Int?, repsMin: Int?, repsMax: Int?): String {
    val setCount = sets?.toString() ?: "—"
    val reps = when {
        repsMin != null && repsMax != null && repsMin != repsMax -> "$repsMin–$repsMax"
        repsMin != null -> repsMin.toString()
        repsMax != null -> repsMax.toString()
        else -> "—"
    }
    return "$setCount × $reps"
}

/** Uma linha da ficha exibida na prévia do hero "Treino do dia". */
data class TemplateExercisePreview(
    val name: String,
    val target: String,
)

data class HomeUiState(
    val loaded: Boolean = false,
    val ongoing: WorkoutSession? = null,
    val lastSession: WorkoutSession? = null,
    val previousSession: WorkoutSession? = null,
    val lastSessionTitle: String? = null,
    val activeTemplates: List<WorkoutTemplate> = emptyList(),
    val latestBodyMetric: BodyMetricEntry? = null,
    val profilePhotoPath: String? = null,
    val displayName: String = "",
    val weeklyGoal: Int = 3,
    val weeklySessionsDone: Int = 0,
    val streakDays: Int? = null,
    val templateProgress: Map<Long, TemplateSetProgress> = emptyMap(),
    val volumePoints: List<SessionVolumePoint> = emptyList(),
    val sessionsThisMonth: Int = 0,
    /** Todas as sessões (mais recente primeiro), para recortes por ficha na UI. */
    val sessions: List<WorkoutSession> = emptyList(),
)

class HomeViewModel(
    private val workoutRepository: WorkoutRepository,
    bodyMetricsRepository: BodyMetricsRepository,
    private val exerciseRepository: ExerciseRepository? = null,
    settingsRepository: SettingsRepository? = null,
    private val application: Application? = null,
) : ViewModel() {

    private val profilePhotoPath: Flow<String?> = settingsRepository?.profilePhotoPath ?: flowOf(null)
    private val displayName: Flow<String> = settingsRepository?.displayName ?: flowOf("")
    private val weeklyGoal: Flow<Int> = settingsRepository?.weeklyGoalSessions ?: flowOf(3)
    private val trainingDaysMask: Flow<Int> = settingsRepository?.trainingWeekdaysMask ?: flowOf(0)

    private val baseState: Flow<HomeUiState> = combine(
        workoutRepository.observeSessions(),
        workoutRepository.observeAllTemplates(),
        bodyMetricsRepository.observeLatestEntry(),
        workoutRepository.observeTemplateSetProgress(),
        profilePhotoPath,
    ) { sessions, templates, latestMetric, progress, photoPath ->
        val ongoing = ongoingSession(sessions)
        val lastSession = lastSessionSummary(sessions, ongoing)
        val previousSession = previousSessionSummary(sessions, ongoing, lastSession)
        HomeUiState(
            loaded = true,
            ongoing = ongoing,
            lastSession = lastSession,
            previousSession = previousSession,
            lastSessionTitle = lastSession?.let {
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
            latestBodyMetric = latestMetric,
            profilePhotoPath = photoPath,
            templateProgress = progress,
            sessions = sessions,
            sessionsThisMonth = sessionsInMonth(sessions, YearMonth.now()),
            weeklySessionsDone = com.gymfiik.app.domain.model.countSessionsThisWeek(
                sessions.filter { it.finishedAt != null }.map { it.startedAt },
                java.time.LocalDate.now(),
            ),
        )
    }.combine(displayName) { state, name -> state.copy(displayName = name) }
        .combine(weeklyGoal) { state, goal -> state.copy(weeklyGoal = goal) }
        .combine(trainingDaysMask) { state, mask ->
            state.copy(streakDays = trainingStreakDays(state.sessions, trainingDaysMask = mask))
        }

    val state: StateFlow<HomeUiState> = combine(
        baseState,
        workoutRepository.observeSessionVolume(),
    ) { base, volumePoints ->
        base.copy(volumePoints = volumePoints)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    /**
     * Exercises of a ficha with their targets — the preview shown inside
     * the "Treino do dia" card.
     */
    suspend fun loadTemplatePreview(templateId: Long): List<TemplateExercisePreview> {
        val repository = exerciseRepository ?: return emptyList()
        val lines = workoutRepository.getTemplateExercises(templateId)
        val exercises = repository.getExercisesByIds(lines.map { it.exerciseId }).associateBy { it.id }
        return lines.mapNotNull { line ->
            val exercise = exercises[line.exerciseId] ?: return@mapNotNull null
            TemplateExercisePreview(
                name = exercise.name,
                target = formatTemplateTarget(
                    sets = line.targetSets,
                    repsMin = line.targetRepsMin,
                    repsMax = line.targetRepsMax,
                ),
            )
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = checkNotNull(this[AndroidViewModelFactory.APPLICATION_KEY])
                val container = (application as GymFiikApplication).container
                HomeViewModel(
                    container.workoutRepository,
                    container.bodyMetricsRepository,
                    container.exerciseRepository,
                    container.settingsRepository,
                    application as Application,
                )
            }
        }
    }
}
