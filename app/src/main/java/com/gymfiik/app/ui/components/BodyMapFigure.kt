package com.gymfiik.app.ui.components

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.dp
import com.gymfiik.app.domain.model.BodyMetricEntry
import com.gymfiik.app.ui.theme.GymOnSurface
import com.gymfiik.app.ui.theme.GymOnSurfaceMuted
import com.gymfiik.app.ui.theme.LocalAccentColor
import androidx.compose.ui.graphics.toArgb
import com.gymfiik.app.ui.theme.GymSurface
import com.gymfiik.app.ui.theme.GymSurfaceStroke

private data class Callout(
    val label: String,
    val valueCm: Double?,
    val anchor: Offset,
    val textTop: Offset,
    val alignLeft: Boolean,
)

/**
 * Original body figure drawn on Canvas, with thin leader lines from each
 * measured part to its current measurement — the Métricas hero. Only the
 * seven measured parts get callouts; weight and body fat live below it.
 */
@Composable
fun BodyMapFigure(
    entry: BodyMetricEntry?,
    modifier: Modifier = Modifier,
) {
    val accent = LocalAccentColor.current
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(340.dp),
    ) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val u = h / 100f // unit: 1% of canvas height keeps proportions stable

        // --------------------------------------------------------------
        // Figure
        // --------------------------------------------------------------
        val figureStroke = Stroke(width = u * 1.1f, cap = StrokeCap.Round)

        val headRadius = 7f * u
        val headCenter = Offset(cx, 11f * u)
        drawCircle(color = GymSurface, radius = headRadius, center = headCenter)
        drawCircle(color = GymOnSurfaceMuted, radius = headRadius, center = headCenter, style = figureStroke)

        // Torso: rounded rectangle from neck to hips.
        val torsoHalfW = 10f * u
        val torsoTop = 20f * u
        val torsoBottom = 52f * u
        val torsoRect = RoundRect(
            rect = Rect(cx - torsoHalfW, torsoTop, cx + torsoHalfW, torsoBottom),
            cornerRadius = CornerRadius(4f * u, 4f * u),
        )
        drawPath(Path().apply { addRoundRect(torsoRect) }, color = GymSurface)
        drawPath(Path().apply { addRoundRect(torsoRect) }, color = GymOnSurfaceMuted, style = figureStroke)

        // Arms: shoulders → hands, slightly open.
        val shoulderY = 24f * u
        val handY = 44f * u
        val leftShoulder = Offset(cx - torsoHalfW * 0.85f, shoulderY)
        val rightShoulder = Offset(cx + torsoHalfW * 0.85f, shoulderY)
        val leftHand = Offset(cx - 19f * u, handY)
        val rightHand = Offset(cx + 19f * u, handY)
        drawLine(GymOnSurfaceMuted, leftShoulder, leftHand, strokeWidth = 4.8f * u, cap = StrokeCap.Round)
        drawLine(GymOnSurfaceMuted, rightShoulder, rightHand, strokeWidth = 4.8f * u, cap = StrokeCap.Round)

        // Legs: hips → feet.
        val hipY = torsoBottom
        val footY = 84f * u
        val leftHip = Offset(cx - 4.5f * u, hipY)
        val rightHip = Offset(cx + 4.5f * u, hipY)
        val leftFoot = Offset(cx - 6.5f * u, footY)
        val rightFoot = Offset(cx + 6.5f * u, footY)
        drawLine(GymOnSurfaceMuted, leftHip, leftFoot, strokeWidth = 5.2f * u, cap = StrokeCap.Round)
        drawLine(GymOnSurfaceMuted, rightHip, rightFoot, strokeWidth = 5.2f * u, cap = StrokeCap.Round)

        // --------------------------------------------------------------
        // Callouts (leader line + two-line label). Reference layout:
        // labels on both sides, lines coming in to each measured part.
        // --------------------------------------------------------------
        val labelMargin = 4f * u
        val leftTextX = cx - 34f * u
        val rightTextX = cx + 20f * u

        val callouts = listOf(
            Callout("Peito", entry?.chestCm, Offset(cx + torsoHalfW, 32f * u), Offset(rightTextX, 10f * u), alignLeft = true),
            Callout("Braço D", entry?.rightArmCm, Offset(cx + 14.5f * u, 33f * u), Offset(rightTextX, 24f * u), alignLeft = true),
            Callout("Quadril", entry?.hipCm, Offset(cx + torsoHalfW * 0.9f, 54f * u), Offset(rightTextX, 50f * u), alignLeft = true),
            Callout("Coxa D", entry?.rightThighCm, Offset(cx + 5.2f * u, 64f * u), Offset(rightTextX, 74f * u), alignLeft = true),
            Callout("Braço E", entry?.leftArmCm, Offset(cx - 14.5f * u, 33f * u), Offset(leftTextX, 24f * u), alignLeft = false),
            Callout("Cintura", entry?.waistCm, Offset(cx - torsoHalfW, 47f * u), Offset(leftTextX, 46f * u), alignLeft = false),
            Callout("Coxa E", entry?.leftThighCm, Offset(cx - 5.2f * u, 64f * u), Offset(leftTextX, 74f * u), alignLeft = false),
        )

        val namePaint = Paint().apply {
            color = android.graphics.Color.argb(255, 150, 168, 188) // GymOnSurfaceMuted
            textSize = 3.4f * u
            isAntiAlias = true
        }
        val valuePaint = Paint().apply {
            color = android.graphics.Color.argb(255, 239, 246, 255) // GymOnSurface
            textSize = 4.1f * u
            isAntiAlias = true
            typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
        }
        val accentPaint = Paint(namePaint).apply {
            color = accent.toArgb()
        }

        callouts.forEach { callout ->
            val labelTop = callout.textTop
            val valueText = callout.valueCm?.let { "${formatDecimalValue(it)} cm" } ?: "—"
            val labelLineY = labelTop.y + 3.6f * u

            // Text anchor: left-side labels end at textX; right-side start at textX.
            val labelEndOrStart = callout.textTop.x
            val lineStartX = if (callout.alignLeft) {
                labelEndOrStart - labelMargin
            } else {
                labelEndOrStart + labelMargin
            }

            drawLine(
                color = GymSurfaceStroke,
                start = Offset(lineStartX, labelLineY),
                end = callout.anchor,
                strokeWidth = 1.2f * u,
                cap = StrokeCap.Round,
            )
            drawCircle(color = accent, radius = 0.9f * u, center = callout.anchor)

            val native = drawContext.canvas.nativeCanvas
            if (callout.alignLeft) {
                native.drawText(callout.label, callout.textTop.x, labelTop.y, accentPaint)
                native.drawText(valueText, callout.textTop.x, labelTop.y + 4.4f * u, valuePaint)
            } else {
                val nameWidth = namePaint.measureText(callout.label)
                val valueWidth = valuePaint.measureText(valueText)
                val blockWidth = maxOf(nameWidth, callout.valueCm?.let { valueWidth } ?: nameWidth)
                val textX = callout.textTop.x - blockWidth
                native.drawText(callout.label, textX + (blockWidth - nameWidth), labelTop.y, accentPaint)
                native.drawText(valueText, textX + (blockWidth - valueWidth), labelTop.y + 4.4f * u, valuePaint)
            }
        }
    }
}
