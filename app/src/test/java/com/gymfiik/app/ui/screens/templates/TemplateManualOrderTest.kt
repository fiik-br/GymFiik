package com.gymfiik.app.ui.screens.templates

import com.gymfiik.app.domain.model.WorkoutTemplate
import org.junit.Assert.assertEquals
import org.junit.Test

class TemplateManualOrderTest {
    private val templates = listOf(
        WorkoutTemplate(id = 1, name = "Quinta"),
        WorkoutTemplate(id = 2, name = "Segunda"),
        WorkoutTemplate(id = 3, name = "Sábado"),
    )

    @Test
    fun movingLastTemplateToTopKeepsEveryId() {
        val reordered = moveTemplateBy(templates, templateId = 3, offset = -2)
        assertEquals(listOf(3L, 1L, 2L), reordered.map { it.id })
    }

    @Test
    fun movementStopsAtListBounds() {
        assertEquals(templates, moveTemplateBy(templates, templateId = 1, offset = -1))
        assertEquals(templates, moveTemplateBy(templates, templateId = 3, offset = 1))
    }
}
