package com.gymfiik.app.ui.screens.body

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import com.gymfiik.app.ui.components.formatDecimalValue
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** Entry date as pt-BR `dd/MM/yyyy` (a [LocalDate] carries no time zone). */
internal fun formatBodyMetricDate(date: LocalDate): String =
    date.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))

/**
 * One-line summary of the filled metrics of an entry, e.g.
 * `"82,5 kg · BF 18% · Peito 102 cm"`. Only filled fields appear —
 * the rule guarantees at least one on repository-saved entries.
 * Notes are not part of the summary (the list shows them separately).
 */
internal fun describeBodyMetricEntry(entry: BodyMetricEntry): String = buildList {
    entry.weightKg?.let { add("${formatDecimalValue(it)} kg") }
    entry.bodyFatPercent?.let { add("BF ${formatDecimalValue(it)}%") }
    entry.chestCm?.let { add("Peito ${formatDecimalValue(it)} cm") }
    entry.waistCm?.let { add("Cintura ${formatDecimalValue(it)} cm") }
    entry.hipCm?.let { add("Quadril ${formatDecimalValue(it)} cm") }
    entry.leftArmCm?.let { add("Braço E ${formatDecimalValue(it)} cm") }
    entry.rightArmCm?.let { add("Braço D ${formatDecimalValue(it)} cm") }
    entry.leftThighCm?.let { add("Coxa E ${formatDecimalValue(it)} cm") }
    entry.rightThighCm?.let { add("Coxa D ${formatDecimalValue(it)} cm") }
}.joinToString(" · ")

/**
 * Body metric history: every registered entry, most recent first
 * (ordering comes from the repository query), with its date, the
 * filled metrics and optional notes. The registry is append-only
 * (spec Corpo actions only register and list), so rows have no edit
 * actions — the FAB opens the registration form.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BodyMetricsScreen(
    onBack: () -> Unit,
    onAddEntry: () -> Unit,
    viewModel: BodyMetricsViewModel = viewModel(factory = BodyMetricsViewModel.Factory),
) {
    val entries by viewModel.entries.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Métricas corporais") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddEntry) {
                Icon(Icons.Filled.Add, contentDescription = "Nova medida")
            }
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (entries.isEmpty()) {
                EmptyBodyMetricsList(modifier = Modifier.align(Alignment.Center))
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(entries, key = { it.id }) { entry ->
                        BodyMetricListItem(entry)
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyBodyMetricsList(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "Nenhuma medida registrada",
            style = MaterialTheme.typography.titleMedium,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Registre o peso ou as medidas corporais para acompanhar seu progresso.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun BodyMetricListItem(entry: BodyMetricEntry) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = formatBodyMetricDate(entry.date),
                style = MaterialTheme.typography.titleMedium,
            )
            // Always non-blank on repository-saved entries; the guard
            // only protects a hand-edited database from an empty row.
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
