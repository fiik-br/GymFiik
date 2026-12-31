package com.gymfiik.app.ui.screens.session

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import com.gymfiik.app.ui.components.GymFiikGlassCard
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.ui.res.stringResource
import com.gymfiik.app.R
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import androidx.lifecycle.compose.collectAsStateWithLifecycle as collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarResult
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import com.gymfiik.app.ui.theme.LocalAccentColor
import com.gymfiik.app.ui.theme.LocalAppLocale
import com.gymfiik.app.ui.theme.LocalMonoFontFamily
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.roundToInt
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gymfiik.app.domain.model.WorkoutSet
import com.gymfiik.app.domain.model.WorkoutSetType
import com.gymfiik.app.domain.model.WorkoutTemplate
import com.gymfiik.app.ui.components.describeWorkoutSet
import com.gymfiik.app.ui.components.formatDateTime
import com.gymfiik.app.ui.components.formatDecimalValue
import com.gymfiik.app.ui.components.formatElapsedDuration
import com.gymfiik.app.ui.components.rememberReduceMotion
import com.gymfiik.app.ui.screens.templates.ExercisePickerDialog
import com.gymfiik.app.ui.components.exerciseDisplayName
import com.gymfiik.app.ui.components.muscleGroupDisplayLabel
import com.gymfiik.app.ui.components.equipmentDisplayLabel
import com.gymfiik.app.ui.util.rankingLevelLabel

