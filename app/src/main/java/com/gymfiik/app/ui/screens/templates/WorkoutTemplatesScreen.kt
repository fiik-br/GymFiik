package com.gymfiik.app.ui.screens.templates

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import com.gymfiik.app.domain.model.WorkoutTemplate

/**
 * Ficha list: active fichas first, archived ones below with a
 * "Reativar" action. Opens the form to create/edit, starts a workout
 * from the ficha ("Iniciar treino", the session screen owns the
 * execution), archives with a confirmation (soft delete — sessions
 * recorded from the ficha stay intact) and reactivates directly.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutTemplatesScreen(
    onBack: () -> Unit,
    onAddTemplate: () -> Unit,
    onEditTemplate: (Long) -> Unit,
    onStartWorkout: (Long) -> Unit,
    viewModel: WorkoutTemplateViewModel = viewModel(factory = WorkoutTemplateViewModel.Factory),
) {
    val templates by viewModel.templates.collectAsState()
    val listError by viewModel.listError.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var pendingArchive by remember { mutableStateOf<WorkoutTemplate?>(null) }

    LaunchedEffect(listError) {
        listError?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearListError()
        }
    }

    val active = templates.filter { it.active }
    val archived = templates.filter { !it.active }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text("Fichas") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddTemplate) {
                Icon(Icons.Filled.Add, contentDescription = "Nova ficha")
            }
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (templates.isEmpty()) {
                EmptyTemplatesList(modifier = Modifier.align(Alignment.Center))
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    if (archived.isEmpty()) {
                        activeItems(
                            templates = active,
                            onEditTemplate = onEditTemplate,
                            onArchive = { pendingArchive = it },
                            onStartWorkout = onStartWorkout,
                        )
                    } else {
                        if (active.isNotEmpty()) {
                            item(key = "header-active") { SectionHeader("Ativas") }
                            activeItems(
                                templates = active,
                                onEditTemplate = onEditTemplate,
                                onArchive = { pendingArchive = it },
                                onStartWorkout = onStartWorkout,
                            )
                        }
                        item(key = "header-archived") { SectionHeader("Arquivadas") }
                        archivedItems(
                            templates = archived,
                            onEditTemplate = onEditTemplate,
                            onReactivate = viewModel::reactivate,
                        )
                    }
                }
            }
        }
    }

    pendingArchive?.let { template ->
        AlertDialog(
            onDismissRequest = { pendingArchive = null },
            title = { Text("Arquivar ficha?") },
            text = {
                Text(
                    "\"${template.name}\" sai da lista de fichas ativas, mas o " +
                        "histórico de treinos continua preservado."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.archive(template.id)
                        pendingArchive = null
                    }
                ) {
                    Text("Arquivar")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingArchive = null }) {
                    Text("Cancelar")
                }
            },
        )
    }
}

private fun LazyListScope.activeItems(
    templates: List<WorkoutTemplate>,
    onEditTemplate: (Long) -> Unit,
    onArchive: (WorkoutTemplate) -> Unit,
    onStartWorkout: (Long) -> Unit,
) {
    items(templates, key = { it.id }) { template ->
        TemplateListItem(
            template = template,
            onClick = { onEditTemplate(template.id) },
            onArchive = { onArchive(template) },
            onStartWorkout = { onStartWorkout(template.id) },
        )
    }
}

private fun LazyListScope.archivedItems(
    templates: List<WorkoutTemplate>,
    onEditTemplate: (Long) -> Unit,
    onReactivate: (Long) -> Unit,
) {
    items(templates, key = { it.id }) { template ->
        ArchivedTemplateListItem(
            template = template,
            onClick = { onEditTemplate(template.id) },
            onReactivate = { onReactivate(template.id) },
        )
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 4.dp),
    )
}

@Composable
private fun EmptyTemplatesList(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "Nenhuma ficha criada",
            style = MaterialTheme.typography.titleMedium,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Monte uma ficha com seus exercícios para começar a treinar.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun TemplateListItem(
    template: WorkoutTemplate,
    onClick: () -> Unit,
    onArchive: () -> Unit,
    onStartWorkout: () -> Unit,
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
        Box {
            IconButton(onClick = { menuOpen = true }) {
                Icon(Icons.Filled.MoreVert, contentDescription = "Ações da ficha")
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text("Iniciar treino") },
                    onClick = {
                        menuOpen = false
                        onStartWorkout()
                    },
                )
                DropdownMenuItem(
                    text = { Text("Editar") },
                    onClick = {
                        menuOpen = false
                        onClick()
                    },
                )
                DropdownMenuItem(
                    text = { Text("Arquivar") },
                    onClick = {
                        menuOpen = false
                        onArchive()
                    },
                )
            }
        }
    }
}

@Composable
private fun ArchivedTemplateListItem(
    template: WorkoutTemplate,
    onClick: () -> Unit,
    onReactivate: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = template.name,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "Arquivada",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        TextButton(onClick = onReactivate) {
            Text("Reativar")
        }
    }
}
