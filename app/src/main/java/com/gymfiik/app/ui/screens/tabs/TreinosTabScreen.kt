package com.gymfiik.app.ui.screens.tabs

import androidx.compose.runtime.Composable
import com.gymfiik.app.ui.screens.home.HomeScreen
import java.time.DayOfWeek

@Composable
fun TreinosTabScreen(
    onStartWorkout: (Long, DayOfWeek?) -> Unit,
    onEditTemplate: (Long) -> Unit,
    onOpenExercises: () -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenBodyMetrics: () -> Unit,
    onOpenStopwatch: () -> Unit,
    onOpenOneRm: () -> Unit,
) {
    HomeScreen(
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
