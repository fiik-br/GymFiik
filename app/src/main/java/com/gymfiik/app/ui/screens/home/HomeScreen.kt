package com.gymfiik.app.ui.screens.home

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gymfiik.app.domain.model.BodyMetricEntry
import com.gymfiik.app.domain.model.WorkoutSession
import com.gymfiik.app.domain.model.WorkoutTemplate
import com.gymfiik.app.ui.components.formatDateTime
import com.gymfiik.app.ui.screens.body.describeBodyMetricEntry
import com.gymfiik.app.ui.screens.body.formatBodyMetricDate
import com.gymfiik.app.ui.screens.history.sessionDurationLabel

/** Sentinel for [onStartWorkout]: no specific ficha — the session chooser opens. */
private const val TEMPLATE_CHOOSER = 0L

/** Fichas shown as quick-start cards; "Ver todas" reaches the full list. */
private const val HOME_TEMPLATE_LIMIT = 3

/**
 * Home summary (Task 10): the workout shortcut, the last recorded
 * workout, the active fichas (each one starts its workout) and the
 * latest body metrics — plus shortcuts that keep every area of the
 * app one tap away. Every section has its own empty state, so a
 * brand-new install explains itself instead of showing blank areas.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    /** Opens the workout; `0` shows the ficha chooser, otherwise the ficha starts directly. */
    onStartWorkout: (Long) -> Unit,
    onOpenExercises: () -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenBodyMetrics: () -> Unit,
    viewModel: HomeViewModel = viewModel(factory = HomeViewModel.Factory),
) {
    val state by viewModel.state.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("GymFiik") })
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (!state.loaded) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    CircularProgressIndicator()
                }
            } else {
                val lastSession = state.lastSession
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    item(key = "start") {
                        StartWorkoutCard(
                            ongoing = state.ongoing,
                            onStartWorkout = { onStartWorkout(TEMPLATE_CHOOSER) },
                        )
                    }
                    item(key = "last-workout") {
                        if (lastSession != null) {
                            LastWorkoutCard(
                                session = lastSession,
                                title = state.lastSessionTitle ?: "Treino",
                                onOpenHistory = onOpenHistory,
                            )
                        } else if (state.ongoing == null) {
                            EmptyLastWorkout()
                        }
                        // A running session is the only record: the start
                        // card above already shows everything about it.
                    }
                    item(key = "templates-header") {
                        SectionHeader(
                            title = "Fichas ativas",
                            action = "Ver todas",
                            onAction = onOpenTemplates,
                        )
                    }
                    val templates = state.activeTemplates
                    if (templates.isEmpty()) {
                        item(key = "templates-empty") { EmptyActiveTemplates() }
                    } else {
                        items(templates.take(HOME_TEMPLATE_LIMIT), key = { it.id }) { template ->
                            TemplateQuickStartCard(
                                template = template,
                                onStartWorkout = { onStartWorkout(template.id) },
                            )
                        }
                    }
                    item(key = "body-metrics") {
                        val metric = state.latestBodyMetric
                        if (metric != null) {
                            LatestBodyMetricCard(metric, onOpenBodyMetrics)
                        } else {
                            EmptyBodyMetrics(onOpenBodyMetrics)
                        }
                    }
                    item(key = "shortcuts") {
                        HomeShortcuts(
                            onOpenExercises = onOpenExercises,
                            onOpenTemplates = onOpenTemplates,
                            onOpenHistory = onOpenHistory,
                            onOpenBodyMetrics = onOpenBodyMetrics,
                        )
                    }
                }
            }
        }
    }
}

/**
 * The home shortcut: with a workout running it resumes it (the
 * session screen loads the ongoing session); otherwise it opens the
 * ficha chooser to start a new one.
 */
