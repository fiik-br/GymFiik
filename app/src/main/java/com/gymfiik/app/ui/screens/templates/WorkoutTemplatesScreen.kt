package com.gymfiik.app.ui.screens.templates

import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gymfiik.app.R
import com.gymfiik.app.domain.model.WorkoutTemplate
import com.gymfiik.app.ui.components.gymFiikPanelItemShape
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import com.gymfiik.app.ui.components.GymFiikPanel
import com.gymfiik.app.ui.components.GymFiikPanelDivider
import com.gymfiik.app.ui.components.GymFiikPanelRow
import com.gymfiik.app.ui.components.GymFiikSectionHeader
import com.gymfiik.app.ui.components.formatDateTime
import com.gymfiik.app.ui.theme.LocalAccentColor

/**
 * Ficha list: active fichas first, archived ones below with a
 * "Reativar" action. Opens the form to create/edit, starts a workout
 * from the ficha ("Iniciar treino", the session screen owns the
 * execution), archives with a confirmation (soft delete — sessions
 * recorded from the ficha stay intact) and reactivates directly.
 * Layout follows the squared-panel language: one panel per section,
 * stacked rows separated by hairline dividers.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutTemplatesScreen(
    onBack: (() -> Unit)? = null,
    onAddTemplate: () -> Unit,
    onEditTemplate: (Long) -> Unit,
    onStartWorkout: (Long) -> Unit,
    viewModel: WorkoutTemplateViewModel = viewModel(factory = WorkoutTemplateViewModel.Factory),
) {
    val templates by viewModel.templates.collectAsState()
    val lastWorkoutByTemplate by viewModel.lastWorkoutByTemplate.collectAsState()
    val listError by viewModel.listError.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var pendingArchive by remember { mutableStateOf<WorkoutTemplate?>(null) }
    var pendingDelete by remember { mutableStateOf<WorkoutTemplate?>(null) }

    LaunchedEffect(listError) {
        listError?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearListError()
        }
    }

    val orderedActiveState = remember { mutableStateOf<List<WorkoutTemplate>>(emptyList()) }
    LaunchedEffect(templates) {
        orderedActiveState.value = templates.filter { it.active }
    }
    val active = orderedActiveState.value
    val archived = templates.filter { !it.active }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.routines_title)) },
                navigationIcon = {
                    onBack?.let { navigateBack ->
                        IconButton(onClick = navigateBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.common_back))
                        }
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddTemplate) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.routines_new))
            }
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (templates.isEmpty()) {
                EmptyTemplatesList(modifier = Modifier.align(Alignment.Center))
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 20.dp,
                        end = 20.dp,
                        top = 8.dp,
                        bottom = 96.dp,
                    ),
                ) {
                    if (active.isNotEmpty()) {
                        item(key = "header-active") {
                            Box(modifier = Modifier.padding(bottom = 12.dp)) {
                                GymFiikSectionHeader(title = stringResource(R.string.routines_active))
                            }
                        }
                        itemsIndexed(active, key = { _, template -> template.id }) { index, template ->
                            GymFiikPanel(
                                shape = gymFiikPanelItemShape(index, active.size),
                                modifier = if (index == active.lastIndex) {
                                    Modifier.padding(bottom = 12.dp)
                                } else {
                                    Modifier
                                },
                            ) {
                                if (index > 0) GymFiikPanelDivider()
                                ActiveTemplateRow(
                                    template = template,
                                    lastWorkoutAt = lastWorkoutByTemplate[template.id],
                                    onEdit = { onEditTemplate(template.id) },
                                    onArchive = { pendingArchive = template },
                                    onDelete = { pendingDelete = template },
                                    onStartWorkout = { onStartWorkout(template.id) },
                                    onMove = { offset ->
                                        orderedActiveState.value = moveTemplateBy(
                                            orderedActiveState.value,
                                            template.id,
                                            offset,
                                        )
                                    },
                                    onReorderDone = {
                                        viewModel.reorderTemplates(orderedActiveState.value.map { it.id })
                                    },
                                )
                            }
                        }
                    }
                    if (archived.isNotEmpty()) {
                        item(key = "header-archived") {
                            Box(modifier = Modifier.padding(bottom = 12.dp)) {
                                GymFiikSectionHeader(title = stringResource(R.string.routines_archived))
                            }
                        }
                        itemsIndexed(archived, key = { _, template -> template.id }) { index, template ->
                            GymFiikPanel(
                                shape = gymFiikPanelItemShape(index, archived.size),
                            ) {
                                if (index > 0) GymFiikPanelDivider()
                                ArchivedTemplateRow(
                                    template = template,
                                    onEdit = { onEditTemplate(template.id) },
                                    onReactivate = { viewModel.reactivate(template.id) },
                                    onDelete = { pendingDelete = template },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    pendingArchive?.let { template ->
        AlertDialog(
            onDismissRequest = { pendingArchive = null },
            title = { Text(stringResource(R.string.routines_archive_question)) },
            text = {
                Text(stringResource(R.string.routines_archive_desc_named, template.name))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.archive(template.id)
                        pendingArchive = null
                    }
                ) {
                    Text(stringResource(R.string.routines_archived))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingArchive = null }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }

    pendingDelete?.let { template ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(stringResource(R.string.routines_delete_question)) },
            text = {
                Text(stringResource(R.string.routines_delete_desc_named, template.name))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.delete(template.id)
                        pendingDelete = null
                    }
                ) {
                    Text(stringResource(R.string.common_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }
}

/**
 * One active ficha: name, one-line notes and last edit date; "Iniciar"
 * jumps straight into a workout, the menu keeps Editar/Arquivar.
 */
