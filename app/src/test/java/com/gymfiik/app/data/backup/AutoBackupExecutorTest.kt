package com.gymfiik.app.data.backup

import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/** Orquestração do backup automático, com pasta e banco falsos. */
class AutoBackupExecutorTest {

    private val today = LocalDate.of(2026, 12, 1)
    private val now = 1_700_000_000_000L
    private val password = "GymF77k!".toCharArray()
    private val folderUri = "content://com.android.externalstorage.documents/tree/primary%3AGymFiik"

    private fun settings(
        enabled: Boolean = true,
        folder: String? = folderUri,
    ) = FakeSettingsStore(
        AutoBackupConfig(enabled = enabled, folderUri = folder, intervalDays = 7),
    )

    private fun executor(
        settings: FakeSettingsStore,
        folder: FakeFolder,
        password: CharArray? = this@AutoBackupExecutorTest.password.copyOf(),
        buildDocument: suspend (CharArray) -> ByteArray = { ByteArray(33) { 7 } },
    ) = AutoBackupExecutor(
        settings = settings,
        passwordProvider = { password },
        folderFactory = { folder },
        buildDocument = buildDocument,
        clock = { now },
        today = { today },
    )

    @Test
    fun disabledDoesNothing() = runBlocking {
        val folder = FakeFolder()
        val run = executor(settings(enabled = false), folder).execute()

        assertEquals(AutoBackupOutcome.SKIPPED, run.outcome)
        assertTrue(folder.written.isEmpty())
    }

    @Test
    fun missingFolderDoesNothing() = runBlocking {
        val folder = FakeFolder()
        val run = executor(settings(folder = null), folder).execute()

        assertEquals(AutoBackupOutcome.SKIPPED, run.outcome)
        assertTrue(folder.written.isEmpty())
    }

    @Test
    fun missingPasswordDoesNothing() = runBlocking {
        val folder = FakeFolder()
        val run = executor(settings(), folder, password = null).execute()

        assertEquals(AutoBackupOutcome.SKIPPED, run.outcome)
        assertTrue(folder.written.isEmpty())
    }

    @Test
    fun writesDatedFileAndPrunesToSevenNewest() = runBlocking {
        val folder = FakeFolder(
            names = (1..7).map { "gymfiik-backup-2026-11-%02d.gfk".format(it) } + "ficha.txt",
        )

        val run = executor(settings(), folder).execute()

        assertEquals(AutoBackupOutcome.SUCCESS, run.outcome)
        assertEquals("gymfiik-backup-2026-12-01.gfk", run.fileName)
        assertEquals(now, run.at)
        assertEquals(setOf("gymfiik-backup-2026-12-01.gfk"), folder.written.keys)
        assertEquals(listOf("gymfiik-backup-2026-11-01.gfk"), folder.deleted)
    }

    @Test
    fun lostPermissionDisablesAutoBackup() = runBlocking {
        val settings = settings()
        val folder = FakeFolder(failWithSecurityException = true)

        val run = executor(settings, folder).execute()

        assertEquals(AutoBackupOutcome.PERMISSION_LOST, run.outcome)
        assertEquals(false, settings.snapshot().enabled)
        assertTrue(folder.written.isEmpty())
    }

    @Test
    fun failedBuildIsReportedWithoutWriting() = runBlocking {
        val folder = FakeFolder()
        val run = executor(settings(), folder, buildDocument = { throw IllegalStateException("db") }).execute()

        assertEquals(AutoBackupOutcome.FAILED, run.outcome)
        assertTrue(folder.written.isEmpty())
    }

    @Test
    fun passwordIsWipedAfterUse() = runBlocking {
        val captured = password.copyOf()
        executor(settings(), FakeFolder(), password = captured) { chars ->
            assertArrayEquals(password, chars)
            ByteArray(1)
        }.execute()

        assertTrue(captured.all { it == '\u0000' })
    }

    @Test
    fun failedRunCarriesTheCause() = runBlocking {
        val run = executor(settings(), FakeFolder(), buildDocument = { throw IllegalStateException("db") }).execute()

        assertEquals("IllegalStateException: db", run.detail)
    }

    @Test
    fun cancellationPropagates() = runBlocking {
        val run = runCatching {
            executor(settings(), FakeFolder(), buildDocument = { throw CancellationException() }).execute()
        }

        assertTrue(run.exceptionOrNull() is CancellationException)
    }

    /** Confirma que o outcome de falha não apaga o config salvo. */
    @Test
    fun failedRunKeepsConfiguration() = runBlocking {
        val settings = settings()
        executor(settings, FakeFolder(failWithSecurityException = false), buildDocument = { throw IllegalStateException() }).execute()

        assertEquals(true, settings.snapshot().enabled)
    }

    private class FakeSettingsStore(initial: AutoBackupConfig) : AutoBackupSettingsStore {
        private val configFlow = MutableStateFlow(initial)
        private val lastRunFlow = MutableStateFlow<AutoBackupRun?>(null)

        override val config: Flow<AutoBackupConfig> = configFlow
        override val lastRun: Flow<AutoBackupRun?> = lastRunFlow
        override suspend fun snapshot(): AutoBackupConfig = configFlow.value
        override suspend fun setEnabled(enabled: Boolean) {
            configFlow.value = configFlow.value.copy(enabled = enabled)
        }
        override suspend fun setFolderUri(uri: String?) {
            configFlow.value = configFlow.value.copy(folderUri = uri)
        }
        override suspend fun setIntervalDays(days: Int) {
            configFlow.value = configFlow.value.copy(intervalDays = days)
        }
        override suspend fun recordRun(run: AutoBackupRun) {
            lastRunFlow.value = run
        }
    }

    private class FakeFolder(
        names: List<String> = emptyList(),
        private val failWithSecurityException: Boolean = false,
    ) : BackupFolder {
        private val names = names.toMutableList()
        val written = mutableMapOf<String, ByteArray>()
        val deleted = mutableListOf<String>()

        override suspend fun write(fileName: String, bytes: ByteArray) {
            if (failWithSecurityException) throw SecurityException("permissão expirada")
            written[fileName] = bytes
            names += fileName
        }

        override suspend fun listNames(): List<String> = names.toList()

        override suspend fun delete(fileName: String) {
            deleted += fileName
            names -= fileName
        }
    }
}
