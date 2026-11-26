package com.gymfiik.app.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.gymfiik.app.GymFiikApplication
import com.gymfiik.app.domain.model.BodyMetricEntry
import com.gymfiik.app.domain.model.WorkoutSession
import com.gymfiik.app.domain.model.WorkoutTemplate
import com.gymfiik.app.repository.BodyMetricsRepository
import com.gymfiik.app.repository.WorkoutRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/**
 * The most recent session still running, or null when every recorded
 * session is finished. Mirrors the repository's one-workout rule
 * (`getOngoingSession`): the list arrives newest first, so the first
 * unfinished entry is the running workout.
 */
internal fun ongoingSession(sessions: List<WorkoutSession>): WorkoutSession? =
    sessions.firstOrNull { it.finishedAt == null }

/**
 * The latest session excluding the running one — the "último treino"
 * summary card. Null when the ongoing session is the only record
 * (the start card already carries its information), and equal to the
 * newest session overall when nothing is running.
 */
internal fun lastSessionSummary(
    sessions: List<WorkoutSession>,
    ongoing: WorkoutSession?,
): WorkoutSession? = sessions.firstOrNull { it.id != ongoing?.id }

/**
 * Title of a session summary: the ficha's current name (renames
 * reflect reactively through the observed flow), a fallback for a
 * hand-edited/missing row, or "Treino livre" for a session started
 * without a ficha.
 */
internal fun sessionTitle(
    session: WorkoutSession,
    templatesById: Map<Long, WorkoutTemplate>,
): String = session.templateName
    ?: session.templateId?.let { templatesById[it]?.name ?: "Ficha #$it" }
    ?: "Treino livre"

/** Summary state rendered by the Home screen (domain models only). */
data class HomeUiState(
    /** False until the first database emission (a spinner fills the gap). */
    val loaded: Boolean = false,
    /** The workout in progress, when one exists. */
    val ongoing: WorkoutSession? = null,
    /** The latest session other than [ongoing], when one exists. */
    val lastSession: WorkoutSession? = null,
    /** Resolved title of [lastSession] ("Treino livre" at minimum), or null with it. */
    val lastSessionTitle: String? = null,
    /** Fichas available for workouts, ordered by name (archived ones excluded). */
    val activeTemplates: List<WorkoutTemplate> = emptyList(),
    /** The most recent body metric entry, or null when none was registered. */
    val latestBodyMetric: BodyMetricEntry? = null,
)

/**
 * ViewModel of the Home summary: latest/ongoing workout, active
 * fichas and latest body metric, combined from the same repository
 * flows the feature screens observe — so Home always agrees with the
 * lists it links to. The UI only sees domain models; the Home screen
 * has no mutating action, so there is no error surface here
 * (navigation targets own their own error reporting).
 */
class HomeViewModel(
    workoutRepository: WorkoutRepository,
    bodyMetricsRepository: BodyMetricsRepository,
) : ViewModel() {

    /** Live home summary; starts unloaded until the first emission. */
    val state: StateFlow<HomeUiState> = combine(
        workoutRepository.observeLatestUnfinishedSession(),
        workoutRepository.observeLatestFinishedSession(),
        workoutRepository.observeAllTemplates(),
        bodyMetricsRepository.observeLatestEntry(),
    ) { ongoing, lastSession, templates, latestMetric ->
        HomeUiState(
            loaded = true,
            ongoing = ongoing,
            lastSession = lastSession,
            lastSessionTitle = lastSession?.let {
                sessionTitle(it, templates.associateBy { template -> template.id })
            },
            activeTemplates = templates.filter { it.active },
            latestBodyMetric = latestMetric,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    companion object {
        /**
         * Builds the ViewModel from the [GymFiikApplication] container —
         * the only wiring the app needs instead of a DI framework.
         */
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = checkNotNull(this[AndroidViewModelFactory.APPLICATION_KEY])
                val container = (application as GymFiikApplication).container
                HomeViewModel(container.workoutRepository, container.bodyMetricsRepository)
            }
        }
    }
}
