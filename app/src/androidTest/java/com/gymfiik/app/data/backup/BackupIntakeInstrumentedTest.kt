package com.gymfiik.app.data.backup

import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BackupIntakeInstrumentedTest {

    @After
    fun clearIntake() {
        BackupIntake.consumePending()
    }

    @Test
    fun consumeIsAtomicAndLatestShareWins() {
        val first = Uri.parse("content://example/first.gfk")
        val second = Uri.parse("content://example/second.gfk")
        val revisionBefore = BackupIntake.revision.value

        BackupIntake.offer(first)
        BackupIntake.offer(second)

        assertTrue(BackupIntake.revision.value > revisionBefore)
        assertEquals(second, BackupIntake.consumePending())
        assertNull(BackupIntake.consumePending())
    }
}
