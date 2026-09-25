package com.gymfiik.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import com.gymfiik.app.ui.theme.GymBackgroundBottom
import com.gymfiik.app.ui.theme.GymBackgroundTop

@Composable
fun GymFiikBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(GymBackgroundTop, GymBackgroundBottom),
                ),
            ),
        content = content,
    )
}
