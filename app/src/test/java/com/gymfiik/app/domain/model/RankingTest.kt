package com.gymfiik.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RankingTest {

    @Test
    fun pointsIncludeCappedRepetitionBonus() {
        assertEquals(1100.0, setPoints(100.0, 10), 0.0001)
        assertEquals(2400.0, setPoints(100.0, 20), 0.0001)
        assertEquals(3600.0, setPoints(100.0, 30), 0.0001)
        assertEquals(0.0, setPoints(0.0, 20), 0.0001)
        assertEquals(0.0, setPoints(-5.0, 20), 0.0001)
        assertEquals(0.0, setPoints(100.0, 0), 0.0001)
    }

    @Test
    fun thresholdsCoverTwentyFiveLevelsAtExactBoundaries() {
        assertEquals(0, rankingThreshold(0))
        assertEquals(2000, rankingThreshold(1))
        assertEquals(2700, rankingThreshold(2))

        (0 until 25).forEach { index ->
            val threshold = rankingThreshold(index)
            assertEquals(index, rankForPoints(threshold).index)
            if (index > 0) {
                assertEquals(index - 1, rankForPoints(threshold - 1).index)
            }
        }
    }

    @Test
    fun tierNamesUseRomanDivisions() {
        assertEquals("Bronze I", rankForPoints(0).label)
        assertEquals("Prata I", rankForPoints(rankingThreshold(5)).label)
        assertEquals("Ouro V", rankForPoints(rankingThreshold(14)).label)
        assertEquals("Platina I", rankForPoints(rankingThreshold(15)).label)
        assertEquals("Diamante V", rankForPoints(rankingThreshold(24)).label)
    }

    @Test
    fun progressUsesDistanceBetweenThresholds() {
        val progress = rankingProgress(2350)

        assertEquals("Bronze II", progress.current.label)
        assertEquals("Bronze III", progress.next?.label)
        assertEquals(350L, progress.pointsToNext)
        assertEquals(0.5f, progress.fraction)
    }

    @Test
    fun maximumRankHasNoNextLevel() {
        val progress = rankingProgress(rankingThreshold(24))

        assertEquals("Diamante V", progress.current.label)
        assertNull(progress.next)
        assertNull(progress.pointsToNext)
        assertTrue(progress.fraction == 1f)
    }
}
