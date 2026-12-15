package com.gymfiik.app.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.gymfiik.app.R
import com.gymfiik.app.domain.model.BodyMetricEntry
import com.gymfiik.app.ui.theme.LocalAccentColor
import com.gymfiik.app.ui.theme.LocalAppLocale

private data class Callout(
    val label: String,
    val valueCm: Double?,
    val previousCm: Double?,
    val anchor: Offset,
    val textTop: Offset,
    val alignLeft: Boolean,
)

/**
 * One side of the body silhouette, in "u" units (1u = 1% of the canvas
 * height), from the neck base clockwise down to the crotch center. Drawn
 * with [side] = +1 for the right half and -1 for the mirrored left half;
 * together they form the full figure.
 */
/** Proporções da silhueta: homens vs. mulheres. */
private data class BodyShape(
    val shoulder: Float,
    val waist: Float,
    val hip: Float,
    val leg: Float,
    val breast: Boolean,
)

private val MALE_SHAPE = BodyShape(shoulder = 1.10f, waist = 1.02f, hip = 0.98f, leg = 1.02f, breast = false)

private fun bodyHalfPath(cx: Float, u: Float, side: Float, s: BodyShape = MALE_SHAPE): Path = Path().apply {
    fun c(cp1X: Float, cp1Y: Float, cp2X: Float, cp2Y: Float, endX: Float, endY: Float) =
        cubicTo(
            cx + side * cp1X * u, cp1Y * u,
            cx + side * cp2X * u, cp2Y * u,
            cx + side * endX * u, endY * u,
        )

    moveTo(cx + side * 2.6f * u * s.shoulder, 15.2f * u)
    // Trapezius slope out to the shoulder.
    c(5.5f * s.shoulder, 15.8f, 10.5f * s.shoulder, 18.2f, 13.5f * s.shoulder, 21.5f)
    // Deltoid/upper arm outer edge down to the elbow.
    c(15.8f * s.shoulder, 24.0f, 17.2f * s.shoulder, 29.0f, 18.0f * s.shoulder, 33.5f)
    // Forearm (hand resting on the hip).
    c(18.6f, 37.5f, 15.5f * s.hip, 44.0f, 11.8f * s.hip, 46.8f)
    // Hand around to the inner wrist.
    c(11.2f, 48.6f, 10.2f, 48.2f, 9.6f, 47.6f)
    // Forearm inner edge back up to the inner elbow.
    c(10.8f, 43.0f, 12.4f, 40.0f, 12.8f, 36.2f)
    // Inner upper arm up to the armpit.
    c(13.2f * s.shoulder, 32.0f, 11.4f * s.shoulder, 27.5f, 8.8f * s.shoulder, 25.5f)
    // Torso side: chest bulge, taper to the waist, flare to the hip.
    c(10.6f * s.shoulder, 27.0f, 11.8f * s.waist, 31.5f, 11.6f * s.waist, 34.5f)
    c(11.2f * s.waist, 38.5f, 9.3f * s.waist, 40.5f, 8.3f * s.hip, 43.0f)
    c(7.4f * s.hip, 45.5f, 9.6f * s.hip, 47.8f, 10.8f * s.hip, 49.5f)
    // Outer thigh down to the knee.
    c(10.4f * s.hip * s.leg, 53.5f, 8.6f * s.leg, 60.5f, 6.8f * s.leg, 66.5f)
    // Calf belly in to the ankle.
    c(7.2f * s.leg, 69.5f, 6.9f * s.leg, 71.5f, 6.4f * s.leg, 73.5f)
    c(5.6f * s.leg, 78.5f, 4.0f * s.leg, 81.5f, 3.3f * s.leg, 84.5f)
    // Foot wedge (toe points slightly outward).
    c(4.6f, 86.8f, 5.8f, 87.6f, 6.9f, 88.8f)
    lineTo(cx + side * 2.6f * u, 89.5f * u)
    c(2.2f, 89.6f, 3.0f, 87.0f, 3.1f, 84.6f)
    // Inner calf/thigh up to the crotch center.
    c(3.3f, 78.0f, 3.2f, 72.0f, 3.0f, 66.5f)
    c(4.2f, 61.0f, 2.2f, 56.0f, 0.0f, 52.5f)
}



