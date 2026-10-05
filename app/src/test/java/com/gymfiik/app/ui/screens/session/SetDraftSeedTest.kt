package com.gymfiik.app.ui.screens.session

import com.gymfiik.app.domain.model.ExerciseLastSet
import org.junit.Assert.assertEquals
import org.junit.Test

class SetDraftSeedTest {

    @Test
    fun `sem historico anterior o draft fica vazio`() {
        assertEquals(SetDraft(), seedDraftFrom(null))
    }

    @Test
    fun `historico anterior semeia peso, reps e RPE formatados`() {
        val draft = seedDraftFrom(ExerciseLastSet(weightKg = 82.5, reps = 10, rpe = 7.0))
        assertEquals("82,5", draft.weightKg)
        assertEquals("10", draft.reps)
        assertEquals("7", draft.rpe)
    }

    @Test
    fun `historico sem RPE deixa o campo RPE vazio`() {
        val draft = seedDraftFrom(ExerciseLastSet(weightKg = 60.0, reps = 12, rpe = null))
        assertEquals("60", draft.weightKg)
        assertEquals("12", draft.reps)
        assertEquals("", draft.rpe)
    }

    @Test
    fun `peso inteiro nao ganha casa decimal`() {
        assertEquals("100", seedDraftFrom(ExerciseLastSet(100.0, 5, null)).weightKg)
    }

    @Test
    fun `historico com decimal no RPE e arredondado a uma casa`() {
        assertEquals("7,5", seedDraftFrom(ExerciseLastSet(60.0, 10, 7.5)).rpe)
    }
}