package com.gymfiik.app.ui.screens.templates

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import com.gymfiik.app.R
import com.gymfiik.app.ui.components.GymFiikPanel
import com.gymfiik.app.ui.components.GymFiikPanelDivider
import com.gymfiik.app.ui.components.GymFiikPrimaryButton
import com.gymfiik.app.ui.components.GymFiikSectionHeader
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle as collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gymfiik.app.domain.model.hasWeekday
import com.gymfiik.app.domain.model.weekdayShortLabel
import com.gymfiik.app.ui.theme.LocalAccentColor
import com.gymfiik.app.ui.components.exerciseDisplayName
import com.gymfiik.app.ui.components.muscleGroupDisplayLabel
import com.gymfiik.app.ui.components.equipmentDisplayLabel
import java.time.DayOfWeek

/**
 * Create/edit ficha form: required name (spec), optional notes and
 * the ordered exercise list — add from the catalog picker, remove,
 * move up/down and per-line targets (séries/reps/descanso). Errors
 * (invalid name, no exercises, invalid targets, save failure) keep
 * every typed field and show a message instead of failing silently.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutTemplateFormScreen(
    templateId: Long,
    onNavigateBack: () -> Unit,
    viewModel: WorkoutTemplateViewModel = viewModel(factory = WorkoutTemplateViewModel.Factory),
) {
    val state by viewModel.formState.collectAsState()
    val catalog by viewModel.exercises.collectAsState()
    var pickerOpen by remember { mutableStateOf(false) }

    LaunchedEffect(templateId) { viewModel.load(templateId) }

    // A completed save pops the form; the list updates reactively.
    LaunchedEffect(state.saved) {
        if (state.saved) onNavigateBack()
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = {
                    Text(if (templateId == 0L) stringResource(R.string.template_new) else stringResource(R.string.template_edit))
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.common_back))
                    }
                },
            )
        },
    ) { padding ->
        if (!state.loaded) {
            Column(
                modifier = Modifier.fillMaxSize().padding(padding),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                CircularProgressIndicator()
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                GymFiikSectionHeader(title = stringResource(R.string.template_info))
                OutlinedTextField(
                    value = state.name,
                    onValueChange = viewModel::updateName,
                    label = { Text(stringResource(R.string.exercise_name_required)) },
                    isError = state.nameError != null,
                    supportingText = state.nameError?.let { error -> { Text(error) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = state.notes,
                    onValueChange = viewModel::updateNotes,
                    label = { Text(stringResource(R.string.exercise_notes)) },
                    modifier = Modifier.fillMaxWidth(),
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.template_weekdays),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        text = stringResource(R.string.template_weekdays_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    DayOfWeek.entries.chunked(4).forEach { rowDays ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            rowDays.forEach { day ->
                                FilterChip(
                                    selected = state.weekdayMask.hasWeekday(day),
                                    onClick = { viewModel.toggleWeekday(day) },
                                    label = { Text(weekdayShortLabel(day)) },
                                    enabled = !state.saving,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            repeat(4 - rowDays.size) { Spacer(modifier = Modifier.weight(1f)) }
                        }
                    }
                }

                GymFiikSectionHeader(
                    title = stringResource(R.string.template_exercises),
                    action = stringResource(R.string.template_add),
                    onAction = { pickerOpen = true },
                )
                state.linesError?.let { error ->
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                if (state.lines.isEmpty()) {
                    Text(
                        text = stringResource(R.string.template_add_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    GymFiikPanel {
                        state.lines.forEachIndexed { index, draft ->
                            if (index > 0) GymFiikPanelDivider()
                            TemplateExerciseLine(
                                position = index,
                                isFirst = index == 0,
                                isLast = index == state.lines.lastIndex,
                                draft = draft,
                                enabled = !state.saving,
                                onTargetChange = { field, value ->
                                    viewModel.updateLineTarget(draft.key, field, value)
                                },
                                onRemove = { viewModel.removeLine(draft.key) },
                                onMoveUp = { viewModel.moveLine(draft.key, delta = -1) },
                                onMoveDown = { viewModel.moveLine(draft.key, delta = 1) },
                            )
                        }
                    }
                }
                state.targetError?.let { error ->
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                state.saveError?.let { error ->
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                GymFiikPrimaryButton(
                    text = stringResource(R.string.template_save),
                    onClick = { viewModel.save() },
                    enabled = canSubmitTemplateForm(state),
                )

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (pickerOpen) {
        ExercisePickerDialog(
            exercises = catalog,
            onDismiss = { pickerOpen = false },
            onConfirm = { selected ->
                viewModel.addExercises(selected)
                pickerOpen = false
            },
            onCreateExercise = viewModel::createCustomExercise,
        )
    }
}

/**
 * One exercise line inside the ficha editor panel: position + name +
 * reorder/remove actions, an accent summary chip of the target
 * (e.g. "3×10–12 · 60s") and the compact target fields.
 */
