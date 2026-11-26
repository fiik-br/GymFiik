package com.gymfiik.app.ui.screens.body

import com.gymfiik.app.domain.model.BodyMetricEntry
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Covers the pure helpers of the body metrics screens: the form's
 * [parseBodyMetricDraft] (spec: decimals accept pt-BR comma, filled
 * metrics must be > 0, body fat ≤ 100, and the shipped
 * "at least one physical field" rule) plus the list's
 * [describeBodyMetricEntry] / [formatBodyMetricDate] display
 * functions and the picker millis conversion.
 */
class BodyMetricUiHelpersTest {

    private val date = LocalDate.of(2026, 9, 24)

    // parseBodyMetricDraft ------------------------------------------------

    @Test
    fun emptyDraftIsRejectedByTheShippedRule() {
        val result = parseBodyMetricDraft(date, BodyMetricDraft())

        assertTrue(result is BodyMetricDraftParse.Invalid)
        assertEquals(
            "Informe pelo menos uma medida ou peso",
            (result as BodyMetricDraftParse.Invalid).message
        )
    }

    @Test
    fun notesAloneAreRejectedByTheShippedRule() {
        val result = parseBodyMetricDraft(date, BodyMetricDraft(notes = "só um comentário"))

        assertTrue(result is BodyMetricDraftParse.Invalid)
    }

    @Test
    fun commaAndDotDecimalsAreAccepted() {
        val comma = parseBodyMetricDraft(date, BodyMetricDraft(weightKg = "82,5"))
        val dot = parseBodyMetricDraft(date, BodyMetricDraft(weightKg = "82.5"))

        assertTrue(comma is BodyMetricDraftParse.Valid)
        assertEquals(82.5, (comma as BodyMetricDraftParse.Valid).entry.weightKg!!, 0.0)
        assertEquals(82.5, (dot as BodyMetricDraftParse.Valid).entry.weightKg!!, 0.0)
    }

    @Test
    fun singleMeasurementSufficesAndBlankFieldsBecomeNull() {
        val result = parseBodyMetricDraft(date, BodyMetricDraft(chestCm = "102"))

        assertTrue(result is BodyMetricDraftParse.Valid)
        val entry = (result as BodyMetricDraftParse.Valid).entry
        assertEquals(102.0, entry.chestCm!!, 0.0)
        assertNull(entry.weightKg)
        assertNull(entry.bodyFatPercent)
        assertNull(entry.waistCm)
        assertNull(entry.hipCm)
        assertNull(entry.leftArmCm)
        assertNull(entry.rightArmCm)
        assertNull(entry.leftThighCm)
        assertNull(entry.rightThighCm)
        assertNull(entry.notes)
    }

    @Test
    fun notesAreTrimmedAndBlankBecomesNull() {
        val result = parseBodyMetricDraft(
            date,
            BodyMetricDraft(weightKg = "82", notes = "  em jejum  ")
        )

        assertTrue(result is BodyMetricDraftParse.Valid)
        val entry = (result as BodyMetricDraftParse.Valid).entry
        assertEquals("em jejum", entry.notes)
        assertNull(parseBodyMetricDraft(date, BodyMetricDraft(weightKg = "82"))
            .let { it as BodyMetricDraftParse.Valid }.entry.notes)
    }

    @Test
    fun unparseableFieldIsRejectedNamingTheField() {
        val result = parseBodyMetricDraft(date, BodyMetricDraft(weightKg = "abc"))

        assertTrue(result is BodyMetricDraftParse.Invalid)
        assertEquals(
            "Peso (kg) deve ser um número",
            (result as BodyMetricDraftParse.Invalid).message
        )
    }

    @Test
    fun zeroAndNegativeValuesAreRejected() {
        val zero = parseBodyMetricDraft(date, BodyMetricDraft(weightKg = "0"))
        val negative = parseBodyMetricDraft(date, BodyMetricDraft(waistCm = "-3"))

        assertTrue(zero is BodyMetricDraftParse.Invalid)
        assertEquals(
            "Cintura (cm) deve ser maior que zero",
            (negative as BodyMetricDraftParse.Invalid).message
        )
    }

