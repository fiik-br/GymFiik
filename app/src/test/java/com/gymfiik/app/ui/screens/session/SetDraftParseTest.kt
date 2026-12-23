package com.gymfiik.app.ui.screens.session

import com.gymfiik.app.domain.model.WorkoutSetType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Covers the set-form parsing rules of the session screen (spec:
 * "registrar séries com reps, carga, esforço percebido opcional e
 * observações") and the draft policy applied after a set is logged.
 */
class SetDraftParseTest {

    private fun parse(
        reps: String = "10",
        weightKg: String = "20",
        rpe: String = "",
        notes: String = "",
    ) = parseSetDraft(SetDraft(reps = reps, weightKg = weightKg, rpe = rpe, notes = notes))

    @Test
    fun minimalValidDraftParses() {
        val result = parse()

        assertTrue(result is SetDraftParse.Valid)
        result as SetDraftParse.Valid
        assertEquals(10, result.reps)
        assertEquals(20.0, result.weightKg, 0.0)
        assertNull(result.rpe)
        assertNull(result.notes)
    }

    @Test
    fun commaDecimalsAreAcceptedForWeightAndRpe() {
        val result = parse(weightKg = "82,5", rpe = "7,5")

        assertTrue(result is SetDraftParse.Valid)
        result as SetDraftParse.Valid
        assertEquals(82.5, result.weightKg, 0.0)
        assertEquals(7.5, result.rpe!!, 0.0)
    }

    @Test
    fun zeroWeightIsAllowedForBodyweightSets() {
        val result = parse(weightKg = "0")

        assertTrue(result is SetDraftParse.Valid)
        assertEquals(0.0, (result as SetDraftParse.Valid).weightKg, 0.0)
    }

    @Test
    fun notesAreTrimmedAndBlankBecomesNull() {
        val result = parse(notes = "  cadência lenta  ")

        assertTrue(result is SetDraftParse.Valid)
        assertEquals("cadência lenta", (result as SetDraftParse.Valid).notes)

        assertNull((parse() as SetDraftParse.Valid).notes)
    }

    @Test
    fun blankRepsAreInvalid() {
        val result = parse(reps = "  ")

        assertTrue(result is SetDraftParse.Invalid)
        assertTrue((result as SetDraftParse.Invalid).message.isNotEmpty())
    }

    @Test
    fun nonPositiveOrUnparseableRepsAreInvalid() {
        assertTrue(parse(reps = "0") is SetDraftParse.Invalid)
        assertTrue(parse(reps = "-3") is SetDraftParse.Invalid)
        assertTrue(parse(reps = "abc") is SetDraftParse.Invalid)
        assertTrue(parse(reps = "10,5") is SetDraftParse.Invalid) // reps are whole numbers
    }

    @Test
    fun blankWeightIsInvalid() {
        // Weight is required (WorkoutSet records it even for bodyweight: use 0).
        val result = parse(weightKg = "")

        assertTrue(result is SetDraftParse.Invalid)
        assertTrue((result as SetDraftParse.Invalid).message.isNotEmpty())
    }

    @Test
    fun negativeOrUnparseableWeightIsInvalid() {
        assertTrue(parse(weightKg = "-5") is SetDraftParse.Invalid)
        assertTrue(parse(weightKg = "abc") is SetDraftParse.Invalid)
    }

    @Test
    fun rpeOutsideRangeOrUnparseableIsInvalid() {
        assertTrue(parse(rpe = "11") is SetDraftParse.Invalid)
        assertTrue(parse(rpe = "0,5") is SetDraftParse.Invalid)
        assertTrue(parse(rpe = "abc") is SetDraftParse.Invalid)
    }

    @Test
    fun rpeBoundariesAreValid() {
        assertTrue(parse(rpe = "1") is SetDraftParse.Valid)
        assertTrue(parse(rpe = "10") is SetDraftParse.Valid)
    }

    @Test
    fun nonFiniteWeightAndRpeAreInvalid() {
        listOf("NaN", "Infinity", "-Infinity", "1e999").forEach { value ->
            assertTrue("carga aceita: $value", parse(weightKg = value) is SetDraftParse.Invalid)
            assertTrue("RPE aceito: $value", parse(rpe = value) is SetDraftParse.Invalid)
        }
    }

    @Test
    fun choseSetTypeSurvivesParsing() {
        val result = parseSetDraft(
            SetDraft(reps = "8", weightKg = "60", setType = WorkoutSetType.WARMUP),
        )

        assertTrue(result is SetDraftParse.Valid)
        assertEquals(WorkoutSetType.WARMUP, (result as SetDraftParse.Valid).setType)
        assertEquals(WorkoutSetType.PRINCIPAL, parse().let { (it as SetDraftParse.Valid).setType })
    }

    @Test
    fun draftAfterLoggedSetKeepsNumbersAndClearsNote() {
        val draft = SetDraft(reps = "12", weightKg = "82,5", rpe = "7,5", notes = "quase falhou")

        val next = draftAfterLoggedSet(draft)

        assertEquals("12", next.reps)
        assertEquals("82,5", next.weightKg)
        assertEquals("7,5", next.rpe)
        assertEquals("", next.notes)
    }
}
