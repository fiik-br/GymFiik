package com.gymfiik.app.data.update

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.gymfiik.app.repository.SettingsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

/** Persistência real das preferências de atualização no DataStore. */
@RunWith(AndroidJUnit4::class)
class UpdatePreferencesInstrumentedTest {

    private val settings = SettingsRepository(
        InstrumentationRegistry.getInstrumentation().targetContext,
    )

    @Test
    fun updatePreferencesRoundTripAndCleanUp() = runBlocking {
        try {
            settings.setUpdateChecksEnabled(false)
            settings.setLastUpdateCheckAt(1_700_000_000_000L)
            settings.setDismissedUpdateVersion("0.1.9")
            settings.setAvailableUpdate(
                CachedUpdate(
                    versionName = "0.1.9",
                    downloadUrl = "https://example/app.apk",
                    htmlUrl = "https://example/release",
                    notes = "Notas",
                    sizeBytes = 123L,
                ),
            )

            assertEquals(false, settings.updateChecksEnabled.first())
            assertEquals(1_700_000_000_000L, settings.lastUpdateCheckAt.first())
            assertEquals("0.1.9", settings.dismissedUpdateVersion.first())
            val cached = settings.availableUpdate.first()
            assertEquals("0.1.9", cached?.versionName)
            assertEquals("https://example/app.apk", cached?.downloadUrl)
            assertEquals(123L, cached?.sizeBytes)
        } finally {
            settings.setUpdateChecksEnabled(true)
            settings.setAvailableUpdate(null)
            settings.setDismissedUpdateVersion(null)
            settings.setLastUpdateCheckAt(0L)
        }

        assertEquals(true, settings.updateChecksEnabled.first())
        assertNull(settings.availableUpdate.first())
        assertNull(settings.dismissedUpdateVersion.first())
    }
}
