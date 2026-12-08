package com.gymfiik.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.gymfiik.app.domain.model.ExerciseProgressPoint
import com.gymfiik.app.ui.theme.LocalAccentColor
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Scale for a progression line: min/max of the values with 5% padding
 * so the curve never touches the frame (a flat series becomes a
 * straight middle line instead of dividing by zero).
 */
internal fun trendScale(values: List<Double>): Pair<Double, Double> {
    if (values.isEmpty()) return 0.0 to 1.0
    val minValue = values.min()
    val maxValue = values.max()
    if (maxValue <= minValue) return (minValue - 1.0) to (maxValue + 1.0)
    val padding = (maxValue - minValue) * 0.05
    return (minValue - padding) to (maxValue + padding)
}

/**
 * Minimal progression line for one exercise: heaviest set per workout,
 * oldest to newest (accent line + dots + first/last date labels).
 * Same visual language as [VolumeBarChart], squared and quiet.
 */
@Composable
fun ExerciseTrendChart(
    points: List<ExerciseProgressPoint>,
    dateLabel: (Long) -> String,
    modifier: Modifier = Modifier,
) {
    if (points.size < 2) return
    val accent = LocalAccentColor.current
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(132.dp),
    ) {
        val labelArea = 16.dp.toPx()
        val chartHeight = size.height - labelArea
        val values = points.map { it.bestWeightKg }
        val (minValue, maxValue) = trendScale(values)
        val span = (maxValue - minValue).takeIf { it > 0 } ?: 1.0

        val coords = points.mapIndexed { index, point ->
            val x = if (points.size == 1) size.width / 2f
            else size.width * index / (points.size - 1).toFloat()
            val y = chartHeight -
                ((point.bestWeightKg - minValue) / span * chartHeight).toFloat()
            Offset(x, y)
        }

        // Baseline.
        drawLine(
            color = gridColor,
            start = Offset(0f, chartHeight),
            end = Offset(size.width, chartHeight),
            strokeWidth = 1.dp.toPx(),
        )

        // Curve.
        val path = Path().apply {
            moveTo(coords.first().x, coords.first().y)
            coords.drop(1).forEach { point -> lineTo(point.x, point.y) }
        }
        drawPath(path, color = accent, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))

        // Dots.
        coords.forEach { point ->
            drawCircle(color = accent, radius = 2.5.dp.toPx(), center = point)
        }

        // First/last date labels + last value.
        val labelPaint = android.graphics.Paint().apply {
            color = android.graphics.Color.argb(255, 150, 168, 188)
            textSize = 10.dp.toPx()
            isAntiAlias = true
        }
        val valuePaint = android.graphics.Paint().apply {
            color = accent.toArgb()
            textSize = 11.dp.toPx()
            isAntiAlias = true
            typeface = android.graphics.Typeface.create(
                android.graphics.Typeface.DEFAULT,
                android.graphics.Typeface.BOLD,
            )
        }
        val native = drawContext.canvas.nativeCanvas
        native.drawText(dateLabel(points.first().startedAt), 0f, size.height, labelPaint)
        val lastLabel = dateLabel(points.last().startedAt)
        labelPaint.textAlign = android.graphics.Paint.Align.RIGHT
        native.drawText(lastLabel, size.width, size.height, labelPaint)
        val valueText = "${formatDecimalValue(values.last().roundToInt().toDouble())} kg"
        native.drawText(valueText, size.width, size.height - labelArea, valuePaint)
    }
}