@Composable
private fun StartWorkoutCard(
    ongoing: WorkoutSession?,
    onStartWorkout: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (ongoing == null) {
                Text(text = "Pronto para treinar?", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "Escolha uma ficha ativa e comece a registrar suas séries.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Text(text = "Treino em andamento", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "Iniciado em ${formatDateTime(ongoing.startedAt)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Button(
                onClick = onStartWorkout,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                )
                Spacer(modifier = Modifier.size(4.dp))
                Text(text = if (ongoing == null) "Iniciar treino" else "Continuar treino")
            }
        }
    }
}

/** Summary of the last workout that is not the running one. */
@Composable
private fun LastWorkoutCard(
    session: WorkoutSession,
    title: String,
    onOpenHistory: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = "Último treino",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = formatDateTime(session.startedAt) +
                    (sessionDurationLabel(session.startedAt, session.finishedAt)
                        ?.let { " · $it" } ?: " · Em andamento"),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(onClick = onOpenHistory) {
                Text("Ver histórico")
            }
        }
    }
}

@Composable
private fun EmptyLastWorkout() {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(text = "Último treino", style = MaterialTheme.typography.titleMedium)
        Text(
            text = "Nenhum treino registrado ainda. Inicie um treino a partir de uma ficha " +
                "para vê-lo aqui.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** One active ficha, starting its workout with a single tap. */
@Composable
private fun TemplateQuickStartCard(
    template: WorkoutTemplate,
    onStartWorkout: () -> Unit,
) {
    Card(onClick = onStartWorkout, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.PlayArrow,
                contentDescription = "Iniciar treino da ficha ${template.name}",
                tint = MaterialTheme.colorScheme.primary,
            )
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
            Text(
                text = "Iniciar",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun EmptyActiveTemplates() {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(text = "Nenhuma ficha ativa", style = MaterialTheme.typography.titleSmall)
        Text(
            text = "Monte uma ficha com seus exercícios para começar a treinar.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Latest body metric entry with its filled measurements. */
@Composable
private fun LatestBodyMetricCard(
    metric: BodyMetricEntry,
    onOpenBodyMetrics: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = "Últimas medidas",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(text = formatBodyMetricDate(metric.date), style = MaterialTheme.typography.titleMedium)
            // Always non-blank on repository-saved entries; the guard
            // only protects a hand-edited database from an empty row.
            describeBodyMetricEntry(metric).takeIf { it.isNotBlank() }?.let { summary ->
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(onClick = onOpenBodyMetrics) {
                Text("Ver todas")
            }
        }
    }
}

@Composable
private fun EmptyBodyMetrics(onOpenBodyMetrics: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(text = "Últimas medidas", style = MaterialTheme.typography.titleMedium)
        Text(
            text = "Nenhuma medida registrada. Registre o peso ou as medidas corporais " +
                "para acompanhar seu progresso.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TextButton(onClick = onOpenBodyMetrics) {
            Text("Registrar medida")
        }
    }
}

/** Section title with an optional trailing action. */
@Composable
private fun SectionHeader(
    title: String,
    action: String?,
    onAction: (() -> Unit)?,
) {
    if (action == null || onAction == null) {
        Text(text = title, style = MaterialTheme.typography.titleMedium)
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            TextButton(onClick = onAction) {
                Text(action)
            }
        }
    }
}

/** Keeps every area of the app one tap away from the Home. */
@Composable
private fun HomeShortcuts(
    onOpenExercises: () -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenBodyMetrics: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ShortcutCard(label = "Exercícios", onClick = onOpenExercises, modifier = Modifier.weight(1f))
            ShortcutCard(label = "Fichas", onClick = onOpenTemplates, modifier = Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ShortcutCard(label = "Histórico", onClick = onOpenHistory, modifier = Modifier.weight(1f))
            ShortcutCard(label = "Corpo", onClick = onOpenBodyMetrics, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun ShortcutCard(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedCard(onClick = onClick, modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = label, style = MaterialTheme.typography.titleSmall)
        }
    }
}
