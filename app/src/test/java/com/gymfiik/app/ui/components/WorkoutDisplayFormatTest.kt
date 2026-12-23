package com.gymfiik.app.ui.components

import com.gymfiik.app.domain.model.WorkoutSet
import com.gymfiik.app.domain.model.WorkoutSetType
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Covers the shared workout display formatting used by the session
 * execution and history screens.
 */
class WorkoutDisplayFormatTest {

    private fun set(
        setNumber: Int = 1,
        reps: Int = 10,
        weightKg: Double = 20.0,
        rpe: Double? = null,
        notes: String? = null,
        setType: WorkoutSetType = WorkoutSetType.PRINCIPAL,
    ) = WorkoutSet(
        setNumber = setNumber,
        reps = reps,
        weightKg = weightKg,
        rpe = rpe,
        notes = notes,
        setType = setType,
    )

    @Test
    fun wholeNumbersLoseTheDecimalPart() {
        assertEquals("20", formatDecimalValue(20.0))
        assertEquals("8", formatDecimalValue(8.0))
        assertEquals("0", formatDecimalValue(0.0))
    }

    @Test
    fun fractionsUsePtBrComma() {
        assertEquals("82,5", formatDecimalValue(82.5))
        assertEquals("7,25", formatDecimalValue(7.25))
    }

    @Test
    fun minimalSetDescriptionHasRepsAndWeight() {
        assertEquals(
            "Série 1 (Principal): 10 reps · 20 kg",
            describeWorkoutSet(set()),
        )
    }

    @Test
    fun rpeAndFractionalWeightAreIncluded() {
        assertEquals(
            "Série 3 (Principal): 10 reps · 82,5 kg · RPE 7,5",
            describeWorkoutSet(set(setNumber = 3, weightKg = 82.5, rpe = 7.5)),
        )
    }

    @Test
    fun notesAreAppendedWhenPresent() {
        assertEquals(
            "Série 2 (Principal): 12 reps · 20 kg · RPE 8 · falhou na última",
            describeWorkoutSet(set(setNumber = 2, reps = 12, rpe = 8.0, notes = "falhou na última")),
        )
    }

    @Test
    fun blankNotesAreOmitted() {
        // Defensive: a hand-edited row with a blank note renders clean.
        assertEquals(
            "Série 1 (Principal): 10 reps · 0 kg",
            describeWorkoutSet(set(weightKg = 0.0, notes = "   ")),
        )
    }

    @Test
    fun setTypeIsShownAndLocalized() {
        assertEquals(
            "Série 1 (Aquecimento): 10 reps · 20 kg",
            describeWorkoutSet(set(setType = WorkoutSetType.WARMUP), java.util.Locale("pt", "BR")),
        )
        assertEquals(
            "Set 1 (Warm-up): 10 reps · 20 kg",
            describeWorkoutSet(set(setType = WorkoutSetType.WARMUP), java.util.Locale.ENGLISH),
        )
        assertEquals(
            "Satz 1 (Versagen): 10 Wdh. · 20 kg",
            describeWorkoutSet(set(setType = WorkoutSetType.FAILURE), java.util.Locale.GERMAN),
        )
        assertEquals(
            "セット 1 (バックオフ): 10 回 · 20 kg",
            describeWorkoutSet(set(setType = WorkoutSetType.BACKOFF), java.util.Locale.JAPANESE),
        )
    }

    @Test
    fun dateTimeUsesDayMonthYearPattern() {
        // 1970-01-01T00:00Z; zone pinned so the test is deterministic.
        assertEquals(
            "01/01/1970 00:00",
            formatDateTime(0L, ZoneOffset.UTC),
        )
        assertEquals(
            "23/09/2026 14:30",
            formatDateTime(java.time.Instant.parse("2026-09-23T14:30:00Z").toEpochMilli(), ZoneOffset.UTC),
        )
    }
}
