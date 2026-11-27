package com.gymfiik.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class MuscleGroupsTest {

    @Test
    fun costasNormalizesToDorsais() {
        assertEquals("Dorsais", normalizeMuscleGroup("Costas"))
        assertEquals("Core", normalizeMuscleGroup("Core"))
    }
}
