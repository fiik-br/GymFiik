package com.gymfiik.app.ui.screens.history

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import android.app.Application
import android.content.Context
import com.gymfiik.app.R
import com.gymfiik.app.ui.components.GymFiikGlassCard
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle as collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import com.gymfiik.app.ui.components.ExerciseTrendChart
import com.gymfiik.app.ui.screens.body.formatBodyMetricDate
import com.gymfiik.app.ui.components.formatDecimalValue
import com.gymfiik.app.ui.theme.LocalAccentColor
import com.gymfiik.app.ui.theme.LocalAppLocale
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.gymfiik.app.GymFiikApplication
import com.gymfiik.app.ui.util.localizedString
import com.gymfiik.app.ui.util.sessionDisplayTitle
import androidx.compose.ui.platform.LocalContext
import com.gymfiik.app.domain.model.Exercise
import com.gymfiik.app.domain.model.ExerciseProgressPoint
import com.gymfiik.app.domain.model.WorkoutSession
import com.gymfiik.app.domain.model.WorkoutSet
import com.gymfiik.app.domain.model.WorkoutTemplate
import com.gymfiik.app.repository.ExerciseRepository
import com.gymfiik.app.repository.WorkoutRepository
import com.gymfiik.app.ui.components.describeWorkoutSet
import com.gymfiik.app.ui.components.formatDateTime
import com.gymfiik.app.ui.components.exerciseDisplayName
import com.gymfiik.app.ui.components.muscleGroupDisplayLabel
import com.gymfiik.app.ui.components.equipmentDisplayLabel
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

/**
 * Duration label of a finished session: whole minutes, or
 * "menos de 1 min" for sub-minute workouts. Unfinished sessions
 * return null (the detail shows "Em andamento" instead). A negative
 * span (clock skew) is coerced rather than shown as a negative time.
 */
internal fun sessionDurationLabel(
    startedAt: Long,
    finishedAt: Long?,
    context: Context? = null,
): String? {
    val finished = finishedAt ?: return null
    val minutes = ((finished - startedAt) / 60_000L).coerceAtLeast(0L)
    return if (context == null) {
        if (minutes == 0L) "menos de 1 min" else "$minutes min"
    } else if (minutes == 0L) {
        context.getString(R.string.history_less_than_minute)
    } else {
        context.getString(R.string.history_minutes, minutes.toInt())
    }
}

/** One exercise of a history session with its logged sets. */
data class SessionDetailExercise(
    val exercise: Exercise,
    val sets: List<WorkoutSet>,
    /** True when this exercise's best set beat every earlier session. */
    val personalRecord: Boolean = false,
)

/**
 * Read-only state of the session detail: `loading` while it is being
 * fetched, [error] when the session is missing or could not be read,
 * otherwise the loaded [session] with its exercises.
 */
data class SessionDetailState(
    val loading: Boolean = false,
    val session: WorkoutSession? = null,
    val templateName: String? = null,
    val exercises: List<SessionDetailExercise> = emptyList(),
    val error: String? = null,
)