/**
 * Workout session screen: with no workout running it lists the active
 * fichas to choose from; once a session exists (resumed or just
 * started) it shows the copied exercises in order, the sets logged so
 * far and an inline form to register each new set, finishing with a
 * confirmation that keeps the session notes. Errors surface inline in
 * the card that caused them or as snackbars — input is never silently
 * dropped (spec: "nenhuma ação comum deve falhar em silêncio").
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutSessionScreen(
    templateId: Long = 0L,
    selectedDayOrdinal: Int? = null,
    onBack: () -> Unit,
    onWorkoutFinished: () -> Unit,
    viewModel: WorkoutSessionViewModel = viewModel(factory = WorkoutSessionViewModel.Factory),
) {
    val state by viewModel.state.collectAsState()
    val templates by viewModel.templates.collectAsState()
    val catalog by viewModel.catalog.collectAsState()
    val petOffset by viewModel.petOffset.collectAsState()
    val message by viewModel.message.collectAsState()
    val undoCandidate by viewModel.undoCandidate.collectAsState()
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val view = LocalView.current
    val snackbarHostState = remember { SnackbarHostState() }
    val setRegisteredLabel = stringResource(R.string.session_set_registered)
    val undoLabel = stringResource(R.string.session_undo)
    var showFinishDialog by remember { mutableStateOf(false) }
    var pendingSetDeletion by remember { mutableStateOf<WorkoutSet?>(null) }
    var pendingExerciseRemoval by remember { mutableStateOf<OngoingExercise?>(null) }
    var showExercisePicker by remember { mutableStateOf(false) }
    // Hoisted so a failed finish never loses the typed session notes.
    var finishNotes by remember { mutableStateOf("") }

    LaunchedEffect(templateId, selectedDayOrdinal) { viewModel.start(templateId, selectedDayOrdinal) }

    LaunchedEffect(message) {
        message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    // A registered set vibrates and offers "Desfazer" for a few seconds.
    LaunchedEffect(undoCandidate?.setId) {
        val candidate = undoCandidate ?: return@LaunchedEffect
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        val result = snackbarHostState.showSnackbar(
            message = setRegisteredLabel,
            actionLabel = undoLabel,
            duration = SnackbarDuration.Short,
        )
        if (result == SnackbarResult.ActionPerformed) {
            viewModel.undoLastSet()
        } else {
            viewModel.clearUndoCandidate()
        }
    }

    // Vibration + short beep when the rest reaches zero.
    LaunchedEffect(state.restRemainingSeconds) {
        if (state.restRemainingSeconds == 0) {
            RestAlert.notifyDone(context)
            viewModel.reportRestDone()
        }
    }

    // Keep the screen on while a workout is running, so the rest timer
    // stays visible between sets without the display timing out.
    val keepScreenOn = state.ongoing != null && !state.finished
    DisposableEffect(keepScreenOn) {
        view.keepScreenOn = keepScreenOn
        onDispose { view.keepScreenOn = false }
    }

    // A finished workout lands on the history; the session entry is
    // left via onWorkoutFinished so the finished flag can never loop.
    LaunchedEffect(state.finished) {
        if (state.finished) onWorkoutFinished()
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text(state.ongoing?.templateName ?: stringResource(R.string.session_start_workout)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.common_back))
                    }
                },
                actions = {
                    val startedAt = state.ongoing?.startedAt
                    if (startedAt != null) {
                        val elapsed = rememberElapsedMillis(startedAt)
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.padding(end = 8.dp),
                        ) {
                            Text(
                                text = formatElapsedDuration(elapsed),
                                style = MaterialTheme.typography.labelLarge,
                                fontFamily = LocalMonoFontFamily.current,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            // Pinned rest countdown — visible wherever the user is in
            // the (scrolling) exercise list, never a modal.
            val remaining = state.restRemainingSeconds
            if (remaining != null) {
                RestBar(
                    remainingSeconds = remaining,
                    totalSeconds = state.restTotalSeconds,
                    onSkip = viewModel::skipRest,
                )
            }
        },
    ) { padding ->
        BoxWithConstraints(modifier = Modifier.fillMaxSize().padding(padding)) {
            val ongoing = state.ongoing
            when {
                !state.loaded -> Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    CircularProgressIndicator()
                }
                ongoing == null -> TemplateChooser(
                    templates = templates,
                    enabled = !state.starting,
                    onStart = viewModel::startFromTemplate,
                )
                else -> OngoingSessionContent(
                    ongoing = ongoing,
                    drafts = state.drafts,
                    formErrors = state.formErrors,
                    enabled = !state.logging && !state.finishing,
                    onDraftChange = viewModel::updateDraft,
                    onSetTypeChange = viewModel::setSetType,
                    onLogSet = viewModel::logSet,
                    onDeleteSet = { pendingSetDeletion = it },
                    onRepeatLastSet = viewModel::repeatLastSet,
                    onRemoveExercise = { pendingExerciseRemoval = it },
                    onAddExerciseRequest = { showExercisePicker = true },
                    onFinishRequest = { showFinishDialog = true },
                )
            }
            if (ongoing != null) {
                SessionPetOverlay(
                    containerWidthPx = constraints.maxWidth,
                    containerHeightPx = constraints.maxHeight,
                    savedOffset = petOffset,
                    reaction = state.petReaction,
                    onReactionConsumed = viewModel::consumePetReaction,
                    onTap = viewModel::onPetTapped,
                    onOffsetSaved = viewModel::setPetOffset,
                    onReset = viewModel::resetPetOffset,
                )
            }
        }
    }

    pendingSetDeletion?.let { set ->
        AlertDialog(
            onDismissRequest = { pendingSetDeletion = null },
            title = { Text(stringResource(R.string.session_delete_set_title, set.setNumber)) },
            text = { Text(stringResource(R.string.session_delete_set_desc, describeWorkoutSet(set, LocalAppLocale.current))) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteSet(set.id)
                        pendingSetDeletion = null
                    }
                ) {
                    Text(stringResource(R.string.common_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingSetDeletion = null }) { Text(stringResource(R.string.common_cancel)) }
            },
        )
    }

    state.finishedSummary?.let { summary ->
        WorkoutCelebrationDialog(
            summary = summary,
            onConfirm = viewModel::consumeFinishedSummary,
        )
    }

    if (state.awaitingDayChoice) {
        state.missedDayEpochDay?.let { epochDay ->
            MissedDayDialog(
                missedDate = java.time.LocalDate.ofEpochDay(epochDay),
                onUseMissed = { viewModel.resolveMissedDay(true) },
                onUseToday = { viewModel.resolveMissedDay(false) },
            )
        }
    }

    pendingExerciseRemoval?.let { exercise ->
        AlertDialog(
            onDismissRequest = { pendingExerciseRemoval = null },
            title = { Text(stringResource(R.string.session_remove_exercise_title)) },
            text = {
                Text(
                    if (exercise.sets.isEmpty()) {
                        stringResource(R.string.session_remove_exercise_empty, exerciseDisplayName(exercise.exercise))
                    } else if (exercise.sets.size == 1) {
                        stringResource(R.string.session_remove_exercise_one_set, exerciseDisplayName(exercise.exercise))
                    } else {
                        stringResource(R.string.session_remove_exercise_with_sets, exerciseDisplayName(exercise.exercise), exercise.sets.size)
                    },
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.removeExercise(exercise.sessionExerciseId)
                        pendingExerciseRemoval = null
                    },
                ) { Text(stringResource(R.string.common_remove), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { pendingExerciseRemoval = null }) { Text(stringResource(R.string.common_cancel)) }
            },
        )
    }

    if (showExercisePicker) {
        ExercisePickerDialog(
            exercises = catalog,
            onDismiss = { showExercisePicker = false },
            onConfirm = { selected ->
                viewModel.addExercises(selected)
                showExercisePicker = false
            },
            onCreateExercise = viewModel::createCustomExercise,
        )
    }

    if (showFinishDialog) {
        val ongoing = state.ongoing
        FinishWorkoutDialog(
            notes = finishNotes,
            loggedSetCount = ongoing?.let { loggedSetCount(it.exercises) } ?: 0,
            elapsedMillis = ongoing?.startedAt?.let { System.currentTimeMillis() - it },
            showTemplateUpdateChoice = ongoing != null &&
                ongoing.templateId != null &&
                state.exercisesChangedFromTemplate,
            templateName = ongoing?.templateName.orEmpty(),
            onNotesChange = { finishNotes = it },
            onConfirm = { applyToTemplate ->
                viewModel.finish(finishNotes, applySessionToTemplate = applyToTemplate)
                showFinishDialog = false
            },
            onDismiss = { showFinishDialog = false },
        )
    }
}

/**
 * Pergunta pós-treino quando a sessão foi iniciada para um dia
 * anterior: conta no dia perdido ou hoje? A data move o treino no
 * histórico e na métrica de comparação; "hoje" mantém o padrão.
 */
