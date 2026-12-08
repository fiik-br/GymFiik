package com.gymfiik.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RankingTest {

    @Test
    fun pointsIncludeCappedRepetitionBonus() {
        assertEquals(110.0, setPoints(100.0, 10), 0.0001)
        assertEquals(240.0, setPoints(100.0, 20), 0.0001)
        assertEquals(360.0, setPoints(100.0, 30), 0.0001)
        assertEquals(0.0, setPoints(0.0, 20), 0.0001)
        assertEquals(0.0, setPoints(-5.0, 20), 0.0001)
        assertEquals(0.0, setPoints(100.0, 0), 0.0001)
    }

    @Test
    fun thresholdsCoverTwentyFiveLevelsAtExactBoundaries() {
        assertEquals(0, rankingThreshold(0))
        assertEquals(2500, rankingThreshold(1))
        assertEquals(5500, rankingThreshold(2))
        assertEquals(497_000, rankingThreshold(24))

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
        val progress = rankingProgress(4000)

        assertEquals("Bronze II", progress.current.label)
        assertEquals("Bronze III", progress.next?.label)
        assertEquals(1500L, progress.pointsToNext)
        assertEquals(0.5f, progress.fraction)
    }

    @Test
    fun oneTypicalSessionDoesNotSkipDivisions() {
        // 4 exercicios x 4 series x 10 reps x 80 kg, com bonus de reps.
        val perSet = setPoints(80.0, 10)
        val oneSession = (perSet * 16).toLong()
        val twoSessions = oneSession * 2

        assertEquals("Bronze I", rankForPoints(oneSession).label)
        assertEquals("Bronze II", rankForPoints(twoSessions).label)
    }

    @Test
    fun rewardsCoverEveryLevelWithTierMedals() {
        val rewards = rankingRewards()

        assertEquals(25, rewards.size)
        assertEquals("Bronze I", rewards.first().level.label)
        assertEquals("Medalha de Bronze", rewards.first().medal)
        assertEquals("Diamante V", rewards.last().level.label)
        assertEquals("Medalha de Diamante", rewards.last().medal)
        assertTrue(rewards.all { it.perk.isNotBlank() })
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
