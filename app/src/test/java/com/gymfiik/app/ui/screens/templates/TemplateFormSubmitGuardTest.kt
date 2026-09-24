package com.gymfiik.app.ui.screens.templates

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Covers the ficha form's saved-state guard (Task 10 review r1):
 * the screen pops back on `saved`, but the pop transition keeps
 * rendering the form — a second tap on "Salvar" during that window
 * must not save twice (the create path would insert a duplicate
 * ficha). Mirrors the body-metric form's guard tests.
 */
class TemplateFormSubmitGuardTest {

    @Test
    fun freshFormAcceptsSave() {
        assertTrue(canSubmitTemplateForm(WorkoutTemplateFormState(loaded = true)))
    }

    @Test
    fun inFlightSaveIsRejected() {
        assertFalse(canSubmitTemplateForm(WorkoutTemplateFormState(loaded = true, saving = true)))
    }

    @Test
    fun completedSaveIsRejectedDuringThePopTransition() {
        // The screen pops back on `saved`, but the transition keeps
        // rendering the form — a second tap must not duplicate the ficha.
        assertFalse(
            canSubmitTemplateForm(WorkoutTemplateFormState(loaded = true, saved = true))
        )
        assertFalse(
            canSubmitTemplateForm(WorkoutTemplateFormState(loaded = true, saving = true, saved = true))
        )
    }
}
