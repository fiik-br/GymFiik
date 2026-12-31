package com.gymfiik.app.ui.screens.templates

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gymfiik.app.R
import com.gymfiik.app.domain.model.Exercise
import com.gymfiik.app.domain.model.MUSCLE_GROUPS
import com.gymfiik.app.ui.components.ExercisePhoto
import com.gymfiik.app.ui.components.exerciseDisplayName
import com.gymfiik.app.ui.components.muscleGroupDisplayLabel
import com.gymfiik.app.ui.components.equipmentDisplayLabel

/**
 * Chave de comparação usada pelo ViewModel da ficha, reexportada aqui
 * para que o pacote do seletor (e seus testes) compartilhem a mesma
 * regra de duplicata do catálogo de exercícios.
 */
internal fun normalizedExerciseName(value: String): String =
    com.gymfiik.app.ui.screens.exercises.normalizedExerciseName(value)

/**
 * Seletor da ficha: multisseleção com filtro por nome, miniatura e rótulo
 * do grupo muscular em cada linha, contador de selecionados, botão de
 * detalhes (foto local e observações do próprio exercício) e criação de
 * exercício personalizado sem sair do diálogo.
 *
 * A seleção vive fora do filtro: mudar a busca nunca descarta escolhas
 * feitas em outras visões, e a confirmação devolve todas elas. O botão
 * de criar fica sempre disponível; quando a busca está vazia ele ainda
 * sugere o nome digitado. O formulário só oferece os grupos aprovados
 * em [MUSCLE_GROUPS] e, em caso de erro, mantém nome e grupo digitados;
 * em caso de sucesso o id retornado entra na seleção atual.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExercisePickerDialog(
    exercises: List<Exercise>,
    onDismiss: () -> Unit,
    onConfirm: (List<Exercise>) -> Unit,
    onCreateExercise: (name: String, muscleGroup: String, onComplete: (Result<Long>) -> Unit) -> Unit,
) {
    var filter by remember { mutableStateOf("") }
    val pickerCreateFailedMessage = stringResource(R.string.picker_create_failed)
    var selectedIds by remember { mutableStateOf(emptySet<Long>()) }
    // Exercícios criados aqui podem ser confirmados antes de o Flow do Room
    // emitir a nova linha; guardamos uma cópia leve para não perder a seleção.
    var createdExercises by remember { mutableStateOf(emptyMap<Long, Exercise>()) }
    var detailExercise by remember { mutableStateOf<Exercise?>(null) }

    var customOpen by remember { mutableStateOf(false) }
    val chooseMuscleGroupMessage = stringResource(R.string.exercise_choose_muscle_group)
    var customName by remember { mutableStateOf("") }
    var customGroup by remember { mutableStateOf<String?>(null) }
    var groupExpanded by remember { mutableStateOf(false) }
    var customError by remember { mutableStateOf<String?>(null) }
    var creating by remember { mutableStateOf(false) }

    // Um exercício criado aqui entra na seleção antes de o Flow do Room
    // emitir a linha: ele precisa aparecer (uma vez) mesmo nessa janela.
    val catalog = (exercises + createdExercises.values).distinctBy { it.id }
    val visible = if (filter.isBlank()) {
        catalog
    } else {
        val query = filter.trim()
        catalog.filter { normalizedExerciseName(it.name).contains(normalizedExerciseName(query)) }
    }

    fun openCustomForm(prefill: String) {
        customName = prefill
        customGroup = null
        customError = null
        groupExpanded = false
        customOpen = true
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (selectedIds.isEmpty()) {
                    stringResource(R.string.picker_add_exercises)
                } else {
                    stringResource(R.string.picker_add_exercises_count, selectedIds.size)
                },
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = filter,
                    onValueChange = { filter = it },
                    label = { Text(stringResource(R.string.exercises_search)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (visible.isEmpty()) {
                    Text(
                        text = stringResource(R.string.exercises_none_found),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    TextButton(onClick = { openCustomForm(filter.trim()) }) {
                        Text(
                            if (filter.isBlank()) {
                                stringResource(R.string.picker_create_exercise)
                            } else {
                                stringResource(R.string.picker_create_named, filter.trim())
                            },
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        items(visible, key = { it.id }) { exercise ->
                            PickerExerciseRow(
                                exercise = exercise,
                                checked = exercise.id in selectedIds,
                                onToggle = {
                                    selectedIds = if (exercise.id in selectedIds) {
                                        selectedIds - exercise.id
                                    } else {
                                        selectedIds + exercise.id
                                    }
                                },
                                onInfo = { detailExercise = exercise },
                            )
                        }
                    }
                }
                // Ação fixa: a criação continua acessível mesmo quando a
                // busca encontra exercícios (e também no estado vazio).
                TextButton(onClick = { openCustomForm("") }) {
                    Text(stringResource(R.string.exercise_create_custom))
                }
            }
        },
        confirmButton = {
            TextButton(
                // Devolve toda a seleção, inclusive exercícios escondidos
                // pelo filtro atual — nenhuma escolha é perdida.
                onClick = {
                    onConfirm(
                        (exercises + createdExercises.values)
                            .filter { it.id in selectedIds }
                            .distinctBy { it.id },
                    )
                },
                enabled = selectedIds.isNotEmpty(),
            ) {
                Text(stringResource(R.string.template_add) + " (${selectedIds.size})")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.common_cancel))
            }
        },
    )

    detailExercise?.let { exercise ->
        ExerciseDetailsDialog(
            exercise = exercise,
            onClose = { detailExercise = null },
        )
    }

    if (customOpen) {
        AlertDialog(
            onDismissRequest = { if (!creating) customOpen = false },
            title = { Text(stringResource(R.string.exercises_new)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = customName,
                        onValueChange = {
                            customName = it
                            customError = null
                        },
                        label = { Text(stringResource(R.string.exercise_name_required)) },
                        isError = customError != null,
                        singleLine = true,
                        enabled = !creating,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    ExposedDropdownMenuBox(
                        expanded = groupExpanded && !creating,
                        onExpandedChange = { expanded ->
                            if (!creating) groupExpanded = expanded
                        },
                    ) {
                        OutlinedTextField(
                            value = customGroup.orEmpty(),
                            onValueChange = {},
                            label = { Text(stringResource(R.string.exercise_muscle_group)) },
                            readOnly = true,
                            enabled = !creating,
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(
                                    expanded = groupExpanded && !creating,
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = !creating),
                        )
                        ExposedDropdownMenu(
                            expanded = groupExpanded && !creating,
                            onDismissRequest = { groupExpanded = false },
                        ) {
                            MUSCLE_GROUPS.forEach { group ->
                                DropdownMenuItem(
                                    text = { Text(group) },
                                    onClick = {
                                        customGroup = group
                                        groupExpanded = false
                                        customError = null
                                    },
                                )
                            }
                        }
                    }
                    customError?.let { error ->
                        Text(
                            text = error,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    Text(
                        text = stringResource(R.string.exercise_create_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !creating,
                    onClick = {
                        val group = customGroup
                        if (group == null) {
                            customError = chooseMuscleGroupMessage
                            return@TextButton
                        }
                        creating = true
                        customError = null
                        onCreateExercise(customName, group) { result ->
                            creating = false
                            result.fold(
                                onSuccess = { newId ->
                                    selectedIds = selectedIds + newId
                                    createdExercises = createdExercises + mapOf(
                                        newId to Exercise(
                                            id = newId,
                                            name = customName.trim(),
                                            primaryMuscleGroup = customGroup,
                                        ),
                                    )
                                    customOpen = false
                                    customName = ""
                                    customGroup = null
                                    // O catálogo atualiza via Flow; limpar o filtro
                                    // garante que o exercício criado fique visível.
                                    filter = ""
                                },
                                onFailure = { error ->
                                    // Nome e grupo permanecem para nova tentativa.
                                    customError = error.message ?: pickerCreateFailedMessage
                                },
                            )
                        }
                    },
                ) {
                    Text(if (creating) stringResource(R.string.common_saving) else stringResource(R.string.common_create))
                }
            },
            dismissButton = {
                TextButton(onClick = { customOpen = false }, enabled = !creating) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }
}

/** Uma linha do seletor: checkbox, miniatura, nome, grupo e detalhes. */
@Composable
private fun PickerExerciseRow(
    exercise: Exercise,
    checked: Boolean,
    onToggle: () -> Unit,
    onInfo: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Checkbox(checked = checked, onCheckedChange = null)
        ExercisePhoto(
            photoPath = exercise.photoUri,
            fallbackLabel = exercise.name.firstOrNull()?.uppercase().orEmpty().ifEmpty { "?" },
            contentDescription = stringResource(R.string.exercise_photo_cd),
            maxDecodeDimension = 128,
            muscleGroup = exercise.primaryMuscleGroup,
            modifier = Modifier.size(40.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = exerciseDisplayName(exercise),
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = muscleGroupDisplayLabel(exercise.primaryMuscleGroup?.takeIf { it.isNotBlank() })
                    ?: stringResource(R.string.exercise_no_muscle_group),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(onClick = onInfo) {
            Icon(Icons.Filled.Info, contentDescription = stringResource(R.string.exercises_actions))
        }
    }
}

/**
 * Detalhes do exercício: imagem salva localmente, grupo, equipamento e
 * observações escritas pelo usuário. Sem imagem/observações há um texto de fallback explícito —
 * nada é inventado nem buscado na internet. Abrir os detalhes não altera
 * a seleção do seletor.
 */
@Composable
private fun ExerciseDetailsDialog(
    exercise: Exercise,
    onClose: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(exerciseDisplayName(exercise)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ExercisePhoto(
                    photoPath = exercise.photoUri,
                    fallbackLabel = stringResource(R.string.exercise_no_photo),
                    contentDescription = stringResource(R.string.exercise_photo_cd),
                    shape = RoundedCornerShape(12.dp),
                    muscleGroup = exercise.primaryMuscleGroup,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp),
                )
                Text(
                    text = stringResource(R.string.exercise_group_line, muscleGroupDisplayLabel(exercise.primaryMuscleGroup?.takeIf { it.isNotBlank() }) ?: stringResource(R.string.exercise_not_informed)),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = stringResource(R.string.exercise_equipment_line, equipmentDisplayLabel(exercise.equipment?.takeIf { it.isNotBlank() }) ?: stringResource(R.string.exercise_not_informed)),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = stringResource(R.string.exercise_notes),
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    text = exercise.notes?.takeIf { it.isNotBlank() }
                        ?: stringResource(R.string.exercise_no_instructions),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onClose) {
                Text(stringResource(R.string.common_close))
            }
        },
    )
}
