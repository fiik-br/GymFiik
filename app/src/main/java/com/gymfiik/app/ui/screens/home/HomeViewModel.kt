package com.gymfiik.app.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.gymfiik.app.GymFiikApplication
import com.gymfiik.app.domain.model.BodyMetricEntry
import com.gymfiik.app.domain.model.TemplateSetProgress
import com.gymfiik.app.domain.model.WorkoutSession
import com.gymfiik.app.domain.model.WorkoutTemplate
import com.gymfiik.app.repository.BodyMetricsRepository
import com.gymfiik.app.repository.ExerciseRepository
import com.gymfiik.app.repository.SettingsRepository
import com.gymfiik.app.repository.WorkoutRepository
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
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

internal fun sessionTitle(
    session: WorkoutSession,
    templatesById: Map<Long, WorkoutTemplate>,
): String = session.templateName
    ?: session.templateId?.let { templatesById[it]?.name ?: "Ficha #$it" }
    ?: "Treino livre"

internal fun trainingStreakDays(
    sessions: List<WorkoutSession>,
    today: LocalDate = LocalDate.now(),
    zone: ZoneId = ZoneId.systemDefault(),
): Int? {
    val days = sessions
        .filter { it.finishedAt != null }
        .map { Instant.ofEpochMilli(it.startedAt).atZone(zone).toLocalDate() }
        .distinct()
        .sortedDescending()
    if (days.isEmpty()) return null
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

internal fun templateProgressFraction(completedSets: Int, targetSets: Int): Float =
    if (targetSets <= 0) 0f else (completedSets.toFloat() / targetSets).coerceIn(0f, 1f)

data class HomeUiState(
    val loaded: Boolean = false,
    val ongoing: WorkoutSession? = null,
    val lastSession: WorkoutSession? = null,
    val lastSessionTitle: String? = null,
    val activeTemplates: List<WorkoutTemplate> = emptyList(),
    val latestBodyMetric: BodyMetricEntry? = null,
    val profilePhotoPath: String? = null,
    val streakDays: Int? = null,
    val templateProgress: Map<Long, TemplateSetProgress> = emptyMap(),
)

class HomeViewModel(
    private val workoutRepository: WorkoutRepository,
    bodyMetricsRepository: BodyMetricsRepository,
    private val exerciseRepository: ExerciseRepository? = null,
    settingsRepository: SettingsRepository? = null,
) : ViewModel() {

    private val profilePhotoPath: Flow<String?> = settingsRepository?.profilePhotoPath ?: flowOf(null)

    val state: StateFlow<HomeUiState> = combine(
        workoutRepository.observeSessions(),
        workoutRepository.observeAllTemplates(),
        bodyMetricsRepository.observeLatestEntry(),
        workoutRepository.observeTemplateSetProgress(),
        profilePhotoPath,
    ) { sessions, templates, latestMetric, progress, photoPath ->
        val ongoing = ongoingSession(sessions)
        val lastSession = lastSessionSummary(sessions, ongoing)
        HomeUiState(
            loaded = true,
            ongoing = ongoing,
            lastSession = lastSession,
            lastSessionTitle = lastSession?.let {
                sessionTitle(it, templates.associateBy { template -> template.id })
            },
            activeTemplates = templates.filter { it.active },
            latestBodyMetric = latestMetric,
            profilePhotoPath = photoPath,
            streakDays = trainingStreakDays(sessions),
            templateProgress = progress,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    suspend fun loadTemplateExerciseNames(templateId: Long): List<String> {
        val repository = exerciseRepository ?: return emptyList()
        val lines = workoutRepository.getTemplateExercises(templateId)
        val exercises = repository.getExercisesByIds(lines.map { it.exerciseId }).associateBy { it.id }
        return lines.mapNotNull { exercises[it.exerciseId]?.name }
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
                )
            }
        }
    }
}
