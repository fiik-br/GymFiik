package com.gymfiik.app.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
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
import com.gymfiik.app.ui.components.GymFiikGlassCard
import com.gymfiik.app.ui.components.GymFiikPrimaryButton
import com.gymfiik.app.ui.components.GymFiikSectionHeader
import com.gymfiik.app.ui.components.formatDateTime
import com.gymfiik.app.ui.screens.body.describeBodyMetricEntry
import com.gymfiik.app.ui.screens.body.formatBodyMetricDate
import com.gymfiik.app.ui.screens.history.sessionDurationLabel
import com.gymfiik.app.ui.theme.GymPrimary
import com.gymfiik.app.ui.theme.GymPrimaryDark
import com.gymfiik.app.ui.theme.GymSuccess

private const val TEMPLATE_CHOOSER = 0L
private const val HOME_TEMPLATE_LIMIT = 3

@Composable
fun HomeScreen(
    onStartWorkout: (Long) -> Unit,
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
                CircularProgressIndicator(color = GymPrimary)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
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
                val templates = state.activeTemplates
                if (templates.isEmpty()) {
                    item(key = "templates-empty") {
                        GymFiikEmptyState(
                            state = EmptyStateUi(
                                title = "Nenhuma ficha ativa",
                                description = "Monte sua primeira ficha para começar um treino estruturado.",
                                actionLabel = "Criar ficha",
                            ),
                            onAction = onOpenTemplates,
                        )
                    }
                } else {
                    items(templates.take(HOME_TEMPLATE_LIMIT), key = { it.id }) { template ->
                        TemplateQuickStartCard(
                            template = template,
                            onStartWorkout = { onStartWorkout(template.id) },
                        )
                    }
                }
                item(key = "shortcuts-header") {
                    GymFiikSectionHeader(title = "Áreas rápidas")
                }
                item(key = "shortcuts") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            QuickActionCard("Exercícios", "Catálogo e fotos", onOpenExercises, Modifier.weight(1f))
                            QuickActionCard("Histórico", "Sessões registradas", onOpenHistory, Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            QuickActionCard("Métricas", "Peso e medidas", onOpenBodyMetrics, Modifier.weight(1f))
                            QuickActionCard("Fichas", "Montar treino", onOpenTemplates, Modifier.weight(1f))
                        }
                    }
                }
                item(key = "body-metrics") {
                    val metric = state.latestBodyMetric
                    if (metric != null) {
                        LatestBodyMetricCard(metric, onOpenBodyMetrics)
                    } else {
                        GymFiikEmptyState(
                            state = EmptyStateUi(
                                title = "Sem métricas ainda",
                                description = "Registre peso ou medidas para acompanhar sua evolução.",
                                actionLabel = "Registrar métrica",
                            ),
                            onAction = onOpenBodyMetrics,
                        )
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
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
    ) {
        Box(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        listOf(
                            GymPrimary.copy(alpha = 0.30f),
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
                        Text("Ver histórico", color = GymPrimary)
                    }
                }
            }
        }
    }
}

@Composable
private fun TemplateQuickStartCard(
    template: WorkoutTemplate,
    onStartWorkout: () -> Unit,
) {
    GymFiikGlassCard(onClick = onStartWorkout) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .background(GymPrimary, RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                Text("GO", color = GymPrimaryDark, style = MaterialTheme.typography.labelLarge)
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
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
            Text("Iniciar", color = GymPrimary, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun QuickActionCard(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    GymFiikGlassCard(modifier = modifier, onClick = onClick) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(
            subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun LatestBodyMetricCard(
    metric: BodyMetricEntry,
    onOpenBodyMetrics: () -> Unit,
) {
    GymFiikGlassCard {
        Text(
            text = "Última métrica",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(text = formatBodyMetricDate(metric.date), style = MaterialTheme.typography.titleLarge)
        describeBodyMetricEntry(metric).takeIf { it.isNotBlank() }?.let { summary ->
            Text(
                text = summary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        TextButton(onClick = onOpenBodyMetrics) {
            Text("Abrir métricas", color = GymPrimary)
        }
    }
}
