package com.gymfiik.app.ui.screens.history

import android.content.Context
import com.gymfiik.app.R
import com.gymfiik.app.domain.model.HistoryExportSession
import com.gymfiik.app.ui.components.describeSetType
import com.gymfiik.app.ui.components.exerciseDisplayNameForContext
import com.gymfiik.app.ui.components.formatDecimalValue
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Offline CSV export of the workout history: one row per logged set,
 * with session date, duration, ficha, exercise, set type, reps, load,
 * RPE and notes. Sessions/exercises without sets still get one row so
 * no finished workout is silently left out. Pure function (no Android
 * APIs besides optional string lookup) so it can be unit-tested.
 */
fun workoutHistoryCsv(
    sessions: List<HistoryExportSession>,
    context: Context? = null,
    zoneId: ZoneId = ZoneId.systemDefault(),
    locale: Locale = Locale.getDefault(),
): String {
    fun label(id: Int, fallback: String): String = context?.getString(id) ?: fallback
    val header = listOf(
        label(R.string.history_csv_date, "data"),
        label(R.string.history_csv_start, "inicio"),
        label(R.string.history_csv_end, "fim"),
        label(R.string.history_csv_duration_min, "duracao_min"),
        label(R.string.history_csv_routine, "ficha"),
        label(R.string.history_csv_exercise, "exercicio"),
        label(R.string.history_csv_set, "serie"),
        label(R.string.history_csv_set_type, "tipo_serie"),
        label(R.string.history_csv_reps, "repeticoes"),
        label(R.string.history_csv_weight_kg, "carga_kg"),
        label(R.string.history_csv_rpe, "rpe"),
        label(R.string.history_csv_notes, "observacoes"),
        label(R.string.history_csv_session_notes, "observacoes_treino"),
    )
    fun cell(value: String): String = "\"" + value.replace("\"", "\"\"") + "\""
    val dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd", locale)
    val timeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", locale)

    val freeWorkout = label(R.string.session_free_workout, "Treino livre")
    val templateFallback = label(R.string.template_fallback_name, "Ficha #%1\$d")

    fun exerciseName(session: HistoryExportSession, index: Int): String {
        val exercise = session.exercises[index].exercise ?: return ""
        return exerciseDisplayNameForContext(exercise.name, exercise.custom, context)
    }

    val rows = mutableListOf<String>()
    sessions.forEach { exported ->
        val session = exported.session
        val started = Instant.ofEpochMilli(session.startedAt).atZone(zoneId)
        val finished = session.finishedAt?.let { Instant.ofEpochMilli(it).atZone(zoneId) }
        val routine = exported.templateName
            ?: session.templateId?.let { String.format(templateFallback, it) }
            ?: freeWorkout
        val base = listOf(
            started.format(dateFormatter),
            started.format(timeFormatter),
            finished?.format(timeFormatter) ?: "",
            session.finishedAt?.let {
                formatDecimalValue(
                    ((it - session.startedAt).coerceAtLeast(0L)) / 60_000.0,
                    locale,
                )
            } ?: "",
            routine,
        )
        val sessionNotes = session.notes ?: ""
        if (exported.exercises.isEmpty()) {
            rows += (base + listOf("", "", "", "", "", "", "", sessionNotes)).joinToString(",") { cell(it) }
            return@forEach
        }
        exported.exercises.forEachIndexed { index, line ->
            val name = exerciseName(exported, index)
            if (line.sets.isEmpty()) {
                rows += (base + listOf(name, "", "", "", "", "", "", sessionNotes))
                    .joinToString(",") { cell(it) }
            } else {
                line.sets.forEach { set ->
                    rows += (
                        base + listOf(
                            name,
                            set.setNumber.toString(),
                            describeSetType(set.setType, locale),
                            set.reps.toString(),
                            formatDecimalValue(set.weightKg, locale),
                            set.rpe?.let { formatDecimalValue(it, locale) } ?: "",
                            set.notes ?: "",
                            sessionNotes,
                        )
                        ).joinToString(",") { cell(it) }
                }
            }
        }
    }
    return (listOf(header.joinToString(",") { cell(it) }) + rows).joinToString("\n")
}
