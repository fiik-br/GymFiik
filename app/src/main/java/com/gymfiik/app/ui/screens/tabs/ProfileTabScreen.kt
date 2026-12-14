package com.gymfiik.app.ui.screens.tabs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.graphics.toArgb
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle as collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gymfiik.app.ui.components.GymFiikPanel
import com.gymfiik.app.ui.components.GymFiikSectionHeader
import com.gymfiik.app.ui.components.VolumeBarChart
import com.gymfiik.app.ui.components.formatDateTime
import com.gymfiik.app.ui.components.formatDecimalValue
import com.gymfiik.app.ui.screens.body.formatBodyMetricDate
import com.gymfiik.app.ui.screens.history.sessionDurationLabel
import com.gymfiik.app.ui.screens.profile.ProfileHeader
import com.gymfiik.app.ui.screens.profile.ProfileMediaViewModel
import com.gymfiik.app.ui.theme.LocalAccentColor
import java.time.ZoneId
import java.time.ZonedDateTime

@Composable
fun ProfileTabScreen(
    onOpenSettings: () -> Unit,
    viewModel: ProfileViewModel = viewModel(factory = ProfileViewModel.Factory),
) {
    val state by viewModel.state.collectAsState()
    val accent = LocalAccentColor.current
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
            ProfileHeader(onOpenSettings = onOpenSettings)
        }
        item(key = "ranking") {
            RankingCard(progress = state.ranking)
        }
        item(key = "medals") {
            val featured by viewModel.featuredMedalLevel.collectAsState()
            MedalShowcase(
                progress = state.ranking,
                featuredLevelIndex = featured,
                onToggleFeatured = viewModel::setFeaturedMedalLevel,
            )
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
        item(key = "achievements") {
            AchievementsSection(state)
        }
        item(key = "recap") {
            MonthlyRecapCard(state, viewModel)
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
            }
        }
        item(key = "storage-note") {
            Text(
                "Fichas ativas: ${state.activeTemplates.size} · seus dados ficam salvos neste aparelho.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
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
                    color = if (isSelected) LocalAccentColor.current.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, if (isSelected) LocalAccentColor.current else MaterialTheme.colorScheme.outlineVariant),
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
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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

private fun formatVolume(valueKg: Double): String =
    if (valueKg >= 1000) "${formatDecimalValue(valueKg / 1000)} t"
    else "${formatDecimalValue(valueKg)} kg"

@Composable
private fun AchievementsSection(state: ProfileUiState) {
    val accent = LocalAccentColor.current
    GymFiikPanel {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "SUA JORNADA",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (state.achievements.isEmpty()) {
                Text(
                    text = "Conclua seu primeiro treino para começar sua linha do tempo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                state.achievements.take(6).forEach { achievement ->
                    Row(verticalAlignment = Alignment.Top) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(accent),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(achievement.title, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = achievement.detail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = formatDateTime(achievement.dateMillis),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthlyRecapCard(state: ProfileUiState, viewModel: ProfileViewModel) {
    val recap by viewModel.monthlyRecap.collectAsState()
    val displayName by viewModel.displayName.collectAsState()
    val selectedTitleId by viewModel.profileTitle.collectAsState()
    val selectedFrameTier by viewModel.profileFrameTier.collectAsState()
    val mediaState by androidx.lifecycle.viewmodel.compose.viewModel<ProfileMediaViewModel>(
        factory = ProfileMediaViewModel.Factory,
    ).state.collectAsState()
    val context = androidx.compose.ui.platform.LocalContext.current
    val accent = LocalAccentColor.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var exportError by remember { mutableStateOf<String?>(null) }
    val saveLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.CreateDocument("image/png"),
    ) { uri ->
        val pending = pendingRecapBitmap
        if (uri != null && pending != null) {
            kotlin.runCatching {
                context.contentResolver.openOutputStream(uri, "wt")?.use { out ->
                    pending.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out)
                }
            }.onFailure {
                exportError = "Não foi possível salvar a imagem."
            }
        }
    }

    GymFiikPanel {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "RETROSPECTIVA DO MÊS",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val r = recap
            if (r == null || r.sessions == 0) {
                Text(
                    text = "Conclua treinos neste mês para montar sua retrospectiva.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Text(
                    text = "${r.sessions} treinos · ${r.activeDays} dias ativos · " +
                        "${formatVolume(r.totalVolumeKg)} de volume",
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    text = "${r.totalSets} séries · ${r.tasksCompleted} tarefas · " +
                        "nível ${r.currentRankLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (r.previousMonthSessions > 0) {
                    val delta = r.sessions - r.previousMonthSessions
                    Text(
                        text = if (delta >= 0) "↑ $delta vs. mês anterior" else "↓ ${-delta} vs. mês anterior — mês que vem você retoma!",
                        style = MaterialTheme.typography.bodySmall,
                        color = accent,
                    )
                }
                exportError?.let { error ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            error,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = { exportError = null }) { Text("OK") }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(
                        onClick = {
                            scope.launch(Dispatchers.IO) {
                                runCatching {
                                    val identity = RecapIdentity(
                                        displayName = displayName,
                                        titleLabel = com.gymfiik.app.domain.model.titleById(selectedTitleId)
                                            ?.takeIf { state.ranking.current.index >= it.requiredLevelIndex }
                                            ?.label,
                                        accentArgb = accent.toArgb(),
                                        frameColorArgb = selectedFrameTier
                                            ?.let { com.gymfiik.app.domain.model.frameByTierIndex(it) }
                                            ?.takeIf { state.ranking.current.index >= it.requiredLevelIndex }
                                            ?.color?.let { colorToArgb(it) },
                                        photoPath = mediaState.selectedPhotoPath,
                                        sexLabel = "Perfil",
                                    )
                                    val bitmap = RecapImageFactory.render(r, state.ranking, identity, accent)
                                    pendingRecapBitmap = bitmap
                                    val file = RecapImageFactory.writePng(context, bitmap, r.month)
                                    val uri = androidx.core.content.FileProvider.getUriForFile(
                                        context,
                                        "${context.packageName}.fileprovider",
                                        file,
                                    )
                                    val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                        type = "image/png"
                                        putExtra(android.content.Intent.EXTRA_STREAM, uri)
                                        addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(
                                        android.content.Intent.createChooser(send, "Compartilhar retrospectiva"),
                                    )
                                }.onFailure {
                                    withContext(Dispatchers.Main) {
                                        exportError = "Não foi possível gerar a imagem."
                                    }
                                }
                            }
                        },
                    ) { Text("Compartilhar PNG") }
                    TextButton(
                        onClick = {
                            scope.launch(Dispatchers.IO) {
                                runCatching {
                                    val identity = RecapIdentity(
                                        displayName = displayName,
                                        titleLabel = com.gymfiik.app.domain.model.titleById(selectedTitleId)
                                            ?.takeIf { state.ranking.current.index >= it.requiredLevelIndex }
                                            ?.label,
                                        accentArgb = accent.toArgb(),
                                        frameColorArgb = selectedFrameTier
                                            ?.let { com.gymfiik.app.domain.model.frameByTierIndex(it) }
                                            ?.takeIf { state.ranking.current.index >= it.requiredLevelIndex }
                                            ?.color?.let { colorToArgb(it) },
                                        photoPath = mediaState.selectedPhotoPath,
                                        sexLabel = "Perfil",
                                    )
                                    pendingRecapBitmap = RecapImageFactory.render(r, state.ranking, identity, accent)
                                }.onFailure {
                                    withContext(Dispatchers.Main) {
                                        exportError = "Não foi possível gerar a imagem."
                                    }
                                }
                            }
                            saveLauncher.launch(RecapImageFactory.fileName(r.month))
                        },
                    ) { Text("Baixar PNG") }
                }
            }
        }
    }
}

private var pendingRecapBitmap: android.graphics.Bitmap? = null

private fun colorToArgb(color: androidx.compose.ui.graphics.Color): Int {
    val a = (color.alpha * 255 + 0.5f).toInt().coerceIn(0, 255)
    val r = (color.red * 255 + 0.5f).toInt().coerceIn(0, 255)
    val g = (color.green * 255 + 0.5f).toInt().coerceIn(0, 255)
    val b = (color.blue * 255 + 0.5f).toInt().coerceIn(0, 255)
    return (a shl 24) or (r shl 16) or (g shl 8) or b
}
