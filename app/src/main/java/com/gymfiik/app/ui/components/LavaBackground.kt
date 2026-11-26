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
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.gymfiik.app.ui.theme.GymBackgroundBottom
import com.gymfiik.app.ui.theme.GymBackgroundTop
import com.gymfiik.app.ui.theme.LocalAccentColor
import kotlin.math.cos
import kotlin.math.sin

private const val SIZE_DIV = 4f
private const val TAU = 6.2831853f

private fun easedPingPong(timeSec: Float, periodSec: Float, offsetSec: Float = 0f): Float {
    val p = (((timeSec + offsetSec) / periodSec) % 2f + 2f) % 2f
    val tri = if (p < 1f) p else 2f - p
    return tri * tri * (3f - 2f * tri)
}

private class BlobSpec(
    val radiusFrac: Float,
    val squash: Float,
    val wobbleA: Float,
    val wobbleB: Float,
    val coreAlpha: Float,
    val phase: (t: Float) -> Float,
    val center: (w: Float, h: Float, t: Float) -> Offset,
)

private val lavaBlobs = listOf(
    BlobSpec(
        radiusFrac = 0.78f, squash = 0.32f, wobbleA = 0.06f, wobbleB = 0.03f, coreAlpha = 0.13f,
        phase = { t -> TAU * t / 26f },
        center = { w, h, _ -> Offset(w * 0.5f, h * 1.04f) },
    ),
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

private fun waxColor(alpha: Float, accentArgb: Int): Int =
    ((alpha * 255f).toInt() shl 24) or (accentArgb and 0xFFFFFF)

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
    val haloRadius = radius * 1.55f
    paint.shader = RadialGradient(
        center.x, center.y, haloRadius,
        intArrayOf(waxColor(coreAlpha * 0.35f, accentArgb), 0),
        floatArrayOf(0f, 1f),
        Shader.TileMode.CLAMP,
    )
    canvas.drawCircle(center.x, center.y, haloRadius, paint)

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
            firstX = x
            firstY = y
            path.moveTo(x, y)
            prevX = x
            prevY = y
        } else {
            path.quadTo(prevX, prevY, (prevX + x) / 2f, (prevY + y) / 2f)
            prevX = x
            prevY = y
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
 * Static lava texture. The wax is rendered into a low-resolution bitmap only
 * when the size or accent changes; regular draws just upscale that bitmap.
 * There is no animation clock or per-frame state write.
 */
@Composable
fun LavaBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val accentArgb = LocalAccentColor.current.toArgb()
    val layer = remember { arrayOfNulls<Bitmap>(1) }
    val layerImage = remember { arrayOfNulls<androidx.compose.ui.graphics.ImageBitmap>(1) }
    val lastAccentArgb = remember { intArrayOf(Int.MIN_VALUE) }
    val canvas = remember { Canvas() }
    val paint = remember { Paint().apply { isAntiAlias = true } }
    val waxPath = remember { Path() }
    val transparentBlack = Color.Transparent.toArgb()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(GymBackgroundTop, GymBackgroundBottom)))
            .drawBehind {
                val w = size.width
                val h = size.height
                val bw = (w / SIZE_DIV).toInt().coerceAtLeast(8)
                val bh = (h / SIZE_DIV).toInt().coerceAtLeast(8)
                var bmp = layer[0]
                val sizeChanged = bmp == null || bmp.width != bw || bmp.height != bh
                if (sizeChanged) {
                    bmp?.recycle()
                    bmp = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888)
                    layer[0] = bmp
                    layerImage[0] = bmp.asImageBitmap()
                    canvas.setBitmap(bmp)
                }

                if (sizeChanged || lastAccentArgb[0] != accentArgb) {
                    lastAccentArgb[0] = accentArgb
                    val currentBitmap = requireNotNull(bmp)
                    currentBitmap.eraseColor(transparentBlack)
                    val sx = bw / w
                    val sy = bh / h
                    lavaBlobs.forEach { spec ->
                        val center = spec.center(w, h, 0f)
                        drawWaxBlob(
                            canvas = canvas,
                            paint = paint,
                            path = waxPath,
                            center = Offset(center.x * sx, center.y * sy),
                            radius = spec.radiusFrac * w * sx,
                            squash = spec.squash,
                            phase = spec.phase(0f),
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
