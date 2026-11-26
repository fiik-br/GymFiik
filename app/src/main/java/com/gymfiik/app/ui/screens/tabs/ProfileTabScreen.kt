package com.gymfiik.app.ui.screens.tabs

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle as collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gymfiik.app.R
import com.gymfiik.app.ui.components.GymFiikPanel
import com.gymfiik.app.ui.components.GymFiikSectionHeader
import com.gymfiik.app.ui.components.VolumeBarChart
import com.gymfiik.app.ui.components.formatDateTime
import com.gymfiik.app.ui.components.formatDecimalValue
import com.gymfiik.app.ui.screens.body.formatBodyMetricDate
import com.gymfiik.app.ui.screens.history.sessionDurationLabel
import com.gymfiik.app.ui.theme.LocalAccentColor
import com.gymfiik.app.ui.theme.GymSurfaceGlass
import com.gymfiik.app.ui.theme.GymSurfaceStroke
import java.time.ZoneId
import java.time.ZonedDateTime

@Composable
fun ProfileTabScreen(
    onOpenBackup: () -> Unit,
    viewModel: ProfileViewModel = viewModel(factory = ProfileViewModel.Factory),
) {
    val state by viewModel.state.collectAsState()
    val accent = LocalAccentColor.current
    val accentArgb by viewModel.currentAccentArgb.collectAsState(
        initialValue = com.gymfiik.app.ui.theme.AccentOptions.CYAN.argb,
    )
    var showAccentPicker by remember { mutableStateOf(false) }
    var period by remember { mutableStateOf(ChartPeriod.SEMANA) }
    var showChartDetails by remember { mutableStateOf(false) }
    val lastSession = state.lastSession
    val metric = state.latestBodyMetric
    val now = ZonedDateTime.now(ZoneId.systemDefault())
    val buckets = bucketVolume(state.volumePoints, period, now)
    val sessionsInPeriod = countSessionsInPeriod(state.sessions, period, now)
    val totalVolume = buckets.sumOf { it.valueKg }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 96.dp),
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
        item(key = "ranking") {
            RankingCard(progress = state.ranking)
        }
        item(key = "chart") {
            GymFiikPanel(modifier = Modifier.clickable { showChartDetails = true }) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Treinos e cargas", style = MaterialTheme.typography.titleMedium)
                        val sessionCountLabel =
                            if (sessionsInPeriod == 1) "1 treino" else "$sessionsInPeriod treinos"
                        Text(
                            text = "$sessionCountLabel · ${formatVolume(totalVolume)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = accent,
                        )
                    }
                    PeriodSelector(selected = period, onSelected = { period = it })
                    VolumeBarChart(buckets = buckets)
                    Text(
                        text = "Toque para ver os detalhes do período",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        item(key = "mini-blocks-header") {
            GymFiikSectionHeader(title = "Mini blocos")
        }
        item(key = "mini-blocks") {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MiniBlock(
                    modifier = Modifier.weight(1f),
                    label = "Último treino",
                    value = lastSession?.let {
                        sessionDurationLabel(it.startedAt, it.finishedAt) ?: "Em andamento"
                    } ?: "—",
                    detail = lastSession?.let { formatDateTime(it.startedAt) } ?: "Sem treinos ainda",
                    icon = { HourglassIcon() },
                )
                MiniBlock(
                    modifier = Modifier.weight(1f),
                    label = "Última métrica",
                    value = metric?.weightKg?.let { "${formatDecimalValue(it)} kg" } ?: "—",
                    detail = metric?.let { formatBodyMetricDate(it.date) } ?: "Sem registros ainda",
                    icon = { MeterIcon() },
                )
                MiniBlock(
                    modifier = Modifier.weight(1f),
                    label = "Cor do app",
                    value = com.gymfiik.app.ui.theme.AccentOptions.resolve(accentArgb).label,
                    detail = "Mudar a cor padrão",
                    icon = { GearIcon() },
                    onClick = { showAccentPicker = true },
                )
            }
        }
        item(key = "backup-block") {
            MiniBlock(
                modifier = Modifier.fillMaxWidth(),
                label = "Backup",
                value = "Levar pra outro aparelho",
                detail = "Documento criptografado com senha",
                icon = { ShieldIcon() },
                onClick = onOpenBackup,
            )
        }
        item(key = "storage-note") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Fichas ativas: ${state.activeTemplates.size} · seus dados ficam salvos neste aparelho.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                GitHubLink()
            }
        }
    }

    if (showAccentPicker) {
        AccentPickerSheet(
            currentArgb = accentArgb,
            onPick = { argb ->
                viewModel.setAccent(argb)
                showAccentPicker = false
            },
            onDismiss = { showAccentPicker = false },
        )
    }

    if (showChartDetails) {
        ChartDetailsSheet(
            detail = computePeriodDetail(
                points = state.volumePoints,
                sessions = state.sessions,
                templatesById = state.activeTemplates.associateBy { it.id },
                period = period,
                now = now,
            ),
            periodLabel = period.label.lowercase(),
            onDismiss = { showChartDetails = false },
        )
    }
}

@Composable
private fun GitHubLink() {
    val context = LocalContext.current
    val accent = LocalAccentColor.current
    Row(
        modifier = Modifier
            .clickable(onClickLabel = "Abrir GitHub no navegador") { openGitHubProfile(context) }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_github),
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = "github.com/fiik-br",
            style = MaterialTheme.typography.bodyMedium,
            color = accent,
        )
    }
}

