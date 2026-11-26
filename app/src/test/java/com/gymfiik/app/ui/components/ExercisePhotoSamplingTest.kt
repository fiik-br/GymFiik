package com.gymfiik.app.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class ExercisePhotoSamplingTest {

    @Test
    fun sampleSizeKeepsDecodedLargestSideWithinTheLimit() {
        val cases = listOf(
            Triple(100, 100, 1),
            Triple(512, 512, 1),
            Triple(513, 512, 2),
            Triple(1_000, 512, 2),
            Triple(4_000, 512, 8),
            Triple(8_192, 192, 64),
        )

        cases.forEach { (largestSide, limit, expected) ->
            val sample = calculateSampleSize(largestSide, limit)
            assertEquals("lado=$largestSide limite=$limit", expected, sample)
            assert(largestSide / sample <= limit)
        }
    }

    @Test
    fun invalidDimensionsAreRejected() {
        assertThrows(IllegalArgumentException::class.java) { calculateSampleSize(0, 512) }
        assertThrows(IllegalArgumentException::class.java) { calculateSampleSize(512, 0) }
    }
}