@Composable
private fun TemplateExerciseLine(
    position: Int,
    isFirst: Boolean,
    isLast: Boolean,
    draft: TemplateExerciseDraft,
    enabled: Boolean,
    onTargetChange: (TargetField, String) -> Unit,
    onRemove: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
) {
    val accent = LocalAccentColor.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = "${position + 1}.",
                style = MaterialTheme.typography.titleMedium,
                color = accent,
            )
            Text(
                text = if (draft.exercise.active) {
                    exerciseDisplayName(draft.exercise)
                } else {
                    exerciseDisplayName(draft.exercise) + stringResource(R.string.exercise_disabled_suffix)
                },
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onMoveUp, enabled = enabled && !isFirst) {
                Icon(Icons.Filled.KeyboardArrowUp, contentDescription = stringResource(R.string.template_move_up))
            }
            IconButton(onClick = onMoveDown, enabled = enabled && !isLast) {
                Icon(Icons.Filled.KeyboardArrowDown, contentDescription = stringResource(R.string.template_move_down))
            }
            IconButton(onClick = onRemove, enabled = enabled) {
                Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.template_remove_exercise))
            }
        }
        val restTemplate = stringResource(R.string.template_rest_summary)
        Text(
            text = targetSummary(
                sets = draft.targetSets,
                repsMin = draft.targetRepsMin,
                repsMax = draft.targetRepsMax,
                restSeconds = draft.restSeconds,
                restFormatter = { restTemplate.format(it) },
                freeTargetLabel = stringResource(R.string.template_free_target),
            ),
            style = MaterialTheme.typography.labelLarge,
            color = if (hasAnyTarget(draft)) accent else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TargetTextField(
                value = draft.targetSets,
                label = stringResource(R.string.template_sets),
                onValueChange = { onTargetChange(TargetField.SETS, it) },
                modifier = Modifier.weight(1f),
                enabled = enabled,
            )
            TargetTextField(
                value = draft.restSeconds,
                label = stringResource(R.string.template_rest_seconds),
                onValueChange = { onTargetChange(TargetField.REST, it) },
                modifier = Modifier.weight(1f),
                enabled = enabled,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TargetTextField(
                value = draft.targetRepsMin,
                label = stringResource(R.string.template_reps_min),
                onValueChange = { onTargetChange(TargetField.REPS_MIN, it) },
                modifier = Modifier.weight(1f),
                enabled = enabled,
            )
            TargetTextField(
                value = draft.targetRepsMax,
                label = stringResource(R.string.template_reps_max),
                onValueChange = { onTargetChange(TargetField.REPS_MAX, it) },
                modifier = Modifier.weight(1f),
                enabled = enabled,
            )
        }
    }
}

/** True when any target field of the line carries a value. */
private fun hasAnyTarget(draft: TemplateExerciseDraft): Boolean =
    !draft.targetSets.isNullOrBlank() ||
        !draft.targetRepsMin.isNullOrBlank() ||
        !draft.targetRepsMax.isNullOrBlank() ||
        !draft.restSeconds.isNullOrBlank()

/**
 * One-line summary of the line target, e.g. "3×10–12 · descanso 60s".
 * Raw strings are echoed as typed (validation reports separately).
 */
internal fun targetSummary(
    sets: String?,
    repsMin: String?,
    repsMax: String?,
    restSeconds: String?,
    restFormatter: (String) -> String = { "descanso ${it}s" },
    freeTargetLabel: String = "Alvo livre",
): String = buildList {
    if (!sets.isNullOrBlank()) {
        val reps = when {
            !repsMin.isNullOrBlank() && !repsMax.isNullOrBlank() && repsMin != repsMax ->
                "$repsMin–$repsMax"
            !repsMin.isNullOrBlank() -> repsMin
            else -> "×"
        }
        add("$sets×$reps")
    } else if (!repsMin.isNullOrBlank() || !repsMax.isNullOrBlank()) {
        add(listOfNotNull(repsMin?.takeIf { it.isNotBlank() }, repsMax?.takeIf { it.isNotBlank() })
            .distinct()
            .joinToString("–")
            .let { "$it reps" })
    }
    restSeconds?.takeIf { it.isNotBlank() }?.let { add(restFormatter(it)) }
}.joinToString(" · ").ifBlank { freeTargetLabel }

@Composable
private fun TargetTextField(
    value: String,
    label: String,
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
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier,
    )
}