private fun openGitHubProfile(context: Context) {
    val intent = Intent(Intent.ACTION_VIEW, "https://github.com/fiik-br".toUri())
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, "Nenhum navegador encontrado", Toast.LENGTH_SHORT).show()
    }
}

@Composable
private fun PeriodSelector(
    selected: ChartPeriod,
    onSelected: (ChartPeriod) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ChartPeriod.entries.forEach { entry ->
            val isSelected = entry == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clickable { onSelected(entry) },
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isSelected) LocalAccentColor.current.copy(alpha = 0.16f) else GymSurfaceGlass,
                    border = BorderStroke(1.dp, if (isSelected) LocalAccentColor.current else GymSurfaceStroke),
                ) {
                    Text(
                        text = entry.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isSelected) LocalAccentColor.current else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniBlock(
    label: String,
    value: String,
    detail: String,
    icon: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    Surface(
        modifier = modifier.then(
            if (onClick != null) Modifier.clickable { onClick() } else Modifier
        ),
        shape = RoundedCornerShape(12.dp),
        color = GymSurfaceGlass,
        border = BorderStroke(1.dp, GymSurfaceStroke),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            icon()
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(value, style = MaterialTheme.typography.titleMedium)
            Text(
                detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
            )
        }
    }
}

/** Original hourglass drawing: two stacked outlined triangles + top/bottom bars. */
@Composable
private fun HourglassIcon() {
    val accent = LocalAccentColor.current
    Canvas(modifier = Modifier.size(22.dp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = w * 0.07f)
        val path = Path().apply {
            moveTo(w * 0.18f, h * 0.12f)
            lineTo(w * 0.82f, h * 0.12f)
            lineTo(w * 0.58f, h * 0.48f)
            lineTo(w * 0.82f, h * 0.88f)
            lineTo(w * 0.18f, h * 0.88f)
            lineTo(w * 0.42f, h * 0.48f)
            close()
        }
        drawPath(path, color = accent, style = stroke)
        drawLine(
            color = accent,
            start = Offset(w * 0.34f, h * 0.66f),
            end = Offset(w * 0.66f, h * 0.66f),
            strokeWidth = w * 0.05f,
        )
    }
}

/** Small gauge drawing for the metrics mini block. */
@Composable
private fun MeterIcon() {
    val accent = LocalAccentColor.current
    Canvas(modifier = Modifier.size(22.dp)) {
        val w = size.width
        val h = size.height
        drawArc(
            color = accent,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            style = Stroke(width = w * 0.08f),
        )
        drawLine(
            color = accent,
            start = Offset(w * 0.5f, h * 0.5f),
            end = Offset(w * 0.74f, h * 0.28f),
            strokeWidth = w * 0.06f,
        )
    }
}

/** Gear drawing opening the "Cor do app" picker. */
@Composable
private fun GearIcon() {
    val accent = LocalAccentColor.current
    Canvas(modifier = Modifier.size(22.dp)) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val ringR = w * 0.30f
        val toothStart = ringR * 1.25f
        val toothEnd = w * 0.46f
        drawCircle(color = accent, radius = ringR, center = Offset(cx, cy), style = Stroke(width = w * 0.09f))
        repeat(8) { i ->
            val angle = Math.toRadians(i * 45.0)
            val cos = kotlin.math.cos(angle).toFloat()
            val sin = kotlin.math.sin(angle).toFloat()
            drawLine(
                color = accent,
                start = Offset(cx + toothStart * cos, cy + toothStart * sin),
                end = Offset(cx + toothEnd * cos, cy + toothEnd * sin),
                strokeWidth = w * 0.09f,
            )
        }
    }
}

/** Shield drawing opening the encrypted backup screen. */
@Composable
private fun ShieldIcon() {
    val accent = LocalAccentColor.current
    Canvas(modifier = Modifier.size(22.dp)) {
        val w = size.width
        val h = size.height
        val shield = Path().apply {
            moveTo(w * 0.5f, h * 0.06f)
            lineTo(w * 0.86f, h * 0.18f)
            lineTo(w * 0.86f, h * 0.52f)
            // right side curving to the bottom point
            cubicTo(w * 0.84f, h * 0.74f, w * 0.68f, h * 0.88f, w * 0.5f, h * 0.96f)
            cubicTo(w * 0.32f, h * 0.88f, w * 0.16f, h * 0.74f, w * 0.14f, h * 0.52f)
            lineTo(w * 0.14f, h * 0.18f)
            close()
        }
        drawPath(shield, color = accent, style = Stroke(width = w * 0.09f))
        // check mark inside
        drawLine(accent, Offset(w * 0.34f, h * 0.48f), Offset(w * 0.46f, h * 0.62f), strokeWidth = w * 0.09f)
        drawLine(accent, Offset(w * 0.46f, h * 0.62f), Offset(w * 0.70f, h * 0.34f), strokeWidth = w * 0.09f)
    }
}

private fun formatVolume(valueKg: Double): String =
    if (valueKg >= 1000) "${formatDecimalValue(valueKg / 1000)} t"
    else "${formatDecimalValue(valueKg)} kg"
