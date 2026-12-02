package com.gymfiik.app.data.backup

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Regras puras de nome e retenção dos backups automáticos no Drive. */
class AutoBackupFilesTest {

    private val date = LocalDate.of(2026, 12, 1)

    @Test
    fun fileNameIsDated() {
        assertEquals("gymfiik-backup-2026-12-01.gfk", AutoBackupFiles.fileName(date))
    }

    @Test
    fun recognizesOnlyOwnBackups() {
        assertTrue(AutoBackupFiles.isBackupFile("gymfiik-backup-2026-12-01.gfk"))
        assertFalse(AutoBackupFiles.isBackupFile("backup-2026-12-01.gfk"))
        assertFalse(AutoBackupFiles.isBackupFile("gymfiik-backup-2026-12-01.txt"))
    }

    @Test
    fun dateIsReadFromOurNamesOnly() {
        assertEquals(date, AutoBackupFiles.dateOf("gymfiik-backup-2026-12-01.gfk"))
        assertNull(AutoBackupFiles.dateOf("gymfiik-backup-2026-13-99.gfk"))
        // data válida sem a extensão `.gfk` NÃO é um backup nosso
        assertNull(AutoBackupFiles.dateOf("gymfiik-backup-2026-12-01"))
        assertNull(AutoBackupFiles.dateOf("gymfiik-backup-2026-12-01.txt"))
        assertNull(AutoBackupFiles.dateOf("outro.gfk"))
    }

    @Test
    fun keepsSevenNewestAndIgnoresForeignFiles() {
        val names = (1..10).map { "gymfiik-backup-2026-12-%02d.gfk".format(it) } +
            listOf("minha-ficha.txt", "gymfiik-backup-invalido.gfk", "gymfiik-backup-2026-01-01")

        val obsolete = AutoBackupFiles.obsoleteNames(names)

        assertEquals(
            listOf(
                "gymfiik-backup-2026-12-01.gfk",
                "gymfiik-backup-2026-12-02.gfk",
                "gymfiik-backup-2026-12-03.gfk",
            ),
            obsolete,
        )
    }

    @Test
    fun keepsEverythingWhenThereAreFewFiles() {
        val names = listOf("gymfiik-backup-2026-12-01.gfk")
        assertEquals(emptyList<String>(), AutoBackupFiles.obsoleteNames(names))
    }

    @Test
    fun folderLabelUsesLastPathSegment() {
        assertEquals("GymFiik", AutoBackupFiles.folderLabel("primary:Meu Drive/GymFiik"))
        assertEquals("Drive", AutoBackupFiles.folderLabel("primary:Drive"))
    }

    @Test
    fun folderLabelFallsBackForShortIds() {
        assertEquals("Pasta", AutoBackupFiles.folderLabel(""))
        assertEquals("Pasta", AutoBackupFiles.folderLabel("primary:"))
    }
}
