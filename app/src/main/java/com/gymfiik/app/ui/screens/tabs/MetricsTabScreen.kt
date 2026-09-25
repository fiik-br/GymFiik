package com.gymfiik.app.ui.screens.tabs

import androidx.compose.runtime.Composable
import com.gymfiik.app.ui.screens.body.BodyMetricsScreen

@Composable
fun MetricsTabScreen(
    onAddEntry: () -> Unit,
) {
    BodyMetricsScreen(
        onBack = {},
        onAddEntry = onAddEntry,
    )
}
