package com.gymfiik.app.data.backup

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.gymfiik.app.GymFiikApplication
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Fim a fim do executor com o BackupManager real e uma pasta em memória:
 * isola falhas de banco/payload das falhas do provedor SAF.
 */
@RunWith(AndroidJUnit4::class)
class AutoBackupExecutorInstrumentedTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun realBackupManagerAndExecutorProduceAWrittenFile() = runBlocking {
        val app = context.applicationContext as GymFiikApplication
        val container = app.container

        // O gerador do backup manual deve funcionar no banco real.
        val bytes = container.backupManager.buildBackupDocument("GymF77k!".toCharArray())
        assertTrue("payload vazio", bytes.size > 10)

        val settings = InMemorySettingsStore(
            AutoBackupConfig(enabled = true, folderUri = "memory://tree", intervalDays = 7),
        )
        val folder = InMemoryFolder()
        val run = AutoBackupExecutor(
            settings = settings,
            passwordProvider = { "GymF77k!".toCharArray() },
            folderFactory = { folder },
            buildDocument = container.backupManager::buildBackupDocument,
            today = { LocalDate.of(2026, 12, 2) },
        ).execute()

        assertEquals(AutoBackupOutcome.SUCCESS, run.outcome)
        assertEquals("gymfiik-backup-2026-12-02.gfk", run.fileName)
        assertEquals(setOf(run.fileName), folder.written.keys)
        assertTrue(folder.written.values.first().size > 10)
    }

    private class InMemorySettingsStore(initial: AutoBackupConfig) : AutoBackupSettingsStore {
        private val configFlow = MutableStateFlow(initial)
        override val config: Flow<AutoBackupConfig> = configFlow
        override val lastRun: Flow<AutoBackupRun?> = MutableStateFlow(null)
        override suspend fun snapshot() = configFlow.value
        override suspend fun setEnabled(enabled: Boolean) {
            configFlow.value = configFlow.value.copy(enabled = enabled)
        }
        override suspend fun setFolderUri(uri: String?) {}
        override suspend fun setIntervalDays(days: Int) {}
        override suspend fun recordRun(run: AutoBackupRun) {}
    }

    private class InMemoryFolder : BackupFolder {
        val written = mutableMapOf<String, ByteArray>()
        override suspend fun write(fileName: String, bytes: ByteArray) {
            written[fileName] = bytes
        }
        override suspend fun listNames(): List<String> = written.keys.toList()
        override suspend fun delete(fileName: String) {
            written.remove(fileName)
        }
    }
}