@Composable
private fun MissedDayDialog(
    missedDate: java.time.LocalDate,
    onUseMissed: () -> Unit,
    onUseToday: () -> Unit,
) {
    val locale = LocalAppLocale.current
    val missedLabel = missedDayLabel(missedDate, locale)
    val todayLabel = missedDayLabel(java.time.LocalDate.now(), locale)
    val missedWeekday = missedDate.dayOfWeek
        .getDisplayName(java.time.format.TextStyle.FULL, locale)
        .replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
    AlertDialog(
        onDismissRequest = onUseToday,
        title = { Text(stringResource(R.string.session_missed_day_title)) },
        text = { Text(stringResource(R.string.session_missed_day_desc, missedLabel, todayLabel)) },
        confirmButton = {
            TextButton(onClick = onUseMissed) {
                Text(stringResource(R.string.session_missed_day_missed, missedWeekday))
            }
        },
        dismissButton = {
            TextButton(onClick = onUseToday) {
                Text(stringResource(R.string.session_missed_day_today))
            }
        },
    )
}

/** Rótulo localizado "dia da semana, data curta" para o diálogo de dia perdido. */
internal fun missedDayLabel(date: java.time.LocalDate, locale: java.util.Locale): String {
    val weekday = date.dayOfWeek
        .getDisplayName(java.time.format.TextStyle.FULL, locale)
        .replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
    val dateText = date.format(
        java.time.format.DateTimeFormatter
            .ofLocalizedDate(java.time.format.FormatStyle.SHORT)
            .withLocale(locale)
    )
    return "$weekday, $dateText"
}

/**
 * Ficha chooser of the session screen: tapping a ficha starts the
 * workout right away (spec flow: "escolher ficha; iniciar sessão").
 * Only active fichas are offered — the archived ones must be
 * reactivated first.
 */
