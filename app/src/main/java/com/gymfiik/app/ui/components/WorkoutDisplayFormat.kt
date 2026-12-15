package com.gymfiik.app.ui.components

import com.gymfiik.app.domain.model.WorkoutSet
import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Shared display formatting for recorded workout data (session
 * execution and history screens). Kept UI-only and pure so it can be
 * unit-tested without Android.
 */

/**
 * Formats a number in [locale]'s convention: whole numbers lose the
 * decimal part (`20`), fractions use the locale separator (`82,5` in
 * pt-BR, `82.5` in en-US).
 */
fun formatDecimalValue(value: Double, locale: Locale = Locale.getDefault()): String {
    val format = NumberFormat.getNumberInstance(locale).apply {
        maximumFractionDigits = 2
        minimumFractionDigits = 0
        isGroupingUsed = false
    }
    return format.format(value)
}

/**
 * One-line description of a logged set, e.g.
 * `"Série 2: 10 reps · 82,5 kg · RPE 7,5 · cadência lenta"`. Optional
 * RPE/notes are appended only when present (and non-blank, to survive
 * hand-edited rows).
 */
fun describeWorkoutSet(set: WorkoutSet, locale: Locale = Locale.getDefault()): String = buildString {
    append("Série ${set.setNumber}: ")
    append("${set.reps} reps · ${formatDecimalValue(set.weightKg, locale)} kg")
    set.rpe?.let { append(" · RPE ${formatDecimalValue(it, locale)}") }
    set.notes?.takeIf { it.isNotBlank() }?.let { append(" · $it") }
}

/**
 * Epoch millis formatted in [locale] (`dd/MM/yyyy HH:mm` in pt-BR,
 * `MM/dd/yyyy HH:mm` in en-US, ...) in [zoneId].
 */
fun formatDateTime(
    epochMillis: Long,
    zoneId: ZoneId = ZoneId.systemDefault(),
    locale: Locale = Locale.getDefault(),
): String =
    Instant.ofEpochMilli(epochMillis).atZone(zoneId)
        .format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm", locale))

/**
 * Tempo decorrido formatado `MM:SS`, ou `HH:MM:SS` a partir de 1 hora.
 * Nunca negativo (relógio ajustado no aparelho não vira "-0:01").
 */
fun formatElapsedDuration(elapsedMillis: Long): String {
    val totalSeconds = (elapsedMillis.coerceAtLeast(0L)) / 1_000L
    val seconds = totalSeconds % 60L
    val minutes = (totalSeconds / 60L) % 60L
    val hours = totalSeconds / 3_600L
    return if (hours > 0L) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%02d:%02d".format(minutes, seconds)
    }
}
