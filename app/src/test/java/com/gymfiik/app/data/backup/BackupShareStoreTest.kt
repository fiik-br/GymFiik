package com.gymfiik.app.data.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class BackupShareStoreTest {

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private var now = 1_000_000L

    private fun store(maxAgeMillis: Long = 60_000L) = BackupShareStore(
        directory = temporaryFolder.root,
        maxAgeMillis = maxAgeMillis,
        now = { now },
    )

    @Test
    fun `prepare creates the share directory and keeps the file name`() {
        val directory = File(temporaryFolder.root, "backup_share")
        val file = BackupShareStore(directory, now = { now }).prepare("gymfiik-backup.gfk")

        assertTrue(directory.isDirectory)
        assertEquals(File(directory, "gymfiik-backup.gfk"), file)
    }

    @Test
    fun `prepare strips path components from a hostile name`() {
        val file = store().prepare("../../escape.gfk")

        assertEquals(temporaryFolder.root, file.parentFile)
        assertEquals("escape.gfk", file.name)
    }

    @Test
    fun `prune deletes stale files and keeps fresh ones`() {
        val stale = File(temporaryFolder.root, "stale.gfk").apply {
            writeText("old")
            setLastModified(now - 61_000L)
        }
        val fresh = File(temporaryFolder.root, "fresh.gfk").apply {
            writeText("new")
            setLastModified(now)
        }

        store().prune()

        assertFalse(stale.exists())
        assertTrue(fresh.exists())
    }

    @Test
    fun `prepare prunes stale copies before writing the new export`() {
        val stale = File(temporaryFolder.root, "previous.gfk").apply {
            writeText("old")
            setLastModified(now - 61_000L)
        }

        store().prepare("gymfiik-backup.gfk")

        assertFalse(stale.exists())
    }

    @Test
    fun `fresh copy survives because a share may still be reading it`() {
        val fresh = File(temporaryFolder.root, "fresh.gfk").apply {
            writeText("new")
            setLastModified(now - 1_000L)
        }

        store().prune()

        assertTrue(fresh.exists())
    }
}
