package com.gymfiik.app.ui.screens.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gymfiik.app.R
import com.gymfiik.app.ui.components.ExercisePhoto
import com.gymfiik.app.ui.theme.LocalAppLocale
import com.gymfiik.app.ui.components.GymFiikPanel
import com.gymfiik.app.ui.screens.history.sessionDurationLabel
import com.gymfiik.app.ui.screens.session.TasksTab
import com.gymfiik.app.ui.screens.session.WaterTab
import com.gymfiik.app.ui.theme.LocalAccentColor
import com.gymfiik.app.ui.theme.LocalMonoFontFamily
import com.gymfiik.app.ui.theme.gymFiikMonoLarge
import com.gymfiik.app.ui.theme.gymFiikMonoMedium
import com.gymfiik.app.domain.model.hasWeekdaySchedule
import com.gymfiik.app.domain.model.isScheduledOn
import com.gymfiik.app.domain.model.templateForWeekday
import com.gymfiik.app.ui.util.weekdayShortName
import com.gymfiik.app.ui.util.weekdayShortNames
import com.gymfiik.app.domain.model.weekdays
import com.gymfiik.app.ui.components.exerciseDisplayName
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import androidx.lifecycle.compose.collectAsStateWithLifecycle as collectAsState
import androidx.lifecycle.viewmodel.compose.viewModel

private const val TEMPLATE_CHOOSER = 0L
internal const val HOME_TEMPLATE_LIMIT = 2

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    onStartWorkout: (Long, DayOfWeek?) -> Unit,
    onEditTemplate: (Long) -> Unit,
    onOpenExercises: () -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenBodyMetrics: () -> Unit,
    onOpenStopwatch: () -> Unit,
    onOpenOneRm: () -> Unit,
    viewModel: HomeViewModel = viewModel(factory = HomeViewModel.Factory),
) {
    val state by viewModel.state.collectAsState()
    val pagerState = rememberPagerState(initialPage = 0) { 3 }
    val pagerScope = rememberCoroutineScope()

    if (!state.loaded) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            CircularProgressIndicator(color = LocalAccentColor.current)
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        HomeTopBar(photoPath = state.profilePhotoPath, streakDays = state.streakDays, displayName = state.displayName)
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(stringResource(R.string.home_tab_workout), stringResource(R.string.home_tab_water), stringResource(R.string.home_tab_tasks)).forEachIndexed { index, label ->
                FilterChip(
                    selected = pagerState.currentPage == index,
                    onClick = { pagerScope.launch { pagerState.animateScrollToPage(index) } },
                    label = { Text(label) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f),
            beyondViewportPageCount = 1,
        ) { page ->
            when (page) {
                1 -> WaterTab()
                2 -> TasksTab()
                else -> HomeContent(
                    state = state,
                    viewModel = viewModel,
                    onStartWorkout = onStartWorkout,
                    onEditTemplate = onEditTemplate,
                    onOpenExercises = onOpenExercises,
                    onOpenTemplates = onOpenTemplates,
                    onOpenHistory = onOpenHistory,
                    onOpenBodyMetrics = onOpenBodyMetrics,
                    onOpenStopwatch = onOpenStopwatch,
                    onOpenOneRm = onOpenOneRm,
                )
            }
        }
    }
}

