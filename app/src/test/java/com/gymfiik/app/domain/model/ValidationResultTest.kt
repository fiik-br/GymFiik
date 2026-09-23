package com.gymfiik.app.domain.model

import org.junit.Test

class ValidationResultTest {
    @Test
    fun exerciseRequiresName() {
        val result = validateExerciseInput("")
        assert(!result.valid)
    }
}
