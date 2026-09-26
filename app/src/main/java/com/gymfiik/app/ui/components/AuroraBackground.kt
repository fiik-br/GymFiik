package com.gymfiik.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.gymfiik.app.ui.theme.GymBackgroundBottom
import com.gymfiik.app.ui.theme.GymBackgroundTop
import com.gymfiik.app.ui.theme.LocalAccentColor

/**
 * Animated aurora background: deep blue base gradient with three soft
 * radial "blobs" tinted by the user-selected accent color, drifting slowly
 * in a loop. Replaces the flat dark background on the app's root surface
 * — content panels keep their own glass surfaces above it.
 */
@Composable
fun AuroraBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val accent = LocalAccentColor.current
    val transition = rememberInfiniteTransition(label = "aurora")
    val drift1 by transition.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(9_000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "auroraDrift1",
    )
    val drift2 by transition.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(13_000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "auroraDrift2",
    )
    val drift3 by transition.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(17_000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "auroraDrift3",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(GymBackgroundTop, GymBackgroundBottom)))
            .drawBehind {
                val w = size.width
                val h = size.height
                // Top blob drifting right-down.
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(accent.copy(alpha = 0.16f), Color.Transparent),
                        center = Offset(w * (0.15f + 0.35f * drift1), h * (0.08f + 0.10f * drift2)),
                        radius = w * 0.85f,
                    ),
                )
                // Bottom blob drifting left-up.
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(accent.copy(alpha = 0.12f), Color.Transparent),
                        center = Offset(w * (1.05f - 0.35f * drift2), h * (0.95f - 0.12f * drift1)),
                        radius = w * 0.95f,
                    ),
                )
                // Wide mid blob breathing across the middle.
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(accent.copy(alpha = 0.07f), Color.Transparent),
                        center = Offset(w * (0.30f + 0.40f * drift3), h * (0.55f + 0.08f * drift1)),
                        radius = w * 1.1f,
                    ),
                )
            },
        content = content,
    )
}
