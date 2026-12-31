package com.gymfiik.app.ui.screens.history

import com.gymfiik.app.domain.model.Exercise
import com.gymfiik.app.domain.model.HistoryExportExercise
import com.gymfiik.app.domain.model.HistoryExportSession
import com.gymfiik.app.domain.model.WorkoutSession
import com.gymfiik.app.domain.model.WorkoutSet
import com.gymfiik.app.domain.model.WorkoutSetType
import java.time.Instant
import java.time.ZoneId
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Exportação offline do histórico de treinos em CSV. */
class WorkoutHistoryCsvTest {

    private val zone = ZoneId.of("UTC")
    private val locale = Locale.US
    private val started = Instant.parse("2026-01-15T10:00:00Z").toEpochMilli()
    private val finished = Instant.parse("2026-01-15T11:30:00Z").toEpochMilli()

    private val header =
        "\"data\",\"inicio\",\"fim\",\"duracao_min\",\"ficha\",\"exercicio\",\"serie\"," +
            "\"tipo_serie\",\"repeticoes\",\"carga_kg\",\"rpe\",\"observacoes\",\"observacoes_treino\""

    @Test
    fun exportsHeaderAndOneRowPerSet() {
        val session = WorkoutSession(
            id = 1,
            startedAt = started,
            finishedAt = finished,
            notes = "ok",
        )
        val rows = workoutHistoryCsv(
            sessions = listOf(
                HistoryExportSession(
                    session = session,
                    templateName = "Push",
                    exercises = listOf(
                        HistoryExportExercise(
                            exercise = Exercise(id = 10, name = "Supino reto com barra"),
                            sets = listOf(
                                WorkoutSet(
                                    setNumber = 1,
                                    reps = 10,
                                    weightKg = 80.0,
                                    rpe = 8.5,
                                    setType = WorkoutSetType.PRINCIPAL,
                                ),
                                WorkoutSet(
                                    setNumber = 2,
                                    reps = 5,
                                    weightKg = 40.0,
                                    setType = WorkoutSetType.WARMUP,
                                ),
                            ),
                        ),
                    ),
                ),
            ),
            zoneId = zone,
            locale = locale,
        )
        val lines = rows.split("\n")
        assertEquals(3, lines.size)
        assertEquals(header, lines[0])
        assertEquals(
            "\"2026-01-15\",\"2026-01-15 10:00\",\"2026-01-15 11:30\",\"90\",\"Push\"," +
                "\"Supino reto com barra\",\"1\",\"Working\",\"10\",\"80\",\"8.5\",\"\",\"ok\"",
            lines[1],
        )
        assertEquals(
            "\"2026-01-15\",\"2026-01-15 10:00\",\"2026-01-15 11:30\",\"90\",\"Push\"," +
                "\"Supino reto com barra\",\"2\",\"Warm-up\",\"5\",\"40\",\"\",\"\",\"ok\"",
            lines[2],
        )
    }

    @Test
    fun sessionWithoutExercisesStillHasOneRow() {
        val rows = workoutHistoryCsv(
            sessions = listOf(
                HistoryExportSession(
                    session = WorkoutSession(
                        id = 2,
                        templateId = 3,
                        startedAt = started,
                        finishedAt = finished,
                        notes = "só alongamento",
                    ),
                    templateName = null,
                    exercises = emptyList(),
                ),
            ),
            zoneId = zone,
            locale = locale,
        )
        val line = rows.split("\n")[1]
        assertEquals(
            "\"2026-01-15\",\"2026-01-15 10:00\",\"2026-01-15 11:30\",\"90\",\"Ficha #3\"," +
                "\"\",\"\",\"\",\"\",\"\",\"\",\"\",\"só alongamento\"",
            line,
        )
    }

    @Test
    fun exerciseWithoutSetsStillAppearsAndFreeSessionHasFallbackName() {
        val rows = workoutHistoryCsv(
            sessions = listOf(
                HistoryExportSession(
                    session = WorkoutSession(
                        id = 3,
                        startedAt = started,
                        finishedAt = finished,
                    ),
                    templateName = null,
                    exercises = listOf(
                        HistoryExportExercise(
                            exercise = Exercise(id = 1, name = "Agachamento livre com barra"),
                            sets = emptyList(),
                        ),
                    ),
                ),
            ),
            zoneId = zone,
            locale = locale,
        )
        val line = rows.split("\n")[1]
        assertEquals(
            "\"2026-01-15\",\"2026-01-15 10:00\",\"2026-01-15 11:30\",\"90\",\"Treino livre\"," +
                "\"Agachamento livre com barra\",\"\",\"\",\"\",\"\",\"\",\"\",\"\"",
            line,
        )
        assertFalse(rows.contains("null"))
    }

    @Test
    fun quotesAndCommasAreEscaped() {
        val rows = workoutHistoryCsv(
            sessions = listOf(
                HistoryExportSession(
                    session = WorkoutSession(
                        id = 4,
                        startedAt = started,
                        finishedAt = null,
                        notes = "Treino \"forte\", sem pressa",
                    ),
                    templateName = "Ficha, A",
                    exercises = listOf(
                        HistoryExportExercise(
                            exercise = Exercise(id = 1, name = "Personal \"X\"", custom = true),
                            sets = listOf(
                                WorkoutSet(
                                    setNumber = 1,
                                    reps = 8,
                                    weightKg = 82.5,
                                    notes = "carga \"pesada\"",
                                ),
                            ),
                        ),
                    ),
                ),
            ),
            zoneId = zone,
            locale = locale,
        )
        val line = rows.split("\n")[1]
        assertTrue(line.startsWith("\"2026-01-15\",\"2026-01-15 10:00\",\"\","))
        assertTrue(line.contains("\"Ficha, A\""))
        assertTrue(line.contains("\"Personal \"\"X\"\"\""))
        assertTrue(line.contains("\"82.5\""))
        assertTrue(line.contains("\"carga \"\"pesada\"\"\""))
        assertTrue(line.contains("\"Treino \"\"forte\"\", sem pressa\""))
        // Sem finishedAt, a duração fica vazia.
        assertTrue(line.contains("\"\",\"Ficha, A\""))
    }

    @Test
    fun headerOnlyWhenNoSessions() {
        assertEquals(header, workoutHistoryCsv(emptyList(), zoneId = zone, locale = locale))
    }
}
