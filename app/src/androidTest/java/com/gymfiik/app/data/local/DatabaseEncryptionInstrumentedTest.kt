package com.gymfiik.app.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.gymfiik.app.data.local.entities.ExerciseEntity
import com.gymfiik.app.data.local.entities.WorkoutTemplateEntity
import com.gymfiik.app.data.local.entities.WorkoutTemplateExerciseEntity
import kotlinx.coroutines.runBlocking
import net.zetetic.database.sqlcipher.SQLiteDatabase
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/**
 * End-to-end upgrade test: a database created before SQLCipher (plaintext
 * SQLite) must be converted in place, keeping every row and the
 * `user_version` Room relies on.
 */
@RunWith(AndroidJUnit4::class)
class DatabaseEncryptionInstrumentedTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val databaseName = "migration_test_${UUID.randomUUID()}.db"
    private val databaseFile: File get() = context.getDatabasePath(databaseName)
    private val temporaryFile: File
        get() = File(databaseFile.parentFile, databaseFile.name + ".encrypting")
    private val passphrase = ByteArray(32) { (it + 1).toByte() }

    @Before
    fun cleanState() {
        DatabaseEncryption.loadLibrary()
        context.deleteDatabase(databaseName)
        temporaryFile.delete()
    }

    @After
    fun removeDatabase() {
        context.deleteDatabase(databaseName)
        listOf("", "-wal", "-shm", "-journal").forEach { suffix ->
            File(temporaryFile.path + suffix).delete()
        }
    }

    @Test
    fun plaintextDatabaseIsMigratedPreservingDataAndVersion() {
        runBlocking {
            val plaintext =
                Room.databaseBuilder(context, AppDatabase::class.java, databaseName).build()
            val exerciseId = plaintext.exerciseDao().insert(
                ExerciseEntity(
                    name = "Supino reto",
                    primaryMuscleGroup = "Peito",
                    equipment = "Barra",
                    notes = null,
                    photoUri = null,
                    active = true,
                    createdAt = 1_700_000_000_000
                )
            )
            val templateId = plaintext.workoutTemplateDao().insertTemplate(
                WorkoutTemplateEntity(
                    name = "Ficha A",
                    notes = "Treino de força",
                    active = true,
                    createdAt = 1_700_000_000_000,
                    updatedAt = 1_700_000_000_000
                )
            )
            plaintext.workoutTemplateDao().insertTemplateExercise(
                WorkoutTemplateExerciseEntity(
                    templateId = templateId,
                    exerciseId = exerciseId,
                    orderIndex = 0,
                    targetSets = 3,
                    targetRepsMin = 8,
                    targetRepsMax = 12,
                    restSeconds = 90,
                    notes = null
                )
            )
            plaintext.close()

            assertTrue(isPlaintextSqliteDatabase(databaseFile))

            DatabaseEncryption.migrateIfNeeded(context, databaseName, passphrase)

            assertTrue(databaseFile.isFile)
            assertFalse(isPlaintextSqliteDatabase(databaseFile))
            assertFalse(temporaryFile.exists())
            SIDECAR_SUFFIXES.forEach { suffix ->
                assertFalse(File(databaseFile.path + suffix).exists())
                assertFalse(File(temporaryFile.path + suffix).exists())
            }

            val encrypted = Room.databaseBuilder(context, AppDatabase::class.java, databaseName)
                .openHelperFactory(SupportOpenHelperFactory(passphrase))
                .build()
            try {
                val exercises = encrypted.exerciseDao().getAll()
                assertEquals(1, exercises.size)
                assertEquals("Supino reto", exercises.first().name)

                val templates = encrypted.workoutTemplateDao().getAllTemplates()
                assertEquals(1, templates.size)
                assertEquals("Ficha A", templates.first().name)
                assertEquals("Treino de força", templates.first().notes)

                val lines = encrypted.workoutTemplateDao().getTemplateExercises(templateId)
                assertEquals(1, lines.size)
                assertEquals(exerciseId, lines.first().exerciseId)
                assertEquals(3, lines.first().targetSets)
            } finally {
                encrypted.close()
            }
        }
    }

    @Test
    fun wrongPassphraseCannotReadMigratedDatabase() {
        runBlocking {
            val plaintext =
                Room.databaseBuilder(context, AppDatabase::class.java, databaseName).build()
            plaintext.exerciseDao().insert(
                ExerciseEntity(
                    name = "Agachamento",
                    primaryMuscleGroup = "Pernas",
                    equipment = "Barra",
                    notes = null,
                    photoUri = null,
                    active = true,
                    createdAt = 1_700_000_000_000
                )
            )
            plaintext.close()

            DatabaseEncryption.migrateIfNeeded(context, databaseName, passphrase)

            val wrongKey = ByteArray(32) { 42 }
            assertThrows(Exception::class.java) {
                val wrongDatabase = SQLiteDatabase.openDatabase(
                    databaseFile.path,
                    wrongKey,
                    null as SQLiteDatabase.CursorFactory?,
                    SQLiteDatabase.OPEN_READONLY,
                    null
                )
                try {
                    wrongDatabase.query("SELECT name FROM exercises").use { cursor ->
                        cursor.moveToFirst()
                    }
                } finally {
                    wrongDatabase.close()
                }
            }
        }
    }

    @Test
    fun interruptedMigrationIsRecoveredOnNextLaunch() {
        // Simulates a crash after the plaintext file was deleted but before
        // the verified encrypted file was renamed into place.
        temporaryFile.parentFile?.mkdirs()
        temporaryFile.writeBytes(ByteArray(64) { (it * 17 + 3).toByte() })
        val plaintextWal = File(databaseFile.path + "-wal").apply { writeText("plaintext-wal") }

        DatabaseEncryption.migrateIfNeeded(context, databaseName, passphrase)

        assertTrue(databaseFile.isFile)
        assertFalse(temporaryFile.exists())
        assertFalse("WAL plaintext sobreviveu à recuperação", plaintextWal.exists())
    }

    @Test
    fun failedMigrationCleansTemporaryFilesAndPreservesPlaintext() {
        databaseFile.parentFile?.mkdirs()
        val plaintextBytes = "SQLite format 3\u0000".toByteArray() + ByteArray(64) { 7 }
        databaseFile.writeBytes(plaintextBytes)
        temporaryFile.writeText("incomplete")
        SIDECAR_SUFFIXES.forEach { suffix ->
            File(temporaryFile.path + suffix).writeText("stale-$suffix")
        }

        assertThrows(Exception::class.java) {
            DatabaseEncryption.migrateIfNeeded(context, databaseName, passphrase)
        }

        assertArrayEquals(plaintextBytes, databaseFile.readBytes())
        assertFalse(temporaryFile.exists())
        SIDECAR_SUFFIXES.forEach { suffix ->
            assertFalse(File(temporaryFile.path + suffix).exists())
        }
    }

    @Test
    fun unreadableDatabaseIsArchivedWithSidecarsAndNotDeleted() {
        val mainBytes = "encrypted-main".toByteArray()
        val sidecars = mapOf(
            "-wal" to "wal-bytes".toByteArray(),
            "-shm" to "shm-bytes".toByteArray(),
            "-journal" to "journal-bytes".toByteArray(),
        )
        databaseFile.parentFile?.mkdirs()
        databaseFile.writeBytes(mainBytes)
        sidecars.forEach { (suffix, bytes) ->
            File(databaseFile.path + suffix).writeBytes(bytes)
        }

        val archived = DatabaseEncryption.archiveUnreadableDatabase(context, databaseName)

        try {
            assertNotNull(archived)
            assertArrayEquals(mainBytes, archived!!.readBytes())
            // The original paths are free for a fresh database, but every
            // byte was preserved under filesDir/database_recovery.
            assertFalse(databaseFile.exists())
            sidecars.forEach { (suffix, bytes) ->
                val original = File(databaseFile.path + suffix)
                val preserved = File(archived.path + suffix)
                assertFalse(original.exists())
                assertTrue(preserved.isFile)
                assertArrayEquals(bytes, preserved.readBytes())
            }
        } finally {
            archived?.let { file ->
                listOf("", "-wal", "-shm", "-journal").forEach { suffix ->
                    File(file.path + suffix).delete()
                }
            }
        }
    }

    @Test
    fun interruptedArchiveRetryKeepsMainAndSidecarsTogether() {
        databaseFile.parentFile?.mkdirs()
        databaseFile.writeText("encrypted-main")
        File(databaseFile.path + "-wal").writeText("wal")
        File(databaseFile.path + "-shm").writeText("shm")
        val now = 1_700_000_000_000L
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date(now))
        val recoveryDirectory = File(context.filesDir, "database_recovery")
        val baseName = "gymfiik-$stamp.db"
        val blockedShm = File(recoveryDirectory, baseName + "-shm")
        recoveryDirectory.mkdirs()
        blockedShm.mkdirs()
        var archived: File? = null

        try {
            assertThrows(IllegalStateException::class.java) {
                DatabaseEncryption.archiveUnreadableDatabase(context, databaseName) { now }
            }
            assertTrue(databaseFile.isFile)
            assertTrue(File(recoveryDirectory, baseName + "-wal").isFile)
            assertTrue(blockedShm.delete())

            archived = DatabaseEncryption.archiveUnreadableDatabase(context, databaseName) { now }

            assertEquals(baseName, archived?.name)
            assertEquals("encrypted-main", archived?.readText())
            assertEquals("wal", File(archived!!.path + "-wal").readText())
            assertEquals("shm", File(archived.path + "-shm").readText())
        } finally {
            listOf("", "-wal", "-shm", "-journal").forEach { suffix ->
                File(recoveryDirectory, baseName + suffix).delete()
                archived?.let { file -> File(file.path + suffix).delete() }
            }
            blockedShm.delete()
        }
    }

    @Test
    fun leftoverTemporarySidecarsAreRemovedWhenDatabaseIsAlreadyEncrypted() {
        runBlocking {
            Room.databaseBuilder(context, AppDatabase::class.java, databaseName).build().close()
        }
        DatabaseEncryption.migrateIfNeeded(context, databaseName, passphrase)

        // Simulates a crash after the verified file was renamed but before
        // the temporary sidecars were deleted.
        SIDECAR_SUFFIXES.forEach { suffix ->
            File(temporaryFile.path + suffix).writeText("stale-$suffix")
        }

        DatabaseEncryption.migrateIfNeeded(context, databaseName, passphrase)

        assertFalse(temporaryFile.exists())
        SIDECAR_SUFFIXES.forEach { suffix ->
            assertFalse(File(temporaryFile.path + suffix).exists())
        }
    }

    @Test
    fun migrationReadsRowsFromPlaintextWalAndDeletesTheSidecar() {
        runBlocking {
            val plaintext = Room.databaseBuilder(context, AppDatabase::class.java, databaseName)
                .build()
            plaintext.exerciseDao().insert(
                ExerciseEntity(
                    name = "Antes do WAL",
                    primaryMuscleGroup = null,
                    equipment = null,
                    notes = null,
                    photoUri = null,
                    active = true,
                    createdAt = 1_700_000_000_000
                )
            )
            plaintext.close()
        }

        // Writes a row that stays only in the plaintext -wal file, then
        // copies main+wal before closing (close would checkpoint/remove it).
        val raw = android.database.sqlite.SQLiteDatabase.openDatabase(
            databaseFile.path,
            null,
            android.database.sqlite.SQLiteDatabase.OPEN_READWRITE,
        )
        raw.rawQuery("PRAGMA journal_mode=WAL", null).use { it.moveToFirst() }
        raw.rawQuery("PRAGMA wal_autocheckpoint=0", null).use { it.moveToFirst() }
        raw.execSQL(
            "INSERT INTO exercises " +
                "(name, primaryMuscleGroup, equipment, notes, photoUri, active, createdAt) " +
                "VALUES ('Somente no WAL', NULL, NULL, NULL, NULL, 1, 42)"
        )
        val walFile = File(databaseFile.path + "-wal")
        assertTrue("o SQLite deveria manter o WAL até o checkpoint", walFile.isFile)
        val mainCopy = databaseFile.readBytes()
        val walCopy = walFile.readBytes()
        raw.close()
        databaseFile.writeBytes(mainCopy)
        File(databaseFile.path + "-wal").writeBytes(walCopy)
        File(databaseFile.path + "-shm").delete()

        DatabaseEncryption.migrateIfNeeded(context, databaseName, passphrase)

        val encrypted = Room.databaseBuilder(context, AppDatabase::class.java, databaseName)
            .openHelperFactory(SupportOpenHelperFactory(passphrase))
            .build()
        try {
            runBlocking {
                val names = encrypted.exerciseDao().getAll().map { it.name }
                assertEquals(listOf("Antes do WAL", "Somente no WAL"), names)
            }
        } finally {
            encrypted.close()
        }
        assertFalse(File(databaseFile.path + "-wal").exists())
        assertFalse(File(databaseFile.path + "-shm").exists())
        assertFalse(File(databaseFile.path + "-journal").exists())
    }

    private companion object {
        val SIDECAR_SUFFIXES = listOf("-wal", "-shm", "-journal")
    }
}