@Composable
private fun HomeContent(
    state: HomeUiState,
    viewModel: HomeViewModel,
    onStartWorkout: (Long, DayOfWeek?) -> Unit,
    onEditTemplate: (Long) -> Unit,
    onOpenExercises: () -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenBodyMetrics: () -> Unit,
    onOpenStopwatch: () -> Unit,
    onOpenOneRm: () -> Unit,
) {
    // Dia/ficha selecionados moram aqui: o hero os controla e o card
    // "Última métrica" segue a mesma ficha (não o último treino geral).
    var selectedDay by remember { mutableStateOf(LocalDate.now().dayOfWeek) }
    var selectedTemplateId by remember { mutableStateOf<Long?>(null) }
    val selectedTemplate = selectedHomeTemplate(state, selectedDay, selectedTemplateId)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        item(key = "hero") {
            HeroSection(
                state = state,
                viewModel = viewModel,
                selectedDay = selectedDay,
                onDaySelected = { day ->
                    selectedDay = day
                    selectedTemplateId = templateForWeekday(state.activeTemplates, day)?.id
                },
                selectedTemplateId = selectedTemplateId,
                onTemplateSelected = { id -> selectedTemplateId = id },
                onStartWorkout = onStartWorkout,
                onEditTemplate = onEditTemplate,
                onOpenTemplates = onOpenTemplates,
            )
        }
        item(key = "weekly") {
            WeeklyGoalCard(state = state)
        }
        item(key = "quick") {
            QuickAreasSection(
                sessionsThisMonth = state.sessionsThisMonth,
                onOpenStopwatch = onOpenStopwatch,
                onOpenOneRm = onOpenOneRm,
                onOpenHistory = onOpenHistory,
                onOpenExercises = onOpenExercises,
            )
        }
        item(key = "metrics") {
            LatestMetricSection(
                state = state,
                templateId = selectedTemplate?.id,
                templateTitle = selectedTemplate?.name,
                onOpenBodyMetrics = onOpenBodyMetrics,
            )
        }
        item(key = "templates") {
            ActiveTemplatesSection(
                state = state,
                onOpenTemplates = onOpenTemplates,
                onEditTemplate = onEditTemplate,
            )
        }
    }
}