@Composable
private fun ActiveTemplateRow(
    template: WorkoutTemplate,
    lastWorkoutAt: Long?,
    onEdit: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit,
    onStartWorkout: () -> Unit,
    onMove: (Int) -> Unit,
    onReorderDone: () -> Unit,
) {
    val accent = LocalAccentColor.current
    var menuOpen by remember { mutableStateOf(false) }
    var dragDistance by remember { mutableFloatStateOf(0f) }
    val dragThreshold = with(LocalDensity.current) { 56.dp.toPx() }

    GymFiikPanelRow(onClick = onEdit) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .pointerInput(template.id) {
                        detectVerticalDragGestures(
                            onDragEnd = {
                                dragDistance = 0f
                                onReorderDone()
                            },
                            onDragCancel = { dragDistance = 0f },
                        ) { change, dragAmount ->
                            change.consume()
                            dragDistance += dragAmount
                            if (dragDistance <= -dragThreshold) {
                                onMove(-1)
                                dragDistance = 0f
                            } else if (dragDistance >= dragThreshold) {
                                onMove(1)
                                dragDistance = 0f
                            }
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Filled.Menu,
                    contentDescription = stringResource(R.string.routines_drag_reorder, template.name),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = template.name,
                    style = MaterialTheme.typography.titleMedium,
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
                Text(
                    text = lastWorkoutLabel(lastWorkoutAt, context = androidx.compose.ui.platform.LocalContext.current),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = stringResource(R.string.common_start),
                style = MaterialTheme.typography.labelLarge,
                color = accent,
                modifier = Modifier.padding(end = 4.dp),
            )
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.routines_actions))
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.common_edit)) },
                        onClick = {
                            menuOpen = false
                            onEdit()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.routines_archived)) },
                        onClick = {
                            menuOpen = false
                            onArchive()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.common_delete), color = MaterialTheme.colorScheme.error) },
                        onClick = {
                            menuOpen = false
                            onDelete()
                        },
                    )
                }
            }
        }
    }
}

/** One archived ficha: muted name + direct "Reativar" action. */
@Composable
private fun ArchivedTemplateRow(
    template: WorkoutTemplate,
    onEdit: () -> Unit,
    onReactivate: () -> Unit,
    onDelete: () -> Unit,
) {
    GymFiikPanelRow(onClick = onEdit) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = template.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(R.string.common_archived),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(onClick = onReactivate) {
                Text(stringResource(R.string.common_active))
            }
            TextButton(onClick = onDelete) {
                Text(stringResource(R.string.common_delete), color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun EmptyTemplatesList(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.routines_empty_title),
            style = MaterialTheme.typography.titleMedium,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.routines_empty_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}


internal fun moveTemplateBy(
    templates: List<WorkoutTemplate>,
    templateId: Long,
    offset: Int,
): List<WorkoutTemplate> {
    val from = templates.indexOfFirst { it.id == templateId }
    if (from < 0) return templates
    val to = (from + offset).coerceIn(0, templates.lastIndex)
    if (from == to) return templates
    return templates.toMutableList().apply { add(to, removeAt(from)) }
}

/**
 * "Último treino · hoje/ontem/há N dias/semanas/meses" (or the date when
 * older than 60 days); "Ainda não treinada" when the ficha has no
 * finished session yet.
 */
internal fun lastWorkoutLabel(
    lastStartedAtMillis: Long?,
    today: LocalDate = LocalDate.now(),
    zone: ZoneId = ZoneId.systemDefault(),
    context: android.content.Context? = null,
    locale: java.util.Locale = java.util.Locale.getDefault(),
): String {
    fun tr(id: Int, fallback: String): String = context?.getString(id) ?: fallback
    fun trFmt(id: Int, fallback: String, vararg args: Any): String =
        context?.getString(id, *args) ?: fallback.format(*args)
    if (lastStartedAtMillis == null) return tr(R.string.last_workout_never, "Ainda não treinada")
    val date = Instant.ofEpochMilli(lastStartedAtMillis).atZone(zone).toLocalDate()
    val days = ChronoUnit.DAYS.between(date, today)
    val whenText = when {
        days <= 0L -> tr(R.string.last_workout_today, "hoje")
        days == 1L -> tr(R.string.last_workout_yesterday, "ontem")
        days < 7L -> trFmt(R.string.last_workout_days_ago, "há %d dias", days)
        days < 30L -> {
            val weeks = days / 7
            if (weeks == 1L) tr(R.string.last_workout_week_ago, "há 1 semana")
            else trFmt(R.string.last_workout_weeks_ago, "há %d semanas", weeks)
        }
        days < 60L -> {
            val months = (days / 30).coerceAtLeast(1)
            if (months == 1L) tr(R.string.last_workout_month_ago, "há 1 mês")
            else trFmt(R.string.last_workout_months_ago, "há %d meses", months)
        }
        else -> date.format(DateTimeFormatter.ofPattern("dd/MM/yyyy", locale))
    }
    return trFmt(R.string.last_workout_prefix, "Último treino · %s", whenText)
}
