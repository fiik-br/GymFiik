package com.gymfiik.app.ui.screens.body

import android.content.Context

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle as collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gymfiik.app.R
import com.gymfiik.app.domain.model.BodyMetricEntry
import com.gymfiik.app.ui.components.BodyMapFigure
import com.gymfiik.app.ui.components.BodyMetricTrendChart
import com.gymfiik.app.ui.components.EmptyStateUi
import com.gymfiik.app.ui.components.GymFiikEmptyState
import com.gymfiik.app.ui.components.GymFiikPanel
import com.gymfiik.app.ui.components.GymFiikPanelDivider
import com.gymfiik.app.ui.components.GymFiikPanelRow
import com.gymfiik.app.ui.components.GymFiikPrimaryButton
import com.gymfiik.app.ui.components.GymFiikSectionHeader
import com.gymfiik.app.ui.components.gymFiikPanelItemShape
import com.gymfiik.app.ui.components.formatDecimalValue
import com.gymfiik.app.ui.theme.LocalAccentColor
import com.gymfiik.app.ui.theme.LocalAppLocale
import com.gymfiik.app.ui.util.metricKindLabel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.io.IOException
import kotlinx.coroutines.launch
import kotlin.math.abs

internal fun formatBodyMetricDate(
    date: LocalDate,
    locale: java.util.Locale = java.util.Locale.getDefault(),
): String = date.format(DateTimeFormatter.ofPattern("dd/MM/yyyy", locale))

internal fun describeBodyMetricEntry(
    entry: BodyMetricEntry,
    includeWeight: Boolean = true,
    locale: java.util.Locale = java.util.Locale.getDefault(),
    context: Context? = null,
): String {
    fun tr(id: Int, fallback: String): String = context?.getString(id) ?: fallback
    return buildList {
        if (includeWeight) entry.weightKg?.let { add("${formatDecimalValue(it, locale)} kg") }
        entry.bodyFatPercent?.let { add("BF ${formatDecimalValue(it, locale)}%") }
        entry.chestCm?.let { add("${tr(R.string.metrics_chest, "Peito")} ${formatDecimalValue(it, locale)} cm") }
        entry.waistCm?.let { add("${tr(R.string.metrics_waist, "Cintura")} ${formatDecimalValue(it, locale)} cm") }
        entry.hipCm?.let { add("${tr(R.string.metrics_hips, "Quadril")} ${formatDecimalValue(it, locale)} cm") }
        entry.leftArmCm?.let { add("${tr(R.string.metrics_left_arm, "Braço E")} ${formatDecimalValue(it, locale)} cm") }
        entry.rightArmCm?.let { add("${tr(R.string.metrics_right_arm, "Braço D")} ${formatDecimalValue(it, locale)} cm") }
        entry.leftThighCm?.let { add("${tr(R.string.metrics_left_thigh, "Coxa E")} ${formatDecimalValue(it, locale)} cm") }
        entry.rightThighCm?.let { add("${tr(R.string.metrics_right_thigh, "Coxa D")} ${formatDecimalValue(it, locale)} cm") }
    }.joinToString(" · ")
}

