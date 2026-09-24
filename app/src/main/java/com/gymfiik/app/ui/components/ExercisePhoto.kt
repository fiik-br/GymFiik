package com.gymfiik.app.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Thumbnail of an exercise photo, decoded off the main thread and
 * downsampled (never a full-size camera picture in memory).
 *
 * Renders [fallbackLabel] whenever there is no path, the file is gone, or
 * decoding fails — the spec's "se a imagem não estiver disponível depois,
 * mostrar placeholder" rule. The label doubles as a letter avatar in lists
 * (pass the exercise initial) and as a "Sem foto" hint in the form.
 */
@Composable
fun ExercisePhoto(
    photoPath: String?,
    fallbackLabel: String,
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.small,
    maxDecodeDimension: Int = DEFAULT_MAX_DECODE_DIMENSION,
    contentDescription: String? = null,
) {
    val bitmap by produceState<Bitmap?>(initialValue = null, photoPath) {
        value = photoPath?.let { path ->
            withContext(Dispatchers.IO) { decodeSampledBitmap(path, maxDecodeDimension) }
        }
    }

    Box(
        modifier = modifier.clip(shape).background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        val decoded = bitmap
        if (decoded != null) {
            Image(
                bitmap = decoded.asImageBitmap(),
                contentDescription = contentDescription,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        } else {
            Text(
                text = fallbackLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Decodes [path] downsampled so its largest side stays within [maxDimension]. */
private fun decodeSampledBitmap(path: String, maxDimension: Int): Bitmap? {
    if (!File(path).isFile) return null

    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

    val largestSide = maxOf(bounds.outWidth, bounds.outHeight)
    var sampleSize = 1
    while (largestSide / (sampleSize * 2) >= maxDimension) {
        sampleSize *= 2
    }

    val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
    return runCatching { BitmapFactory.decodeFile(path, options) }.getOrNull()
}

private const val DEFAULT_MAX_DECODE_DIMENSION = 512
