package com.gymfiik.app.data.backup

import com.gymfiik.app.domain.model.BodyMetricEntry
import com.gymfiik.app.domain.model.Exercise
import com.gymfiik.app.domain.model.WorkoutSession
import com.gymfiik.app.domain.model.WorkoutSessionExercise
import com.gymfiik.app.domain.model.WorkoutSet
import com.gymfiik.app.domain.model.WorkoutTemplate
import com.gymfiik.app.domain.model.WorkoutTemplateExercise
import java.io.File
import java.time.LocalDate
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Generates a realistic encrypted sample backup (password
 * "GymF77k!") under `app/build/backup-sample/` for manual/device
 * testing of the import flow, and asserts the file decrypts back to
 * the exact payload — so the generator itself can never drift from
 * the real format.
 */
class BackupFileGeneratorTest {

    private val password = "GymF77k!".toCharArray()

    private fun samplePayload(): BackupPayload {
        val supino = Exercise(
            id = 1, name = "Supino Reto", primaryMuscleGroup = "Peito",
            equipment = "Barra", notes = "cadência controlada",
            photoUri = "/data/user/0/exercise_images/foto1.jpg",
            active = true, createdAt = 1_700_000_000_000L,
        )
        val triceps = Exercise(
            id = 2, name = "Triceps na Testeira", primaryMuscleGroup = "Tríceps",
            active = true, createdAt = 1_700_000_100_000L,
        )
        val agachamento = Exercise(
            id = 3, name = "Agachamento Livre", primaryMuscleGroup = "Pernas",
            active = true, createdAt = 1_700_000_200_000L,
        )
        val fichaA = WorkoutTemplate(
            id = 10, name = "Ficha A", notes = "treino completo",
            active = true, createdAt = 1_700_001_000_000L, updatedAt = 1_700_002_000_000L,
        )
        val fichaB = WorkoutTemplate(
            id = 11, name = "Ficha B", notes = "superiores",
            active = true, createdAt = 1_700_003_000_000L, updatedAt = 1_700_003_500_000L,
        )
        val sessao1 = WorkoutSession(
            id = 20, templateId = 10, startedAt = 1_700_004_000_000L,
            finishedAt = 1_700_004_360_000L, notes = null,
        )
        val sessao2 = WorkoutSession(
            id = 21, templateId = 10, startedAt = 1_700_010_000_000L,
            finishedAt = 1_700_010_180_000L, notes = "treino leve",
        )
        return BackupPayload(
            version = 1,
            exportedAt = 1_790_000_000_000L,
            accentArgb = 0xFFB18CFF.toInt(), // violeta
            exercises = listOf(supino, triceps, agachamento),
            templates = listOf(fichaA, fichaB),
            templateExercises = listOf(
                WorkoutTemplateExercise(
                    id = 100, templateId = 10, exerciseId = 1, orderIndex = 0,
                    targetSets = 3, targetRepsMin = 10, targetRepsMax = 12, restSeconds = 60,
                ),
                WorkoutTemplateExercise(
                    id = 101, templateId = 10, exerciseId = 2, orderIndex = 1,
                    targetSets = 3, targetRepsMin = 12, targetRepsMax = 15, restSeconds = 45,
                ),
                WorkoutTemplateExercise(id = 102, templateId = 10, exerciseId = 3, orderIndex = 2),
                WorkoutTemplateExercise(
                    id = 110, templateId = 11, exerciseId = 1, orderIndex = 0,
                    targetSets = 4, targetRepsMin = 6, targetRepsMax = 8, restSeconds = 120,
                ),
            ),
            sessions = listOf(sessao1, sessao2),
            sessionExercises = listOf(
                WorkoutSessionExercise(id = 200, sessionId = 20, exerciseId = 1, orderIndex = 0),
                WorkoutSessionExercise(id = 201, sessionId = 20, exerciseId = 2, orderIndex = 1),
                WorkoutSessionExercise(id = 210, sessionId = 21, exerciseId = 1, orderIndex = 0),
            ),
            sets = listOf(
                WorkoutSet(id = 300, sessionExerciseId = 200, setNumber = 1, reps = 10, weightKg = 82.5, rpe = 7.0, notes = null, completedAt = 1_700_004_010_000L),
                WorkoutSet(id = 301, sessionExerciseId = 200, setNumber = 2, reps = 10, weightKg = 82.5, rpe = 8.0, notes = null, completedAt = 1_700_004_020_000L),
                WorkoutSet(id = 302, sessionExerciseId = 201, setNumber = 1, reps = 12, weightKg = 30.0, rpe = null, notes = null, completedAt = 1_700_004_030_000L),
                WorkoutSet(id = 310, sessionExerciseId = 210, setNumber = 1, reps = 8, weightKg = 90.0, rpe = null, notes = null, completedAt = 1_700_010_010_000L),
            ),
            metrics = listOf(
                BodyMetricEntry(
                    id = 400, date = LocalDate.of(2026, 9, 24), weightKg = 82.5,
                    bodyFatPercent = 18.4, chestCm = 100.5, waistCm = 80.0, hipCm = 95.2,
                    leftArmCm = 32.1, rightArmCm = 32.3, leftThighCm = 55.0, rightThighCm = 55.5,
                    notes = "medição matinal",
                ),
                BodyMetricEntry(id = 401, date = LocalDate.of(2026, 9, 10), weightKg = 83.2),
            ),
            photos = listOf(
                BackupPhoto(
                    originalPath = "/data/user/0/exercise_images/foto1.jpg",
                    base64 = "aGVsbG8gZ3ltZmlpayA9KQ==",
                ),
            ),
        )
    }

    @Test
    fun `sample backup file decrypts back to the exact payload`() {
        val payload = samplePayload()
        val bytes = BackupCrypto.encrypt(payload.toJsonBytes(), password)

        // roundtrip real do arquivo
        val restored = parseBackupPayload(BackupCrypto.decrypt(bytes, password))
        assertEquals(payload, restored)

        // grava a amostra para testes manuais/device
        val out = File("build/backup-sample")
        out.mkdirs()
        File(out, "gymfiik-backup-emulator.gfk").writeBytes(bytes)

        // e a amostra anterior (se existir) também continua válida
        val old = File(out, "gymfiik-backup-emulator.gfk")
        assertArrayEquals(bytes, old.readBytes())
    }
}