/**
 * Silhueta feminina própria (não só a masculina reescalada): ombros mais
 * estreitos, busto arredondado, cintura fina, quadril e curva do quadril
 * mais largos, pernas curvilíneas e braços mais finos.
 */
private fun femaleBodyHalfPath(cx: Float, u: Float, side: Float): Path = Path().apply {
    fun c(cp1X: Float, cp1Y: Float, cp2X: Float, cp2Y: Float, endX: Float, endY: Float) =
        cubicTo(
            cx + side * cp1X * u, cp1Y * u,
            cx + side * cp2X * u, cp2Y * u,
            cx + side * endX * u, endY * u,
        )

    moveTo(cx + side * 2.4f * u, 15.4f * u)
    // Trapezius slope to a softer, narrower shoulder.
    c(4.6f, 15.9f, 8.8f, 18.4f, 11.4f, 21.8f)
    // Slim upper arm out to the elbow.
    c(13.2f, 24.2f, 14.4f, 29.0f, 14.8f, 33.5f)
    // Forearm (hand resting on the hip).
    c(15.4f, 37.5f, 13.4f, 44.0f, 10.6f, 46.6f)
    // Hand around to the inner wrist.
    c(10.0f, 48.4f, 9.2f, 48.0f, 8.8f, 47.4f)
    // Inner arm back up.
    c(9.8f, 43.0f, 11.2f, 40.0f, 11.6f, 36.0f)
    // Inner upper arm to the armpit.
    c(11.8f, 32.0f, 10.4f, 27.5f, 8.4f, 25.5f)
    // Chest/bust outer edge down to under-bust.
    c(9.6f, 27.0f, 10.4f, 31.5f, 9.0f, 33.2f)
    c(8.6f, 34.8f, 7.2f, 36.0f, 7.0f, 38.0f)
    // Taper to a narrow waist.
    c(6.6f, 40.5f, 6.0f, 41.5f, 6.2f, 43.0f)
    // Flare to a wide hip + hip curve.
    c(6.6f, 45.5f, 8.4f, 47.0f, 9.8f, 49.5f)
    c(11.0f, 51.5f, 11.6f, 52.5f, 11.4f, 53.5f)
    // Curvier outer thigh down to the knee.
    c(11.2f, 56.5f, 9.4f, 61.5f, 7.4f, 66.5f)
    // Calf belly in to the ankle.
    c(7.8f, 69.5f, 7.4f, 71.5f, 6.9f, 73.5f)
    c(6.2f, 78.5f, 4.4f, 81.5f, 3.7f, 84.5f)
    // Foot wedge (toe points slightly outward).
    c(4.9f, 86.8f, 6.0f, 87.6f, 7.1f, 88.8f)
    lineTo(cx + side * 2.6f * u, 89.5f * u)
    c(2.4f, 89.6f, 3.2f, 87.0f, 3.3f, 84.6f)
    // Inner calf/thigh up to the crotch center.
    c(3.5f, 78.0f, 3.4f, 72.0f, 3.2f, 66.5f)
    c(4.4f, 61.0f, 2.4f, 56.0f, 0.0f, 52.5f)
}

/**
 * Original body figure drawn on Canvas — a realistic front-facing
 * silhouette (hands resting on the hips) with thin leader lines pointing
 * from each measured part to its current measurement. Only the seven
 * measured parts get callouts; weight and body fat live below the figure.
 */
