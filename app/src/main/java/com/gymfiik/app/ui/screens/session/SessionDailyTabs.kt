package com.gymfiik.app.ui.screens.session

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.gymfiik.app.ui.theme.LocalAccentColor
import com.gymfiik.app.ui.theme.LocalAppLocale
import com.gymfiik.app.ui.util.weekdayShortName
import com.gymfiik.app.ui.util.weekdayShortNames
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.lifecycle.compose.collectAsStateWithLifecycle as collectAsState
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gymfiik.app.domain.model.DailyTask
import com.gymfiik.app.domain.model.MAX_XP_TASKS_PER_DAY
import com.gymfiik.app.domain.model.TASK_XP_OPTIONS
import com.gymfiik.app.domain.model.xpRouletteSteps
import com.gymfiik.app.domain.model.WATER_GOAL_ML
import com.gymfiik.app.domain.model.WATER_PRESETS_ML
import com.gymfiik.app.domain.model.hasWeekday
import com.gymfiik.app.domain.model.isScheduledOn
import com.gymfiik.app.domain.model.weekdays
import com.gymfiik.app.domain.model.withWeekday
import com.gymfiik.app.R
import com.gymfiik.app.ui.components.GymFiikPanel
import com.gymfiik.app.ui.components.GymFiikPanelDivider
import com.gymfiik.app.ui.components.GymFiikPanelRow
import com.gymfiik.app.ui.screens.daily.DailyViewModel
import com.gymfiik.app.ui.screens.daily.WaterBucket
import com.gymfiik.app.ui.screens.daily.WaterPeriod
import com.gymfiik.app.ui.screens.daily.tasksForDay
import com.gymfiik.app.ui.screens.daily.waterBuckets
import com.gymfiik.app.ui.screens.daily.waterDaysOnGoal
import com.gymfiik.app.ui.screens.daily.waterPeriodDays
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle

/** Teto do registro personalizado de água (ml): um galão de propósito. */
private const val MAX_CUSTOM_WATER_ML = 5000

