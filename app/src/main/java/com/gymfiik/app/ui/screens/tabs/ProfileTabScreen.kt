package com.gymfiik.app.ui.screens.tabs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gymfiik.app.R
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
import com.gymfiik.app.ui.theme.LocalAppLocale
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
                        Text(stringResource(R.string.profile_workouts_loads), style = MaterialTheme.typography.titleMedium)
                        val sessionCountLabel =
                            if (sessionsInPeriod == 1) stringResource(R.string.profile_workouts_one)
                            else stringResource(R.string.profile_workouts_many, sessionsInPeriod)
                        Text(
                            text = "$sessionCountLabel · ${formatVolume(totalVolume)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = accent,
                        )
                    }
                    PeriodSelector(selected = period, onSelected = { period = it })
                    VolumeBarChart(buckets = buckets)
                    Text(
                        text = stringResource(R.string.profile_tap_period_details),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        item(key = "streak-companion") {
            StreakCompanionCard(state = state, viewModel = viewModel)
        }
        item(key = "challenges") {
            ChallengesSection(viewModel)
        }
        item(key = "achievements") {
            AchievementsSection(state)
        }
        item(key = "recap") {
            MonthlyRecapCard(state, viewModel)
        }
        item(key = "mini-blocks-header") {
            GymFiikSectionHeader(title = stringResource(R.string.profile_mini_blocks))
        }
        item(key = "mini-blocks") {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MiniBlock(
                    modifier = Modifier.weight(1f),
                    label = stringResource(R.string.profile_last_workout),
                    value = lastSession?.let {
                        sessionDurationLabel(it.startedAt, it.finishedAt) ?: "Em andamento"
                    } ?: "—",
                    detail = lastSession?.let { formatDateTime(it.startedAt, locale = LocalAppLocale.current) } ?: stringResource(R.string.profile_no_workouts_yet),
                    icon = { HourglassIcon() },
                )
                MiniBlock(
                    modifier = Modifier.weight(1f),
                    label = stringResource(R.string.profile_last_metric),
                    value = metric?.weightKg?.let { "${formatDecimalValue(it)} kg" } ?: "—",
                    detail = metric?.let { formatBodyMetricDate(it.date) } ?: stringResource(R.string.profile_no_records_yet),
                    icon = { MeterIcon() },
                )
            }
        }
        item(key = "storage-note") {
            Text(
                stringResource(R.string.profile_storage_note, state.activeTemplates.size),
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
            periodLabel = chartPeriodLabel(period).lowercase(LocalAppLocale.current),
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
                        text = chartPeriodLabel(entry),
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
                text = stringResource(R.string.profile_your_journey),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (state.achievements.isEmpty()) {
                Text(
                    text = stringResource(R.string.profile_first_timeline_hint),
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
                                text = formatDateTime(achievement.dateMillis, locale = LocalAppLocale.current),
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
    val appLocale = LocalAppLocale.current
    val recapSaveFailedMessage = stringResource(R.string.profile_recap_save_failed)
    val recapGenerateFailedMessage = stringResource(R.string.profile_recap_generate_failed)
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
                exportError = recapSaveFailedMessage
            }
        }
    }

    GymFiikPanel {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.profile_monthly_recap),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val r = recap
            if (r == null || r.sessions == 0) {
                Text(
                    text = stringResource(R.string.profile_recaps_needs_workouts),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Text(
                    text = stringResource(R.string.profile_recap_line1, r.sessions, r.activeDays, formatVolume(r.totalVolumeKg)),
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    text = stringResource(R.string.profile_recap_line2, r.totalSets, r.tasksCompleted, r.currentRankLabel),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (r.previousMonthSessions > 0) {
                    val delta = r.sessions - r.previousMonthSessions
                    Text(
                        text = if (delta >= 0) stringResource(R.string.profile_recap_up, delta)
                        else stringResource(R.string.profile_recap_down, -delta),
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
                        TextButton(onClick = { exportError = null }) { Text(stringResource(R.string.common_ok)) }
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
                                    val bitmap = RecapImageFactory.render(r, state.ranking, identity, accent, locale = appLocale, context = context)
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
                                        exportError = recapGenerateFailedMessage
                                    }
                                }
                            }
                        },
                    ) { Text(stringResource(R.string.profile_share_png)) }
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
                                    pendingRecapBitmap = RecapImageFactory.render(r, state.ranking, identity, accent, locale = appLocale, context = context)
                                }.onFailure {
                                    withContext(Dispatchers.Main) {
                                        exportError = recapGenerateFailedMessage
                                    }
                                }
                            }
                            saveLauncher.launch(RecapImageFactory.fileName(r.month))
                        },
                    ) { Text(stringResource(R.string.profile_download_png)) }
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

