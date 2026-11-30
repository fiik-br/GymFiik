package com.gymfiik.app.ui.screens.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle as collectAsState
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gymfiik.app.domain.model.TemplateSetProgress
import com.gymfiik.app.domain.model.WorkoutSession
import com.gymfiik.app.domain.model.WorkoutTemplate
import com.gymfiik.app.ui.components.EmptyStateUi
import com.gymfiik.app.ui.components.ExercisePhoto
import com.gymfiik.app.ui.components.GymFiikEmptyState
import com.gymfiik.app.ui.components.GymFiikPanel
import com.gymfiik.app.ui.components.GymFiikPanelRow
import com.gymfiik.app.ui.components.GymFiikPrimaryButton
import com.gymfiik.app.ui.components.GymFiikSectionHeader
import com.gymfiik.app.ui.components.formatDateTime
import com.gymfiik.app.ui.screens.body.describeBodyMetricEntry
import com.gymfiik.app.ui.screens.body.formatBodyMetricDate
import com.gymfiik.app.ui.screens.history.sessionDurationLabel
import com.gymfiik.app.ui.theme.LocalAccentColor
import com.gymfiik.app.ui.theme.LocalMonoFontFamily
import com.gymfiik.app.ui.theme.GymSurfaceStroke
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val TEMPLATE_CHOOSER = 0L
private const val HOME_TEMPLATE_LIMIT = 2

@Composable
fun HomeScreen(
    onStartWorkout: (Long) -> Unit,
    onEditTemplate: (Long) -> Unit,
    onOpenExercises: () -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenBodyMetrics: () -> Unit,
    onOpenStopwatch: () -> Unit,
    onOpenOneRm: () -> Unit,
    viewModel: HomeViewModel = viewModel(factory = HomeViewModel.Factory),
) {
    val state by viewModel.state.collectAsState()

    if (!state.loaded) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            CircularProgressIndicator(color = LocalAccentColor.current)
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item(key = "header") {
            HomeHeader(photoPath = state.profilePhotoPath, streakDays = state.streakDays)
        }
        item(key = "hero") {
            HeroWorkoutCard(
                template = state.activeTemplates.firstOrNull(),
                ongoing = state.ongoing,
                lastSession = state.lastSession,
                lastSessionTitle = state.lastSessionTitle,
                loadExerciseNames = viewModel::loadTemplateExerciseNames,
                onStartWorkout = onStartWorkout,
                onOpenTemplates = onOpenTemplates,
                onOpenHistory = onOpenHistory,
            )
        }
        item(key = "shortcuts-header") {
            GymFiikSectionHeader(title = "Áreas rápidas")
        }
        item(key = "shortcuts") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickActionCard("Cronômetro", "Livre e presets", onOpenStopwatch, Modifier.weight(1f))
                    QuickActionCard("Carga 1RM", "Estimativa local", onOpenOneRm, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickActionCard("Histórico", "Sessões registradas", onOpenHistory, Modifier.weight(1f))
                    QuickActionCard("Exercícios", "Catálogo com fotos", onOpenExercises, Modifier.weight(1f))
                }
            }
        }
        item(key = "templates-header") {
            GymFiikSectionHeader(title = "Fichas ativas", action = "Gerenciar", onAction = onOpenTemplates)
        }
        item(key = "templates-list") {
            val templates = state.activeTemplates.take(HOME_TEMPLATE_LIMIT)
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
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    templates.forEach { template ->
                        TemplateProgressCard(
                            template = template,
                            progress = state.templateProgress[template.id],
                            onOpen = { onEditTemplate(template.id) },
                        )
                    }
                }
            }
        }
        item(key = "body-metrics") {
            LatestBodyMetricPanel(state, onOpenBodyMetrics)
        }
    }
}

