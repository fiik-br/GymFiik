package com.gymfiik.app.ui.screens.tabs

import androidx.compose.runtime.Composable
import com.gymfiik.app.ui.screens.home.HomeScreen

@Composable
fun TreinosTabScreen(
    onStartWorkout: (Long) -> Unit,
    onOpenExercises: () -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenBodyMetrics: () -> Unit,
) {
    HomeScreen(
        onStartWorkout = onStartWorkout,
        onOpenExercises = onOpenExercises,
        onOpenTemplates = onOpenTemplates,
        onOpenHistory = onOpenHistory,
        onOpenBodyMetrics = onOpenBodyMetrics,
    )
}
