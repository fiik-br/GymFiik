package com.gymfiik.app.data.backup

import androidx.room.withTransaction
import com.gymfiik.app.data.local.AppDatabase
import com.gymfiik.app.data.local.mappers.toDomain
import com.gymfiik.app.data.local.mappers.toEntity
import com.gymfiik.app.media.ExerciseImageStore
import com.gymfiik.app.repository.SettingsRepository
import java.io.IOException
import java.util.Base64
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/** Counts shown after a restore, so the user sees what came back. */
data class RestoreSummary(
    val exercises: Int,
    val templates: Int,
    val sessions: Int,
    val metrics: Int,
    val photos: Int,
    val accentApplied: Boolean,
)

/** A referenced photo cannot be included without making a partial backup. */
class BackupPhotoUnavailableException :
    IOException("Uma foto referenciada não pôde ser lida")

/**
 * Encrypted backup of everything the app stores locally: all seven
 * tables plus the exercise photos and the selected accent color. The
 * document only opens with the password chosen at export time.
 *
 * Export reads rows and photo bytes in one Room transaction and validates
 * the complete snapshot before encrypting. Restore is replace-all by
 * design: it validates first, wipes/reinserts inside one Room transaction
 * and compensates new/old photo files around the commit. Device paths are
 * never carried over; a missing or extra photo rejects the whole payload.
 */
class BackupManager(
    private val database: AppDatabase,
    private val imageStore: ExerciseImageStore,
    private val settingsRepository: SettingsRepository,
    private val photoReader: (String) -> ByteArray? = imageStore::readStoredImage,
    private val accentWriter: suspend (Int) -> Unit = { settingsRepository.setAccentArgb(it) },
) {

    /** Builds the complete encrypted backup document. */
    suspend fun buildBackupDocument(password: CharArray): ByteArray =
        withContext(Dispatchers.IO) {
            val payload = database.withTransaction {
                val exerciseDao = database.exerciseDao()
                val exercises = exerciseDao.getAll().map { it.toDomain() }

                // A referenced photo is mandatory: silently skipping one would
                // announce a complete backup while losing user data.
                val photos = exercises.mapNotNull { it.photoUri }.distinct().map { path ->
                    val bytes = photoReader(path) ?: throw BackupPhotoUnavailableException()
                    BackupPhoto(
                        originalPath = path,
                        base64 = Base64.getEncoder().encodeToString(bytes),
                    )
                }

                BackupPayload(
                    version = 1,
                    exportedAt = System.currentTimeMillis(),
                    accentArgb = settingsRepository.accentArgb.first(),
                    exercises = exercises,
                    templates = database.workoutTemplateDao().getAllTemplates().map { it.toDomain() },
                    templateExercises = database.workoutTemplateDao()
                        .getAllTemplateExercises().map { it.toDomain() },
                    sessions = database.workoutSessionDao().getAllSessions().map { it.toDomain() },
                    sessionExercises = database.workoutSessionDao()
                        .getAllSessionExercises().map { it.toDomain() },
                    sets = database.workoutSessionDao().getAllSets().map { it.toDomain() },
                    metrics = database.bodyMetricDao().getAll().map { it.toDomain() },
                    photos = photos,
                )
            }
            validateBackupPayload(payload)
            return@withContext BackupCrypto.encrypt(payload.toJsonBytes(), password).also { document ->
                validateBackupDocumentSize(document.size)
            }
        }

    /**
     * Decrypts and validates a backup document without touching the
     * database — used between "senha correta" and the explicit
     * confirmation of the replace-all restore.
     */
    suspend fun decryptDocument(bytes: ByteArray, password: CharArray): BackupPayload =
        withContext(Dispatchers.IO) {
            parseBackupPayload(BackupCrypto.decrypt(bytes, password))
        }

    /** Applies a validated payload with rollback-safe photo cleanup. */
    suspend fun restorePayload(payload: BackupPayload): RestoreSummary =
        withContext(Dispatchers.IO) {
            validateBackupPayload(payload)
            val resolvedPayload = payload.withLegacySessionNames()
            val exerciseDao = database.exerciseDao()
            val previousPhotoPaths = exerciseDao.getAll().mapNotNull { it.photoUri }.toSet()
            val newPhotoPaths = mutableListOf<String>()
            var databaseCommitted = false

            try {
                val newPathByOld = payload.photos.associate { photo ->
                    val bytes = Base64.getDecoder().decode(photo.base64)
                    val path = imageStore.writeRestoredImage(bytes)
                    newPhotoPaths += path
                    photo.originalPath to path
                }
                val exercises = payload.exercises.map { exercise ->
                    exercise.copy(photoUri = exercise.photoUri?.let(newPathByOld::getValue))
                }

                val templateDao = database.workoutTemplateDao()
                val sessionDao = database.workoutSessionDao()
                val metricDao = database.bodyMetricDao()

                // Once this section starts, it finishes before cancellation can
                // resume the caller. The flag then tells cleanup whether the new
                // paths may be referenced by the committed database.
                withContext(NonCancellable) {
                    database.withTransaction {
                        sessionDao.deleteAllSets()
                        sessionDao.deleteAllSessionExercises()
                        sessionDao.deleteAllSessions()
                        templateDao.deleteAllTemplateExercises()
                        templateDao.deleteAllTemplates()
                        exerciseDao.deleteAll()
                        metricDao.deleteAll()

                        exercises.forEach { exerciseDao.insert(it.toEntity()) }
                        payload.templates.forEach { templateDao.insertTemplate(it.toEntity()) }
                        payload.templateExercises.forEach {
                            templateDao.insertTemplateExercise(it.toEntity())
                        }
                        resolvedPayload.sessions.forEach { sessionDao.insertSession(it.toEntity()) }
                        payload.sessionExercises.forEach {
                            sessionDao.insertSessionExercise(it.toEntity())
                        }
                        payload.sets.forEach { sessionDao.insertSet(it.toEntity()) }
                        payload.metrics.forEach { metricDao.insert(it.toEntity()) }
                    }
                    databaseCommitted = true
                }

                val retainedPaths = newPathByOld.values.toSet()
                (previousPhotoPaths - retainedPaths).forEach(imageStore::deleteIfExists)
                val accentApplied = try {
                    accentWriter(payload.accentArgb)
                    true
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    false
                }

                RestoreSummary(
                    exercises = exercises.size,
                    templates = payload.templates.size,
                    sessions = payload.sessions.size,
                    metrics = payload.metrics.size,
                    photos = newPathByOld.size,
                    accentApplied = accentApplied,
                )
            } catch (e: Exception) {
                if (!databaseCommitted) newPhotoPaths.forEach(imageStore::deleteIfExists)
                throw e
            }
        }
}
