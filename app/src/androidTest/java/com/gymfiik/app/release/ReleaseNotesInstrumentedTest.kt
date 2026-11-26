package com.gymfiik.app.release

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.gymfiik.app.repository.SettingsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ReleaseNotesInstrumentedTest {

    @Test
    fun lastSeenVersionPersists() = runBlocking {
        val repository = SettingsRepository(ApplicationProvider.getApplicationContext())
        repository.setLastSeenReleaseNotesVersion(1)
        assertEquals(1, repository.lastSeenReleaseNotesVersion.first())
        repository.setLastSeenReleaseNotesVersion(2)
        assertEquals(2, repository.lastSeenReleaseNotesVersion.first())
    }
}
