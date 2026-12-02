package com.gymfiik.app.data.backup

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith

/** Persistência real no DataStore do app (dispositivo de teste). */
@RunWith(AndroidJUnit4::class)
class AutoBackupPreferencesInstrumentedTest {

    private val preferences = AutoBackupPreferences(
        InstrumentationRegistry.getInstrumentation().targetContext,
    )

    @Test
    fun configAndLastRunArePersisted() = runBlocking {
        preferences.setEnabled(false)
        preferences.setFolderUri("content://test/tree/GymFiik")
        preferences.setIntervalDays(3)

        val config = preferences.snapshot()
        assertEquals(false, config.enabled)
        assertEquals("content://test/tree/GymFiik", config.folderUri)
        assertEquals(3, config.intervalDays)

        preferences.recordRun(
            AutoBackupRun(1_700_000_000_000L, "gymfiik-backup-2026-12-01.gfk", AutoBackupOutcome.SUCCESS, detail = null),
        )
        val run = preferences.lastRun.first()
        assertNotNull(run)
        assertEquals(1_700_000_000_000L, run!!.at)
        assertEquals("gymfiik-backup-2026-12-01.gfk", run.fileName)
        assertEquals(AutoBackupOutcome.SUCCESS, run.outcome)

        preferences.setEnabled(false)
        preferences.setFolderUri(null)
    }
}
