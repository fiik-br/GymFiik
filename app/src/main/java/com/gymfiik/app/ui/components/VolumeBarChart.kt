package com.gymfiik.app.ui.components

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.dp
import com.gymfiik.app.ui.screens.tabs.ChartBucket
import com.gymfiik.app.ui.util.chartBucketLabel
import com.gymfiik.app.ui.theme.LocalAccentColor

/**
 * Minimal bar chart for the profile volume (carga levantada) per period.
 * Bars are flat rectangles with a square top — matching the squared visual
 * language — and tiny labels under each bucket.
 */
@Composable
fun VolumeBarChart(
    buckets: List<ChartBucket>,
    modifier: Modifier = Modifier,
) {
    if (buckets.isEmpty()) return
    val accent = LocalAccentColor.current
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val labels = buckets.map { chartBucketLabel(it) }
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(148.dp),
    ) {
        val labelPaint = Paint().apply {
            color = android.graphics.Color.argb(255, 150, 168, 188) // muted
            textSize = 10.5f.dp.toPx()
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }

        val labelArea = 22.dp.toPx()
        val chartHeight = size.height - labelArea
        val maxValue = buckets.maxOf { it.valueKg }.takeIf { it > 0 } ?: 1.0
        val slotWidth = size.width / buckets.size
        val barWidth = (slotWidth * 0.62f).coerceAtMost(28.dp.toPx())
        val minBar = 2.dp.toPx()

        // Baseline.
        drawLine(
            color = gridColor,
            start = Offset(0f, chartHeight),
            end = Offset(size.width, chartHeight),
            strokeWidth = 1.dp.toPx(),
        )

        buckets.forEachIndexed { index, bucket ->
            val slotStart = index * slotWidth
            val barHeight = minBar + (chartHeight - minBar) * (bucket.valueKg / maxValue).toFloat()
            val left = slotStart + (slotWidth - barWidth) / 2f
            drawRoundRect(
                color = if (bucket.valueKg > 0) accent else gridColor,
                topLeft = Offset(left, chartHeight - barHeight),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx()),
            )
            drawContext.canvas.nativeCanvas.drawText(
                labels[index],
                slotStart + slotWidth / 2f,
                size.height,
                labelPaint,
            )
        }
    }
}