/**
 * Rest countdown bar: "Descanso 0:58" with a draining progress line
 * and a "Pular" action. At zero it turns accent and reads "Descanso
 * concluído" — the bar stays until the next set or Pular.
 */
@Composable
private fun RestBar(
    remainingSeconds: Int,
    totalSeconds: Int,
    onSkip: () -> Unit,
) {
    val accent = LocalAccentColor.current
    val done = remainingSeconds <= 0
    Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
        Column {
            LinearProgressIndicator(
                progress = {
                    if (totalSeconds <= 0) 0f else remainingSeconds.toFloat() / totalSeconds
                },
                color = accent,
                trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                modifier = Modifier.fillMaxWidth().height(3.dp),
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (done) {
                        stringResource(R.string.session_rest_done)
                    } else {
                        stringResource(R.string.session_rest_countdown, "%d:%02d".format(remainingSeconds / 60, remainingSeconds % 60))
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontFamily = LocalMonoFontFamily.current,
                    color = if (done) accent else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onSkip) {
                    Text(stringResource(R.string.session_skip), color = accent)
                }
            }
        }
    }
}

@Composable
private fun TemplateChooser(
    templates: List<WorkoutTemplate>,
    enabled: Boolean,
    onStart: (Long) -> Unit,
) {
    if (templates.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(text = stringResource(R.string.session_no_active_routine), style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.session_create_reactivate_hint),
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
            items(templates, key = { it.id }) { template ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(72.dp)
                        .clickable(enabled = enabled) { onStart(template.id) }
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = template.name,
                            style = MaterialTheme.typography.bodyLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (!template.notes.isNullOrBlank()) {
                            Text(
                                text = template.notes,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OngoingSessionContent(
    ongoing: OngoingSession,
    drafts: Map<Long, SetDraft>,
    formErrors: Map<Long, String>,
    enabled: Boolean,
    onDraftChange: (Long, SetField, String) -> Unit,
    onSetTypeChange: (Long, WorkoutSetType) -> Unit,
    onLogSet: (Long) -> Unit,
    onDeleteSet: (WorkoutSet) -> Unit,
    onRepeatLastSet: (Long) -> Unit,
    onRemoveExercise: (OngoingExercise) -> Unit,
    onAddExerciseRequest: () -> Unit,
    onFinishRequest: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "session-info") {
            Text(
                text = stringResource(R.string.session_started_at, formatDateTime(ongoing.startedAt, locale = LocalAppLocale.current)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        itemsIndexed(ongoing.exercises, key = { _, exercise -> exercise.sessionExerciseId }) { index, exercise ->
            OngoingExerciseCard(
                position = index,
                exercise = exercise,
                draft = drafts[exercise.sessionExerciseId] ?: SetDraft(),
                error = formErrors[exercise.sessionExerciseId],
                enabled = enabled,
                onDraftChange = { field, value ->
                    onDraftChange(exercise.sessionExerciseId, field, value)
                },
                onSetTypeChange = { type ->
                    onSetTypeChange(exercise.sessionExerciseId, type)
                },
                onLogSet = { onLogSet(exercise.sessionExerciseId) },
                onDeleteSet = onDeleteSet,
                onRepeatLastSet = { onRepeatLastSet(exercise.sessionExerciseId) },
                onRemoveExercise = { onRemoveExercise(exercise) },
            )
        }
        item(key = "add-exercise") {
            androidx.compose.material3.OutlinedButton(
                onClick = onAddExerciseRequest,
                enabled = enabled,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                Text(stringResource(R.string.session_add_exercise))
            }
        }
        item(key = "finish") {
            Button(
                onClick = onFinishRequest,
                enabled = enabled,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                Text(stringResource(R.string.session_finish_workout))
            }
        }
    }
}

@Composable
private fun OngoingExerciseCard(
    position: Int,
    exercise: OngoingExercise,
    draft: SetDraft,
    error: String?,
    enabled: Boolean,
    onDraftChange: (SetField, String) -> Unit,
    onSetTypeChange: (WorkoutSetType) -> Unit,
    onLogSet: () -> Unit,
    onDeleteSet: (WorkoutSet) -> Unit,
    onRepeatLastSet: () -> Unit,
    onRemoveExercise: () -> Unit,
) {
    GymFiikGlassCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${position + 1}. ${exerciseDisplayName(exercise.exercise)}",
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onRemoveExercise, enabled = enabled) {
                    Text(stringResource(R.string.common_remove), color = MaterialTheme.colorScheme.error)
                }
            }
            if (exercise.sets.isEmpty()) {
                Text(
                    text = stringResource(R.string.session_no_sets),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                exercise.sets.forEach { set ->
                    LoggedSetCard(
                        set = set,
                        highlighted = set.id == exercise.sets.lastOrNull()?.id,
                        onDelete = { onDeleteSet(set) },
                    )
                }
            }
            Text(
                text = stringResource(R.string.session_next_set, exercise.sets.size + 1),
                style = MaterialTheme.typography.labelMedium,
                fontFamily = LocalMonoFontFamily.current,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(R.string.session_set_type_label),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                WorkoutSetType.entries.forEach { type ->
                    FilterChip(
                        selected = draft.setType == type,
                        onClick = { onSetTypeChange(type) },
                        enabled = enabled,
                        label = { Text(setTypeLabel(type)) },
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SetTextField(
                    value = draft.reps,
                    label = stringResource(R.string.session_reps_label),
                    keyboardType = KeyboardType.Number,
                    onValueChange = { onDraftChange(SetField.REPS, it) },
                    modifier = Modifier.weight(1f),
                    enabled = enabled,
                )
                SetTextField(
                    value = draft.weightKg,
                    label = stringResource(R.string.session_weight_kg_label),
                    keyboardType = KeyboardType.Decimal,
                    onValueChange = { onDraftChange(SetField.WEIGHT, it) },
                    modifier = Modifier.weight(1f),
                    enabled = enabled,
                )
                SetTextField(
                    value = draft.rpe,
                    label = "RPE",
                    keyboardType = KeyboardType.Decimal,
                    onValueChange = { onDraftChange(SetField.RPE, it) },
                    modifier = Modifier.weight(1f),
                    enabled = enabled,
                )
            }
            OutlinedTextField(
                value = draft.notes,
                onValueChange = { onDraftChange(SetField.NOTES, it) },
                label = { Text(stringResource(R.string.session_notes_optional)) },
                enabled = enabled,
                modifier = Modifier.fillMaxWidth(),
            )
            error?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            if (exercise.sets.isNotEmpty()) {
                androidx.compose.material3.TextButton(
                    onClick = onRepeatLastSet,
                    enabled = enabled,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(stringResource(R.string.session_repeat_last_set)) }
            }
            Button(
                onClick = onLogSet,
                enabled = enabled,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.session_register_set))
            }
        }
    }
}

@Composable
private fun setTypeLabel(type: WorkoutSetType): String = stringResource(
    when (type) {
        WorkoutSetType.WARMUP -> R.string.set_type_warmup
        WorkoutSetType.PRINCIPAL -> R.string.set_type_principal
        WorkoutSetType.BACKOFF -> R.string.set_type_backoff
        WorkoutSetType.FAILURE -> R.string.set_type_failure
    }
)

@Composable
private fun LoggedSetCard(
    set: WorkoutSet,
    highlighted: Boolean,
    onDelete: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, if (highlighted) LocalAccentColor.current else MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = describeWorkoutSet(set, LocalAppLocale.current),
                style = MaterialTheme.typography.bodyMedium,
                fontFamily = LocalMonoFontFamily.current,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onDelete) {
                Text(stringResource(R.string.common_delete), color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun SetTextField(
    value: String,
    label: String,
    keyboardType: KeyboardType,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        enabled = enabled,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        modifier = modifier,
    )
}

/**
 * Finish confirmation: optional session notes can be added, the
 * recorded sets are kept in the history either way. Canceling keeps
 * the workout running; the typed notes survive a failed finish
 * because they are hoisted in the screen.
 *
 * Spec rule (*Erros e estados vazios*: "tentativa de finalizar treino
 * sem dados relevantes"): when [loggedSetCount] is zero the regular
 * "sets are saved" reassurance is replaced by an explicit warning —
 * finishing is still one deliberate tap away, but an empty session is
 * never confirmed as if it had data (and since history is append-only,
 * it cannot be removed afterwards).
 */
@Composable
private fun FinishWorkoutDialog(
    notes: String,
    loggedSetCount: Int,
    elapsedMillis: Long? = null,
    showTemplateUpdateChoice: Boolean = false,
    templateName: String = "",
    onNotesChange: (String) -> Unit,
    onConfirm: (applySessionToTemplate: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var applyToTemplate by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.session_finish_question)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (loggedSetCount == 0) {
                    Text(
                        text = stringResource(R.string.session_finish_empty_warning),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                } else {
                    Text(stringResource(R.string.session_finish_sets_saved))
                }
                elapsedMillis?.let { ms ->
                    Text(
                        text = stringResource(R.string.session_total_time, com.gymfiik.app.ui.components.formatElapsedDuration(ms.coerceAtLeast(0L))),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                if (showTemplateUpdateChoice) {
                    Text(
                        text = stringResource(
                            R.string.session_changed_exercises_question,
                            if (templateName.isBlank()) "" else " \"$templateName\"",
                        ),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().clickable { applyToTemplate = false },
                    ) {
                        RadioButton(
                            selected = !applyToTemplate,
                            onClick = { applyToTemplate = false },
                        )
                        Text(stringResource(R.string.session_keep_original_routine))
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().clickable { applyToTemplate = true },
                    ) {
                        RadioButton(
                            selected = applyToTemplate,
                            onClick = { applyToTemplate = true },
                        )
                        Text(stringResource(R.string.session_update_routine_today))
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = onNotesChange,
                    label = { Text(stringResource(R.string.session_workout_notes_optional)) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(applyToTemplate) }) {
                Text(stringResource(R.string.session_finish))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.session_continue_workout))
            }
        },
    )
}

@Composable
private fun rememberElapsedMillis(startedAt: Long): Long {
    val elapsed by produceState(
        initialValue = (System.currentTimeMillis() - startedAt).coerceAtLeast(0L),
        key1 = startedAt,
    ) {
        while (isActive) {
            value = (System.currentTimeMillis() - startedAt).coerceAtLeast(0L)
            delay(1_000L)
        }
    }
    return elapsed
}

@Composable
private fun WorkoutCelebrationDialog(
    summary: com.gymfiik.app.domain.model.WorkoutSummary,
    onConfirm: () -> Unit,
) {
    val accent = LocalAccentColor.current
    val reduceMotion = rememberReduceMotion()
    AlertDialog(
        onDismissRequest = onConfirm,
        title = { Text(if (summary.leveledUp) stringResource(R.string.session_congratulations) else stringResource(R.string.session_workout_done)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .align(Alignment.CenterHorizontally)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(accent, accent.copy(alpha = 0.55f)),
                            ),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "+${summary.xpEarned}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                }
                Text(
                    text = stringResource(R.string.session_xp_gained),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
                summary.levelUpMessage?.let { message ->
                    Text(
                        text = message,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = accent,
                    )
                }
                Text(
                    text = stringResource(
                        R.string.session_time_volume,
                        formatElapsedDuration(summary.durationMillis),
                        summary.setCount,
                        formatVolumeKg(summary.volumeKg, LocalAppLocale.current),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (summary.personalRecordExercises.isNotEmpty()) {
                    val recordNames = summary.personalRecordExercises.map { exerciseDisplayName(it) }
                    Text(
                        text = stringResource(R.string.session_personal_records, recordNames.joinToString(", ")),
                        style = MaterialTheme.typography.titleSmall,
                        color = accent,
                    )
                }
                if (summary.helpedWeeklyGoal) {
                    Text(
                        text = stringResource(R.string.session_weekly_goal_helped),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                summary.pointsToNextLevel?.let { remaining ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = stringResource(R.string.session_points_to_level, remaining, rankingLevelLabel(summary.newRank)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        val fraction = com.gymfiik.app.domain.model.rankingProgress(
                            summary.totalPointsAfter,
                        ).fraction
                        LinearProgressIndicator(
                            progress = { fraction },
                            modifier = Modifier.fillMaxWidth(),
                            color = accent,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(stringResource(R.string.session_view_history)) }
        },
    )
}


private fun formatVolumeKg(valueKg: Double, locale: java.util.Locale = java.util.Locale.getDefault()): String =
    if (valueKg >= 1000) "${formatDecimalValue(valueKg / 1000, locale)} t"
    else "${formatDecimalValue(valueKg, locale)} kg"

/**
 * Pet da sessão de treino: companheiro no canto (FAB) que dá um pulinho
 * ao registrar série ([celebrate]) e comemora ao concluir ([cheer]).
 * A stage/estágio vem do histórico real (melhor sequência semanal),
 * então ele acompanha a evolução do Perfil.
 */
/**
 * Pet flutuante da sessão: arrastável dentro da área do treino, com a
 * posição salva entre sessões (normalizada 0..1), toque duplo para
 * voltar ao canto padrão, toque único para pedir um incentivo e balão
 * de fala para cada reação (série, descanso, marco, finalização).
 */
@Composable
private fun SessionPetOverlay(
    containerWidthPx: Int,
    containerHeightPx: Int,
    savedOffset: Pair<Float, Float>,
    reaction: PetReaction?,
    onReactionConsumed: (Long) -> Unit,
    onTap: () -> Unit,
    onOffsetSaved: (Float, Float) -> Unit,
    onReset: () -> Unit,
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    var tapJob by remember { mutableStateOf<Job?>(null) }
    val petSizePx = with(density) { 64.dp.toPx() }
    val gapPx = with(density) { 8.dp.toPx() }
    val maxX = (containerWidthPx - petSizePx).coerceAtLeast(0f)
    val maxY = (containerHeightPx - petSizePx).coerceAtLeast(0f)
    var offset by remember { mutableStateOf(savedOffset) }
    var dragging by remember { mutableStateOf(false) }
    LaunchedEffect(savedOffset) {
        if (!dragging) offset = savedOffset
    }

    val pxX = offset.first.coerceIn(0f, 1f) * maxX
    val pxY = offset.second.coerceIn(0f, 1f) * maxY

    // Pet arrastável + toque duplo para resetar.
    Box(
        modifier = Modifier
            .offset { IntOffset(pxX.roundToInt(), pxY.roundToInt()) }
            .size(64.dp)
            .pointerInput(maxX, maxY) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    val startOffset = offset
                    val startPxX = startOffset.first.coerceIn(0f, 1f) * maxX
                    val startPxY = startOffset.second.coerceIn(0f, 1f) * maxY
                    var totalDx = 0f
                    var totalDy = 0f
                    var draggingNow = false
                    val touchSlop = viewConfiguration.touchSlop
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            if (draggingNow) {
                                dragging = false
                                onOffsetSaved(
                                    offset.first.coerceIn(0f, 1f),
                                    offset.second.coerceIn(0f, 1f),
                                )
                            } else {
                                val pending = tapJob
                                if (pending != null && pending.isActive) {
                                    pending.cancel()
                                    tapJob = null
                                    offset = 1f to 1f
                                    onReset()
                                } else {
                                    tapJob = scope.launch {
                                        delay(viewConfiguration.doubleTapTimeoutMillis.toLong())
                                        onTap()
                                    }
                                }
                            }
                            break
                        }
                        val delta = change.positionChange()
                        totalDx += delta.x
                        totalDy += delta.y
                        if (!draggingNow && (abs(totalDx) > touchSlop || abs(totalDy) > touchSlop)) {
                            draggingNow = true
                            dragging = true
                            tapJob?.cancel()
                            tapJob = null
                        }
                        if (draggingNow) {
                            val newPxX = (startPxX + totalDx).coerceIn(0f, maxX)
                            val newPxY = (startPxY + totalDy).coerceIn(0f, maxY)
                            offset = (
                                if (maxX > 0f) newPxX / maxX else 1f
                            ) to (
                                if (maxY > 0f) newPxY / maxY else 1f
                            )
                            change.consume()
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        OngoingSessionPet(
            reaction = reaction,
            onReactionConsumed = onReactionConsumed,
        )
    }

    if (reaction != null && containerWidthPx > 0 && containerHeightPx > 0) {
        var bubbleHeightPx by remember { mutableFloatStateOf(0f) }
        val bubbleMaxPx = with(density) { 200.dp.toPx() }
            .coerceAtMost(containerWidthPx.toFloat())
        val bubbleX: Float
        val alignEnd = (pxX + petSizePx / 2f) > containerWidthPx / 2f
        val maxBubbleX = (containerWidthPx - bubbleMaxPx).coerceAtLeast(0f)
        bubbleX = if (alignEnd) {
            (pxX + petSizePx - bubbleMaxPx).coerceIn(0f, maxBubbleX)
        } else {
            pxX.coerceIn(0f, maxBubbleX)
        }
        val aboveY = pxY - gapPx - bubbleHeightPx
        val bubbleY = if (aboveY >= 0f) {
            aboveY
        } else {
            (pxY + petSizePx + gapPx).coerceAtMost(
                (containerHeightPx - bubbleHeightPx).coerceAtLeast(0f),
            )
        }
        Box(
            modifier = Modifier
                .offset { IntOffset(bubbleX.roundToInt(), bubbleY.roundToInt()) }
                .width(with(density) { bubbleMaxPx.toDp() })
                .wrapContentWidth(if (alignEnd) Alignment.End else Alignment.Start),
        ) {
            Surface(
                modifier = Modifier.onSizeChanged { bubbleHeightPx = it.height.toFloat() },
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.inverseSurface,
                contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                tonalElevation = 3.dp,
                shadowElevation = 4.dp,
            ) {
                Text(
                    text = stringResource(petReactionMessageRes(reaction)),
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }
    }
}

@Composable
private fun OngoingSessionPet(
    reaction: PetReaction?,
    onReactionConsumed: (Long) -> Unit,
) {
    val petStage = rememberPetStage()
    val petDesc = stringResource(R.string.session_pet_cd)
    val celebrate = reaction != null && petReactionUsesCelebrate(reaction.kind)
    val cheer = reaction != null && !petReactionUsesCelebrate(reaction.kind)
    Box(
        modifier = Modifier.size(64.dp),
        contentAlignment = Alignment.Center,
    ) {
        com.gymfiik.app.ui.components.CompanionPet(
            stage = petStage.stage,
            accessoryLabel = petStage.accessory,
            growth = petStage.growth,
            sad = false,
            celebrate = celebrate,
            cheer = cheer,
            reactionId = reaction?.id ?: 0L,
            contentDescription = petDesc,
        )
    }
    LaunchedEffect(reaction?.id) {
        val active = reaction ?: return@LaunchedEffect
        delay(petReactionDurationMillis(active.kind))
        onReactionConsumed(active.id)
    }
}

/** Estágio/acessório/crescimento do pet a partir do histórico (mesma regra do Perfil). */
@Composable
private fun rememberPetStage(): PetStageInfo {
    // O ProfileViewModel tem dependências (não nasce com o viewModel() sem
    // factory) — sem a Factory o pet da sessão derrubava o app ao abrir.
    val viewModel: com.gymfiik.app.ui.screens.tabs.ProfileViewModel =
        viewModel(factory = com.gymfiik.app.ui.screens.tabs.ProfileViewModel.Factory)
    val streak by viewModel.weeklyStreak.collectAsState()
    val totalXp by viewModel.totalXp.collectAsState()
    return remember(streak, totalXp) {
        val evolution = com.gymfiik.app.domain.model.companionEvolution(totalXp, streak.bestWeeks)
        PetStageInfo(
            stage = evolution.stage,
            accessory = evolution.accessory,
            growth = evolution.growth,
        )
    }
}

internal data class PetStageInfo(
    val stage: com.gymfiik.app.domain.model.CompanionStage,
    val accessory: String?,
    val growth: Float,
)
