package com.gymfiik.app.repository

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PrivacySettingsInstrumentedTest {
    private val repository = SettingsRepository(ApplicationProvider.getApplicationContext<Context>())

    @Test
    fun privacyPreferencesPersistAndReset() = runBlocking {
        val initial = repository.privacySnapshot()
        assertFalse(initial.blockScreenCapture)
        assertFalse(initial.blockOnLaunch)

        try {
            repository.setBlockScreenCapture(true)
            repository.setBlockOnLaunch(true)
            val enabled = repository.privacySnapshot()
            assertTrue(enabled.blockScreenCapture)
            assertTrue(enabled.blockOnLaunch)
        } finally {
            repository.setBlockScreenCapture(false)
            repository.setBlockOnLaunch(false)
        }
    }
}
