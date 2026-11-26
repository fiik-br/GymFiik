package com.gymfiik.app.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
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
import kotlinx.coroutines.delay
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import com.gymfiik.app.ui.theme.GymBackgroundBottom
import com.gymfiik.app.ui.theme.GymBackgroundTop
import com.gymfiik.app.ui.theme.LocalAccentColor
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlin.math.cos
import kotlin.math.sin

/**
 * Lava clock: the wax moves in 17–41s cycles, so ~12fps is visually
 * identical to 60fps — but records one tick instead of five every
 * second. Frames closer together than this are dropped (no state
 * write, no redraw, no bitmap re-render).
 */
private const val FRAME_INTERVAL_NS = 83_000_000L

/**
 * The whole lamp renders into an offscreen bitmap 1/SIZE_DIV of the
 * screen (linear) and is upscaled by the GPU. A screen frame then pays
 * one cheap blit instead of ten full-resolution gradient fills — the
 * difference between janky and smooth scrolling on a Moto E7. The
 * bilinear upscale also softens the wax slightly, matching the lamp.
 */
private const val SIZE_DIV = 4f

private const val TAU = 6.2831853f

/** Eased 0→1→0 ping-pong (smoothstep) — the wax buoyancy rise/sink. */
private fun easedPingPong(timeSec: Float, periodSec: Float, offsetSec: Float = 0f): Float {
    val p = (((timeSec + offsetSec) / periodSec) % 2f + 2f) % 2f
    val tri = if (p < 1f) p else 2f - p
    return tri * tri * (3f - 2f * tri)
}

/** One wax blob spec: size, shape and motion, resolved per tick. */
private class BlobSpec(
    val radiusFrac: Float,
    val squash: Float,
    val wobbleA: Float,
    val wobbleB: Float,
    val coreAlpha: Float,
    val phase: (t: Float) -> Float,
    val center: (w: Float, h: Float, t: Float) -> Offset,
)

/** All wax shapes of the lamp. */
private val lavaBlobs = listOf(
    // Bottom wax pool (the lamp's molten base).
    BlobSpec(
        radiusFrac = 0.78f, squash = 0.32f, wobbleA = 0.06f, wobbleB = 0.03f, coreAlpha = 0.13f,
        phase = { t -> TAU * t / 26f },
        center = { w, h, _ -> Offset(w * 0.5f, h * 1.04f) },
    ),
    // Large blob drifting up/down on the left.
    BlobSpec(
        radiusFrac = 0.34f, squash = 0.85f, wobbleA = 0.22f, wobbleB = 0.10f, coreAlpha = 0.20f,
        phase = { t -> 1.3f * TAU * t / 26f },
        center = { w, h, t ->
            Offset(
                w * (0.30f + 0.06f * sin(TAU * t / 26f)),
                h * (0.58f - 0.22f * easedPingPong(t, 21f)),
            )
        },
    ),
    // Medium blob rising on the right.
    BlobSpec(
        radiusFrac = 0.25f, squash = 0.90f, wobbleA = 0.25f, wobbleB = 0.12f, coreAlpha = 0.17f,
        phase = { t -> 1.1f * TAU * t / 34f + 2.1f },
        center = { w, h, t ->
            Offset(
                w * (0.74f + 0.05f * sin(TAU * t / 34f)),
                h * (0.52f - 0.26f * easedPingPong(t, 29f, 14f)),
            )
        },
    ),
    // Small bubble higher up.
    BlobSpec(
        radiusFrac = 0.14f, squash = 0.95f, wobbleA = 0.28f, wobbleB = 0.14f, coreAlpha = 0.15f,
        phase = { t -> 0.8f * TAU * t / 34f + 4.2f },
        center = { w, h, t ->
            Offset(
                w * (0.20f + 0.04f * sin(1.4f * TAU * t / 34f)),
                h * (0.30f - 0.12f * easedPingPong(t, 17f, 5f)),
            )
        },
    ),
    // Tiny bright bead near the top.
    BlobSpec(
        radiusFrac = 0.085f, squash = 1f, wobbleA = 0.20f, wobbleB = 0.18f, coreAlpha = 0.22f,
        phase = { t -> 0.9f * TAU * t / 26f + 1.2f },
        center = { w, h, t ->
            Offset(
                w * (0.84f + 0.03f * sin(1.6f * TAU * t / 26f)),
                h * (0.16f - 0.07f * easedPingPong(t, 29f, 21f)),
            )
        },
    ),
)

/** Full turn in radians helper for shader colors. */
private fun waxColor(alpha: Float, accentArgb: Int): Int =
    ((alpha * 255f).toInt() shl 24) or (accentArgb and 0xFFFFFF)

/**
 * Renders one wax blob into the low-res canvas: morphing polar path
 * (two-harmonic wobble) for the bright core, plain gradient circle for
 * the wide faint halo (its shape is invisible at that softness).
 */
