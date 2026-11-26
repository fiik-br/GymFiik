package com.gymfiik.app.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle as collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gymfiik.app.domain.model.BodyMetricEntry
import com.gymfiik.app.domain.model.WorkoutSession
import com.gymfiik.app.domain.model.WorkoutTemplate
import com.gymfiik.app.ui.components.EmptyStateUi
import com.gymfiik.app.ui.components.GymFiikEmptyState
import com.gymfiik.app.ui.components.GymFiikPanel
import com.gymfiik.app.ui.components.GymFiikPanelDivider
import com.gymfiik.app.ui.components.GymFiikPanelRow
import com.gymfiik.app.ui.components.GymFiikPrimaryButton
import com.gymfiik.app.ui.components.GymFiikSectionHeader
import com.gymfiik.app.ui.components.formatDateTime
import com.gymfiik.app.ui.screens.body.describeBodyMetricEntry
import com.gymfiik.app.ui.screens.body.formatBodyMetricDate
import com.gymfiik.app.ui.screens.history.sessionDurationLabel
import com.gymfiik.app.ui.theme.LocalAccentColor
import com.gymfiik.app.ui.theme.GymSuccess

private const val TEMPLATE_CHOOSER = 0L
private const val HOME_TEMPLATE_LIMIT = 5

@Composable
fun HomeScreen(
    onStartWorkout: (Long) -> Unit,
    onEditTemplate: (Long) -> Unit,
    onOpenExercises: () -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenBodyMetrics: () -> Unit,
    viewModel: HomeViewModel = viewModel(factory = HomeViewModel.Factory),
) {
    val state by viewModel.state.collectAsState()

    Box(modifier = Modifier.fillMaxSize()) {
        if (!state.loaded) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                CircularProgressIndicator(color = LocalAccentColor.current)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                item(key = "header") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Treinos",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "Bora evoluir hoje?",
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                item(key = "hero") {
                    HeroWorkoutCard(
                        ongoing = state.ongoing,
                        lastSession = state.lastSession,
                        lastSessionTitle = state.lastSessionTitle,
                        onStartWorkout = { onStartWorkout(TEMPLATE_CHOOSER) },
                        onOpenHistory = onOpenHistory,
                    )
                }
                item(key = "templates-header") {
                    GymFiikSectionHeader(
                        title = "Fichas ativas",
                        action = "Ver todas",
                        onAction = onOpenTemplates,
                    )
                }
                item(key = "templates-list") {
                    val templates = state.activeTemplates
                    if (templates.isEmpty()) {
                        GymFiikEmptyState(
                            state = EmptyStateUi(
                                title = "Nenhuma ficha ativa",
                                description = "Monte sua primeira ficha para começar um treino estruturado.",
                                actionLabel = "Criar ficha",
                            ),
                            onAction = onOpenTemplates,
                        )
                    } else {
                        GymFiikPanel {
                            templates.take(HOME_TEMPLATE_LIMIT).forEachIndexed { index, template ->
                                if (index > 0) GymFiikPanelDivider()
                                TemplateListRow(
                                    position = index + 1,
                                    template = template,
                                    onOpen = { onEditTemplate(template.id) },
                                    onStart = { onStartWorkout(template.id) },
                                )
                            }
                        }
                    }
                }
                item(key = "shortcuts-header") {
                    GymFiikSectionHeader(title = "Áreas rápidas")
                }
                item(key = "shortcuts") {
                    GymFiikPanel {
                        ShortcutRow(
                            title = "Exercícios",
                            subtitle = "Catálogo com fotos",
                            onClick = onOpenExercises,
                        )
                        GymFiikPanelDivider()
                        ShortcutRow(
                            title = "Histórico",
                            subtitle = "Sessões registradas",
                            onClick = onOpenHistory,
                        )
                        GymFiikPanelDivider()
                        ShortcutRow(
                            title = "Métricas corporais",
                            subtitle = "Peso e medidas",
                            onClick = onOpenBodyMetrics,
                        )
                    }
                }
                item(key = "body-metrics") {
                    val metric = state.latestBodyMetric
                    if (metric != null) {
                        LatestBodyMetricPanel(metric, onOpenBodyMetrics)
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroWorkoutCard(
    ongoing: WorkoutSession?,
    lastSession: WorkoutSession?,
    lastSessionTitle: String?,
    onStartWorkout: () -> Unit,
    onOpenHistory: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
    ) {
        Box(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        listOf(
                            LocalAccentColor.current.copy(alpha = 0.30f),
                            GymSuccess.copy(alpha = 0.10f),
                            MaterialTheme.colorScheme.surface,
                        ),
                    ),
                )
                .padding(22.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = if (ongoing == null) "TREINO DO DIA" else "TREINO EM ANDAMENTO",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = when {
                        ongoing != null -> "Continue sua sessão"
                        lastSession != null -> "Pronto para o próximo?"
                        else -> "Comece sua primeira sessão"
                    },
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = when {
                        ongoing != null -> "Iniciado em ${formatDateTime(ongoing.startedAt)}"
                        lastSession != null -> "Último treino: ${lastSessionTitle ?: "Treino"} · ${formatDateTime(lastSession.startedAt)}" +
                            (sessionDurationLabel(lastSession.startedAt, lastSession.finishedAt)?.let { " · $it" } ?: "")
                        else -> "Escolha uma ficha ativa e registre seu treino com séries, cargas e notas."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                GymFiikPrimaryButton(
                    text = if (ongoing == null) "Iniciar treino" else "Continuar treino",
                    onClick = onStartWorkout,
                )
                if (lastSession != null) {
                    TextButton(onClick = onOpenHistory) {
                        Text("Ver histórico", color = LocalAccentColor.current)
                    }
                }
            }
        }
    }
}

@Composable
private fun TemplateListRow(
    position: Int,
    template: WorkoutTemplate,
    onOpen: () -> Unit,
    onStart: () -> Unit,
) {
    GymFiikPanelRow(onClick = onOpen) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .background(
                        color = LocalAccentColor.current.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(8.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "%02d".format(position),
                    color = LocalAccentColor.current,
                    style = MaterialTheme.typography.labelLarge,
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
                Text(
                    text = template.notes?.takeIf { it.isNotBlank() } ?: "Ficha pronta para iniciar",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                "Iniciar",
                color = LocalAccentColor.current,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.clickable(onClick = onStart),
            )
        }
    }
}

@Composable
private fun ShortcutRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    GymFiikPanelRow(onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                "Abrir",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@Composable
private fun LatestBodyMetricPanel(
    metric: BodyMetricEntry,
    onOpenBodyMetrics: () -> Unit,
) {
    GymFiikPanel {
        GymFiikPanelRow(onClick = onOpenBodyMetrics) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "Última métrica · ${formatBodyMetricDate(metric.date)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    describeBodyMetricEntry(metric).takeIf { it.isNotBlank() }?.let { summary ->
                        Text(
                            text = summary,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Text(
                    "Ver",
                    color = LocalAccentColor.current,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}