@Composable
private fun HomeTopBar(photoPath: String?, streakDays: Int?, displayName: String) {
    val locale = LocalAppLocale.current
    val date = LocalDate.now().format(DateTimeFormatter.ofPattern("EEE, d MMM", locale))
        .replaceFirstChar { it.titlecase(locale) }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(0.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ExercisePhoto(
                photoPath = photoPath,
                fallbackLabel = "GF",
                contentDescription = stringResource(R.string.home_profile_photo_cd),
                shape = CircleShape,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = date,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = if (displayName.isBlank()) stringResource(R.string.home_greeting_athlete) else stringResource(R.string.home_greeting_name, displayName),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            if (streakDays != null && streakDays > 0) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ms_local_fire_department_filled),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = stringResource(R.string.home_streak_days, streakDays),
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = LocalMonoFontFamily.current,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroSection(
    state: HomeUiState,
    viewModel: HomeViewModel,
    selectedDay: DayOfWeek,
    onDaySelected: (DayOfWeek) -> Unit,
    selectedTemplateId: Long?,
    onTemplateSelected: (Long) -> Unit,
    onStartWorkout: (Long, DayOfWeek?) -> Unit,
    onEditTemplate: (Long) -> Unit,
    onOpenTemplates: () -> Unit,
) {
    val weekdayNames = weekdayShortNames()
    val ongoing = state.ongoing
    val template = selectedHomeTemplate(state, selectedDay, selectedTemplateId)
    val templateIndex = template?.let { state.activeTemplates.indexOf(it) } ?: -1
    val previewState = produceState(emptyList<TemplateExercisePreview>(), template?.id) {
        value = template?.let { viewModel.loadTemplatePreview(it.id) }.orEmpty()
    }
    val preview = previewState.value.take(3)
    val badgeText = when {
        ongoing != null -> stringResource(R.string.home_in_progress)
        template != null && template.isScheduledOn(selectedDay) -> stringResource(R.string.home_routine_of_day)
        else -> stringResource(R.string.home_active_routine)
    }
    val title = when {
        ongoing != null -> stringResource(R.string.home_continue_session)
        template != null -> template.name
        else -> stringResource(R.string.home_start_first_session)
    }
    val meta = when {
        ongoing != null -> null
        template != null -> stringResource(R.string.home_exercise_count, previewState.value.size)
        else -> null
    }
    val buttonText = when {
        ongoing != null -> stringResource(R.string.home_continue_workout)
        template != null -> stringResource(R.string.home_start_workout)
        else -> stringResource(R.string.home_create_routine)
    }
    val buttonAction: () -> Unit = when {
        ongoing != null -> { { onStartWorkout(ongoing.templateId ?: template?.id ?: TEMPLATE_CHOOSER, null) } }
        template != null -> { { onStartWorkout(template.id, selectedDay) } }
        else -> { { onOpenTemplates() } }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.home_workout_of_day),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (state.activeTemplates.isNotEmpty()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (state.activeTemplates.size > 1 && ongoing == null) {
                        IconButton(
                            onClick = {
                                val size = state.activeTemplates.size
                                onTemplateSelected(
                                    state.activeTemplates[(templateIndex - 1).mod(size)].id,
                                )
                            },
                            modifier = Modifier.size(32.dp),
                        ) {
                            Icon(
                                Icons.Filled.KeyboardArrowLeft,
                                contentDescription = stringResource(R.string.home_previous_routine),
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.home_routine_counter, templateIndex + 1, state.activeTemplates.size),
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = LocalMonoFontFamily.current,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (state.activeTemplates.size > 1 && ongoing == null) {
                        IconButton(
                            onClick = {
                                val size = state.activeTemplates.size
                                onTemplateSelected(
                                    state.activeTemplates[(templateIndex + 1).mod(size)].id,
                                )
                            },
                            modifier = Modifier.size(32.dp),
                        ) {
                            Icon(
                                Icons.Filled.KeyboardArrowRight,
                                contentDescription = stringResource(R.string.home_next_routine),
                            )
                        }
                    }
                }
            }
        }

        if (ongoing == null && state.activeTemplates.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                DayOfWeek.entries.forEach { day ->
                    FilterChip(
                        selected = day == selectedDay,
                        onClick = { onDaySelected(day) },
                        label = { Text(weekdayShortName(day)) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primary,
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                    if (meta != null) {
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = LocalMonoFontFamily.current,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.9f),
                        )
                    }
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                template?.takeIf { it.hasWeekdaySchedule }?.let { scheduled ->
                    Text(
                        text = stringResource(
                            R.string.home_days_label,
                            scheduled.weekdayMask.weekdays()
                                .joinToString(", ") { weekdayNames[it] ?: it.name },
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = LocalMonoFontFamily.current,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                    )
                }
                if (ongoing != null && template == null) {
                    Text(
                        text = stringResource(R.string.home_free_session_ongoing),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.9f),
                    )
                } else if (preview.isNotEmpty()) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.2f),
                        modifier = Modifier.padding(top = 12.dp),
                    )
                    Column(
                        modifier = Modifier.padding(top = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        preview.forEach { item ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = exerciseDisplayName(item.name),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = item.target,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontFamily = LocalMonoFontFamily.current,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.9f),
                                )
                            }
                        }
                    }
                } else if (template != null) {
                    Text(
                        text = stringResource(R.string.home_routine_ready),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.9f),
                    )
                } else {
                    Text(
                        text = stringResource(R.string.home_create_routine_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.9f),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Button(
                        onClick = buttonAction,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            contentColor = MaterialTheme.colorScheme.primary,
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ms_play_arrow_filled),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(text = buttonText, style = MaterialTheme.typography.labelLarge)
                    }
                    if (template != null && ongoing == null) {
                        TextButton(onClick = { onEditTemplate(template.id) }) {
                            Text(
                                text = stringResource(R.string.home_view_list),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeeklyGoalCard(state: HomeUiState) {
    val accent = LocalAccentColor.current
    val goal = state.weeklyGoal.coerceAtLeast(1)
    val done = state.weeklySessionsDone.coerceAtMost(goal)
    val complete = done >= goal
    GymFiikPanel {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.home_weekly_mission),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = stringResource(R.string.home_weekly_progress, done, goal),
                    style = MaterialTheme.typography.labelLarge,
                    color = accent,
                )
            }
            LinearProgressIndicator(
                progress = { done.toFloat() / goal.toFloat() },
                modifier = Modifier.fillMaxWidth(),
                color = accent,
            )
            Text(
                text = if (complete) {
                    stringResource(R.string.home_weekly_complete)
                } else if (goal - done == 1) {
                    stringResource(R.string.home_weekly_remaining_one)
                } else {
                    stringResource(R.string.home_weekly_remaining_many, goal - done)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
