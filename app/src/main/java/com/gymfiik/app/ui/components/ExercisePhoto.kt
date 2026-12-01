package com.gymfiik.app.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.Shape
import com.gymfiik.app.R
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
 *
 * When [muscleGroup] is provided and there is no photo, an animated icon
 * tinted by the muscle group is shown instead of the letter avatar —
 * gives every default exercise a visual cue without bundling hundreds of
 * images (offline, no new dependency).
 */
@Composable
fun ExercisePhoto(
    photoPath: String?,
    fallbackLabel: String,
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.small,
    maxDecodeDimension: Int = DEFAULT_MAX_DECODE_DIMENSION,
    contentDescription: String? = null,
    muscleGroup: String? = null,
) {
    val context = LocalContext.current
    val bitmap by produceState<Bitmap?>(initialValue = null, photoPath, maxDecodeDimension, context) {
        value = photoPath?.let { path ->
            withContext(Dispatchers.IO) { decodePhoto(path, maxDecodeDimension, context) }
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
        } else if (muscleGroup != null) {
            AnimatedMuscleIcon(muscleGroup = muscleGroup, contentDescription = contentDescription)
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

@Composable
private fun AnimatedMuscleIcon(muscleGroup: String, contentDescription: String?) {
    val transition = rememberInfiniteTransition(label = "muscle-icon")
    val scale by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "scale",
    )
    Icon(
        painter = painterResource(R.drawable.ms_fitness_center),
        contentDescription = contentDescription,
        tint = muscleGroupColor(muscleGroup),
        modifier = Modifier
            .fillMaxSize(0.62f)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
    )
}

/** Cor estável por grupo muscular — mesma cor para o mesmo grupo. */

/** Decodes [path] (file or `asset:`) downsampled so its largest side stays within [maxDimension]. */
private fun decodePhoto(path: String, maxDimension: Int, context: android.content.Context): Bitmap? {
    return if (path.startsWith("asset:")) {
        val assetPath = path.removePrefix("asset:")
        val input = runCatching { context.assets.open(assetPath) }.getOrNull() ?: return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        input.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val sampleSize = calculateSampleSize(maxOf(bounds.outWidth, bounds.outHeight), maxDimension)
        val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        runCatching {
            context.assets.open(assetPath).use { BitmapFactory.decodeStream(it, null, options) }
        }.getOrNull()
    } else {
        decodeSampledBitmap(path, maxDimension)
    }
}

/** Decodes [path] downsampled so its largest side stays within [maxDimension]. */
private fun decodeSampledBitmap(path: String, maxDimension: Int): Bitmap? {
    if (!File(path).isFile) return null

    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

    val sampleSize = calculateSampleSize(maxOf(bounds.outWidth, bounds.outHeight), maxDimension)
    val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
    return runCatching { BitmapFactory.decodeFile(path, options) }.getOrNull()
}

/** Smallest power of two that leaves the decoded largest side within the limit. */
internal fun calculateSampleSize(largestSide: Int, maxDimension: Int): Int {
    require(largestSide > 0) { "O lado da imagem deve ser positivo" }
    require(maxDimension > 0) { "O limite de decodificação deve ser positivo" }
    var sampleSize = 1
    while (largestSide / sampleSize > maxDimension) sampleSize *= 2
    return sampleSize
}

private const val DEFAULT_MAX_DECODE_DIMENSION = 512

fun muscleGroupColor(group: String?): Color {
    val palette = listOf(
        Color(0xFFEE6735), Color(0xFF1D4ED8), Color(0xFF15803D), Color(0xFFA73400),
        Color(0xFF7C3AED), Color(0xFF0891B2), Color(0xFFDB2777), Color(0xFFCA8A04),
        Color(0xFF4F46E5), Color(0xFF059669), Color(0xFFDC2626), Color(0xFF2563EB),
        Color(0xFF9333EA), Color(0xFF0D9488),
    )
    if (group == null) return Color(0xFF5B5C6B)
    val index = (group.hashCode() and Int.MAX_VALUE) % palette.size
    return palette[index]
}
