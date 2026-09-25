package com.gymfiik.app.ui.screens.body

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gymfiik.app.domain.model.BodyMetricEntry
import com.gymfiik.app.ui.components.EmptyStateUi
import com.gymfiik.app.ui.components.GymFiikEmptyState
import com.gymfiik.app.ui.components.GymFiikGlassCard
import com.gymfiik.app.ui.components.GymFiikPanel
import com.gymfiik.app.ui.components.GymFiikPanelDivider
import com.gymfiik.app.ui.components.GymFiikPanelRow
import com.gymfiik.app.ui.components.GymFiikPrimaryButton
import com.gymfiik.app.ui.components.GymFiikSectionHeader
import com.gymfiik.app.ui.components.formatDecimalValue
import com.gymfiik.app.ui.theme.GymPrimary
import java.time.LocalDate
import java.time.format.DateTimeFormatter

internal fun formatBodyMetricDate(date: LocalDate): String =
    date.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))

internal fun describeBodyMetricEntry(
    entry: BodyMetricEntry,
    includeWeight: Boolean = true,
): String = buildList {
    if (includeWeight) entry.weightKg?.let { add("${formatDecimalValue(it)} kg") }
    entry.bodyFatPercent?.let { add("BF ${formatDecimalValue(it)}%") }
    entry.chestCm?.let { add("Peito ${formatDecimalValue(it)} cm") }
    entry.waistCm?.let { add("Cintura ${formatDecimalValue(it)} cm") }
    entry.hipCm?.let { add("Quadril ${formatDecimalValue(it)} cm") }
    entry.leftArmCm?.let { add("Braço E ${formatDecimalValue(it)} cm") }
    entry.rightArmCm?.let { add("Braço D ${formatDecimalValue(it)} cm") }
    entry.leftThighCm?.let { add("Coxa E ${formatDecimalValue(it)} cm") }
    entry.rightThighCm?.let { add("Coxa D ${formatDecimalValue(it)} cm") }
}.joinToString(" · ")

@Composable
fun BodyMetricsScreen(
    onBack: () -> Unit,
    onAddEntry: () -> Unit,
    viewModel: BodyMetricsViewModel = viewModel(factory = BodyMetricsViewModel.Factory),
) {
    val entries by viewModel.entries.collectAsState()
    val latest = entries.firstOrNull()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item(key = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Métricas",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "Seu corpo em dados",
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
        if (latest != null) {
            item(key = "latest") { LatestMetricHero(latest) }
        }
        item(key = "new-entry") {
            GymFiikPrimaryButton(
                text = "Registrar nova métrica",
                onClick = onAddEntry,
            )
        }
        item(key = "history-header") {
            GymFiikSectionHeader(title = "Histórico")
        }
        if (entries.isEmpty()) {
            item(key = "empty") {
                GymFiikEmptyState(
                    state = EmptyStateUi(
                        title = "Nenhuma métrica registrada",
                        description = "Registre peso ou medidas para acompanhar sua evolução.",
                        actionLabel = "Adicionar agora",
                    ),
                    onAction = onAddEntry,
                )
            }
        } else {
            item(key = "history-list") {
                GymFiikPanel {
                    entries.forEachIndexed { index, entry ->
                        if (index > 0) GymFiikPanelDivider()
                        BodyMetricListRow(entry)
                    }
                }
            }
        }
    }
}

@Composable
private fun LatestMetricHero(entry: BodyMetricEntry) {
    GymFiikGlassCard {
        Text(
            text = "Última atualização",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = formatBodyMetricDate(entry.date),
            style = MaterialTheme.typography.titleLarge,
        )
        if (entry.weightKg != null) {
            Text(
                text = "${formatDecimalValue(entry.weightKg)} kg",
                style = MaterialTheme.typography.displaySmall,
                color = GymPrimary,
            )
        }
        describeBodyMetricEntry(entry, includeWeight = false).takeIf { it.isNotBlank() }?.let { summary ->
            Text(
                text = summary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun BodyMetricListRow(entry: BodyMetricEntry) {
    GymFiikPanelRow {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = formatBodyMetricDate(entry.date),
                    style = MaterialTheme.typography.titleMedium,
                )
                entry.weightKg?.let {
                    Text(
                        text = "${formatDecimalValue(it)} kg",
                        style = MaterialTheme.typography.titleMedium,
                        color = GymPrimary,
                    )
                }
            }
            describeBodyMetricEntry(entry).takeIf { it.isNotBlank() }?.let { summary ->
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            entry.notes?.takeIf { it.isNotBlank() }?.let { notes ->
                Text(
                    text = "Obs.: $notes",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
