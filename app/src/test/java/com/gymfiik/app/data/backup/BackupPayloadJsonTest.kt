package com.gymfiik.app.data.backup

import com.gymfiik.app.domain.model.BodyMetricEntry
import com.gymfiik.app.domain.model.Exercise
import com.gymfiik.app.domain.model.WorkoutSession
import com.gymfiik.app.domain.model.WorkoutSessionExercise
import com.gymfiik.app.domain.model.WorkoutSet
import com.gymfiik.app.domain.model.WorkoutSetType
import com.gymfiik.app.domain.model.WorkoutTemplate
import com.gymfiik.app.domain.model.WorkoutTemplateExercise
import java.time.LocalDate
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupPayloadJsonTest {

    private fun samplePayload() = BackupPayload(
        version = 1,
        exportedAt = 1_700_000_000_000L,
        accentArgb = -7757057, // 0xFF8A65FF qualquer accent
        exercises = listOf(
            Exercise(
                id = 1, name = "Supino Reto", primaryMuscleGroup = "Peito",
                equipment = "Barra", notes = "cadência lenta",
                photoUri = "/data/user/0/exercise_images/foto1.jpg",
                active = true, createdAt = 1_650_000_000_000L,
            ),
            Exercise(
                id = 2, name = "Triceps na Testeira", active = false,
                createdAt = 11L, custom = true,
            ),
        ),
        templates = listOf(
            WorkoutTemplate(
                id = 10, name = "Ficha A", notes = "full body",
                active = true, createdAt = 1L, updatedAt = 2L, sortOrder = 7,
            ),
        ),
        templateExercises = listOf(
            WorkoutTemplateExercise(
                id = 100, templateId = 10, exerciseId = 1, orderIndex = 0,
                targetSets = 3, targetRepsMin = 10, targetRepsMax = 12,
                restSeconds = 60, notes = null,
            ),
        ),
        sessions = listOf(
            WorkoutSession(
                id = 20, templateId = 10, startedAt = 1_700_000_000_000L,
                finishedAt = 1_700_000_360_000L, notes = "treino bom",
            ),
        ),
        sessionExercises = listOf(
            WorkoutSessionExercise(id = 200, sessionId = 20, exerciseId = 1, orderIndex = 0),
        ),
        sets = listOf(
            WorkoutSet(
                id = 300, sessionExerciseId = 200, setNumber = 1, reps = 10,
                weightKg = 82.5, rpe = 7.5, notes = "série pesada", completedAt = 1_700_000_010_000L,
                setType = WorkoutSetType.BACKOFF,
            ),
        ),
        metrics = listOf(
            BodyMetricEntry(
                id = 400, date = LocalDate.of(2026, 9, 24), weightKg = 82.5,
                bodyFatPercent = 18.4, chestCm = 100.5, waistCm = 80.0, hipCm = 95.2,
                leftArmCm = 32.1, rightArmCm = 32.3, leftThighCm = 55.0, rightThighCm = 55.5,
                notes = "medição matinal",
            ),
            BodyMetricEntry(id = 401, date = LocalDate.of(2026, 9, 10), weightKg = 82.0),
        ),
        photos = listOf(
            BackupPhoto(
                originalPath = "/data/user/0/exercise_images/foto1.jpg",
                base64 = "aGVsbG8gZ3ltZmlpayA9KQ==",
            ),
        ),
    )

    @Test
    fun `full payload survives the json roundtrip unchanged`() {
        val payload = samplePayload()
        val bytes = payload.toJsonBytes()
        val restored = parseBackupPayload(bytes)
        assertEquals(payload, restored)
    }

    @Test
    fun `legacy payload normalizes order and custom flags`() {
        val legacy = samplePayload().copy(
            exercises = listOf(
                samplePayload().exercises[0].copy(name = "Supino reto com barra"),
                samplePayload().exercises[1],
            ),
            templates = listOf(
                samplePayload().templates.single().copy(name = "Segunda"),
                WorkoutTemplate(id = 11, name = "Quinta", createdAt = 1L, updatedAt = 1L),
            ),
        )
        val root = JSONObject(legacy.toJsonBytes().decodeToString())
        val exercises = root.getJSONArray("exercises")
        val templates = root.getJSONArray("templates")
        for (index in 0 until exercises.length()) {
            exercises.getJSONObject(index).remove("custom")
        }
        for (index in 0 until templates.length()) {
            templates.getJSONObject(index).remove("sortOrder")
        }

        val restored = parseBackupPayload(root.toString().toByteArray())

        assertEquals(false, restored.exercises.single { it.id == 1L }.custom)
        assertEquals(true, restored.exercises.single { it.id == 2L }.custom)
        assertEquals(1, restored.templates.single { it.id == 10L }.sortOrder)
        assertEquals(0, restored.templates.single { it.id == 11L }.sortOrder)
    }

    @Test
    fun `legacy sets without setType default to principal`() {
        val root = JSONObject(samplePayload().toJsonBytes().decodeToString())
        val set = root.getJSONArray("sets").getJSONObject(0)
        set.remove("setType")
        val restored = parseBackupPayload(root.toString().toByteArray())
        assertEquals(WorkoutSetType.PRINCIPAL, restored.sets.single().setType)

        set.put("setType", "valor-desconhecido")
        val invalid = parseBackupPayload(root.toString().toByteArray())
        assertEquals(WorkoutSetType.PRINCIPAL, invalid.sets.single().setType)
    }

    @Test
    fun profileImagesSurviveJsonRoundtrip() {
        val payload = samplePayload().copy(
            profile = BackupProfile(
                photo = BackupImage("cGhvdG8="),
                banner = BackupImage("YmFubmVy"),
            ),
        )
        assertEquals(payload, parseBackupPayload(payload.toJsonBytes()))
    }

    @Test
    fun backupWithoutProfileKeepsCompatibility() {
        val payload = samplePayload().copy(profile = null)
        assertNull(parseBackupPayload(payload.toJsonBytes()).profile)
    }

    @Test
    fun profileImagesMustContainValidBase64() {
        val payload = samplePayload().copy(
            profile = BackupProfile(photo = BackupImage("%%%")),
        )

        assertThrows(CorruptBackupException::class.java) {
            parseBackupPayload(payload.toJsonBytes())
        }
    }

    @Test
    fun `unknown top-level fields from newer versions are ignored`() {
        val bytes = samplePayload().toJsonBytes().decodeToString()
        val withExtra = bytes.replaceFirst(
            "{\"version\"",
            "{\"futuro\":\"campo desconhecido\",\"version\"",
        ).toByteArray()
        val restored = parseBackupPayload(withExtra)
        assertEquals(samplePayload(), restored)
    }

    @Test
    fun `date serializes as stable ISO string`() {
        val metric = BodyMetricEntry(id = 1, date = LocalDate.of(2026, 9, 24), weightKg = 82.5)
        val payload = samplePayload().copy(metrics = listOf(metric))
        val json = payload.toJsonBytes().decodeToString()
        assertTrue("2026-09-24" in json)
        assertEquals(metric, parseBackupPayload(json.toByteArray()).metrics.single())
    }

    @Test
    fun `old session json resolves name from included template`() {
        val oldPayload = samplePayload().copy(
            sessions = listOf(samplePayload().sessions.single().copy(templateName = null)),
        )
        val parsed = parseBackupPayload(oldPayload.toJsonBytes())
        assertEquals("Ficha A", parsed.withLegacySessionNames().sessions.single().templateName)
    }

    @Test
    fun `new session json keeps explicit template name`() {
        val payload = samplePayload().copy(
            sessions = listOf(samplePayload().sessions.single().copy(templateName = "Ficha excluída")),
        )
        val parsed = parseBackupPayload(payload.toJsonBytes())
        assertEquals("Ficha excluída", parsed.sessions.single().templateName)
        assertEquals(
            "Ficha excluída",
            parsed.withLegacySessionNames().sessions.single().templateName,
        )
    }

    @Test
    fun `session template name must be valid`() {
        val payload = samplePayload().copy(
            sessions = listOf(samplePayload().sessions.single().copy(templateName = " ")),
        )
        assertThrows(CorruptBackupException::class.java) { validateBackupPayload(payload) }
    }
}
