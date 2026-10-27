package com.gymfiik.app.data.backup

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.gymfiik.app.data.local.AppDatabase
import com.gymfiik.app.data.local.entities.ExerciseEntity
import com.gymfiik.app.data.local.entities.WorkoutTemplateEntity
import com.gymfiik.app.data.local.entities.WorkoutTemplateExerciseEntity
import com.gymfiik.app.media.ExerciseImageStore
import com.gymfiik.app.repository.SettingsRepository
import com.gymfiik.app.ui.theme.AccentOptions
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * End-to-end backup contract on a real Room database:
 *  - a wrong password never touches the current data;
 *  - a tampered payload fails the GCM tag;
 *  - a valid document restores the rows, the photo bytes and the accent.
 */
@RunWith(AndroidJUnit4::class)
class BackupFlowInstrumentedTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val password = "SenhaForte123".toCharArray()

    private lateinit var database: AppDatabase
    private lateinit var imageStore: ExerciseImageStore
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var backupManager: BackupManager
    private val createdPhotos = mutableListOf<String>()

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        imageStore = ExerciseImageStore(context)
        settingsRepository = SettingsRepository(context)
        backupManager = BackupManager(database, imageStore, settingsRepository)
    }

    @After
    fun tearDown() {
        database.close()
        createdPhotos.forEach(imageStore::deleteIfExists)
        runBlocking { settingsRepository.setAccentArgb(AccentOptions.CYAN.argb) }
    }

    @Test
    fun wrongPasswordIsRejectedWithoutTouchingCurrentData() {
        val bytes = runBlocking { buildSampleBackup() }
        val before = runBlocking { database.exerciseDao().getAll() }

        val failure = assertThrows(InvalidBackupPasswordException::class.java) {
            runBlocking {
                backupManager.decryptDocument(bytes, "SenhaErrada456".toCharArray())
            }
        }

        assertEquals("Senha incorreta ou arquivo corrompido", failure.message)
        assertEquals(before, runBlocking { database.exerciseDao().getAll() })
    }

    @Test
    fun tamperedPayloadIsRejectedByGcm() {
        val bytes = runBlocking { buildSampleBackup() }
        val tampered = bytes.copyOf()
        val middle = tampered.size / 2
        tampered[middle] = (tampered[middle].toInt() xor 0x01).toByte()

        assertThrows(InvalidBackupPasswordException::class.java) {
            runBlocking { backupManager.decryptDocument(tampered, password.copyOf()) }
        }
    }

    @Test
    fun tamperedMagicHeaderIsReportedAsNotABackup() {
        val bytes = runBlocking { buildSampleBackup() }
        val tampered = bytes.copyOf()
        tampered[0] = 'X'.code.toByte()

        assertThrows(CorruptBackupException::class.java) {
            runBlocking { backupManager.decryptDocument(tampered, password.copyOf()) }
        }
    }

    @Test
    fun validBackupRestoresRowsPhotoAndAccent() {
        val bytes = runBlocking { buildSampleBackup() }
        val payload = runBlocking { backupManager.decryptDocument(bytes, password.copyOf()) }
        assertEquals(1, payload.photos.size)

        // Simulates data created after the backup: restore is replace-all.
        runBlocking {
            database.exerciseDao().insert(
                ExerciseEntity(
                    name = "Registro antigo",
                    primaryMuscleGroup = null,
                    equipment = null,
                    notes = null,
                    photoUri = null,
                    active = true,
                    createdAt = 1L,
                )
            )
        }

        val summary = runBlocking { backupManager.restorePayload(payload) }

        assertEquals(1, summary.exercises)
        assertEquals(1, summary.templates)
        assertEquals(1, summary.photos)
        val exercises = runBlocking { database.exerciseDao().getAll() }
        assertEquals(listOf("Supino reto"), exercises.map { it.name })
        val restored = exercises.single()
        restored.photoUri?.let { createdPhotos += it }
        assertTrue(
            "foto restaurada deve manter os bytes originais",
            imageStore.readStoredImage(restored.photoUri!!)!!.contentEquals(SAMPLE_PHOTO),
        )

        val template = runBlocking { database.workoutTemplateDao().getAllTemplates().single() }
        assertEquals("Ficha A", template.name)
        val lines = runBlocking {
            database.workoutTemplateDao().getTemplateExercises(template.id)
        }
        assertEquals(1, lines.size)
        assertEquals(restored.id, lines.single().exerciseId)

        assertEquals(
            AccentOptions.VIOLET.argb,
            runBlocking { settingsRepository.accentArgb.first() },
        )
    }

    private suspend fun buildSampleBackup(): ByteArray {
        val photoPath = imageStore.writeRestoredImage(SAMPLE_PHOTO)
        createdPhotos += photoPath

        val exerciseId = database.exerciseDao().insert(
            ExerciseEntity(
                name = "Supino reto",
                primaryMuscleGroup = "Peito",
                equipment = "Barra",
                notes = null,
                photoUri = photoPath,
                active = true,
                createdAt = 1_700_000_000_000L,
            )
        )
        val templateId = database.workoutTemplateDao().insertTemplate(
            WorkoutTemplateEntity(
                name = "Ficha A",
                notes = null,
                active = true,
                createdAt = 1_700_000_000_000L,
                updatedAt = 1_700_000_000_000L,
            )
        )
        database.workoutTemplateDao().insertTemplateExercise(
            WorkoutTemplateExerciseEntity(
                templateId = templateId,
                exerciseId = exerciseId,
                orderIndex = 0,
                targetSets = 3,
                targetRepsMin = 8,
                targetRepsMax = 12,
                restSeconds = 90,
                notes = null,
            )
        )
        settingsRepository.setAccentArgb(AccentOptions.VIOLET.argb)
        return backupManager.buildBackupDocument(password.copyOf())
    }

    private companion object {
        val SAMPLE_PHOTO = byteArrayOf(
            0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(),
            0x00, 0x10, 0x4A, 0x46, 0x49, 0x46, 0x00, 0x01,
        )
    }
}
