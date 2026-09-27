package com.gymfiik.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.ui.graphics.Path
import com.gymfiik.app.ui.theme.GymBackgroundBottom
import com.gymfiik.app.ui.theme.GymBackgroundTop
import com.gymfiik.app.ui.theme.LocalAccentColor
import kotlin.math.cos
import kotlin.math.sin

/**
 * One lava "wax" blob: a closed polar path whose radius wobbles through
 * two harmonics, so the silhouette morphs organically like wax in a lamp
 * (not a moving circle). [squash] flattens the blob vertically — the
 * bottom pool uses it.
 */
private fun lavaBlobPath(
    center: Offset,
    radius: Float,
    squash: Float,
    phase: Float,
    wobbleA: Float,
    wobbleB: Float,
): Path {
    val samples = 64
    val points = Array(samples) { i ->
        val theta = (i.toFloat() / samples) * 2f * Math.PI.toFloat()
        val r = radius * (
            1f +
                wobbleA * sin(3f * theta + phase) +
                wobbleB * sin(5f * theta - phase * 1.7f)
            )
        Offset(center.x + r * cos(theta), center.y + r * sin(theta) * squash)
    }
    val path = Path()
    fun midPoint(a: Int, b: Int): Offset {
        val pa = points[a % samples]
        val pb = points[b % samples]
        return Offset((pa.x + pb.x) / 2f, (pa.y + pb.y) / 2f)
    }
    path.moveTo(midPoint(samples - 1, 0).x, midPoint(samples - 1, 0).y)
    for (i in 0 until samples) {
        val control = points[i]
        val next = midPoint(i, i + 1)
        path.quadraticBezierTo(control.x, control.y, next.x, next.y)
    }
    path.close()
    return path
}

/**
 * Lava-lamp background: a deep base gradient with soft glowing wax blobs
 * tinted by the user-selected accent color. Blobs rise and sink slowly
 * and their silhouettes morph continuously (two-harmonic polar wobble);
 * each one is drawn as a wide faint halo plus a brighter core, the way
 * wax glows inside the lamp. The motion is deliberately slow and
 * hypnotic — full cycles take 19–41 seconds.
 */
@Composable
fun LavaBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val accent = LocalAccentColor.current
    val transition = rememberInfiniteTransition(label = "lava")
    // Shape-morph cycles (linear; sin(2π·p) is continuous across restarts).
    val morphA by transition.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(26_000, easing = LinearEasing), RepeatMode.Restart),
        label = "morphA",
    )
    val morphB by transition.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(34_000, easing = LinearEasing), RepeatMode.Reverse),
        label = "morphB",
    )
    // Rise/sink drifts (eased ping-pong, like wax buoyancy).
    val driftA by transition.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(21_000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "driftA",
    )
    val driftB by transition.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(29_000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "driftB",
    )
    val driftC by transition.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(17_000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "driftC",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(GymBackgroundTop, GymBackgroundBottom)))
            .drawBehind {
                val w = size.width
                val h = size.height
                val twoPi = (2f * Math.PI).toFloat()

                /** Halo pass + core pass of one wax blob. */
                fun drawBlob(
                    center: Offset,
                    radius: Float,
                    squash: Float,
                    phase: Float,
                    wobbleA: Float,
                    wobbleB: Float,
                    coreAlpha: Float,
                ) {
                    // Wide faint halo.
                    drawPath(
                        lavaBlobPath(center, radius * 1.55f, squash, phase, wobbleA, wobbleB),
                        brush = Brush.radialGradient(
                            listOf(accent.copy(alpha = coreAlpha * 0.35f), Color.Transparent),
                            center = center,
                            radius = radius * 1.9f,
                        ),
                    )
                    // Brighter core, the wax itself.
                    drawPath(
                        lavaBlobPath(center, radius, squash, phase, wobbleA, wobbleB),
                        brush = Brush.radialGradient(
                            listOf(
                                accent.copy(alpha = coreAlpha),
                                accent.copy(alpha = coreAlpha * 0.55f),
                                Color.Transparent,
                            ),
                            center = center,
                            radius = radius * 1.25f,
                        ),
                    )
                }

                val a = twoPi * morphA
                val b = twoPi * morphB

                // Bottom wax pool (the lamp's molten base).
                drawBlob(
                    center = Offset(w * 0.5f, h * 1.04f),
                    radius = w * 0.78f,
                    squash = 0.32f,
                    phase = a,
                    wobbleA = 0.06f,
                    wobbleB = 0.03f,
                    coreAlpha = 0.13f,
                )
                // Large blob drifting up/down on the left.
                drawBlob(
                    center = Offset(w * (0.30f + 0.06f * sin(a)), h * (0.58f - 0.22f * driftA)),
                    radius = w * 0.34f,
                    squash = 0.85f,
                    phase = a * 1.3f,
                    wobbleA = 0.22f,
                    wobbleB = 0.10f,
                    coreAlpha = 0.20f,
                )
                // Medium blob rising on the right.
                drawBlob(
                    center = Offset(w * (0.74f + 0.05f * sin(b)), h * (0.52f - 0.26f * driftB)),
                    radius = w * 0.25f,
                    squash = 0.9f,
                    phase = b * 1.1f + 2.1f,
                    wobbleA = 0.25f,
                    wobbleB = 0.12f,
                    coreAlpha = 0.17f,
                )
                // Small bubble higher up.
                drawBlob(
                    center = Offset(w * (0.20f + 0.04f * sin(b * 1.4f)), h * (0.30f - 0.12f * driftC)),
                    radius = w * 0.14f,
                    squash = 0.95f,
                    phase = b * 0.8f + 4.2f,
                    wobbleA = 0.28f,
                    wobbleB = 0.14f,
                    coreAlpha = 0.15f,
                )
                // Tiny bright bead near the top.
                drawBlob(
                    center = Offset(w * (0.84f + 0.03f * sin(a * 1.6f)), h * (0.16f - 0.07f * driftB)),
                    radius = w * 0.085f,
                    squash = 1f,
                    phase = a * 0.9f + 1.2f,
                    wobbleA = 0.20f,
                    wobbleB = 0.18f,
                    coreAlpha = 0.22f,
                )
            },
        content = content,
    )
}
