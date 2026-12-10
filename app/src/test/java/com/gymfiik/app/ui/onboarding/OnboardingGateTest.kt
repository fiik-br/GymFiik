package com.gymfiik.app.ui.onboarding

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** A configuração inicial é uma vez só — nem a atualização a reabre. */
class OnboardingGateTest {

    @Test
    fun neverCompletedShowsOnboarding() {
        assertFalse(onboardingAlreadyCompleted(completed = false, legacyVersion = 0))
    }

    @Test
    fun completedFlagSkipsForever() {
        assertTrue(onboardingAlreadyCompleted(completed = true, legacyVersion = 0))
        assertTrue(onboardingAlreadyCompleted(completed = true, legacyVersion = 11))
    }

    @Test
    fun legacyVersionFromOlderReleaseStillCounts() {
        assertTrue(onboardingAlreadyCompleted(completed = false, legacyVersion = 7))
        assertTrue(onboardingAlreadyCompleted(completed = false, legacyVersion = 10))
    }
}
