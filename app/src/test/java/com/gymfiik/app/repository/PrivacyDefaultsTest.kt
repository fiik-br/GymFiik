package com.gymfiik.app.repository

import org.junit.Assert.assertFalse
import org.junit.Test

class PrivacyDefaultsTest {
    @Test
    fun privacyPreferencesDefaultToFalse() {
        assertFalse(SettingsRepository.DEFAULT_BLOCK_SCREEN_CAPTURE)
        assertFalse(SettingsRepository.DEFAULT_BLOCK_ON_LAUNCH)
    }
}
