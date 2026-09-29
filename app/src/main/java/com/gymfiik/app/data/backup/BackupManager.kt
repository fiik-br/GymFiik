package com.gymfiik.app.data.backup

import android.util.Base64
import androidx.room.withTransaction
import com.gymfiik.app.data.local.AppDatabase
import com.gymfiik.app.data.local.mappers.toDomain
import com.gymfiik.app.data.local.mappers.toEntity
import com.gymfiik.app.media.ExerciseImageStore
import com.gymfiik.app.repository.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/** Counts shown after a restore, so the user sees what came back. */
data class RestoreSummary(
    val exercises: Int,
    val templates: Int,
    val sessions: Int,
    val metrics: Int,
    val photos: Int,
)

/**
 * Encrypted backup of everything the app stores locally: all seven
 * tables plus the exercise photos and the selected accent color. The
 * document only opens with the password chosen at export time.
 *
 * Export reads the whole database through the DAOs, embeds every
 * stored photo (base64) and encrypts the JSON payload (AES-256-GCM
 * via [BackupCrypto]). Restore is replace-all by design: it wipes the
 * current data inside one Room transaction, re-inserts rows with their
 * original ids (parents before children — FKs are NO_ACTION), rewrites
 * the photos into fresh internal files (device paths never match) and
 * applies the backed-up accent. Any failure rolls back, so the
 * previous data of the device survives a bad import.
 */
class BackupManager(
    private val database: AppDatabase,
    private val imageStore: ExerciseImageStore,
    private val settingsRepository: SettingsRepository,
) {

    /** Builds the complete encrypted backup document. */
    suspend fun buildBackupDocument(password: CharArray): ByteArray =
        withContext(Dispatchers.IO) {
            val exerciseDao = database.exerciseDao()
            val templateDao = database.workoutTemplateDao()
            val sessionDao = database.workoutSessionDao()
            val metricDao = database.bodyMetricDao()

            val exercises = exerciseDao.getAll().map { it.toDomain() }

            // One photo per distinct stored path; unreadable files are skipped.
            val photos = exercises.mapNotNull { exercise ->
                exercise.photoUri?.let { path ->
                    imageStore.readStoredImage(path)?.let { bytes ->
                        BackupPhoto(
                            originalPath = path,
                            base64 = Base64.encodeToString(bytes, Base64.NO_WRAP),
                        )
                    }
                }
            }.distinctBy { it.originalPath }

            val accentArgb = settingsRepository.accentArgb.first()

            val payload = BackupPayload(
                version = 1,
                exportedAt = System.currentTimeMillis(),
                accentArgb = accentArgb,
                exercises = exercises,
                templates = templateDao.getAllTemplates().map { it.toDomain() },
                templateExercises = templateDao.getAllTemplateExercises().map { it.toDomain() },
                sessions = sessionDao.getAllSessions().map { it.toDomain() },
                sessionExercises = sessionDao.getAllSessionExercises().map { it.toDomain() },
                sets = sessionDao.getAllSets().map { it.toDomain() },
                metrics = metricDao.getAll().map { it.toDomain() },
                photos = photos,
            )
            BackupCrypto.encrypt(payload.toJsonBytes(), password)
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

    /**
     * Applies a decrypted payload: replace-all, transactional, then the
     * accent color. Returns what was restored.
     */
    suspend fun restorePayload(payload: BackupPayload): RestoreSummary =
        withContext(Dispatchers.IO) {
            // Photos first: exercises get the NEW local paths before insert.
            val newPathByOld = payload.photos.associate { photo ->
                photo.originalPath to
                    imageStore.writeRestoredImage(Base64.decode(photo.base64, Base64.NO_WRAP))
            }
            val exercises = payload.exercises.map { exercise ->
                newPathByOld[exercise.photoUri]?.let { newPath ->
                    exercise.copy(photoUri = newPath)
                } ?: exercise
            }

            val exerciseDao = database.exerciseDao()
            val templateDao = database.workoutTemplateDao()
            val sessionDao = database.workoutSessionDao()
            val metricDao = database.bodyMetricDao()

            database.withTransaction {
                // Wipe children before parents (FKs are NO_ACTION).
                sessionDao.deleteAllSets()
                sessionDao.deleteAllSessionExercises()
                sessionDao.deleteAllSessions()
                templateDao.deleteAllTemplateExercises()
                templateDao.deleteAllTemplates()
                exerciseDao.deleteAll()
                metricDao.deleteAll()

                // Insert parents before children, ids preserved so the
                // copied session/template rows keep pointing correctly.
                exercises.forEach { exerciseDao.insert(it.toEntity()) }
                payload.templates.forEach { templateDao.insertTemplate(it.toEntity()) }
                payload.templateExercises.forEach {
                    templateDao.insertTemplateExercise(it.toEntity())
                }
                payload.sessions.forEach { sessionDao.insertSession(it.toEntity()) }
                payload.sessionExercises.forEach {
                    sessionDao.insertSessionExercise(it.toEntity())
                }
                payload.sets.forEach { sessionDao.insertSet(it.toEntity()) }
                payload.metrics.forEach { metricDao.insert(it.toEntity()) }
            }

            settingsRepository.setAccentArgb(payload.accentArgb)

            RestoreSummary(
                exercises = exercises.size,
                templates = payload.templates.size,
                sessions = payload.sessions.size,
                metrics = payload.metrics.size,
                photos = newPathByOld.size,
            )
        }
}
