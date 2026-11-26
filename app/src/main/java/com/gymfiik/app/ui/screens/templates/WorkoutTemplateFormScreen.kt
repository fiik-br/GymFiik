package com.gymfiik.app.ui.screens.templates

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import com.gymfiik.app.ui.components.GymFiikPanel
import com.gymfiik.app.ui.components.GymFiikPanelDivider
import com.gymfiik.app.ui.components.GymFiikPrimaryButton
import com.gymfiik.app.ui.components.GymFiikSectionHeader
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import com.gymfiik.app.domain.model.Exercise
import com.gymfiik.app.ui.theme.LocalAccentColor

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
                    Text(if (templateId == 0L) "Nova ficha" else "Editar ficha")
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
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
                GymFiikSectionHeader(title = "Informações")
                OutlinedTextField(
                    value = state.name,
                    onValueChange = viewModel::updateName,
                    label = { Text("Nome *") },
                    isError = state.nameError != null,
                    supportingText = state.nameError?.let { error -> { Text(error) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = state.notes,
                    onValueChange = viewModel::updateNotes,
                    label = { Text("Observações") },
                    modifier = Modifier.fillMaxWidth(),
                )

                GymFiikSectionHeader(
                    title = "Exercícios",
                    action = "Adicionar",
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
                        text = "Adicione pelo menos um exercício para montar a ficha.",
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
                    text = "Salvar ficha",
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
                    draft.exercise.name
                } else {
                    "${draft.exercise.name} (desativado)"
                },
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onMoveUp, enabled = enabled && !isFirst) {
                Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Mover para cima")
            }
            IconButton(onClick = onMoveDown, enabled = enabled && !isLast) {
                Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Mover para baixo")
            }
            IconButton(onClick = onRemove, enabled = enabled) {
                Icon(Icons.Filled.Delete, contentDescription = "Remover exercício")
            }
        }
        Text(
            text = targetSummary(
                sets = draft.targetSets,
                repsMin = draft.targetRepsMin,
                repsMax = draft.targetRepsMax,
                restSeconds = draft.restSeconds,
            ),
            style = MaterialTheme.typography.labelLarge,
            color = if (hasAnyTarget(draft)) accent else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TargetTextField(
                value = draft.targetSets,
                label = "Séries",
                onValueChange = { onTargetChange(TargetField.SETS, it) },
                modifier = Modifier.weight(1f),
                enabled = enabled,
            )
            TargetTextField(
                value = draft.restSeconds,
                label = "Descanso (s)",
                onValueChange = { onTargetChange(TargetField.REST, it) },
                modifier = Modifier.weight(1f),
                enabled = enabled,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TargetTextField(
                value = draft.targetRepsMin,
                label = "Reps mín",
                onValueChange = { onTargetChange(TargetField.REPS_MIN, it) },
                modifier = Modifier.weight(1f),
                enabled = enabled,
            )
            TargetTextField(
                value = draft.targetRepsMax,
                label = "Reps máx",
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
    restSeconds?.takeIf { it.isNotBlank() }?.let { add("descanso ${it}s") }
}.joinToString(" · ").ifBlank { "Alvo livre" }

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

/**
 * Catalog picker of the ficha form: multi-select with a simple name
 * filter, so a ficha can be assembled in one pass. Only the active
 * catalog is offered (deactivated exercises stay referenced where
 * they already are, but are not added to new fichas). Confirming
 * adds every checked exercise from the full catalog — picks hidden
 * behind the current filter are never dropped silently.
 */
@Composable
private fun ExercisePickerDialog(
    exercises: List<Exercise>,
    onDismiss: () -> Unit,
    onConfirm: (List<Exercise>) -> Unit,
) {
    var filter by remember { mutableStateOf("") }
    var selectedIds by remember { mutableStateOf(emptySet<Long>()) }

    val visible = if (filter.isBlank()) {
        exercises
    } else {
        exercises.filter { it.name.contains(filter.trim(), ignoreCase = true) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Adicionar exercícios") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = filter,
                    onValueChange = { filter = it },
                    label = { Text("Buscar") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (visible.isEmpty()) {
                    Text(
                        text = "Nenhum exercício encontrado",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        items(visible, key = { it.id }) { exercise ->
                            val checked = exercise.id in selectedIds
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedIds = if (checked) {
                                            selectedIds - exercise.id
                                        } else {
                                            selectedIds + exercise.id
                                        }
                                    }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Checkbox(checked = checked, onCheckedChange = null)
                                Column {
                                    Text(
                                        text = exercise.name,
                                        style = MaterialTheme.typography.bodyLarge,
                                    )
                                    exercise.primaryMuscleGroup?.let { group ->
                                        Text(
                                            text = group,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                // Adds the whole checked selection, including exercises
                // hidden by the current filter (spec: "nenhuma ação comum
                // deve falhar em silêncio").
                onClick = { onConfirm(exercises.filter { it.id in selectedIds }) },
                enabled = selectedIds.isNotEmpty(),
            ) {
                Text("Adicionar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        },
    )
}
