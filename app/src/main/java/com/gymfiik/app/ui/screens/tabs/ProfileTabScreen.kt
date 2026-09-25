package com.gymfiik.app.ui.screens.tabs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gymfiik.app.ui.components.GymFiikPanel
import com.gymfiik.app.ui.components.GymFiikPanelDivider
import com.gymfiik.app.ui.components.GymFiikPanelRow
import com.gymfiik.app.ui.components.GymFiikSectionHeader
import com.gymfiik.app.ui.components.formatDateTime
import com.gymfiik.app.ui.screens.body.describeBodyMetricEntry
import com.gymfiik.app.ui.screens.body.formatBodyMetricDate
import com.gymfiik.app.ui.screens.home.HomeViewModel
import com.gymfiik.app.ui.screens.history.sessionDurationLabel
import com.gymfiik.app.ui.theme.GymPrimary

@Composable
fun ProfileTabScreen(
    viewModel: HomeViewModel = viewModel(factory = HomeViewModel.Factory),
) {
    val state by viewModel.state.collectAsState()
    val lastSession = state.lastSession
    val metric = state.latestBodyMetric

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item(key = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Eu",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "Meu progresso",
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
        item(key = "stats") {
            GymFiikPanel {
                Row(modifier = Modifier.fillMaxWidth()) {
                    StatColumn(
                        label = "Fichas ativas",
                        value = state.activeTemplates.size.toString(),
                        modifier = Modifier.weight(1f),
                    )
                    StatColumn(
                        label = "Treino atual",
                        value = if (state.ongoing != null) "Ativo" else "Livre",
                        modifier = Modifier.weight(1f),
                        showDivider = true,
                    )
                }
            }
        }
        item(key = "activity-header") {
            GymFiikSectionHeader(title = "Atividade recente")
        }
        item(key = "activity") {
            GymFiikPanel {
                var wroteRow = false
                if (lastSession != null) {
                    wroteRow = true
                    GymFiikPanelRow {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                "Último treino",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                state.lastSessionTitle ?: "Treino",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = formatDateTime(lastSession.startedAt) +
                                    (sessionDurationLabel(lastSession.startedAt, lastSession.finishedAt)?.let { " · $it" } ?: ""),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                if (metric != null) {
                    if (wroteRow) GymFiikPanelDivider()
                    GymFiikPanelRow {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                "Última métrica · ${formatBodyMetricDate(metric.date)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            describeBodyMetricEntry(metric).takeIf { it.isNotBlank() }?.let { summary ->
                                Text(
                                    text = summary,
                                    style = MaterialTheme.typography.titleMedium,
                                )
                            }
                        }
                    }
                }
                if (!wroteRow && metric == null) {
                    GymFiikPanelRow {
                        Text(
                            "Sem atividade ainda. Seu progresso aparece aqui assim que você treinar ou registrar métricas.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        item(key = "storage-note") {
            Text(
                "Seus dados ficam salvos neste aparelho.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun StatColumn(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    showDivider: Boolean = false,
) {
    Row(modifier = modifier) {
        if (showDivider) {
            androidx.compose.material3.VerticalDivider(
                modifier = Modifier.padding(vertical = 14.dp),
                color = MaterialTheme.colorScheme.outline,
            )
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(value, style = MaterialTheme.typography.headlineMedium, color = GymPrimary)
        }
    }
}