/** Aba Água da sessão: total do dia, meta, atalhos e histórico em gráfico. */
@Composable
fun WaterTab(viewModel: DailyViewModel = viewModel(factory = DailyViewModel.Factory)) {
    val state by viewModel.state.collectAsState()
    val today = remember { LocalDate.now() }
    val haptics = LocalHapticFeedback.current
    val fraction = (state.waterMl.toFloat() / WATER_GOAL_ML).coerceIn(0f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = fraction,
        animationSpec = tween(durationMillis = 600),
        label = "waterFraction",
    )
    val animatedMl by animateIntAsState(
        targetValue = state.waterMl,
        animationSpec = tween(durationMillis = 450),
        label = "waterMl",
    )
    val remaining = (WATER_GOAL_ML - state.waterMl).coerceAtLeast(0)

    var showCustom by remember { mutableStateOf(false) }
    var pulseMl by remember { mutableIntStateOf(0) }
    var pulseVisible by remember { mutableStateOf(false) }
    var pulseKey by remember { mutableIntStateOf(0) }
    val panelScale = remember { Animatable(1f) }
    LaunchedEffect(pulseKey) {
        if (pulseKey > 0) {
            pulseVisible = true
            panelScale.animateTo(1.045f, tween(durationMillis = 90))
            panelScale.animateTo(1f, tween(durationMillis = 240))
            delay(900)
            pulseVisible = false
        }
    }
    fun addWaterAnimated(ml: Int) {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        viewModel.addWater(ml)
        pulseMl = ml
        pulseKey++
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(stringResource(R.string.session_water_today), style = MaterialTheme.typography.titleLarge)
        Box {
            GymFiikPanel(
                modifier = Modifier.graphicsLayer {
                    val scale = panelScale.value
                    scaleX = scale
                    scaleY = scale
                },
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "$animatedMl ml",
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    LinearProgressIndicator(
                        progress = { animatedFraction.coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        text = if (remaining == 0) stringResource(R.string.session_water_goal_reached, WATER_GOAL_ML) else stringResource(R.string.session_water_remaining, remaining, WATER_GOAL_ML),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    state.message?.let { message ->
                        Text(message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
            Column(modifier = Modifier.align(Alignment.TopEnd).padding(10.dp)) {
                AnimatedVisibility(
                    visible = pulseVisible,
                    enter = fadeIn() + slideInVertically(initialOffsetY = { it / 2 }),
                    exit = fadeOut() + slideOutVertically(targetOffsetY = { -it / 2 }),
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = LocalAccentColor.current,
                    ) {
                        Text(
                            text = "+$pulseMl ml",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }
        Text(stringResource(R.string.session_water_register), style = MaterialTheme.typography.titleSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WATER_PRESETS_ML.forEach { preset ->
                OutlinedButton(
                    onClick = { addWaterAnimated(preset) },
                    modifier = Modifier.weight(1f),
                ) { Text("+$preset ml") }
            }
            OutlinedButton(
                onClick = { showCustom = true },
                modifier = Modifier.weight(1f),
            ) { Text(stringResource(R.string.water_custom)) }
        }
        TextButton(
            onClick = { viewModel.removeWater(250) },
            enabled = state.waterMl > 0,
        ) { Text(stringResource(R.string.session_water_remove_glass)) }

        WaterHistoryChart(history = state.waterHistory, today = today)
    }

    if (showCustom) {
        CustomWaterDialog(
            onDismiss = { showCustom = false },
            onConfirm = { ml ->
                addWaterAnimated(ml)
                showCustom = false
            },
        )
    }
}

@Composable
private fun CustomWaterDialog(
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    var amount by remember { mutableStateOf("") }
    val parsed = amount.toIntOrNull()
    val valid = parsed != null && parsed in 1..MAX_CUSTOM_WATER_ML

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.water_custom)) },
        text = {
            OutlinedTextField(
                value = amount,
                onValueChange = { amount = it.filter(Char::isDigit).take(5) },
                label = { Text(stringResource(R.string.water_custom_amount)) },
                singleLine = true,
                isError = amount.isNotEmpty() && !valid,
                supportingText = {
                    if (amount.isNotEmpty() && !valid) {
                        Text(
                            stringResource(R.string.water_custom_invalid),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(
                onClick = { parsed?.let(onConfirm) },
                enabled = valid,
            ) { Text(stringResource(R.string.template_add)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) }
        },
    )
}

/** Gráfico de água do período (semana/mês/ano) com linha de meta diária. */
@Composable
private fun WaterHistoryChart(
    history: List<com.gymfiik.app.domain.model.WaterLog>,
    today: LocalDate,
) {
    var period by remember { mutableStateOf(WaterPeriod.SEMANA) }
    val buckets = remember(history, period, today) { waterBuckets(history, period, today) }
    val total = buckets.sumOf { it.ml }
    val days = waterPeriodDays(period, today)
    val avg = if (days > 0) total / days else 0
    val onGoal = waterDaysOnGoal(history, period, today)
    val accent = LocalAccentColor.current
    val chartCd = stringResource(R.string.water_chart_cd, total, avg)
    val maxBucket = buckets.maxOfOrNull { it.ml } ?: 0
    val goalScale = if (period == WaterPeriod.ANO) 0 else WATER_GOAL_ML
    val maxScale = maxOf(goalScale, maxBucket).coerceAtLeast(1).let { (it * 1.15f).toInt().coerceAtLeast(1) }
    val locale = LocalAppLocale.current
    val context = LocalContext.current

    val weekdayNames = weekdayShortNames()
    val bucketLabels = buckets.map { bucket ->
        when (period) {
            WaterPeriod.SEMANA -> bucket.dayOfWeek?.let { weekdayNames[it] } ?: ""
            WaterPeriod.MES -> {
                val day = bucket.dayOfMonth ?: 0
                if (day == 1 || day % 10 == 0 || day == buckets.size) day.toString() else ""
            }
            WaterPeriod.ANO -> bucket.month?.let {
                java.time.Month.of(it).getDisplayName(TextStyle.SHORT, locale)
            } ?: ""
        }
    }

    GymFiikPanel {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                WaterPeriod.entries.forEach { option ->
                    FilterChip(
                        selected = period == option,
                        onClick = { period = option },
                        label = {
                            Text(
                                stringResource(
                                    when (option) {
                                        WaterPeriod.SEMANA -> R.string.profile_period_week
                                        WaterPeriod.MES -> R.string.profile_period_month
                                        WaterPeriod.ANO -> R.string.water_period_year
                                    },
                                ),
                            )
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .semantics { contentDescription = chartCd },
            ) {
                if (goalScale > 0) {
                    val goalColor = MaterialTheme.colorScheme.outline
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val y = size.height - (WATER_GOAL_ML.toFloat() / maxScale) * size.height
                        drawLine(
                            color = goalColor,
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f)),
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(if (buckets.size > 12) 2.dp else 8.dp),
                    verticalAlignment = Alignment.Bottom,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(140.dp),
                ) {
                    buckets.forEachIndexed { index, bucket ->
                        val target = (bucket.ml.toFloat() / maxScale).coerceIn(0f, 1f)
                        val animated by animateFloatAsState(
                            targetValue = target,
                            animationSpec = spring(dampingRatio = 0.75f),
                            label = "waterBar$index",
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height((132f * animated).dp.coerceAtLeast(3.dp))
                                .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                .background(
                                    when {
                                        bucket.ml <= 0 -> MaterialTheme.colorScheme.outlineVariant
                                        bucket.isToday -> accent
                                        else -> accent.copy(alpha = 0.5f)
                                    },
                                ),
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(if (buckets.size > 12) 2.dp else 8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                buckets.forEachIndexed { index, bucket ->
                    Text(
                        text = bucketLabels[index],
                        style = MaterialTheme.typography.labelSmall,
                        color = if (bucket.isToday) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            if (period != WaterPeriod.ANO) {
                Text(
                    text = stringResource(R.string.water_goal_label, WATER_GOAL_ML),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = stringResource(R.string.water_total_period, total) + " · " +
                    stringResource(R.string.water_avg_per_day, avg),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = if (onGoal == 1) stringResource(R.string.water_days_on_goal_one, onGoal)
                else stringResource(R.string.water_days_on_goal_many, onGoal),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Aba Tarefas da sessão: hábitos do dia com XP no ranking. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TasksTab(viewModel: DailyViewModel = viewModel(factory = DailyViewModel.Factory)) {
    val state by viewModel.state.collectAsState()
    val today = LocalDate.now()
    val todayTasks = tasksForDay(state.tasks, today.dayOfWeek)
    val otherTasks = state.tasks.filterNot { it.isScheduledOn(today.dayOfWeek) }
    var showCreate by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text(stringResource(R.string.session_tasks_today), style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = stringResource(
                                R.string.session_tasks_progress,
                                state.completedToday.count { id -> todayTasks.any { it.id == id } },
                                todayTasks.size,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        val paidToday = state.completedXpToday.values.count { it > 0 }
                        if (paidToday >= MAX_XP_TASKS_PER_DAY) {
                            Text(
                                text = stringResource(R.string.tasks_xp_daily_limit, paidToday, MAX_XP_TASKS_PER_DAY),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    TextButton(onClick = { showCreate = true }) { Text(stringResource(R.string.session_new_task)) }
                }
            }
            state.message?.let { message ->
                item(key = "message") {
                    Text(message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
            if (todayTasks.isEmpty()) {
                item(key = "empty") {
                    Text(
                        text = stringResource(R.string.session_no_tasks_today) + " " +
                            stringResource(R.string.session_task_examples),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                items(todayTasks, key = { "today-${it.id}" }) { task ->
                    TaskRow(
                        task = task,
                        completed = task.id in state.completedToday,
                        xpAwarded = state.completedXpToday[task.id],
                        onToggle = { checked -> viewModel.toggleTask(task, checked) },
                        onDelete = { viewModel.deleteTask(task) },
                    )
                }
            }
            if (otherTasks.isNotEmpty()) {
                item(key = "others-header") {
                    Text(
stringResource(R.string.session_other_days),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                items(otherTasks, key = { "other-${it.id}" }) { task ->
                    TaskRow(
                        task = task,
                        completed = false,
                        enabled = false,
                        onToggle = {},
                        onDelete = { viewModel.deleteTask(task) },
                    )
                }
            }
        }
    }

    if (showCreate) {
        CreateTaskDialog(
            onDismiss = { showCreate = false },
            onCreate = { title, mask, xp ->
                viewModel.createTask(title, mask, xp)
                showCreate = false
            },
        )
    }
}

@Composable
private fun TaskRow(
    task: DailyTask,
    completed: Boolean,
    enabled: Boolean = true,
    xpAwarded: Int? = null,
    onToggle: (Boolean) -> Unit,
    onDelete: () -> Unit,
) {
    val accent = LocalAccentColor.current
    val rowScale = remember { Animatable(1f) }
    var justCompleted by remember { mutableStateOf(false) }
    var wasCompleted by remember { mutableStateOf(completed) }
    LaunchedEffect(completed) {
        if (completed && !wasCompleted) {
            justCompleted = true
            rowScale.animateTo(1.035f, tween(durationMillis = 90))
            rowScale.animateTo(1f, tween(durationMillis = 280))
        }
        wasCompleted = completed
    }
    LaunchedEffect(justCompleted) {
        if (justCompleted) {
            delay(1500)
            justCompleted = false
        }
    }
    val background by animateColorAsState(
        targetValue = if (completed) accent.copy(alpha = 0.16f)
        else MaterialTheme.colorScheme.surfaceContainer,
        label = "taskBackground",
    )
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = background,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                val scale = rowScale.value
                scaleX = scale
                scaleY = scale
            },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(
                checked = completed,
                onCheckedChange = { checked ->
                    if (checked) justCompleted = true
                    onToggle(checked)
                },
                enabled = enabled,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (completed) MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.onSurface,
                    textDecoration = if (completed) TextDecoration.LineThrough else TextDecoration.None,
                )
                Text(
                    text = scheduleLabel(task) + " · +${task.xp} XP",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            AnimatedVisibility(
                visible = justCompleted && completed && (xpAwarded ?: 0) > 0,
                enter = fadeIn() + slideInVertically(initialOffsetY = { it / 2 }),
                exit = fadeOut(),
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = accent,
                ) {
                    Text(
                        text = "+$xpAwarded XP",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.session_delete_task_cd), tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun scheduleLabel(task: DailyTask): String =
    if (task.weekdayMask == 0) {
        stringResource(R.string.weekday_every_day)
    } else {
        val names = weekdayShortNames()
        task.weekdayMask.weekdays().joinToString(", ") { names[it] ?: it.name }
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateTaskDialog(
    onDismiss: () -> Unit,
    onCreate: (title: String, weekdayMask: Int, xp: Int) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var mask by remember { mutableIntStateOf(0) }
    var xp by remember { mutableIntStateOf(25) }
    var displayIndex by remember { mutableIntStateOf(TASK_XP_OPTIONS.indexOf(25)) }
    var spinning by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    fun spinXp() {
        if (spinning) return
        spinning = true
        val target = TASK_XP_OPTIONS.indices.random()
        val steps = xpRouletteSteps(
            targetIndex = target,
            optionCount = TASK_XP_OPTIONS.size,
            startIndex = displayIndex,
        )
        scope.launch {
            steps.forEachIndexed { stepIndex, index ->
                displayIndex = index
                delay(55L + stepIndex * 24L)
            }
            xp = TASK_XP_OPTIONS[target]
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            spinning = false
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.session_new_daily_task)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(stringResource(R.string.session_task_name_example)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(stringResource(R.string.session_weekdays_none_every_day), style = MaterialTheme.typography.labelLarge)
                DayOfWeek.entries.chunked(4).forEach { rowDays ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        rowDays.forEach { day ->
                            FilterChip(
                                selected = mask.hasWeekday(day),
                                onClick = { mask = mask.withWeekday(day, !mask.hasWeekday(day)) },
                                label = { Text(weekdayShortName(day)) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        repeat(4 - rowDays.size) {
                            androidx.compose.foundation.layout.Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
                Text(stringResource(R.string.session_xp_on_complete), style = MaterialTheme.typography.labelLarge)
                val rowShift by animateFloatAsState(
                    targetValue = if (spinning) {
                        if (displayIndex % 2 == 0) 7f else -7f
                    } else {
                        0f
                    },
                    animationSpec = tween(durationMillis = 110),
                    label = "xpRouletteShift",
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.graphicsLayer { translationX = rowShift },
                ) {
                    TASK_XP_OPTIONS.forEachIndexed { index, option ->
                        val chipScale by animateFloatAsState(
                            targetValue = if (index == displayIndex) 1.1f else 1f,
                            animationSpec = spring(dampingRatio = 0.6f),
                            label = "xpChipScale$index",
                        )
                        FilterChip(
                            selected = index == displayIndex,
                            onClick = { spinXp() },
                            label = { Text("+$option XP") },
                            modifier = Modifier
                                .weight(1f)
                                .graphicsLayer {
                                    scaleX = chipScale
                                    scaleY = chipScale
                                },
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.task_xp_roulette_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onCreate(title, mask, xp) },
                enabled = title.isNotBlank() && !spinning,
            ) { Text(stringResource(R.string.session_create_task)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) }
        },
    )
}