    @Test
    fun nonFiniteMetricsAreRejected() {
        listOf("NaN", "Infinity", "-Infinity", "1e999").forEach { value ->
            val result = parseBodyMetricDraft(date, BodyMetricDraft(weightKg = value))
            assertTrue("peso aceito: $value", result is BodyMetricDraftParse.Invalid)
        }
    }

    @Test
    fun bodyFatAboveHundredIsRejectedAndBoundariesAreValid() {
        assertTrue(
            parseBodyMetricDraft(date, BodyMetricDraft(bodyFatPercent = "150"))
                is BodyMetricDraftParse.Invalid
        )
        assertTrue(
            parseBodyMetricDraft(date, BodyMetricDraft(bodyFatPercent = "100"))
                is BodyMetricDraftParse.Valid
        )
        assertTrue(
            parseBodyMetricDraft(date, BodyMetricDraft(bodyFatPercent = "0,5"))
                is BodyMetricDraftParse.Valid
        )
    }

    @Test
    fun dateIsCarriedIntoTheParsedEntry() {
        val result = parseBodyMetricDraft(date, BodyMetricDraft(weightKg = "82"))

        assertTrue(result is BodyMetricDraftParse.Valid)
        assertEquals(date, (result as BodyMetricDraftParse.Valid).entry.date)
    }

    // describeBodyMetricEntry / formatBodyMetricDate ------------------------

    @Test
    fun describeListsOnlyTheFilledMetrics() {
        val entry = BodyMetricEntry(date = date, weightKg = 82.5, waistCm = 84.0)

        assertEquals("82,5 kg · Cintura 84 cm", describeBodyMetricEntry(entry))
    }

    @Test
    fun describeFormatsBodyFatAndBothSidesSeparately() {
        val entry = BodyMetricEntry(
            date = date,
            bodyFatPercent = 18.0,
            leftArmCm = 36.0,
            rightArmCm = 36.5,
            leftThighCm = 58.0,
            rightThighCm = 58.5,
        )

        val summary = describeBodyMetricEntry(entry)

        assertTrue(summary.contains("BF 18%"))
        assertTrue(summary.contains("Braço E 36 cm"))
        assertTrue(summary.contains("Braço D 36,5 cm"))
        assertTrue(summary.contains("Coxa E 58 cm"))
        assertTrue(summary.contains("Coxa D 58,5 cm"))
    }

    @Test
    fun describeOfEntryWithoutMetricsIsEmpty() {
        assertEquals("", describeBodyMetricEntry(BodyMetricEntry(date = date)))
    }

    @Test
    fun dateIsFormattedPtBr() {
        assertEquals("24/09/2026", formatBodyMetricDate(date))
    }

    // Picker millis conversion ----------------------------------------------

    @Test
    fun pickerMillisRoundTripsTheLocalDate() {
        val dates = listOf(
            LocalDate.of(2026, 9, 24),
            LocalDate.of(2024, 2, 29), // leap day
            LocalDate.of(1970, 1, 1),  // epoch boundary
        )

        dates.forEach { expected ->
            assertEquals(expected, pickerMillisToLocalDate(localDateToPickerMillis(expected)))
        }
    }

    // canSubmitBodyMetricForm -------------------------------------------------

    @Test
    fun freshFormAcceptsSave() {
        assertTrue(canSubmitBodyMetricForm(BodyMetricFormState()))
    }

    @Test
    fun inFlightSaveIsRejected() {
        assertFalse(canSubmitBodyMetricForm(BodyMetricFormState(saving = true)))
    }

    @Test
    fun completedSaveIsRejectedDuringThePopTransition() {
        // The screen pops back on `saved`, but the transition keeps
        // rendering the form — a second tap must not duplicate the entry.
        assertFalse(
            canSubmitBodyMetricForm(BodyMetricFormState(saving = false, saved = true))
        )
        assertFalse(
            canSubmitBodyMetricForm(BodyMetricFormState(saving = true, saved = true))
        )
    }
}
