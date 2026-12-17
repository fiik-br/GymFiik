package com.gymfiik.app.ui.screens.exercises

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gymfiik.app.R
import com.gymfiik.app.domain.model.Exercise
import com.gymfiik.app.ui.components.ExercisePhoto
import com.gymfiik.app.ui.components.exerciseDisplayName
import com.gymfiik.app.ui.components.muscleGroupDisplayLabel
import com.gymfiik.app.ui.components.equipmentDisplayLabel

/**
 * Active exercise catalog: lists the exercises (photo thumbnail, name and
 * optional muscle group/equipment) narrowed by a name search and
 * muscle-group/equipment filter chips built from the catalog itself,
 * opens the form to create/edit, deactivates seed exercises and deletes
 * custom exercises with confirmation and history-safe fallback.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExercisesScreen(
    onBack: () -> Unit,
    onAddExercise: () -> Unit,
    onEditExercise: (Long) -> Unit,
    viewModel: ExerciseViewModel = viewModel(factory = ExerciseViewModel.Factory),
) {
    val listState by viewModel.listState.collectAsState()
    val listError by viewModel.listError.collectAsState()
    val lastDeleteOutcome by viewModel.lastDeleteOutcome.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var pendingDeactivation by remember { mutableStateOf<Exercise?>(null) }
    var pendingDeletion by remember { mutableStateOf<Exercise?>(null) }

    LaunchedEffect(listError) {
        listError?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearListError()
        }
    }
    LaunchedEffect(lastDeleteOutcome) {
        lastDeleteOutcome?.let { outcome ->
            deleteOutcomeMessage(outcome)?.let { snackbarHostState.showSnackbar(it) }
            viewModel.clearDeleteOutcome()
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.exercises_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.common_back))
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddExercise) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.exercises_new))
            }
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (listState.all.isEmpty()) {
                EmptyExercisesList(modifier = Modifier.align(Alignment.Center))
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    ExerciseSearchField(
                        query = listState.filter.query,
                        onQueryChange = viewModel::updateQuery,
                    )
                    ExerciseFacetFilters(
                        state = listState,
                        onSelectMuscleGroup = viewModel::selectMuscleGroup,
                        onSelectEquipment = viewModel::selectEquipment,
                    )
                    Box(modifier = Modifier.fillMaxSize()) {
                        if (listState.filtered.isEmpty()) {
                            FilteredEmptyExercisesList(
                                onClearFilter = viewModel::clearFilter,
                                modifier = Modifier.align(Alignment.Center),
                            )
                        } else {
                            LazyColumn(modifier = Modifier.fillMaxSize()) {
                                items(listState.filtered, key = { it.id }) { exercise ->
                                    ExerciseListItem(
                                        exercise = exercise,
                                        onClick = { onEditExercise(exercise.id) },
                                        onDeactivate = { pendingDeactivation = exercise },
                                        onDelete = { pendingDeletion = exercise },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDeactivation?.let { exercise ->
        AlertDialog(
            onDismissRequest = { pendingDeactivation = null },
            title = { Text(stringResource(R.string.exercises_disable_question)) },
            text = {
                Text(stringResource(R.string.exercises_disable_desc, exerciseDisplayName(exercise)))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deactivate(exercise.id)
                        pendingDeactivation = null
                    }
                ) {
                    Text(stringResource(R.string.exercises_disable))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeactivation = null }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }

    pendingDeletion?.let { exercise ->
        AlertDialog(
            onDismissRequest = { pendingDeletion = null },
            title = { Text(stringResource(R.string.exercises_delete_custom)) },
            text = {
                Text(stringResource(R.string.exercises_delete_desc, exerciseDisplayName(exercise)))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.delete(exercise.id)
                        pendingDeletion = null
                    }
                ) {
                    Text(stringResource(R.string.common_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeletion = null }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }
}

/**
 * Name search of the exercise list: accent/case-insensitive contains
 * (see [normalizeSearchText]). The clear icon only clears the text —
 * the facet chips below keep their selections.
 */