@Composable
fun BodyMapFigure(
    entry: BodyMetricEntry?,
    modifier: Modifier = Modifier,
    sex: com.gymfiik.app.domain.model.Sex = com.gymfiik.app.domain.model.Sex.UNSPECIFIED,
    previous: BodyMetricEntry? = null,
    /** Anel de evolução (0..1), ex.: quantas das 7 partes já têm medida. */
    progress: Float? = null,
) {
    val accent = LocalAccentColor.current
    val isFemale = sex == com.gymfiik.app.domain.model.Sex.MULHER
    val figureContext = LocalContext.current
    val appLocale = LocalAppLocale.current
    val chestLabel = figureContext.getString(R.string.metrics_chest)
    val waistLabel = figureContext.getString(R.string.metrics_waist)
    val hipsLabel = figureContext.getString(R.string.metrics_hips)
    val leftArmLabel = figureContext.getString(R.string.metrics_left_arm)
    val rightArmLabel = figureContext.getString(R.string.metrics_right_arm)
    val leftThighLabel = figureContext.getString(R.string.metrics_left_thigh)
    val rightThighLabel = figureContext.getString(R.string.metrics_right_thigh)
    val summary = buildString {
        append(if (isFemale) figureContext.getString(R.string.body_figure_female) else figureContext.getString(R.string.body_figure_male))
        entry?.let { append(figureContext.getString(R.string.body_figure_today)) } ?: append(figureContext.getString(R.string.body_figure_no_measures))
        append(figureContext.getString(R.string.body_figure_parts))
        append(
            listOfNotNull(
                entry?.chestCm, entry?.waistCm, entry?.hipCm,
                entry?.leftArmCm, entry?.rightArmCm, entry?.leftThighCm, entry?.rightThighCm,
            ).count(),
        )
    }
    val fillColor = MaterialTheme.colorScheme.surface
    val outlineColor = MaterialTheme.colorScheme.onSurfaceVariant
    val strokeColor = MaterialTheme.colorScheme.outlineVariant
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(340.dp)
            .clearAndSetSemantics {
                contentDescription = summary
            },
    ) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val u = h / 100f // 1% of canvas height keeps proportions stable

        val outline = outlineColor
        val outlineStroke = Stroke(width = u * 1.05f)

        // --------------------------------------------------------------
        // Head: egg-shaped oval with a tapered jaw/chin.
        // --------------------------------------------------------------
        val head = Path().apply {
            moveTo(cx - 5.2f * u, 9f * u)
            cubicTo(
                cx - 5.2f * u, 4.8f * u,
                cx + 5.2f * u, 4.8f * u,
                cx + 5.2f * u, 9f * u,
            )
            cubicTo(
                cx + 5.2f * u, 12.2f * u,
                cx + 2.6f * u, 13.4f * u,
                cx, 14.8f * u,
            )
            cubicTo(
                cx - 2.6f * u, 13.4f * u,
                cx - 5.2f * u, 12.2f * u,
                cx - 5.2f * u, 9f * u,
            )
            close()
        }
        drawPath(head, color = fillColor)
        drawPath(head, color = outline, style = outlineStroke)

        // --------------------------------------------------------------
        // Body: one half silhouette drawn twice (right + mirrored left).
        // --------------------------------------------------------------
        val rightHalf = if (isFemale) femaleBodyHalfPath(cx, u, 1f) else bodyHalfPath(cx, u, 1f, MALE_SHAPE)
        val leftHalf = if (isFemale) femaleBodyHalfPath(cx, u, -1f) else bodyHalfPath(cx, u, -1f, MALE_SHAPE)
        // Preenchimento sutil + contorno limpo + halo de destaque.
        drawPath(rightHalf, color = fillColor.copy(alpha = 0.98f))
        drawPath(leftHalf, color = fillColor.copy(alpha = 0.98f))
        drawPath(rightHalf, color = accent.copy(alpha = 0.05f))
        drawPath(leftHalf, color = accent.copy(alpha = 0.05f))
        drawPath(rightHalf, color = outline, style = outlineStroke)
        drawPath(leftHalf, color = outline, style = outlineStroke)

        // --------------------------------------------------------------
        // Interior details (thin, subtle).
        // --------------------------------------------------------------
        val detail = outlineColor.copy(alpha = 0.45f)
        val detailStroke = Stroke(width = u * 0.6f, cap = StrokeCap.Round)
        if (isFemale) {
            // Busto arredondado: dois lobos + sombra + sterno sutil + halo.
            drawBust(cx, u, outline, detail, accent)
        } else {
            // Pec underline with a sternum dip.
            val pecs = Path().apply {
                moveTo(cx - 9.2f * u, 31.5f * u)
                cubicTo(cx - 4.5f * u, 33.6f * u, cx - 1.4f * u, 33.9f * u, cx, 33.2f * u)
                cubicTo(cx + 1.4f * u, 33.9f * u, cx + 4.5f * u, 33.6f * u, cx + 9.2f * u, 31.5f * u)
            }
            drawPath(pecs, color = detail, style = detailStroke)
        }
        // Navel.
        drawCircle(color = detail, radius = u * 0.55f, center = Offset(cx, 41.5f * u))
        // Knee hints.
        listOf(-1f, 1f).forEach { side ->
            drawLine(
                color = detail,
                start = Offset(cx + side * 4.2f * u, 66.6f * u),
                end = Offset(cx + side * 5.8f * u, 67.8f * u),
                strokeWidth = u * 0.6f,
                cap = StrokeCap.Round,
            )
        }

        // --------------------------------------------------------------
        // Callouts (leader line + two-line label).
        // --------------------------------------------------------------
        val labelMargin = 4f * u
        val leftTextX = cx - 30f * u
        val rightTextX = cx + 20f * u

        val prev = previous
        val callouts = listOf(
            Callout(chestLabel, entry?.chestCm, prev?.chestCm, Offset(cx + 6.5f * u, 29.5f * u), Offset(rightTextX, 10f * u), alignLeft = true),
            Callout(rightArmLabel, entry?.rightArmCm, prev?.rightArmCm, Offset(cx + 16.6f * u, 28.5f * u), Offset(rightTextX, 26f * u), alignLeft = true),
            Callout(hipsLabel, entry?.hipCm, prev?.hipCm, Offset(cx + 11.2f * u, 52f * u), Offset(rightTextX, 50f * u), alignLeft = true),
            Callout(rightThighLabel, entry?.rightThighCm, prev?.rightThighCm, Offset(cx + 6.8f * u, 60f * u), Offset(rightTextX, 66f * u), alignLeft = true),
            Callout(leftArmLabel, entry?.leftArmCm, prev?.leftArmCm, Offset(cx - 16.6f * u, 28.5f * u), Offset(leftTextX, 26f * u), alignLeft = false),
            Callout(waistLabel, entry?.waistCm, prev?.waistCm, Offset(cx - 8.5f * u, 45f * u), Offset(leftTextX, 40f * u), alignLeft = false),
            Callout(leftThighLabel, entry?.leftThighCm, prev?.leftThighCm, Offset(cx - 6.8f * u, 60f * u), Offset(leftTextX, 66f * u), alignLeft = false),
        )

        val namePaint = Paint().apply {
            color = accent.toArgb()
            textSize = 3.4f * u
            isAntiAlias = true
        }
        val valuePaint = Paint().apply {
            color = onSurfaceColor.toArgb()
            textSize = 4.1f * u
            isAntiAlias = true
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        callouts.forEach { callout ->
            val labelTop = callout.textTop
            val measured = callout.valueCm != null
            val valueText = callout.valueCm?.let { current ->
                val base = "${formatDecimalValue(current, appLocale)} cm"
                callout.previousCm?.let { before ->
                    val delta = current - before
                    when {
                        kotlin.math.abs(delta) < 0.05 -> base
                        delta > 0 -> "$base ↑ +${formatDecimalValue(delta, appLocale)}"
                        else -> "$base ↓ ${formatDecimalValue(delta, appLocale)}"
                    }
                } ?: base
            } ?: "—"
            val labelLineY = labelTop.y + 3.6f * u

            val lineStartX = if (callout.alignLeft) {
                callout.textTop.x - labelMargin
            } else {
                callout.textTop.x + labelMargin
            }

            drawLine(
                color = strokeColor,
                start = Offset(lineStartX, labelLineY),
                end = callout.anchor,
                strokeWidth = 1.2f * u,
                cap = StrokeCap.Round,
            )
            // Partes já medidas: halo + ponto maior; sem medida: ponto discreto.
            if (measured) {
                drawCircle(color = accent.copy(alpha = 0.20f), radius = 2.4f * u, center = callout.anchor)
                drawCircle(color = accent, radius = 1.25f * u, center = callout.anchor)
            } else {
                drawCircle(color = outlineColor.copy(alpha = 0.5f), radius = 0.9f * u, center = callout.anchor)
            }

            val native = drawContext.canvas.nativeCanvas
            if (callout.alignLeft) {
                native.drawText(callout.label, callout.textTop.x, labelTop.y, namePaint)
                native.drawText(valueText, callout.textTop.x, labelTop.y + 4.4f * u, valuePaint)
            } else {
                val nameWidth = namePaint.measureText(callout.label)
                val valueWidth = valuePaint.measureText(valueText)
                val blockWidth = maxOf(nameWidth, valueWidth)
                val textX = callout.textTop.x - blockWidth
                native.drawText(callout.label, textX, labelTop.y, namePaint)
                native.drawText(valueText, textX, labelTop.y + 4.4f * u, valuePaint)
            }
        }
        // Anel de evolução (quantas das 7 partes já têm medida).
        progress?.let { p ->
            val ringRadius = u * 3.2f
            val center = Offset(cx, 96.5f * u)
            drawCircle(color = strokeColor, radius = ringRadius, center = center, style = Stroke(width = u * 0.8f))
            drawArc(
                color = accent,
                startAngle = -90f,
                sweepAngle = 360f * p.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = Offset(center.x - ringRadius, center.y - ringRadius),
                size = androidx.compose.ui.geometry.Size(ringRadius * 2f, ringRadius * 2f),
                style = Stroke(width = u * 0.8f, cap = StrokeCap.Round),
            )
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawBust(
    cx: Float,
    u: Float,
    outline: Color,
    detail: Color,
    accent: Color,
) {
    val bustStroke = Stroke(width = u * 0.55f, cap = StrokeCap.Round)
    // Dois lobos suaves + sombra interna + sterno + halo.
    val left = Path().apply {
        moveTo(cx - 9.4f * u, 30.4f * u)
        cubicTo(cx - 9.0f * u, 36.0f * u, cx - 5.0f * u, 37.2f * u, cx - 1.0f * u, 33.4f * u)
    }
    val right = Path().apply {
        moveTo(cx + 9.4f * u, 30.4f * u)
        cubicTo(cx + 9.0f * u, 36.0f * u, cx + 5.0f * u, 37.2f * u, cx + 1.0f * u, 33.4f * u)
    }
    val lower = Path().apply {
        moveTo(cx - 8.4f * u, 33.0f * u)
        cubicTo(cx - 4.0f * u, 37.6f * u, cx + 4.0f * u, 37.6f * u, cx + 8.4f * u, 33.0f * u)
    }
    drawPath(left, color = accent.copy(alpha = 0.06f))
    drawPath(right, color = accent.copy(alpha = 0.06f))
    drawPath(left, color = outline.copy(alpha = 0.75f), style = bustStroke)
    drawPath(right, color = outline.copy(alpha = 0.75f), style = bustStroke)
    drawPath(lower, color = detail, style = bustStroke)
    drawLine(
        color = detail,
        start = Offset(cx, 28.6f * u),
        end = Offset(cx, 33.8f * u),
        strokeWidth = u * 0.5f,
        cap = StrokeCap.Round,
    )
}
