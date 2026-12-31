package com.gymfiik.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.gymfiik.app.R
import com.gymfiik.app.ui.screens.body.BodyMetricKind
import com.gymfiik.app.ui.screens.body.BodyMetricTrend
import com.gymfiik.app.ui.theme.LocalAccentColor
import com.gymfiik.app.ui.theme.LocalAppLocale
import java.time.format.DateTimeFormatter

@Composable
fun BodyMetricTrendChart(
    kind: BodyMetricKind,
    trend: BodyMetricTrend,
    modifier: Modifier = Modifier,
) {
    if (trend.points.isEmpty()) return
    val accent = LocalAccentColor.current
    val appLocale = LocalAppLocale.current
    val kindLabel = stringResource(
        when (kind) {
            com.gymfiik.app.ui.screens.body.BodyMetricKind.WEIGHT -> R.string.metrics_weight
            com.gymfiik.app.ui.screens.body.BodyMetricKind.BODY_FAT -> R.string.metrics_body_fat
            com.gymfiik.app.ui.screens.body.BodyMetricKind.CHEST -> R.string.metrics_chest
            com.gymfiik.app.ui.screens.body.BodyMetricKind.WAIST -> R.string.metrics_waist
            com.gymfiik.app.ui.screens.body.BodyMetricKind.HIP -> R.string.metrics_hips
            com.gymfiik.app.ui.screens.body.BodyMetricKind.LEFT_ARM -> R.string.metrics_left_arm
            com.gymfiik.app.ui.screens.body.BodyMetricKind.RIGHT_ARM -> R.string.metrics_right_arm
            com.gymfiik.app.ui.screens.body.BodyMetricKind.LEFT_THIGH -> R.string.metrics_left_thigh
            com.gymfiik.app.ui.screens.body.BodyMetricKind.RIGHT_THIGH -> R.string.metrics_right_thigh
        },
    )
    val variationLabel = if (trend.points.size > 1) {
        stringResource(R.string.body_trend_variation)
    } else {
        ""
    }
    val current = trend.points.last().value
    val description = buildString {
        append(kindLabel)
        append(": ")
        append(formatDecimalValue(current, appLocale))
        append(' ')
        append(kind.unit)
        if (trend.points.size > 1) {
            append(". ")
            append(variationLabel)
            append(' ')
            append(formatDecimalValue(trend.delta, appLocale))
            append(' ')
            append(kind.unit)
        }
    }

    Column(modifier = modifier.semantics { contentDescription = description }) {
        val gridColor = MaterialTheme.colorScheme.outlineVariant
    Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp),
        ) {
            val values = trend.points.map { it.value }
            val (minValue, maxValue) = trendScale(values)
            val span = (maxValue - minValue).takeIf { it > 0 } ?: 1.0
            val coords = trend.points.mapIndexed { index, point ->
                val x = if (trend.points.size == 1) {
                    size.width / 2f
                } else {
                    size.width * index / (trend.points.size - 1).toFloat()
                }
                val y = size.height - ((point.value - minValue) / span * size.height).toFloat()
                Offset(x, y)
            }

            drawLine(
                color = gridColor,
                start = Offset(0f, size.height),
                end = Offset(size.width, size.height),
                strokeWidth = 1.dp.toPx(),
            )
            if (coords.size > 1) {
                val path = Path().apply {
                    moveTo(coords.first().x, coords.first().y)
                    coords.drop(1).forEach { point -> lineTo(point.x, point.y) }
                }
                drawPath(path, color = accent, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
            }
            coords.forEach { point ->
                drawCircle(color = accent, radius = 3.dp.toPx(), center = point)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            val formatter = DateTimeFormatter.ofPattern("dd/MM/yy", appLocale)
            Text(
                text = trend.points.first().date.format(formatter),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = trend.points.last().date.format(formatter),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
