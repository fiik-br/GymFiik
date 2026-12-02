package com.gymfiik.app.ui.components

import com.gymfiik.app.domain.model.WorkoutSet
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Shared display formatting for recorded workout data (session
 * execution and history screens). Kept UI-only and pure so it can be
 * unit-tested without Android.
 */

/**
 * Formats a number the pt-BR way: whole numbers lose the decimal part
 * (`20`), fractions use a comma (`82,5`).
 */
fun formatDecimalValue(value: Double): String =
    if (value % 1.0 == 0.0) value.toLong().toString() else value.toString().replace('.', ',')

/**
 * One-line description of a logged set, e.g.
 * `"Série 2: 10 reps · 82,5 kg · RPE 7,5 · cadência lenta"`. Optional
 * RPE/notes are appended only when present (and non-blank, to survive
 * hand-edited rows).
 */
fun describeWorkoutSet(set: WorkoutSet): String = buildString {
    append("Série ${set.setNumber}: ")
    append("${set.reps} reps · ${formatDecimalValue(set.weightKg)} kg")
    set.rpe?.let { append(" · RPE ${formatDecimalValue(it)}") }
    set.notes?.takeIf { it.isNotBlank() }?.let { append(" · $it") }
}

/** Epoch millis as `dd/MM/yyyy HH:mm` in [zoneId] (device zone by default). */
fun formatDateTime(epochMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): String =
    Instant.ofEpochMilli(epochMillis).atZone(zoneId)
        .format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))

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
