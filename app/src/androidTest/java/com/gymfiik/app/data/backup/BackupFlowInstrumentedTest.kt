package com.gymfiik.app.data.backup

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.gymfiik.app.data.local.AppDatabase
import com.gymfiik.app.data.local.entities.ExerciseEntity
import com.gymfiik.app.data.local.entities.WorkoutSessionEntity
import com.gymfiik.app.data.local.entities.WorkoutTemplateEntity
import com.gymfiik.app.data.local.entities.WorkoutTemplateExerciseEntity
import com.gymfiik.app.media.ExerciseImageStore
import com.gymfiik.app.media.ProfileImageKind
import com.gymfiik.app.media.ProfileImageStore
import com.gymfiik.app.repository.SettingsRepository
import com.gymfiik.app.ui.theme.AccentOptions
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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
    private lateinit var profileImageStore: ProfileImageStore
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var backupManager: BackupManager
    private val createdPhotos = mutableListOf<String>()
    private val createdProfileImages = mutableListOf<String>()

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        imageStore = ExerciseImageStore(context)
        profileImageStore = ProfileImageStore(context)
        settingsRepository = SettingsRepository(context)
        runBlocking {
            settingsRepository.setProfilePhotoPath(null)
            settingsRepository.setProfileBannerPath(null)
        }
        backupManager = BackupManager(
            database = database,
            imageStore = imageStore,
            settingsRepository = settingsRepository,
            profileImageStore = profileImageStore,
        )
    }

    @After
    fun tearDown() {
        database.close()
        createdPhotos.forEach(imageStore::deleteIfExists)
        createdProfileImages.forEach(profileImageStore::delete)
        runBlocking {
            settingsRepository.profilePhotoPath.first()?.let(profileImageStore::delete)
            settingsRepository.profileBannerPath.first()?.let(profileImageStore::delete)
            settingsRepository.setProfilePhotoPath(null)
            settingsRepository.setProfileBannerPath(null)
            settingsRepository.setAccentArgb(AccentOptions.CYAN.argb)
        }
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
        assertFalse(
            "foto antiga sem referência deve ser removida após o commit",
            File(payload.photos.single().originalPath).exists(),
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

    @Test
    fun failedRestoreRollsBackRowsAndDeletesOnlyNewPhotos() {
        val bytes = runBlocking { buildSampleBackup() }
        val payload = runBlocking { backupManager.decryptDocument(bytes, password.copyOf()) }
        val beforeRows = runBlocking { database.exerciseDao().getAll() }
        val imageDirectory = File(context.filesDir, "exercise_images")
        val beforeFiles = imageDirectory.listFiles()?.map { it.name }?.toSet().orEmpty()
        val sqlite = database.openHelper.writableDatabase
        sqlite.execSQL(
            "CREATE TRIGGER fail_restore_photo BEFORE INSERT ON exercises " +
                "WHEN NEW.name = 'Supino reto' BEGIN SELECT RAISE(ABORT, 'injected'); END;",
        )

        try {
            assertThrows(Exception::class.java) {
                runBlocking { backupManager.restorePayload(payload) }
            }
            assertEquals(beforeRows, runBlocking { database.exerciseDao().getAll() })
            val afterFiles = imageDirectory.listFiles()?.map { it.name }?.toSet().orEmpty()
            assertTrue("fotos órfãs após rollback: ${afterFiles - beforeFiles}", beforeFiles == afterFiles)
            assertTrue(File(payload.photos.single().originalPath).isFile)
        } finally {
            sqlite.execSQL("DROP TRIGGER IF EXISTS fail_restore_photo")
            val afterFiles = imageDirectory.listFiles()?.map { it.name }?.toSet().orEmpty()
            (afterFiles - beforeFiles).forEach { name -> File(imageDirectory, name).delete() }
        }
    }

    @Test
    fun restoreRejectsIncompletePhotoSetBeforeTouchingCurrentData() {
        val bytes = runBlocking { buildSampleBackup() }
        val incomplete = runBlocking {
            backupManager.decryptDocument(bytes, password.copyOf())
        }.copy(photos = emptyList())
        val beforeRows = runBlocking { database.exerciseDao().getAll() }

        assertThrows(CorruptBackupException::class.java) {
            runBlocking { backupManager.restorePayload(incomplete) }
        }
        assertEquals(beforeRows, runBlocking { database.exerciseDao().getAll() })
    }

    @Test
    fun exportDoesNotInterleaveDatabaseWritesWithPhotoReads() = runBlocking<Unit> {
        runBlocking { buildSampleBackup() }
        val photoReadStarted = CompletableDeferred<Unit>()
        val finishPhotoRead = CompletableDeferred<Unit>()
        val manager = BackupManager(
            database = database,
            imageStore = imageStore,
            settingsRepository = settingsRepository,
            profileImageStore = profileImageStore,
            photoReader = { path ->
                val bytes = imageStore.readStoredImage(path)
                photoReadStarted.complete(Unit)
                runBlocking { finishPhotoRead.await() }
                bytes
            },
        )
        val exportJob: Deferred<ByteArray> = async(Dispatchers.IO) {
            manager.buildBackupDocument(password.copyOf())
        }
        photoReadStarted.await()
        val writeStarted = CompletableDeferred<Unit>()
        val writeJob = launch(Dispatchers.IO) {
            writeStarted.complete(Unit)
            database.workoutSessionDao().insertSession(
                WorkoutSessionEntity(
                    templateId = null,
                    startedAt = 2_000_000_000_000L,
                    finishedAt = 2_000_000_100_000L,
                    notes = null,
                )
            )
        }
        writeStarted.await()

        val writeInterleaved = withTimeoutOrNull(500) { writeJob.join() } != null

        assertFalse("escrita entrou no meio do snapshot", writeInterleaved)
        finishPhotoRead.complete(Unit)
        val document = exportJob.await()
        writeJob.join()
        validateBackupPayload(manager.decryptDocument(document, password.copyOf()))
    }

    @Test
    fun accentFailureDoesNotMisreportCommittedRestoreAsTotalFailure() {
        val bytes = runBlocking { buildSampleBackup() }
        val payload = runBlocking { backupManager.decryptDocument(bytes, password.copyOf()) }
        val manager = BackupManager(
            database = database,
            imageStore = imageStore,
            settingsRepository = settingsRepository,
            profileImageStore = profileImageStore,
            accentWriter = { throw IOException("Falha de DataStore injetada") },
        )

        val summary = runBlocking { manager.restorePayload(payload) }

        assertFalse(summary.accentApplied)
        val restored = runBlocking { database.exerciseDao().getAll().single() }
        restored.photoUri?.let { createdPhotos += it }
        assertEquals("Supino reto", restored.name)
        assertTrue(imageStore.readStoredImage(restored.photoUri!!)!!.contentEquals(SAMPLE_PHOTO))
    }

    @Test
    fun profileFailureDoesNotMisreportCommittedRestoreAsTotalFailure() {
        val photoPath = createProfileImage("keep-photo", SAMPLE_PROFILE_PHOTO)
        val bannerPath = createProfileImage("keep-banner", SAMPLE_PROFILE_BANNER)
        runBlocking {
            settingsRepository.setProfilePhotoPath(photoPath)
            settingsRepository.setProfileBannerPath(bannerPath)
        }
        val payload = runBlocking {
            val document = buildSampleBackup()
            backupManager.decryptDocument(document, password.copyOf())
        }
        val manager = BackupManager(
            database = database,
            imageStore = imageStore,
            settingsRepository = settingsRepository,
            profileImageStore = profileImageStore,
            profileImageWriter = { _, _ ->
                throw IOException("Falha de escrita de perfil injetada")
            },
        )

        val summary = runBlocking { manager.restorePayload(payload) }

        assertFalse("o perfil não foi aplicado", summary.profileApplied)
        assertTrue("a cor continua sendo aplicada", summary.accentApplied)
        assertEquals(photoPath, runBlocking { settingsRepository.profilePhotoPath.first() })
        assertEquals(bannerPath, runBlocking { settingsRepository.profileBannerPath.first() })
        val restored = runBlocking { database.exerciseDao().getAll().single() }
        restored.photoUri?.let(createdPhotos::add)
        assertEquals("Supino reto", restored.name)
        assertTrue(imageStore.readStoredImage(restored.photoUri!!)!!.contentEquals(SAMPLE_PHOTO))
    }

    @Test
    fun profileFailureAfterFirstWriteRestoresPreviousPreferencesAndDeletesNewFile() {
        val previousPhotoPath = createProfileImage("old-photo", SAMPLE_PROFILE_PHOTO)
        val previousBannerPath = createProfileImage("old-banner", SAMPLE_PROFILE_BANNER)
        runBlocking {
            settingsRepository.setProfilePhotoPath(previousPhotoPath)
            settingsRepository.setProfileBannerPath(previousBannerPath)
        }
        val payload = runBlocking {
            val document = buildSampleBackup()
            backupManager.decryptDocument(document, password.copyOf())
        }
        var writes = 0
        var firstWrittenPath: String? = null
        val manager = BackupManager(
            database = database,
            imageStore = imageStore,
            settingsRepository = settingsRepository,
            profileImageStore = profileImageStore,
            profileImageWriter = { bytes, kind ->
                if (writes++ == 0) {
                    profileImageStore.writeRestoredImage(bytes, kind).also { firstWrittenPath = it }
                } else {
                    throw IOException("Falha na segunda imagem do perfil injetada")
                }
            },
        )

        val summary = runBlocking { manager.restorePayload(payload) }

        assertFalse(summary.profileApplied)
        assertEquals(2, writes)
        assertNotNull(firstWrittenPath)
        assertFalse("arquivo escrito antes da falha deve ser removido", File(firstWrittenPath!!).exists())
        assertEquals(previousPhotoPath, runBlocking { settingsRepository.profilePhotoPath.first() })
        assertEquals(previousBannerPath, runBlocking { settingsRepository.profileBannerPath.first() })
        assertTrue(
            profileImageStore.read(previousPhotoPath, ProfileImageKind.PHOTO)!!
                .contentEquals(SAMPLE_PROFILE_PHOTO),
        )
    }

    @Test
    fun exportFailsWhenAReferencedPhotoCannotBeRead() {
        val missingPath = File(context.filesDir, "exercise_images/missing-photo.jpg").path
        runBlocking {
            database.exerciseDao().insert(
                ExerciseEntity(
                    name = "Exercício sem foto",
                    primaryMuscleGroup = null,
                    equipment = null,
                    notes = null,
                    photoUri = missingPath,
                    active = true,
                    createdAt = 1L,
                )
            )
        }

        assertThrows(IOException::class.java) {
            runBlocking { backupManager.buildBackupDocument(password.copyOf()) }
        }
    }

    @Test
    fun profileImagesAreIncludedInEncryptedBackup() {
        val photoPath = createProfileImage("photo", SAMPLE_PROFILE_PHOTO)
        val bannerPath = createProfileImage("banner", SAMPLE_PROFILE_BANNER)
        runBlocking {
            settingsRepository.setProfilePhotoPath(photoPath)
            settingsRepository.setProfileBannerPath(bannerPath)
        }

        val payload = runBlocking {
            val document = buildSampleBackup()
            backupManager.decryptDocument(document, password.copyOf())
        }

        assertEquals(
            BackupProfile(
                photo = BackupImage("cGhvdG8="),
                banner = BackupImage("YmFubmVy"),
            ),
            payload.profile,
        )
    }

    @Test
    fun profileRestoreReplacesCurrentImagesAndRemovesAbsentFields() {
        val previousPhotoPath = createProfileImage("old-photo", "old photo".toByteArray())
        val previousBannerPath = createProfileImage("old-banner", "old banner".toByteArray())
        runBlocking {
            settingsRepository.setProfilePhotoPath(previousPhotoPath)
            settingsRepository.setProfileBannerPath(previousBannerPath)
        }
        val payload = runBlocking {
            val document = buildSampleBackup()
            backupManager.decryptDocument(document, password.copyOf())
        }.copy(
            profile = BackupProfile(photo = BackupImage("cGhvdG8="), banner = null),
        )

        runBlocking { backupManager.restorePayload(payload) }

        val restoredPhotoPath = runBlocking { settingsRepository.profilePhotoPath.first() }
        val restoredBannerPath = runBlocking { settingsRepository.profileBannerPath.first() }
        assertNotNull(restoredPhotoPath)
        assertNotEquals(previousPhotoPath, restoredPhotoPath)
        assertNull(restoredBannerPath)
        assertTrue(
            profileImageStore.read(restoredPhotoPath!!, ProfileImageKind.PHOTO)!!
                .contentEquals(SAMPLE_PROFILE_PHOTO),
        )
        assertFalse(File(previousPhotoPath).exists())
        assertFalse(File(previousBannerPath).exists())
        createdProfileImages += restoredPhotoPath
    }

    @Test
    fun backupWithoutProfilePreservesCurrentImages() {
        val payload = runBlocking {
            val document = buildSampleBackup()
            backupManager.decryptDocument(document, password.copyOf())
        }.copy(profile = null)
        val currentPhotoPath = createProfileImage("current-photo", SAMPLE_PROFILE_PHOTO)
        val currentBannerPath = createProfileImage("current-banner", SAMPLE_PROFILE_BANNER)
        runBlocking {
            settingsRepository.setProfilePhotoPath(currentPhotoPath)
            settingsRepository.setProfileBannerPath(currentBannerPath)
        }

        runBlocking { backupManager.restorePayload(payload) }

        assertEquals(currentPhotoPath, runBlocking { settingsRepository.profilePhotoPath.first() })
        assertEquals(currentBannerPath, runBlocking { settingsRepository.profileBannerPath.first() })
        assertTrue(
            profileImageStore.read(currentPhotoPath, ProfileImageKind.PHOTO)!!
                .contentEquals(SAMPLE_PROFILE_PHOTO),
        )
        assertTrue(
            profileImageStore.read(currentBannerPath, ProfileImageKind.BANNER)!!
                .contentEquals(SAMPLE_PROFILE_BANNER),
        )
    }

    @Test
    fun exportFailsWhenAReferencedProfileImageCannotBeRead() {
        val missingPath = File(
            context.filesDir,
            "profile_images/missing-profile-${System.nanoTime()}.jpg",
        ).path
        runBlocking { settingsRepository.setProfilePhotoPath(missingPath) }

        assertThrows(BackupPhotoUnavailableException::class.java) {
            runBlocking { backupManager.buildBackupDocument(password.copyOf()) }
        }
    }

    private fun createProfileImage(prefix: String, bytes: ByteArray): String {
        val directory = File(context.filesDir, "profile_images")
        assertTrue(directory.isDirectory || directory.mkdirs())
        val file = File(directory, "$prefix-${System.nanoTime()}.jpg")
        file.writeBytes(bytes)
        createdProfileImages += file.absolutePath
        return file.absolutePath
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
        val SAMPLE_PROFILE_PHOTO = "photo".toByteArray()
        val SAMPLE_PROFILE_BANNER = "banner".toByteArray()
        val SAMPLE_PHOTO = byteArrayOf(
            0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(),
            0x00, 0x10, 0x4A, 0x46, 0x49, 0x46, 0x00, 0x01,
        )
    }
}