@Composable
private fun ExerciseSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 8.dp),
        singleLine = true,
        placeholder = { Text(stringResource(R.string.exercises_search)) },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        trailingIcon = if (query.isNotEmpty()) {
            {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(Icons.Filled.Clear, contentDescription = stringResource(R.string.exercises_clear_search))
                }
            }
        } else {
            null
        },
    )
}

/**
 * Facet chips (exact match on muscle group / equipment), built from
 * the distinct values the catalog itself carries — free-text fields
 * included. Rendered only when at least one option exists; tapping
 * the selected chip again clears the facet.
 */
@Composable
private fun ExerciseFacetFilters(
    state: ExerciseListUiState,
    onSelectMuscleGroup: (String?) -> Unit,
    onSelectEquipment: (String?) -> Unit,
) {
    if (state.muscleGroupOptions.isNotEmpty() || state.equipmentOptions.isNotEmpty()) {
        Column(modifier = Modifier.padding(top = 8.dp)) {
            if (state.muscleGroupOptions.isNotEmpty()) {
                FacetChipRow(
                    label = stringResource(R.string.exercise_muscle_group),
                    options = state.muscleGroupOptions,
                    selected = state.filter.muscleGroup,
                    onSelect = onSelectMuscleGroup,
                    labelFor = { muscleGroupDisplayLabel(it) ?: it },
                )
            }
            if (state.equipmentOptions.isNotEmpty()) {
                FacetChipRow(
                    label = stringResource(R.string.exercise_equipment),
                    options = state.equipmentOptions,
                    selected = state.filter.equipment,
                    onSelect = onSelectEquipment,
                    labelFor = { equipmentDisplayLabel(it) ?: it },
                )
            }
        }
    }
}

@Composable
private fun FacetChipRow(
    label: String,
    options: List<String>,
    selected: String?,
    onSelect: (String?) -> Unit,
    labelFor: @androidx.compose.runtime.Composable (String) -> String,
) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 16.dp),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = selected == null,
                onClick = { onSelect(null) },
                label = { Text(stringResource(R.string.exercises_all)) },
            )
            options.forEach { option ->
                FilterChip(
                    selected = selected == option,
                    onClick = { onSelect(if (selected == option) null else option) },
                    label = { Text(labelFor(option)) },
                )
            }
        }
    }
}

/** The catalog is not empty, but the current search/filters match nothing. */
@Composable
private fun FilteredEmptyExercisesList(
    onClearFilter: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.exercises_none_found),
            style = MaterialTheme.typography.titleMedium,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.exercises_adjust_filters),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TextButton(onClick = onClearFilter) {
            Text(stringResource(R.string.exercises_clear_filters))
        }
    }
}

@Composable
private fun EmptyExercisesList(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.exercises_none_registered),
            style = MaterialTheme.typography.titleMedium,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.exercises_first_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ExerciseListItem(
    exercise: Exercise,
    onClick: () -> Unit,
    onDeactivate: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        ExercisePhoto(
            photoPath = exercise.photoUri,
            fallbackLabel = exercise.name.firstOrNull()?.toString() ?: "?",
            contentDescription = stringResource(R.string.exercise_photo_cd),
            maxDecodeDimension = 192,
            muscleGroup = exercise.primaryMuscleGroup,
            modifier = Modifier.size(48.dp),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = exerciseDisplayName(exercise),
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val details = listOfNotNull(muscleGroupDisplayLabel(exercise.primaryMuscleGroup), equipmentDisplayLabel(exercise.equipment))
                .joinToString(" · ")
            if (details.isNotBlank()) {
                Text(
                    text = details,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Box {
            IconButton(onClick = { menuOpen = true }) {
                Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.exercises_actions))
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.common_edit)) },
                    onClick = {
                        menuOpen = false
                        onClick()
                    },
                )
                if (exercise.custom && exercise.active) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.common_delete), color = MaterialTheme.colorScheme.error) },
                        onClick = {
                            menuOpen = false
                            onDelete()
                        },
                    )
                } else {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.exercises_disable)) },
                        onClick = {
                            menuOpen = false
                            onDeactivate()
                        },
                    )
                }
            }
        }
    }
}
