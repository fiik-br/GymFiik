package com.gymfiik.app.ui.screens.tabs

import androidx.compose.runtime.Composable
import com.gymfiik.app.ui.screens.templates.WorkoutTemplatesScreen

@Composable
fun FichasTabScreen(
    onAddTemplate: () -> Unit,
    onEditTemplate: (Long) -> Unit,
    onStartWorkout: (Long) -> Unit,
) {
    WorkoutTemplatesScreen(
        onBack = null,
        onAddTemplate = onAddTemplate,
        onEditTemplate = onEditTemplate,
        onStartWorkout = onStartWorkout,
    )
}
