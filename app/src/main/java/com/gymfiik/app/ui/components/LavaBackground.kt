package com.gymfiik.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.lifecycle.Lifecycle
import com.gymfiik.app.ui.theme.GymBackgroundBottom
import com.gymfiik.app.ui.theme.GymBackgroundTop
import com.gymfiik.app.ui.theme.LocalAccentColor
import kotlin.math.cos
import kotlin.math.sin

/**
 * Frame pacing of the lava animation. The lamp moves in 17–41s cycles,
 * so 30fps is visually identical to 60fps — but halves the per-second
 * cost of rebuilding the wax paths and repainting the layer. Frames
 * closer together than [FRAME_INTERVAL_NS] are dropped (state is not
 * written, so nothing redraws).
 */
private const val FRAME_INTERVAL_NS = 33_000_000L // ~30fps

/** Full turn in radians, used for every sinusoidal phase. */
private const val TAU = 6.2831853f

/**
 * Eased 0→1→0 ping-pong (smoothstep), the buoyancy-like rise/sink of
 * wax. [periodSec] is the full up+down cycle; [offsetSec] desyncs blobs.
 */
private fun easedPingPong(timeSec: Float, periodSec: Float, offsetSec: Float = 0f): Float {
    val p = (((timeSec + offsetSec) / periodSec) % 2f + 2f) % 2f
    val tri = if (p < 1f) p else 2f - p
    return tri * tri * (3f - 2f * tri)
}

/**
 * One lava "wax" blob silhouette: closed polar path whose radius
 * wobbles through two harmonics, so the contour morphs organically
 * (not a moving circle). [squash] flattens it vertically — the bottom
 * pool uses it.
 */
private fun lavaBlobPath(
    center: Offset,
    radius: Float,
    squash: Float,
    phase: Float,
    wobbleA: Float,
    wobbleB: Float,
    path: Path,
): Path {
    val samples = 44
    var firstX = 0f
    var firstY = 0f
    var prevX = 0f
    var prevY = 0f
    path.rewind()
    for (i in 0..samples) {
        val theta = (i.toFloat() / samples) * 2f * Math.PI.toFloat()
        val r = radius * (
            1f +
                wobbleA * sin(3f * theta + phase) +
                wobbleB * sin(5f * theta - phase * 1.7f)
            )
        val x = center.x + r * cos(theta)
        val y = center.y + r * sin(theta) * squash
        if (i == 0) {
            firstX = x; firstY = y
            // Start at the first point; smoothing below rides midpoints.
            path.moveTo(x, y)
            prevX = x; prevY = y
        } else {
            // Quadratic through the midpoint gives a smooth contour with
            // far fewer segments than a dense polyline.
            path.quadraticBezierTo(prevX, prevY, (prevX + x) / 2f, (prevY + y) / 2f)
            prevX = x; prevY = y
        }
    }
    path.quadraticBezierTo(prevX, prevY, firstX, firstY)
    path.close()
    return path
}

/**
 * Lava-lamp background: a deep base gradient with soft glowing wax blobs
 * tinted by the user-selected accent color. Blobs rise and sink slowly
 * and their silhouettes morph continuously (two-harmonic polar wobble).
 *
 * Cost profile (deliberately frugal — the app felt heavy on device):
 * - one frame clock at ~30fps instead of five 60fps animations;
 * - the wide faint halo of each blob is a plain gradient circle (the
 *   organic shape is invisible at that softness), so only the 5 brighter
 *   cores need paths;
 * - paths are built into a single reused [Path] instance — zero
 *   per-frame path allocation;
 * - the clock is driven by `withFrameNanos` inside a [LaunchedEffect],
 *   so the lamp pauses automatically when the app is backgrounded.
 */
@Composable
fun LavaBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val accent = LocalAccentColor.current

    // Single animation clock, throttled to ~30fps (skipped frames write
    // no state, so nothing redraws on them).
    var clockNanos by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        var lastUpdate = 0L
        while (true) {
            withFrameNanos { now ->
                if (now - lastUpdate >= FRAME_INTERVAL_NS) {
                    lastUpdate = now
                    clockNanos = now
                }
            }
        }
    }

    val scratchPath = remember { Path() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(GymBackgroundTop, GymBackgroundBottom)))
            .drawBehind {
                val w = size.width
                val h = size.height
                val t = clockNanos / 1_000_000_000f

                /** Halo (plain gradient circle) + wax core (morphing path). */
                fun drawBlob(
                    center: Offset,
                    radius: Float,
                    squash: Float,
                    phase: Float,
                    wobbleA: Float,
                    wobbleB: Float,
                    coreAlpha: Float,
                ) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(accent.copy(alpha = coreAlpha * 0.35f), Color.Transparent),
                            center = center,
                            radius = radius * 1.55f,
                        ),
                        radius = radius * 1.55f,
                        center = center,
                    )
                    drawPath(
                        lavaBlobPath(center, radius, squash, phase, wobbleA, wobbleB, scratchPath),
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

                // Bottom wax pool (the lamp's molten base).
                drawBlob(
                    center = Offset(w * 0.5f, h * 1.04f),
                    radius = w * 0.78f,
                    squash = 0.32f,
                    phase = t * TAU / 26f,
                    wobbleA = 0.06f,
                    wobbleB = 0.03f,
                    coreAlpha = 0.13f,
                )
                // Large blob drifting up/down on the left.
                drawBlob(
                    center = Offset(
                        w * (0.30f + 0.06f * sin(TAU * t / 26f)),
                        h * (0.58f - 0.22f * easedPingPong(t, 21f)),
                    ),
                    radius = w * 0.34f,
                    squash = 0.85f,
                    phase = 1.3f * TAU * t / 26f,
                    wobbleA = 0.22f,
                    wobbleB = 0.10f,
                    coreAlpha = 0.20f,
                )
                // Medium blob rising on the right.
                drawBlob(
                    center = Offset(
                        w * (0.74f + 0.05f * sin(TAU * t / 34f)),
                        h * (0.52f - 0.26f * easedPingPong(t, 29f, 14f)),
                    ),
                    radius = w * 0.25f,
                    squash = 0.9f,
                    phase = 1.1f * TAU * t / 34f + 2.1f,
                    wobbleA = 0.25f,
                    wobbleB = 0.12f,
                    coreAlpha = 0.17f,
                )
                // Small bubble higher up.
                drawBlob(
                    center = Offset(
                        w * (0.20f + 0.04f * sin(1.4f * TAU * t / 34f)),
                        h * (0.30f - 0.12f * easedPingPong(t, 17f, 5f)),
                    ),
                    radius = w * 0.14f,
                    squash = 0.95f,
                    phase = 0.8f * TAU * t / 34f + 4.2f,
                    wobbleA = 0.28f,
                    wobbleB = 0.14f,
                    coreAlpha = 0.15f,
                )
                // Tiny bright bead near the top.
                drawBlob(
                    center = Offset(
                        w * (0.84f + 0.03f * sin(1.6f * TAU * t / 26f)),
                        h * (0.16f - 0.07f * easedPingPong(t, 29f, 21f)),
                    ),
                    radius = w * 0.085f,
                    squash = 1f,
                    phase = 0.9f * TAU * t / 26f + 1.2f,
                    wobbleA = 0.20f,
                    wobbleB = 0.18f,
                    coreAlpha = 0.22f,
                )
            },
        content = content,
    )
}
