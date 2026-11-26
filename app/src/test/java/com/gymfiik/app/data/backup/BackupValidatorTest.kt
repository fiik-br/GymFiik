package com.gymfiik.app.data.backup

import com.gymfiik.app.domain.model.BodyMetricEntry
import com.gymfiik.app.domain.model.Exercise
import com.gymfiik.app.domain.model.WorkoutSession
import com.gymfiik.app.domain.model.WorkoutSessionExercise
import com.gymfiik.app.domain.model.WorkoutSet
import com.gymfiik.app.domain.model.WorkoutTemplate
import com.gymfiik.app.domain.model.WorkoutTemplateExercise
import java.time.LocalDate
import java.util.Base64
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Test

class BackupValidatorTest {

    @Test
    fun validPayloadIsAccepted() {
        val payload = validPayload()
        assertSame(payload, validateBackupPayload(payload))
    }

    @Test
    fun missingAndDuplicatePhotosAreRejected() {
        assertThrows(CorruptBackupException::class.java) {
            validateBackupPayload(validPayload().copy(photos = emptyList()))
        }
        assertThrows(CorruptBackupException::class.java) {
            val photos = validPayload().photos
            validateBackupPayload(validPayload().copy(photos = photos + photos.single()))
        }
        assertThrows(CorruptBackupException::class.java) {
            val extra = BackupPhoto("/unused.jpg", validPayload().photos.single().base64)
            validateBackupPayload(validPayload().copy(photos = validPayload().photos + extra))
        }
    }

    @Test
    fun domainAndNumericRulesAreEnforced() {
        val invalidPayloads = listOf(
            validPayload().copy(
                exercises = listOf(validPayload().exercises.single().copy(name = "")),
            ),
            validPayload().copy(
                sets = listOf(validPayload().sets.single().copy(weightKg = Double.NaN)),
            ),
            validPayload().copy(
                sets = listOf(validPayload().sets.single().copy(rpe = Double.POSITIVE_INFINITY)),
            ),
            validPayload().copy(
                metrics = listOf(validPayload().metrics.single().copy(weightKg = Double.POSITIVE_INFINITY)),
            ),
            validPayload().copy(
                sessions = listOf(validPayload().sessions.single().copy(notes = "ruim\u0000")),
            ),
        )

        invalidPayloads.forEach { payload ->
            assertThrows(CorruptBackupException::class.java) { validateBackupPayload(payload) }
        }
    }

    @Test
    fun idsReferencesAndOrderingAreEnforced() {
        val invalidPayloads = listOf(
            validPayload().copy(
                exercises = listOf(validPayload().exercises.single().copy(id = 0)),
            ),
            validPayload().copy(
                exercises = validPayload().exercises + validPayload().exercises,
            ),
            validPayload().copy(
                sessionExercises = listOf(
                    validPayload().sessionExercises.single().copy(exerciseId = 999),
                ),
            ),
            validPayload().copy(
                templateExercises = validPayload().templateExercises +
                    validPayload().templateExercises.single().copy(id = 999),
            ),
            validPayload().copy(
                sets = validPayload().sets + validPayload().sets.single().copy(id = 999),
            ),
        )

        invalidPayloads.forEach { payload ->
            assertThrows(CorruptBackupException::class.java) { validateBackupPayload(payload) }
        }
    }

    @Test
    fun invalidBase64IsRejectedBeforeFileWrites() {
        val payload = validPayload().copy(
            photos = listOf(validPayload().photos.single().copy(base64 = "%%%")),
        )

        assertThrows(CorruptBackupException::class.java) { validateBackupPayload(payload) }
    }

    private fun validPayload() = BackupPayload(
        version = 1,
        exportedAt = 1_700_000_000_000L,
        accentArgb = 0xFF48C7FF.toInt(),
        exercises = listOf(
            Exercise(
                id = 1,
                name = "Supino",
                primaryMuscleGroup = "Peito",
                equipment = "Barra",
                notes = null,
                photoUri = "/legacy/photo.jpg",
                active = true,
                createdAt = 1_700_000_000_000L,
            ),
        ),
        templates = listOf(
            WorkoutTemplate(
                id = 10,
                name = "Ficha A",
                notes = null,
                active = true,
                createdAt = 1_700_000_000_000L,
                updatedAt = 1_700_000_000_000L,
            ),
        ),
        templateExercises = listOf(
            WorkoutTemplateExercise(
                id = 100,
                templateId = 10,
                exerciseId = 1,
                orderIndex = 0,
                targetSets = 3,
                targetRepsMin = 8,
                targetRepsMax = 12,
                restSeconds = 60,
                notes = null,
            ),
        ),
        sessions = listOf(
            WorkoutSession(
                id = 20,
                templateId = 10,
                startedAt = 1_700_000_000_000L,
                finishedAt = 1_700_000_100_000L,
                notes = null,
            ),
        ),
        sessionExercises = listOf(
            WorkoutSessionExercise(id = 200, sessionId = 20, exerciseId = 1, orderIndex = 0),
        ),
        sets = listOf(
            WorkoutSet(
                id = 300,
                sessionExerciseId = 200,
                setNumber = 1,
                reps = 10,
                weightKg = 80.0,
                rpe = 8.0,
                notes = null,
                completedAt = 1_700_000_010_000L,
            ),
        ),
        metrics = listOf(
            BodyMetricEntry(id = 400, date = LocalDate.of(2026, 11, 18), weightKg = 80.0),
        ),
        photos = listOf(
            BackupPhoto(
                originalPath = "/legacy/photo.jpg",
                base64 = Base64.getEncoder().encodeToString("photo".toByteArray()),
            ),
        ),
    )
}