private fun drawWaxBlob(
    canvas: Canvas,
    paint: Paint,
    path: Path,
    center: Offset,
    radius: Float,
    squash: Float,
    phase: Float,
    wobbleA: Float,
    wobbleB: Float,
    coreAlpha: Float,
    accentArgb: Int,
) {
    // Halo.
    val haloRadius = radius * 1.55f
    paint.shader = RadialGradient(
        center.x, center.y, haloRadius,
        intArrayOf(waxColor(coreAlpha * 0.35f, accentArgb), 0),
        floatArrayOf(0f, 1f),
        Shader.TileMode.CLAMP,
    )
    canvas.drawCircle(center.x, center.y, haloRadius, paint)

    // Core: wax silhouette.
    val samples = 44
    path.rewind()
    var firstX = 0f
    var firstY = 0f
    var prevX = 0f
    var prevY = 0f
    for (i in 0..samples) {
        val theta = (i.toFloat() / samples) * TAU
        val r = radius * (
            1f +
                wobbleA * sin(3f * theta + phase) +
                wobbleB * sin(5f * theta - phase * 1.7f)
            )
        val x = center.x + r * cos(theta)
        val y = center.y + r * sin(theta) * squash
        if (i == 0) {
            firstX = x; firstY = y
            path.moveTo(x, y)
            prevX = x; prevY = y
        } else {
            path.quadTo(prevX, prevY, (prevX + x) / 2f, (prevY + y) / 2f)
            prevX = x; prevY = y
        }
    }
    path.quadTo(prevX, prevY, firstX, firstY)
    path.close()

    val coreRadius = radius * 1.25f
    paint.shader = RadialGradient(
        center.x, center.y, coreRadius,
        intArrayOf(
            waxColor(coreAlpha, accentArgb),
            waxColor(coreAlpha * 0.55f, accentArgb),
            0,
        ),
        floatArrayOf(0f, 0.62f, 1f),
        Shader.TileMode.CLAMP,
    )
    canvas.drawPath(path, paint)
}

/**
 * Lava-lamp background: deep base gradient plus soft glowing wax blobs
 * tinted by the user-selected accent color. Blobs rise and sink slowly
 * and morph continuously (two-harmonic polar wobble), like wax in a
 * real lamp.
 *
 * Perf profile (measured on a Moto E7, the weakest target):
 * - one delay() clock at ~12fps (no 60fps choreographer wakeups); the
 *   lamp pauses completely when the app is backgrounded;
 * - the lamp renders into a 1/4-resolution offscreen bitmap reused
 *   across ticks (erase + repaint), so a screen frame costs one
 *   upscaled blit — scrolling stays smooth with the lamp on;
 * - Paint/Path/Canvas instances are created once and reused.
 */
@Composable
fun LavaBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val accent = LocalAccentColor.current
    val accentArgb = accent.toArgb()

    var clockNanos by remember { mutableLongStateOf(0L) }
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            // Plain delay loop (~12 wakeups/s) instead of a 60fps frame
            // callback. STARTED keeps it active only while visible.
            while (true) {
                delay(FRAME_INTERVAL_NS / 1_000_000)
                clockNanos = System.nanoTime()
            }
        }
    }

    val layer = remember { arrayOfNulls<Bitmap>(1) }
    val layerImage = remember { arrayOfNulls<androidx.compose.ui.graphics.ImageBitmap>(1) }
    val canvas = remember { Canvas() }
    val paint = remember { Paint().apply { isAntiAlias = true } }
    val waxPath = remember { Path() }
    val transparentBlack = Color.Transparent.toArgb()
    var lastRenderedNanos by remember { mutableLongStateOf(-1L) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(GymBackgroundTop, GymBackgroundBottom)))
            .drawBehind {
                val w = size.width
                val h = size.height
                val t = clockNanos / 1_000_000_000f

                // Low-res layer, (re)created only when the size changes.
                val bw = (w / SIZE_DIV).toInt().coerceAtLeast(8)
                val bh = (h / SIZE_DIV).toInt().coerceAtLeast(8)
                var bmp = layer[0]
                if (bmp == null || bmp.width != bw || bmp.height != bh) {
                    bmp?.recycle()
                    bmp = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888)
                    layer[0] = bmp
                    layerImage[0] = bmp.asImageBitmap()
                    canvas.setBitmap(bmp)
                }

                // Re-paint the wax only when the lamp clock or accent
                // actually moved — even if this node re-records for any
                // other reason, the render stays capped at ~12fps.
                if (clockNanos != lastRenderedNanos) {
                    lastRenderedNanos = clockNanos
                    bmp!!.eraseColor(transparentBlack)
                    val sx = bw / w
                    val sy = bh / h
                    lavaBlobs.forEach { spec ->
                        val center = spec.center(w, h, t)
                        drawWaxBlob(
                            canvas = canvas,
                            paint = paint,
                            path = waxPath,
                            center = Offset(center.x * sx, center.y * sy),
                            radius = spec.radiusFrac * w * sx,
                            squash = spec.squash,
                            phase = spec.phase(t),
                            wobbleA = spec.wobbleA,
                            wobbleB = spec.wobbleB,
                            coreAlpha = spec.coreAlpha,
                            accentArgb = accentArgb,
                        )
                    }
                }

                drawImage(
                    image = layerImage[0]!!,
                    dstOffset = IntOffset.Zero,
                    dstSize = IntSize(w.toInt(), h.toInt()),
                )
            },
        content = content,
    )
}