@Composable
private fun HomeHeader(photoPath: String?, streakDays: Int?) {
    val locale = Locale.forLanguageTag("pt-BR")
    val date = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", locale))
        .replaceFirstChar { it.titlecase(locale) }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ExercisePhoto(
            photoPath = photoPath,
            fallbackLabel = "GF",
            contentDescription = "Foto de perfil",
            shape = CircleShape,
            modifier = Modifier.size(48.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text("Olá", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Treinos", style = MaterialTheme.typography.headlineMedium)
            Text(date, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (streakDays != null && streakDays > 0) {
            Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                Text(
                    text = if (streakDays == 1) "1 dia" else "$streakDays dias",
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = LocalMonoFontFamily.current,
                    color = LocalAccentColor.current,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                )
            }
        }
    }
}

@Composable
private fun HeroWorkoutCard(
    template: WorkoutTemplate?,
    ongoing: WorkoutSession?,
    lastSession: WorkoutSession?,
    lastSessionTitle: String?,
    loadExerciseNames: suspend (Long) -> List<String>,
    onStartWorkout: (Long) -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenHistory: () -> Unit,
) {
    val exerciseNames by produceState(emptyList<String>(), template?.id) {
        value = template?.let { loadExerciseNames(it.id) }.orEmpty()
    }
    GymFiikPanel {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = if (ongoing == null) "TREINO DO DIA" else "TREINO EM ANDAMENTO",
                style = MaterialTheme.typography.labelMedium,
                fontFamily = LocalMonoFontFamily.current,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = when {
                    ongoing != null -> "Continue sua sessão"
                    template != null -> template.name
                    else -> "Comece sua primeira sessão"
                },
                style = MaterialTheme.typography.headlineMedium,
            )
            Text(
                text = when {
                    ongoing != null -> "Iniciado em ${formatDateTime(ongoing.startedAt)}"
                    exerciseNames.isNotEmpty() -> exerciseNames.joinToString(" · ")
                    template != null -> "Ficha pronta para iniciar."
                    else -> "Crie uma ficha com seus exercícios para registrar séries e cargas."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (ongoing == null && template == null) {
                GymFiikPrimaryButton(text = "Criar ficha", onClick = onOpenTemplates)
            } else {
                GymFiikPrimaryButton(
                    text = if (ongoing == null) "Iniciar treino" else "Continuar treino",
                    onClick = { onStartWorkout(template?.id ?: TEMPLATE_CHOOSER) },
                )
            }
            if (lastSession != null) {
                TextButton(onClick = onOpenHistory) {
                    Text(
                        text = "Último: ${lastSessionTitle ?: "Treino"}" +
                            (sessionDurationLabel(lastSession.startedAt, lastSession.finishedAt)?.let { " · $it" } ?: ""),
                        color = LocalAccentColor.current,
                    )
                }
            }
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
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, GymSurfaceStroke),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun TemplateProgressCard(
    template: WorkoutTemplate,
    progress: TemplateSetProgress?,
    onOpen: () -> Unit,
) {
    val completed = progress?.completedSets ?: 0
    val target = progress?.targetSets ?: 0
    GymFiikPanel {
        GymFiikPanelRow(onClick = onOpen) {
            Text(template.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                text = if (target > 0) "$completed de $target séries concluídas" else "$completed séries registradas",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp, bottom = 8.dp),
            )
            LinearProgressIndicator(
                progress = { templateProgressFraction(completed, target) },
                modifier = Modifier.fillMaxWidth(),
                color = LocalAccentColor.current,
                trackColor = GymSurfaceStroke.copy(alpha = 0.4f),
            )
        }
    }
}

@Composable
private fun LatestBodyMetricPanel(state: HomeUiState, onOpenBodyMetrics: () -> Unit) {
    GymFiikPanel {
        GymFiikPanelRow(onClick = onOpenBodyMetrics) {
            Text("Última métrica", style = MaterialTheme.typography.titleMedium)
            val metric = state.latestBodyMetric
            if (metric == null) {
                Text(
                    "Nenhuma métrica corporal registrada.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
            } else {
                Text(
                    text = formatBodyMetricDate(metric.date),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
                describeBodyMetricEntry(metric).takeIf { it.isNotBlank() }?.let { summary ->
                    Text(summary, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