/**
 * ViewModel of the workout history: [sessions] feeds the list (most
 * recent first, updated reactively as workouts finish) and
 * [detail] backs the read-only detail screen. [templates] carries
 * every ficha so row titles resolve without per-session queries.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class WorkoutHistoryViewModel(
    private val workoutRepository: WorkoutRepository,
    private val exerciseRepository: ExerciseRepository,
    private val application: Application? = null,
) : ViewModel() {

    /** Every recorded session, most recent first (history is append-only). */
    val sessions: StateFlow<List<WorkoutSession>> = workoutRepository.observeSessions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Every ficha (archived included) for resolving session titles in the list. */
    val templates: StateFlow<List<WorkoutTemplate>> = workoutRepository.observeAllTemplates()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Selected exercise of the history filter; null = all sessions. */
    private val _exerciseFilter = MutableStateFlow<Long?>(null)

    /** Filter chips: exercises performed in finished sessions. */
    val exerciseFilterOptions: StateFlow<List<Exercise>> = combine(
        workoutRepository.observeExercisesUsedInSessions(),
        exerciseRepository.observeActiveExercises(),
    ) { usedIds, catalog ->
        val used = usedIds.toSet()
        catalog.filter { it.id in used }.sortedBy { it.name.lowercase() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Sessions shown by the list: all, or only those with the filter. */
    val filteredSessions: StateFlow<List<WorkoutSession>> =
        _exerciseFilter
            .flatMapLatest { exerciseId ->
                if (exerciseId == null) {
                    sessions
                } else {
                    workoutRepository.observeSessionsForExercise(exerciseId)
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Heaviest set ever logged for the filtered exercise (null when "all"). */
    val bestWeightForFilter: StateFlow<Double?> =
        _exerciseFilter
            .flatMapLatest { exerciseId ->
                if (exerciseId == null) {
                    flowOf(null)
                } else {
                    workoutRepository.observeBestWeightForExercise(exerciseId)
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Progression points (heaviest set per workout) of the filtered exercise. */
    val progressForFilter: StateFlow<List<ExerciseProgressPoint>> =
        _exerciseFilter
            .flatMapLatest { exerciseId ->
                if (exerciseId == null) {
                    flowOf(emptyList())
                } else {
                    workoutRepository.observeExerciseProgress(exerciseId)
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Best estimated 1RM (Epley) of the filtered exercise; null when "all". */
    val bestEstimatedOneRmForFilter: StateFlow<Double?> =
        _exerciseFilter
            .flatMapLatest { exerciseId ->
                if (exerciseId == null) {
                    flowOf(null)
                } else {
                    workoutRepository.observeBestEstimatedOneRmForExercise(exerciseId)
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Chips and summary line: null = all workouts. */
    fun selectExerciseFilter(exerciseId: Long?) {
        _exerciseFilter.value = exerciseId
    }

    /** Pending CSV document waiting for the SAF create-document picker. */
    data class HistoryCsvExport(val fileName: String, val content: String)

    private val _csvExport = MutableStateFlow<HistoryCsvExport?>(null)
    val csvExport: StateFlow<HistoryCsvExport?> = _csvExport.asStateFlow()

    private val _csvMessage = MutableStateFlow<String?>(null)
    val csvMessage: StateFlow<String?> = _csvMessage.asStateFlow()

    /** Builds the history CSV off the main thread before opening the picker. */
    fun prepareCsvExport() {
        if (_csvExport.value != null) return
        viewModelScope.launch {
            try {
                val data = withContext(Dispatchers.IO) {
                    workoutRepository.getFinishedSessionsForExport()
                }
                if (data.isEmpty()) {
                    _csvMessage.value = application.localizedString(
                        R.string.history_csv_empty,
                        "Nenhum treino concluído para exportar.",
                    )
                    return@launch
                }
                val locale = application?.resources?.configuration?.locales?.get(0)
                val content = withContext(Dispatchers.Default) {
                    if (locale != null) {
                        workoutHistoryCsv(data, application, locale = locale)
                    } else {
                        workoutHistoryCsv(data, application)
                    }
                }
                _csvExport.value = HistoryCsvExport(
                    fileName = "gymfiik-historico-${LocalDate.now()}.csv",
                    content = content,
                )
            } catch (e: Exception) {
                _csvMessage.value = application?.localizedString(
                    R.string.history_csv_error,
                    "Não foi possível exportar o histórico.",
                )
            }
        }
    }

    /** Writes the pending CSV to the picked document (null = cancelled). */
    fun onCsvDestinationPicked(uri: Uri?) {
        val pending = _csvExport.value
        _csvExport.value = null
        if (pending == null || uri == null) return
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    application?.contentResolver?.openOutputStream(uri, "wt")?.use { output ->
                        output.write(pending.content.toByteArray())
                    } ?: error("destino indisponível")
                }.isSuccess
            }
            _csvMessage.value = application?.localizedString(
                if (ok) R.string.history_csv_success else R.string.history_csv_error,
                if (ok) "Histórico exportado em CSV." else "Não foi possível exportar o histórico.",
            )
        }
    }

    fun clearCsvMessage() {
        _csvMessage.value = null
    }

    private val _detail = MutableStateFlow(SessionDetailState())
    val detail: StateFlow<SessionDetailState> = _detail.asStateFlow()

    private var detailJob: Job? = null
    private var loadedDetailId: Long? = null

    /**
     * Loads the detail of one session. Idempotent for the same id so
     * recompositions (config changes) never reload over a rendered
     * detail; a failed load stays retryable (back out and open again).
     */
    fun loadDetail(sessionId: Long) {
        if (detailJob != null || loadedDetailId == sessionId) return
        _detail.value = SessionDetailState(loading = true)
        detailJob = viewModelScope.launch {
            try {
                val session = workoutRepository.getSessionById(sessionId)
                if (session == null) {
                    loadedDetailId = sessionId
                    _detail.value = SessionDetailState(
                        error = application.localizedString(
                            R.string.session_not_found,
                            "Sessão não encontrada",
                        ),
                    )
                } else {
                    val sessionExercises = workoutRepository.getSessionExercises(sessionId)
                    val exercisesById = exerciseRepository
                        .getExercisesByIds(sessionExercises.map { it.exerciseId })
                        .associateBy { it.id }
                    val setsByLine = workoutRepository.getSetsForSession(sessionId)
                    val exercises = sessionExercises.map { line ->
                        val sets = setsByLine[line.id].orEmpty()
                        SessionDetailExercise(
                            exercise = exercisesById[line.exerciseId]
                                ?: Exercise(
                                    id = line.exerciseId,
                                    name = application.localizedString(
                                        R.string.session_exercise_fallback,
                                        "Exercício %1\$d",
                                        line.exerciseId,
                                    ),
                                ),
                            sets = sets,
                            personalRecord = sets.isNotEmpty() &&
                                session.finishedAt != null &&
                                workoutRepository.isPersonalRecordInSession(
                                    exerciseId = line.exerciseId,
                                    sessionId = session.id,
                                    sessionStartedAt = session.startedAt,
                                    sets = sets,
                                ),
                        )
                    }
                    val templateName = session.templateName
                        ?: session.templateId
                            ?.let {
                            workoutRepository.getTemplateById(it)?.name
                                ?: application.localizedString(
                                    R.string.template_fallback_name,
                                    "Ficha #%1\$d",
                                    it,
                                )
                        }
                        ?: application.localizedString(
                            R.string.session_free_workout,
                            "Treino livre",
                        )
                    loadedDetailId = sessionId
                    _detail.value = SessionDetailState(
                        session = session,
                        templateName = templateName,
                        exercises = exercises,
                    )
                }
            } catch (e: Exception) {
                _detail.value = SessionDetailState(
                    error = application.localizedString(
                        R.string.history_error_load,
                        "Erro ao carregar o treino",
                    ),
                )
            } finally {
                detailJob = null
            }
        }
    }

    companion object {
        /**
         * Builds the ViewModel from the [GymFiikApplication] container —
         * the only wiring the app needs instead of a DI framework.
         */
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = checkNotNull(this[AndroidViewModelFactory.APPLICATION_KEY])
                val container = (application as GymFiikApplication).container
                WorkoutHistoryViewModel(
                    container.workoutRepository,
                    container.exerciseRepository,
                    application,
                )
            }
        }
    }
}

/**
 * Workout history list: every recorded session, most recent first,
 * with the ficha it came from and its status. Tapping a row opens the
 * read-only session detail.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutHistoryScreen(
    onBack: () -> Unit,
    onOpenSession: (Long) -> Unit,
    viewModel: WorkoutHistoryViewModel = viewModel(factory = WorkoutHistoryViewModel.Factory),
) {
    val sessions by viewModel.sessions.collectAsState()
    val filteredSessions by viewModel.filteredSessions.collectAsState()
    val exerciseOptions by viewModel.exerciseFilterOptions.collectAsState()
    val bestWeight by viewModel.bestWeightForFilter.collectAsState()
    val bestOneRm by viewModel.bestEstimatedOneRmForFilter.collectAsState()
    val progressPoints by viewModel.progressForFilter.collectAsState()
    var selectedExerciseId by remember { mutableStateOf<Long?>(null) }
    val templates by viewModel.templates.collectAsState()
    val templatesById = templates.associateBy { it.id }
    val snackbarHostState = remember { SnackbarHostState() }
    val csvExport by viewModel.csvExport.collectAsState()
    val csvMessage by viewModel.csvMessage.collectAsState()
    val csvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri -> viewModel.onCsvDestinationPicked(uri) }
    LaunchedEffect(csvExport) {
        csvExport?.let { csvLauncher.launch(it.fileName) }
    }
    LaunchedEffect(csvMessage) {
        csvMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearCsvMessage()
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.history_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.common_back))
                    }
                },
                actions = {
                    TextButton(
                        onClick = viewModel::prepareCsvExport,
                        enabled = sessions.any { it.finishedAt != null },
                    ) {
                        Text(stringResource(R.string.history_export_csv))
                    }
                },
            )
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (sessions.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(text = stringResource(R.string.history_none), style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.history_none_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (exerciseOptions.isNotEmpty()) {
                        item(key = "exercise-filter") {
                            ExerciseFilterChips(
                                options = exerciseOptions,
                                selectedId = selectedExerciseId,
                                onSelect = { id ->
                                    selectedExerciseId = id
                                    viewModel.selectExerciseFilter(id)
                                },
                            )
                        }
                        selectedExerciseId?.let { id ->
                            if (progressPoints.size >= 2) {
                                item(key = "exercise-trend") {
                                    Column(modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)) {
                                        Text(
                                            text = stringResource(R.string.history_load_progress),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        val appLocale = LocalAppLocale.current
                                        ExerciseTrendChart(
                                            points = progressPoints,
                                            dateLabel = { millis ->
                                                formatBodyMetricDate(
                                                    java.time.Instant.ofEpochMilli(millis)
                                                        .atZone(java.time.ZoneId.systemDefault())
                                                        .toLocalDate(),
                                                    appLocale,
                                                )
                                            },
                                        )
                                    }
                                }
                            }
                            item(key = "exercise-summary") {
                                val appLocale = LocalAppLocale.current
                                val summaryName = exerciseOptions.firstOrNull { it.id == id }
                                    ?.let { exerciseDisplayName(it) } ?: ""
                                val bestLoadLabel = stringResource(R.string.history_best_load)
                                val oneRmLabel = bestOneRm?.let {
                                    stringResource(
                                        R.string.history_estimated_one_rm,
                                        formatDecimalValue(it, appLocale),
                                    )
                                }
                                val workoutsLabel = if (filteredSessions.size == 1) {
                                    stringResource(R.string.profile_workouts_one)
                                } else {
                                    stringResource(R.string.profile_workouts_many, filteredSessions.size)
                                }
                                Text(
                                    text = buildString {
                                        append(summaryName)
                                        bestWeight?.let {
                                            append(" · ")
                                            append(bestLoadLabel)
                                            append(" ")
                                            append(formatDecimalValue(it, appLocale))
                                            append(" kg")
                                        }
                                        oneRmLabel?.let {
                                            append(" · ")
                                            append(it)
                                        }
                                        append(" · ")
                                        append(workoutsLabel)
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 4.dp),
                                )
                            }
                        }
                    }
                    items(filteredSessions, key = { it.id }) { session ->
                        SessionListItem(
                            session = session,
                            // Ficha renames reflect here reactively; a missing
                            // row is only possible in a hand-edited database.
                            title = session.templateName
                                ?: session.templateId
                                    ?.let { id ->
                                        templatesById[id]?.name
                                            ?: stringResource(R.string.template_fallback_name, id)
                                    }
                                ?: stringResource(R.string.session_free_workout),
                            onClick = { onOpenSession(session.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SessionListItem(
    session: WorkoutSession,
    title: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = formatDateTime(session.startedAt, locale = LocalAppLocale.current) +
                    if (session.finishedAt == null) {
                        " · " + stringResource(R.string.history_in_progress)
                    } else {
                        ""
                    },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * Read-only session detail: when the workout happened, how long it
 * took, its notes and every exercise with the logged sets — the
 * copies taken at session start, so the record stays faithful even
 * after the ficha was edited, archived or its exercises deactivated.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutSessionDetailScreen(
    sessionId: Long,
    onBack: () -> Unit,
    viewModel: WorkoutHistoryViewModel = viewModel(factory = WorkoutHistoryViewModel.Factory),
) {
    val detail by viewModel.detail.collectAsState()

    LaunchedEffect(sessionId) { viewModel.loadDetail(sessionId) }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text(detail.templateName?.let { sessionDisplayTitle(it) } ?: stringResource(R.string.home_workout_fallback)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.common_back))
                    }
                },
            )
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            val session = detail.session
            when {
                detail.loading -> Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    CircularProgressIndicator()
                }
                session == null -> Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = detail.error ?: stringResource(R.string.session_not_found),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                else -> SessionDetailContent(detail, session)
            }
        }
    }
}

@Composable
private fun SessionDetailContent(
    detail: SessionDetailState,
    session: WorkoutSession,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(R.string.history_start, formatDateTime(session.startedAt, locale = LocalAppLocale.current)),
            style = MaterialTheme.typography.bodyMedium,
        )
        Text(
            text = session.finishedAt
                ?.let { stringResource(R.string.history_end, formatDateTime(it, locale = LocalAppLocale.current)) }
                ?: stringResource(R.string.history_in_progress),
            style = MaterialTheme.typography.bodyMedium,
        )
        session.finishedAt?.let { finished ->
            val precise = com.gymfiik.app.ui.components.formatElapsedDuration((finished - session.startedAt).coerceAtLeast(0L))
            Text(text = stringResource(R.string.history_duration, precise), style = MaterialTheme.typography.bodyMedium)
        } ?: sessionDurationLabel(session.startedAt, session.finishedAt, LocalContext.current)?.let {
            Text(text = stringResource(R.string.history_duration, it), style = MaterialTheme.typography.bodyMedium)
        }
        session.notes?.takeIf { it.isNotBlank() }?.let {
            Text(
                text = stringResource(R.string.history_notes, it),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (detail.exercises.isEmpty()) {
            Text(
                text = stringResource(R.string.history_no_exercises_session),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Spacer(modifier = Modifier.height(4.dp))
            detail.exercises.forEachIndexed { index, exercise ->
                SessionExerciseCard(position = index, exercise = exercise)
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun SessionExerciseCard(
    position: Int,
    exercise: SessionDetailExercise,
) {
    GymFiikGlassCard {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "${position + 1}. ${exerciseDisplayName(exercise.exercise)}",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                if (exercise.personalRecord) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = LocalAccentColor.current.copy(alpha = 0.18f),
                    ) {
                        Text(
                            text = stringResource(R.string.history_personal_record),
                            style = MaterialTheme.typography.labelSmall,
                            color = LocalAccentColor.current,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
            }
            if (exercise.sets.isEmpty()) {
                Text(
                    text = stringResource(R.string.history_no_sets),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                exercise.sets.forEach { set ->
                    Text(
                        text = describeWorkoutSet(set, LocalAppLocale.current),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
    }
}

/**
 * Horizontal filter chips of the history: "Todos" plus every exercise
 * already performed. Selecting one narrows the list to the workouts
 * where that exercise was trained.
 */
@Composable
private fun ExerciseFilterChips(
    options: List<Exercise>,
    selectedId: Long?,
    onSelect: (Long?) -> Unit,
) {
    val accent = LocalAccentColor.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FilterChipItem(
            label = stringResource(R.string.exercises_all),
            selected = selectedId == null,
            accent = accent,
            onClick = { onSelect(null) },
        )
        options.forEach { exercise ->
            FilterChipItem(
                label = exerciseDisplayName(exercise),
                selected = selectedId == exercise.id,
                accent = accent,
                onClick = { onSelect(exercise.id) },
            )
        }
    }
}

@Composable
private fun FilterChipItem(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (selected) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, if (selected) accent else MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        )
    }
}