@Composable
fun BodyMetricsScreen(
    onBack: () -> Unit,
    onAddEntry: () -> Unit,
    viewModel: BodyMetricsViewModel = viewModel(factory = BodyMetricsViewModel.Factory),
) {
    val entries by viewModel.entries.collectAsState()
    val sex by viewModel.sex.collectAsState()
    val latest = entries.firstOrNull()
    val availableKinds = availableBodyMetricKinds(entries)
    var selectedKind by remember { mutableStateOf<BodyMetricKind?>(null) }
    val effectiveKind = availableKinds.firstOrNull { it == selectedKind }
        ?: availableKinds.firstOrNull()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val csvSuccess = stringResource(R.string.metrics_csv_success)
    val csvError = stringResource(R.string.metrics_csv_error)
    val csvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) {
            try {
                val output = context.contentResolver.openOutputStream(uri, "wt")
                    ?: throw IOException("Unable to open output stream")
                output.use { out -> out.write(bodyMetricsCsv(entries, context).toByteArray()) }
                scope.launch { snackbarHostState.showSnackbar(csvSuccess) }
            } catch (e: Exception) {
                scope.launch { snackbarHostState.showSnackbar(csvError) }
            }
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { scaffoldPadding ->
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(scaffoldPadding),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 96.dp),
    ) {
        item(key = "header") {
            Box(modifier = Modifier.padding(bottom = 18.dp)) {
                Text(
                    text = stringResource(R.string.metrics_title),
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
        item(key = "body-map") {
            Box(modifier = Modifier.padding(bottom = 18.dp)) { BodyMapPanel(latest, sex, entries.getOrNull(1), measuredProgress(latest)) }
            androidx.compose.material3.TextButton(
                onClick = { csvLauncher.launch("metricas.csv") },
                modifier = Modifier.padding(start = 8.dp),
            ) { Text(stringResource(R.string.metrics_export_csv)) }
        }
        item(key = "new-entry") {
            Box(modifier = Modifier.padding(bottom = 18.dp)) {
                GymFiikPrimaryButton(
                    text = stringResource(R.string.metrics_new),
                    onClick = onAddEntry,
                )
            }
        }
        if (effectiveKind != null) {
            item(key = "metric-trend") {
                val trend = bodyMetricTrend(entries, effectiveKind)
                BodyMetricTrendPanel(
                    kind = effectiveKind,
                    trend = trend,
                    availableKinds = availableKinds,
                    onKindSelected = { selectedKind = it },
                    modifier = Modifier.padding(bottom = 18.dp),
                )
            }
        }
        item(key = "history-header") {
            Box(modifier = Modifier.padding(bottom = 18.dp)) {
                GymFiikSectionHeader(title = stringResource(R.string.metrics_history))
            }
        }
        if (entries.isEmpty()) {
            item(key = "empty") {
                GymFiikEmptyState(
                    state = EmptyStateUi(
                        title = stringResource(R.string.metrics_none),
                        description = stringResource(R.string.metrics_empty_description),
                        actionLabel = stringResource(R.string.metrics_empty_action),
                    ),
                    onAction = onAddEntry,
                )
            }
        } else {
            itemsIndexed(entries, key = { _, entry -> entry.id }) { index, entry ->
                GymFiikPanel(
                    shape = gymFiikPanelItemShape(index, entries.size),
                    modifier = if (index == entries.lastIndex) {
                        Modifier.padding(bottom = 18.dp)
                    } else {
                        Modifier
                    },
                ) {
                    if (index > 0) GymFiikPanelDivider()
                    BodyMetricListRow(entry)
                }
            }
        }
    }
    }
}

@Composable
private fun BodyMetricTrendPanel(
    kind: BodyMetricKind,
    trend: BodyMetricTrend,
    availableKinds: List<BodyMetricKind>,
    onKindSelected: (BodyMetricKind) -> Unit,
    modifier: Modifier = Modifier,
) {
    GymFiikPanel(modifier = modifier) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(stringResource(R.string.metrics_evolution), style = MaterialTheme.typography.titleMedium)
                trend.points.lastOrNull()?.let { point ->
                    Text(
                        text = "${formatDecimalValue(point.value, LocalAppLocale.current)} ${kind.unit}",
                        style = MaterialTheme.typography.titleMedium,
                        color = LocalAccentColor.current,
                    )
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(availableKinds, key = { it.name }) { option ->
                    FilterChip(
                        selected = option == kind,
                        onClick = { onKindSelected(option) },
                        label = { Text(metricKindLabel(option)) },
                    )
                }
            }
            BodyMetricTrendChart(kind = kind, trend = trend)
            if (trend.points.size > 1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.metrics_first_variation),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = formatBodyMetricDelta(trend.delta, kind.unit),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            } else {
                Text(
                    text = stringResource(R.string.metrics_more_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private fun formatBodyMetricDelta(value: Double, unit: String): String {
    val sign = when {
        value > 0.0 -> "+"
        value < 0.0 -> "-"
        else -> "±"
    }
    return "$sign${formatDecimalValue(abs(value))} $unit"
}

/**
 * Body figure with per-part callouts; below it only Peso and Gordura,
 * as the two headline numbers.
 */
@Composable
private fun BodyMapPanel(latest: BodyMetricEntry?, sex: com.gymfiik.app.domain.model.Sex, previous: BodyMetricEntry?, progress: Float) {
    GymFiikPanel {
        Column(modifier = Modifier.padding(top = 14.dp)) {
            Text(
                text = latest?.let { stringResource(R.string.metrics_measurements_of, formatBodyMetricDate(it.date, LocalAppLocale.current)) } ?: stringResource(R.string.metrics_no_measurements_yet),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            BodyMapFigure(entry = latest, sex = sex, previous = previous, progress = progress)
        }
        GymFiikPanelDivider()
        Row(modifier = Modifier.fillMaxWidth()) {
            BodyStatHalf(
                label = stringResource(R.string.metrics_weight),
                value = latest?.weightKg?.let { "${formatDecimalValue(it, LocalAppLocale.current)} kg" } ?: "—",
                modifier = Modifier.weight(1f),
            )
            VerticalDivider(color = MaterialTheme.colorScheme.outline)
            BodyStatHalf(
                label = stringResource(R.string.metrics_body_fat),
                value = latest?.bodyFatPercent?.let { "${formatDecimalValue(it, LocalAppLocale.current)}%" } ?: "—",
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun BodyStatHalf(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(value, style = MaterialTheme.typography.headlineMedium, color = LocalAccentColor.current)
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
                    text = formatBodyMetricDate(entry.date, LocalAppLocale.current),
                    style = MaterialTheme.typography.titleMedium,
                )
                entry.weightKg?.let {
                    Text(
                        text = "${formatDecimalValue(it, LocalAppLocale.current)} kg",
                        style = MaterialTheme.typography.titleMedium,
                        color = LocalAccentColor.current,
                    )
                }
            }
            describeBodyMetricEntry(entry, includeWeight = false, locale = LocalAppLocale.current, context = LocalContext.current).takeIf { it.isNotBlank() }?.let { summary ->
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            entry.notes?.takeIf { it.isNotBlank() }?.let { notes ->
                Text(
                    text = stringResource(R.string.metrics_obs, notes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}


/** Fração das 7 partes medidas (0..1). */
private fun measuredProgress(entry: BodyMetricEntry?): Float {
    if (entry == null) return 0f
    val measured = listOfNotNull(
        entry.chestCm, entry.waistCm, entry.hipCm,
        entry.leftArmCm, entry.rightArmCm, entry.leftThighCm, entry.rightThighCm,
    ).size
    return measured / 7f
}


/** Exportação offline das métricas em CSV (texto, sem dependências). */
fun bodyMetricsCsv(entries: List<BodyMetricEntry>, context: Context? = null): String {
    fun label(id: Int, fallback: String): String = context?.getString(id) ?: fallback
    val header = listOf(
        label(R.string.metrics_csv_date, "data"),
        label(R.string.metrics_csv_weight_kg, "peso_kg"),
        label(R.string.metrics_csv_body_fat_percent, "gordura_%"),
        label(R.string.metrics_csv_chest_cm, "peito_cm"),
        label(R.string.metrics_csv_waist_cm, "cintura_cm"),
        label(R.string.metrics_csv_hips_cm, "quadril_cm"),
        label(R.string.metrics_csv_left_arm_cm, "braco_esq_cm"),
        label(R.string.metrics_csv_right_arm_cm, "braco_dir_cm"),
        label(R.string.metrics_csv_left_thigh_cm, "coxa_esq_cm"),
        label(R.string.metrics_csv_right_thigh_cm, "coxa_dir_cm"),
        label(R.string.metrics_csv_notes, "observacoes"),
    )
    fun cell(value: String): String = "\"" + value.replace("\"", "\"\"") + "\""
    fun num(v: Double?): String = v?.let { formatDecimalValue(it) } ?: ""
    val rows = entries.map { e ->
        listOf(
            e.date.toString(), num(e.weightKg), num(e.bodyFatPercent), num(e.chestCm), num(e.waistCm),
            num(e.hipCm), num(e.leftArmCm), num(e.rightArmCm), num(e.leftThighCm), num(e.rightThighCm),
            e.notes ?: "",
        ).joinToString(",") { cell(it) }
    }
    return (listOf(header.joinToString(",")) + rows).joinToString("\n")
}
