package com.gymfiik.app.ui.screens.templates

import org.junit.Assert.assertEquals
import org.junit.Test

class TargetSummaryTest {

    @Test
    fun `full target reads sets times reps range plus rest`() {
        assertEquals(
            "3×10–12 · descanso 60s",
            targetSummary(sets = "3", repsMin = "10", repsMax = "12", restSeconds = "60"),
        )
    }

    @Test
    fun `sets with fixed reps omit the range`() {
        assertEquals(
            "4×8 · descanso 90s",
            targetSummary(sets = "4", repsMin = "8", repsMax = "8", restSeconds = "90"),
        )
    }

    @Test
    fun `empty fields fall back to free target`() {
        assertEquals("Alvo livre", targetSummary(null, null, null, null))
        assertEquals("Alvo livre", targetSummary("", "", "", ""))
    }

    @Test
    fun `reps without sets still summarize`() {
        assertEquals(
            "10–12 reps",
            targetSummary(sets = null, repsMin = "10", repsMax = "12", restSeconds = null),
        )
    }
}
