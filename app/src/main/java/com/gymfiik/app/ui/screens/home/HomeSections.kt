package com.gymfiik.app.ui.screens.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gymfiik.app.R
import com.gymfiik.app.ui.components.GymFiikEmptyState
import com.gymfiik.app.ui.components.GymFiikPanel
import com.gymfiik.app.ui.components.GymFiikPanelRow
import com.gymfiik.app.ui.screens.body.describeBodyMetricEntry
import com.gymfiik.app.ui.screens.body.formatBodyMetricDate
import com.gymfiik.app.domain.model.WorkoutSession
import com.gymfiik.app.ui.screens.history.sessionDurationLabel
import com.gymfiik.app.ui.theme.LocalAccentColor
import com.gymfiik.app.ui.theme.LocalMonoFontFamily
import com.gymfiik.app.ui.theme.GymOnSuccessContainer
import com.gymfiik.app.ui.theme.GymOutlineVariant
import com.gymfiik.app.ui.theme.GymSuccessContainer
import com.gymfiik.app.ui.theme.GymSurfaceContainerHigh
import com.gymfiik.app.ui.theme.GymSurfaceContainerHighest
import com.gymfiik.app.ui.theme.GymSurfaceContainerLow
import com.gymfiik.app.ui.theme.GymSurfaceContainerLowest
import com.gymfiik.app.ui.theme.gymFiikMonoLarge
import com.gymfiik.app.ui.theme.gymFiikMonoMedium
import java.time.Instant
import java.time.ZoneId
import java.util.Locale

@Composable
internal fun QuickAreasSection(
    sessionsThisMonth: Int,
    onOpenStopwatch: () -> Unit,
    onOpenOneRm: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenExercises: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Áreas rápidas",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                QuickAreaCard(
                    iconRes = R.drawable.ms_timer,
                    title = "Cronômetro",
                    subtitle = "Descanso e presets",
                    onClick = onOpenStopwatch,
                    modifier = Modifier.weight(1f),
                )
                QuickAreaCard(
                    iconRes = R.drawable.ms_fitness_center,
                    title = "Carga 1RM",
                    subtitle = "Estimativa de 1RM",
                    onClick = onOpenOneRm,
                    modifier = Modifier.weight(1f),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                QuickAreaCard(
                    iconRes = R.drawable.ms_history,
                    title = "Histórico",
                    subtitle = if (sessionsThisMonth > 0) "$sessionsThisMonth sessões no mês" else "Nenhuma sessão no mês",
                    onClick = onOpenHistory,
                    modifier = Modifier.weight(1f),
                )
                QuickAreaCard(
                    iconRes = R.drawable.ms_menu_book,
                    title = "Exercícios",
                    subtitle = "Catálogo com fotos",
                    onClick = onOpenExercises,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun QuickAreaCard(
    iconRes: Int,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = GymSurfaceContainerLowest,
        border = BorderStroke(1.dp, GymOutlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Icon(
                        painter = painterResource(iconRes),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(6.dp)
                            .size(18.dp),
                    )
                }
                Icon(
                    painter = painterResource(R.drawable.ms_arrow_forward),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.size(16.dp),
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
internal fun LatestMetricSection(
    state: HomeUiState,
    onOpenBodyMetrics: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Última métrica",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            TextButton(onClick = onOpenBodyMetrics) {
                Text(
                    text = "Ver evolução",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }

        val lastSession = state.lastSession
        GymFiikPanel {
            GymFiikPanelRow(onClick = onOpenBodyMetrics) {
                if (lastSession == null) {
                    Text(
                        text = "Registre um treino para ver seu volume.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    val volume = sessionVolumeKg(state.volumePoints, lastSession.id)
                    MetricHeaderRow(
                        state = state,
                        lastSession = lastSession,
                        volume = volume,
                    )
                    MetricSubRow(
                        state = state,
                        lastSession = lastSession,
                        setCount = sessionSetCount(state.volumePoints, lastSession.id),
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricHeaderRow(
    state: HomeUiState,
    lastSession: WorkoutSession,
    volume: Double,
) {
    val title = state.lastSessionTitle ?: "Treino"
    val date = Instant.ofEpochMilli(lastSession.startedAt)
        .atZone(ZoneId.systemDefault())
        .toLocalDate()
    val previousSession = state.previousSession
    val previousVolume = previousSession?.let { sessionVolumeKg(state.volumePoints, it.id) } ?: 0.0
    val variation = volumeVariationPercent(volume, previousVolume)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Volume total • $title",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = formatVolumeKg(volume),
                    style = gymFiikMonoLarge(),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (variation != null) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = GymSuccessContainer,
                    ) {
                        Text(
                            text = "${if (variation >= 0) "+" else ""}${"%.1f".format(Locale("pt", "BR"), variation)}%",
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = LocalMonoFontFamily.current,
                            color = GymOnSuccessContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }
        Text(
            text = formatBodyMetricDate(date),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun MetricSubRow(
    state: HomeUiState,
    lastSession: WorkoutSession,
    setCount: Int,
) {
    val duration = sessionDurationLabel(lastSession.startedAt, lastSession.finishedAt)
    val weightLabel = state.latestBodyMetric?.weightKg?.let { "${formatDecimalValue(it)} kg" } ?: "—"
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Peso atual",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = weightLabel,
                style = gymFiikMonoMedium(),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Duração",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = duration ?: "—",
                style = gymFiikMonoMedium(),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Séries",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = setCount.toString(),
                style = gymFiikMonoMedium(),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
internal fun ActiveTemplatesSection(
    state: HomeUiState,
    onOpenTemplates: () -> Unit,
    onEditTemplate: (Long) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Fichas ativas",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            TextButton(onClick = onOpenTemplates) {
                Text(
                    text = "Gerenciar",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }

        val templates = state.activeTemplates.take(HOME_TEMPLATE_LIMIT)
        if (templates.isEmpty()) {
            GymFiikEmptyState(
                state = com.gymfiik.app.ui.components.EmptyStateUi(
                    title = "Nenhuma ficha ativa",
                    description = "Monte sua primeira ficha para começar um treino estruturado.",
                    actionLabel = "Criar ficha",
                ),
                onAction = onOpenTemplates,
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                templates.forEachIndexed { index, template ->
                    val progress = state.templateProgress[template.id]
                    val completed = progress?.completedSets ?: 0
                    val target = progress?.targetSets ?: 0
                    val fraction = templateProgressFraction(completed, target)
                    val badge = if (index == 0) "Principal" else "Complementar"
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onEditTemplate(template.id) },
                        shape = RoundedCornerShape(16.dp),
                        color = GymSurfaceContainerLow,
                        border = BorderStroke(1.dp, GymOutlineVariant),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = template.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                    ) {
                                        Text(
                                            text = badge,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                                Icon(
                                    painter = painterResource(R.drawable.ms_chevron_right),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = if (target > 0) "$completed de $target séries" else "$completed séries registradas",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = if (target > 0) "$completed/$target" else "$completed",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontFamily = LocalMonoFontFamily.current,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { fraction },
                                    modifier = Modifier.fillMaxWidth().height(2.dp),
                                    color = if (index == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                                    trackColor = GymSurfaceContainerHighest,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatDecimalValue(value: Double): String =
    if (value % 1.0 == 0.0) value.toLong().toString() else value.toString().replace('.', ',')