@Composable
private fun StreakCompanionCard(state: ProfileUiState, viewModel: ProfileViewModel) {
    val streak by viewModel.weeklyStreak.collectAsState()
    val totalXp by viewModel.totalXp.collectAsState()
    val accent = LocalAccentColor.current
    val evolution = remember(streak.bestWeeks, totalXp) {
        com.gymfiik.app.domain.model.companionEvolution(totalXp, streak.bestWeeks)
    }
    var chestReward by remember { mutableStateOf<com.gymfiik.app.domain.model.WeeklyChest?>(null) }
    val scope = rememberCoroutineScope()

    GymFiikPanel {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                CompanionAvatar(stage = evolution.stage, accessoryLabel = evolution.accessory, modifier = Modifier.size(72.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.profile_weekly_streak),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = when {
                            streak.weeksInStreak == 0 -> stringResource(R.string.profile_streak_none)
                            streak.weeksInStreak == 1 -> stringResource(R.string.profile_streak_one)
                            else -> stringResource(R.string.profile_streak_many, streak.weeksInStreak)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(R.string.profile_companion, companionStageLabel(evolution.stage)) +
                            (evolution.accessory?.let { " · " + stringResource(R.string.profile_accessory, it) } ?: ""),
                        style = MaterialTheme.typography.labelLarge,
                        color = accent,
                    )
                    val nextStage = com.gymfiik.app.domain.model.CompanionStage.entries
                        .firstOrNull { it.ordinal == evolution.stage.ordinal + 1 }
                    Text(
                        text = if (nextStage != null && totalXp >= evolution.stage.minTotalXp) {
                            stringResource(
                                R.string.companion_xp_to_next,
                                (nextStage.minTotalXp - totalXp).coerceAtLeast(0),
                                companionStageLabel(nextStage),
                            )
                        } else {
                            stringResource(R.string.companion_xp_total, totalXp)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (streak.freezesAvailable > 0) {
                        Text(
                            text = stringResource(R.string.profile_freezes_saved, streak.freezesAvailable),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (streak.lastMissedWeekProtected) {
                        Text(
                            text = stringResource(R.string.profile_streak_protected),
                            style = MaterialTheme.typography.bodySmall,
                            color = accent,
                        )
                    }
                }
            }
            LinearProgressIndicator(
                progress = {
                    if (viewModel.weeklyGoalValue() <= 0) 0f
                    else streak.currentWeekSessions.toFloat() / viewModel.weeklyGoalValue().toFloat()
                },
                modifier = Modifier.fillMaxWidth(),
                color = accent,
            )
            Text(
                text = stringResource(R.string.home_weekly_progress, streak.currentWeekSessions, viewModel.weeklyGoalValue()) +
                    if (streak.currentWeekGoalMet) " ✓" else ".",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            chestReward?.let { chest ->
                Text(
                    text = stringResource(R.string.profile_chest_opened, chest.rewardLabel, chest.rewardXp),
                    style = MaterialTheme.typography.titleSmall,
                    color = accent,
                )
            } ?: TextButton(
                onClick = {
                    scope.launch {
                        chestReward = viewModel.openWeeklyChest()
                    }
                },
                enabled = streak.currentWeekGoalMet,
            ) {
                Text(if (streak.currentWeekGoalMet) stringResource(R.string.profile_open_weekly_chest) else stringResource(R.string.profile_chest_locked_hint))
            }
        }
    }
}

@Composable
private fun CompanionAvatar(
    stage: com.gymfiik.app.domain.model.CompanionStage,
    accessoryLabel: String?,
    modifier: Modifier = Modifier,
) {
    val accent = LocalAccentColor.current
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(72.dp)) {
            val w = size.width
            val cx = w / 2f
            val cy = w / 2f
            val base = accent
            // Chama/broto simples por estágio (círculos concêntricos + ponta).
            drawCircle(color = base.copy(alpha = 0.18f), radius = w * 0.46f, center = center)
            drawCircle(color = base.copy(alpha = 0.45f), radius = w * 0.34f, center = center)
            drawCircle(color = base, radius = w * 0.24f, center = center)
            drawCircle(color = Color.White.copy(alpha = 0.85f), radius = w * 0.07f, center = Offset(cx - w * 0.07f, cy - w * 0.07f))
            when (stage) {
                com.gymfiik.app.domain.model.CompanionStage.SEED -> Unit
                com.gymfiik.app.domain.model.CompanionStage.SPROUT -> {
                    drawLine(base, Offset(cx, cy - w * 0.22f), Offset(cx, cy - w * 0.38f), strokeWidth = w * 0.05f)
                }
                else -> {
                    drawLine(base, Offset(cx, cy - w * 0.24f), Offset(cx + w * 0.05f, cy - w * 0.42f), strokeWidth = w * 0.06f, cap = StrokeCap.Round)
                }
            }
            if (accessoryLabel != null) {
                drawCircle(color = Color(0xFFFFC94D), radius = w * 0.09f, center = Offset(cx + w * 0.20f, cy - w * 0.30f))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChallengesSection(viewModel: ProfileViewModel) {
    val challenges by viewModel.challenges.collectAsState()
    val milestones by viewModel.challengeMilestones.collectAsState()
    val accent = LocalAccentColor.current
    var showCreate by remember { mutableStateOf(false) }
    val claimedByChallenge = milestones.groupBy { it.challengeId }

    GymFiikPanel {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(stringResource(R.string.profile_personal_challenges), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(onClick = { showCreate = true }) { Text(stringResource(R.string.profile_new_challenge)) }
            }
            if (challenges.isEmpty()) {
                Text(
                    text = stringResource(R.string.profile_no_active_challenge),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                challenges.forEach { progress ->
                    val challenge = progress.challenge
                    val claimed = claimedByChallenge[challenge.id].orEmpty().map { it.percent }.toSet()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(challenge.title, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "${challengeTypeLabel(challenge.type)} · " + stringResource(R.string.profile_days_left, challenge.daysRemaining(java.time.LocalDate.now())),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text("${progress.percent}%", style = MaterialTheme.typography.labelLarge, color = accent)
                        }
                        LinearProgressIndicator(
                            progress = { progress.percent / 100f },
                            modifier = Modifier.fillMaxWidth(),
                            color = accent,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            com.gymfiik.app.domain.model.CHALLENGE_MILESTONE_PERCENTS.forEach { percent ->
                                val reached = progress.percent >= percent
                                val isClaimed = percent in claimed
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (isClaimed) accent.copy(alpha = 0.2f)
                                    else if (reached) accent.copy(alpha = 0.12f)
                                    else MaterialTheme.colorScheme.surfaceContainerLowest,
                                ) {
                                    Text(
                                        text = if (isClaimed) "✓ $percent%" else "$percent%",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isClaimed || reached) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                            }
                        }
                        Text(
                            text = stringResource(R.string.profile_challenge_progress_line, progress.current, challenge.target),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row {
                            TextButton(onClick = { viewModel.claimChallengeMilestones(challenge.id) }) {
                                Text(stringResource(R.string.profile_claim_milestones))
                            }
                            TextButton(onClick = { viewModel.deleteChallenge(challenge.id) }) {
                                Text(stringResource(R.string.common_delete), color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        CreateChallengeDialog(
            onDismiss = { showCreate = false },
            onCreate = { title, type, target, days ->
                viewModel.createChallenge(title, type, target, days)
                showCreate = false
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateChallengeDialog(
    onDismiss: () -> Unit,
    onCreate: (String, com.gymfiik.app.domain.model.ChallengeType, Int, Int) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(com.gymfiik.app.domain.model.ChallengeType.SESSIONS) }
    var target by remember { mutableStateOf(com.gymfiik.app.domain.model.challengeTargetOptions(type).first()) }
    var days by remember { mutableStateOf(7) }
    val locale = LocalAppLocale.current
    val numberFormat = remember(locale) { java.text.NumberFormat.getInstance(locale) }

    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.profile_new_challenge)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(stringResource(R.string.profile_challenge_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                // Chips com largura natural (FlowRow): nada de texto
                // espremido em coluna dentro de chip estreito.
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    com.gymfiik.app.domain.model.ChallengeType.entries.forEach { option ->
                        FilterChip(
                            selected = type == option,
                            onClick = {
                                type = option
                                target = com.gymfiik.app.domain.model.challengeTargetOptions(option).first()
                            },
                            label = { Text(challengeTypeLabel(option)) },
                        )
                    }
                }
                Text(stringResource(R.string.profile_target), style = MaterialTheme.typography.titleSmall)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    com.gymfiik.app.domain.model.challengeTargetOptions(type).forEach { option ->
                        FilterChip(
                            selected = target == option,
                            onClick = { target = option },
                            label = { Text(numberFormat.format(option)) },
                        )
                    }
                }
                Text(stringResource(R.string.profile_duration), style = MaterialTheme.typography.titleSmall)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    com.gymfiik.app.domain.model.CHALLENGE_DURATION_OPTIONS.forEach { option ->
                        FilterChip(
                            selected = days == option,
                            onClick = { days = option },
                            label = { Text(stringResource(R.string.profile_days, option)) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onCreate(title, type, target, days) }, enabled = title.isNotBlank()) {
                Text(stringResource(R.string.profile_create_challenge))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) } },
    )
}

@Composable
private fun companionStageLabel(stage: com.gymfiik.app.domain.model.CompanionStage): String =
    stringResource(
        when (stage) {
            com.gymfiik.app.domain.model.CompanionStage.SEED -> R.string.companion_seed
            com.gymfiik.app.domain.model.CompanionStage.SPROUT -> R.string.companion_sprout
            com.gymfiik.app.domain.model.CompanionStage.FLAME -> R.string.companion_flame
            com.gymfiik.app.domain.model.CompanionStage.BLAZE -> R.string.companion_blaze
            com.gymfiik.app.domain.model.CompanionStage.LEGEND -> R.string.companion_legend
        },
    )

@Composable
private fun challengeTypeLabel(type: com.gymfiik.app.domain.model.ChallengeType): String =
    stringResource(
        when (type) {
            com.gymfiik.app.domain.model.ChallengeType.SESSIONS -> R.string.challenge_type_sessions
            com.gymfiik.app.domain.model.ChallengeType.WATER_GOAL_DAYS -> R.string.challenge_type_water_days
            com.gymfiik.app.domain.model.ChallengeType.TASKS -> R.string.challenge_type_tasks
            com.gymfiik.app.domain.model.ChallengeType.VOLUME_KG -> R.string.challenge_type_volume
        },
    )

@Composable
private fun chartPeriodLabel(period: ChartPeriod): String =
    stringResource(
        when (period) {
            ChartPeriod.DIA -> R.string.profile_period_day
            ChartPeriod.SEMANA -> R.string.profile_period_week
            ChartPeriod.MES -> R.string.profile_period_month
            ChartPeriod.ANO -> R.string.profile_period_year
        },
    )
