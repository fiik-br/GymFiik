package com.gymfiik.app.ui.screens.tabs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gymfiik.app.ui.components.GymFiikGlassCard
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

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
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
        item(key = "profile") {
            GymFiikGlassCard {
                Text("Perfil local", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Seus treinos e medidas ficam salvos neste aparelho. Este espaço já mostra seu resumo e fica pronto para preferências futuras.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item(key = "summary-header") {
            GymFiikSectionHeader(title = "Resumo de progresso")
        }
        item(key = "summary") {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ProgressStatCard(
                    label = "Fichas ativas",
                    value = state.activeTemplates.size.toString(),
                    modifier = Modifier.weight(1f),
                )
                ProgressStatCard(
                    label = "Treino atual",
                    value = if (state.ongoing != null) "Ativo" else "Livre",
                    modifier = Modifier.weight(1f),
                )
            }
        }
        val lastSession = state.lastSession
        if (lastSession != null) {
            item(key = "last-session") {
                GymFiikGlassCard {
                    Text(
                        "Último treino",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(state.lastSessionTitle ?: "Treino", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = formatDateTime(lastSession.startedAt) +
                            (sessionDurationLabel(lastSession.startedAt, lastSession.finishedAt)?.let { " · $it" } ?: ""),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        val metric = state.latestBodyMetric
        if (metric != null) {
            item(key = "latest-metric") {
                GymFiikGlassCard {
                    Text(
                        "Última métrica",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(formatBodyMetricDate(metric.date), style = MaterialTheme.typography.titleLarge)
                    Text(
                        describeBodyMetricEntry(metric),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun ProgressStatCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    GymFiikGlassCard(modifier = modifier) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(value, style = MaterialTheme.typography.headlineMedium, color = GymPrimary)
    }
}
