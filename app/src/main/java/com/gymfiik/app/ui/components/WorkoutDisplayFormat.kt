package com.gymfiik.app.ui.components

import com.gymfiik.app.domain.model.WorkoutSet
import com.gymfiik.app.domain.model.WorkoutSetType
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
 * `"Série 2 (Aquecimento): 10 reps · 82,5 kg · RPE 7,5 · cadência lenta"`.
 * The set-type marker and the "set"/"reps" words follow [locale] (pt,
 * en, es, fr, de, it, ja; anything else falls back to pt). Optional
 * RPE/notes are appended only when present (and non-blank, to survive
 * hand-edited rows).
 */
fun describeWorkoutSet(set: WorkoutSet, locale: Locale = Locale.getDefault()): String {
    val language = displayLanguage(locale)
    val setWord = localizedWord(language, "Série", "Set", "Serie", "Série", "Satz", "Serie", "セット")
    val repsWord = localizedWord(language, "reps", "reps", "reps", "rép.", "Wdh.", "rip.", "回")
    val typeLabel = describeSetType(set.setType, locale)
    return buildString {
        append("$setWord ${set.setNumber} ($typeLabel): ")
        append("${set.reps} $repsWord · ${formatDecimalValue(set.weightKg, locale)} kg")
        set.rpe?.let { append(" · RPE ${formatDecimalValue(it, locale)}") }
        set.notes?.takeIf { it.isNotBlank() }?.let { append(" · $it") }
    }
}

/** Localized label of a set type marker (Aquecimento/Principal/Back-off/Falha). */
fun describeSetType(setType: WorkoutSetType, locale: Locale = Locale.getDefault()): String =
    when (displayLanguage(locale)) {
        DisplayLanguage.PT -> when (setType) {
            WorkoutSetType.WARMUP -> "Aquecimento"
            WorkoutSetType.PRINCIPAL -> "Principal"
            WorkoutSetType.BACKOFF -> "Back-off"
            WorkoutSetType.FAILURE -> "Falha"
        }
        DisplayLanguage.EN -> when (setType) {
            WorkoutSetType.WARMUP -> "Warm-up"
            WorkoutSetType.PRINCIPAL -> "Working"
            WorkoutSetType.BACKOFF -> "Back-off"
            WorkoutSetType.FAILURE -> "Failure"
        }
        DisplayLanguage.ES -> when (setType) {
            WorkoutSetType.WARMUP -> "Calentamiento"
            WorkoutSetType.PRINCIPAL -> "Principal"
            WorkoutSetType.BACKOFF -> "Back-off"
            WorkoutSetType.FAILURE -> "Fallo"
        }
        DisplayLanguage.FR -> when (setType) {
            WorkoutSetType.WARMUP -> "Échauffement"
            WorkoutSetType.PRINCIPAL -> "Principale"
            WorkoutSetType.BACKOFF -> "Back-off"
            WorkoutSetType.FAILURE -> "Échec"
        }
        DisplayLanguage.DE -> when (setType) {
            WorkoutSetType.WARMUP -> "Aufwärmen"
            WorkoutSetType.PRINCIPAL -> "Hauptsatz"
            WorkoutSetType.BACKOFF -> "Back-off"
            WorkoutSetType.FAILURE -> "Versagen"
        }
        DisplayLanguage.IT -> when (setType) {
            WorkoutSetType.WARMUP -> "Riscaldamento"
            WorkoutSetType.PRINCIPAL -> "Principale"
            WorkoutSetType.BACKOFF -> "Back-off"
            WorkoutSetType.FAILURE -> "Cedimento"
        }
        DisplayLanguage.JA -> when (setType) {
            WorkoutSetType.WARMUP -> "ウォーミングアップ"
            WorkoutSetType.PRINCIPAL -> "メイン"
            WorkoutSetType.BACKOFF -> "バックオフ"
            WorkoutSetType.FAILURE -> "限界"
        }
    }

private enum class DisplayLanguage { PT, EN, ES, FR, DE, IT, JA }

private fun displayLanguage(locale: Locale): DisplayLanguage = when (locale.language.lowercase()) {
    "en" -> DisplayLanguage.EN
    "es" -> DisplayLanguage.ES
    "fr" -> DisplayLanguage.FR
    "de" -> DisplayLanguage.DE
    "it" -> DisplayLanguage.IT
    "ja" -> DisplayLanguage.JA
    else -> DisplayLanguage.PT
}

private fun localizedWord(
    language: DisplayLanguage,
    pt: String,
    en: String,
    es: String,
    fr: String,
    de: String,
    it: String,
    ja: String,
): String = when (language) {
    DisplayLanguage.PT -> pt
    DisplayLanguage.EN -> en
    DisplayLanguage.ES -> es
    DisplayLanguage.FR -> fr
    DisplayLanguage.DE -> de
    DisplayLanguage.IT -> it
    DisplayLanguage.JA -> ja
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
