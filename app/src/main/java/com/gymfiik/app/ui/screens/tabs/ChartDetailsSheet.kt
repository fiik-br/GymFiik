package com.gymfiik.app.ui.screens.tabs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gymfiik.app.ui.components.GymFiikPanel
import com.gymfiik.app.ui.components.GymFiikPanelDivider
import com.gymfiik.app.ui.components.GymFiikPanelRow
import com.gymfiik.app.ui.components.formatDecimalValue
import com.gymfiik.app.ui.theme.LocalAccentColor

/**
 * "Detalhes — {período}": everything about the workouts and loads of the
 * window the chart is showing — totals, average duration, the strongest
 * bucket, the top exercises by volume and the session-by-session list.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChartDetailsSheet(
    detail: PeriodDetail,
    periodLabel: String,
    onDismiss: () -> Unit,
) {
    val accent = LocalAccentColor.current
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Detalhes — $periodLabel", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Tudo sobre seus treinos e cargas neste período.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            GymFiikPanel {
                Row(modifier = Modifier.fillMaxWidth()) {
                    DetailStat(
                        label = "Volume total",
                        value = formatVolumeShort(detail.totalVolumeKg),
                        modifier = Modifier.weight(1f),
                    )
                    DetailStat(
                        label = "Treinos",
                        value = detail.sessionCount.toString(),
                        modifier = Modifier.weight(1f),
                    )
                }
                GymFiikPanelDivider()
                Row(modifier = Modifier.fillMaxWidth()) {
                    DetailStat(
                        label = "Duração média",
                        value = if (detail.avgSessionMinutes > 0) {
                            "${formatDecimalValue(kotlin.math.round(detail.avgSessionMinutes * 10) / 10)} min"
                        } else "—",
                        modifier = Modifier.weight(1f),
                    )
                    DetailStat(
                        label = "Pico",
                        value = detail.bestBucket?.let { bucket ->
                            "${bucket.label} · ${formatVolumeShort(bucket.valueKg)}"
                        } ?: "—",
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            if (detail.topExercises.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Cargas por exercício",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    GymFiikPanel {
                        detail.topExercises.forEachIndexed { index, (name, volume) ->
                            if (index > 0) GymFiikPanelDivider()
                            GymFiikPanelRow {
                                Text(
                                    name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    formatVolumeShort(volume),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = accent,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }

            if (detail.sessions.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Treinos do período",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    GymFiikPanel {
                        detail.sessions.forEachIndexed { index, line ->
                            if (index > 0) GymFiikPanelDivider()
                            GymFiikPanelRow {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(line.title, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "${line.dateLabel} · ${line.durationLabel}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    formatVolumeShort(line.volumeKg),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = accent,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }

            if (detail.sessions.isEmpty()) {
                Text(
                    "Nenhum treino concluído neste período ainda.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun DetailStat(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    val accent = LocalAccentColor.current
    Column(
        modifier = modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            value,
            style = MaterialTheme.typography.titleMedium,
            color = accent,
            fontWeight = FontWeight.Bold,
        )
    }
}

private fun formatVolumeShort(valueKg: Double): String =
    if (valueKg >= 1000) "${formatDecimalValue(valueKg / 1000)} t"
    else "${formatDecimalValue(valueKg)} kg"
