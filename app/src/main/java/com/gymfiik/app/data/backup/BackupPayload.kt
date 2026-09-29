package com.gymfiik.app.data.backup

import com.gymfiik.app.domain.model.BodyMetricEntry
import com.gymfiik.app.domain.model.Exercise
import com.gymfiik.app.domain.model.WorkoutSession
import com.gymfiik.app.domain.model.WorkoutSessionExercise
import com.gymfiik.app.domain.model.WorkoutSet
import com.gymfiik.app.domain.model.WorkoutTemplate
import com.gymfiik.app.domain.model.WorkoutTemplateExercise
import java.time.LocalDate
import org.json.JSONArray
import org.json.JSONObject

/** One embedded exercise photo: its path on the source device + base64. */
data class BackupPhoto(
    val originalPath: String,
    val base64: String,
)

/**
 * Everything the backup document carries: all seven tables of the app
 * (domain models) plus the photos referenced by exercises and the
 * selected accent color. When decrypted, the JSON is human-readable —
 * an emergency can be resolved by hand.
 */
data class BackupPayload(
    val version: Int,
    val exportedAt: Long,
    val accentArgb: Int,
    val exercises: List<Exercise>,
    val templates: List<WorkoutTemplate>,
    val templateExercises: List<WorkoutTemplateExercise>,
    val sessions: List<WorkoutSession>,
    val sessionExercises: List<WorkoutSessionExercise>,
    val sets: List<WorkoutSet>,
    val metrics: List<BodyMetricEntry>,
    val photos: List<BackupPhoto>,
)

/** Serializes the payload to JSON bytes (the plaintext of the backup). */
fun BackupPayload.toJsonBytes(): ByteArray = toJson().toString().toByteArray(Charsets.UTF_8)

/** Parses JSON bytes back into a [BackupPayload]; unknown fields are ignored. */
fun parseBackupPayload(bytes: ByteArray): BackupPayload = fromJson(JSONObject(String(bytes, Charsets.UTF_8)))

// --------------------------------------------------------------------
// JSON writing
// --------------------------------------------------------------------

private fun BackupPayload.toJson(): JSONObject = JSONObject().apply {
    put("version", version)
    put("exportedAt", exportedAt)
    put("accentArgb", accentArgb)
    put("exercises", JSONArray(exercises.map { it.toJson() }))
    put("templates", JSONArray(templates.map { it.toJson() }))
    put("templateExercises", JSONArray(templateExercises.map { it.toJson() }))
    put("sessions", JSONArray(sessions.map { it.toJson() }))
    put("sessionExercises", JSONArray(sessionExercises.map { it.toJson() }))
    put("sets", JSONArray(sets.map { it.toJson() }))
    put("metrics", JSONArray(metrics.map { it.toJson() }))
    put("photos", JSONArray(photos.map { it.toJson() }))
}

private fun Exercise.toJson(): JSONObject = JSONObject().apply {
    put("id", id)
    put("name", name)
    primaryMuscleGroup?.let { put("primaryMuscleGroup", it) }
    equipment?.let { put("equipment", it) }
    notes?.let { put("notes", it) }
    photoUri?.let { put("photoUri", it) }
    put("active", active)
    put("createdAt", createdAt)
}

private fun WorkoutTemplate.toJson(): JSONObject = JSONObject().apply {
    put("id", id)
    put("name", name)
    notes?.let { put("notes", it) }
    put("active", active)
    put("createdAt", createdAt)
    put("updatedAt", updatedAt)
}

private fun WorkoutTemplateExercise.toJson(): JSONObject = JSONObject().apply {
    put("id", id)
    put("templateId", templateId)
    put("exerciseId", exerciseId)
    put("orderIndex", orderIndex)
    targetSets?.let { put("targetSets", it) }
    targetRepsMin?.let { put("targetRepsMin", it) }
    targetRepsMax?.let { put("targetRepsMax", it) }
    restSeconds?.let { put("restSeconds", it) }
    notes?.let { put("notes", it) }
}

private fun WorkoutSession.toJson(): JSONObject = JSONObject().apply {
    put("id", id)
    templateId?.let { put("templateId", it) }
    put("startedAt", startedAt)
    finishedAt?.let { put("finishedAt", it) }
    notes?.let { put("notes", it) }
}

private fun WorkoutSessionExercise.toJson(): JSONObject = JSONObject().apply {
    put("id", id)
    put("sessionId", sessionId)
    put("exerciseId", exerciseId)
    put("orderIndex", orderIndex)
}

private fun WorkoutSet.toJson(): JSONObject = JSONObject().apply {
    put("id", id)
    put("sessionExerciseId", sessionExerciseId)
    put("setNumber", setNumber)
    put("reps", reps)
    put("weightKg", weightKg)
    rpe?.let { put("rpe", it) }
    notes?.let { put("notes", it) }
    put("completedAt", completedAt)
}

private fun BodyMetricEntry.toJson(): JSONObject = JSONObject().apply {
    put("id", id)
    put("date", date.toString())
    weightKg?.let { put("weightKg", it) }
    bodyFatPercent?.let { put("bodyFatPercent", it) }
    chestCm?.let { put("chestCm", it) }
    waistCm?.let { put("waistCm", it) }
    hipCm?.let { put("hipCm", it) }
    leftArmCm?.let { put("leftArmCm", it) }
    rightArmCm?.let { put("rightArmCm", it) }
    leftThighCm?.let { put("leftThighCm", it) }
    rightThighCm?.let { put("rightThighCm", it) }
    notes?.let { put("notes", it) }
}

private fun BackupPhoto.toJson(): JSONObject = JSONObject().apply {
    put("originalPath", originalPath)
    put("base64", base64)
}

// --------------------------------------------------------------------
// JSON reading
// --------------------------------------------------------------------

private fun fromJson(root: JSONObject): BackupPayload = BackupPayload(
    version = root.optInt("version", 1),
    exportedAt = root.optLong("exportedAt", 0L),
    accentArgb = root.optInt("accentArgb", 0xFF48C7FF.toInt()),
    exercises = root.optJSONArray("exercises").mapObjects { it.toExercise() },
    templates = root.optJSONArray("templates").mapObjects { it.toTemplate() },
    templateExercises = root.optJSONArray("templateExercises").mapObjects { it.toTemplateExercise() },
    sessions = root.optJSONArray("sessions").mapObjects { it.toSession() },
    sessionExercises = root.optJSONArray("sessionExercises").mapObjects { it.toSessionExercise() },
    sets = root.optJSONArray("sets").mapObjects { it.toSet() },
    metrics = root.optJSONArray("metrics").mapObjects { it.toMetric() },
    photos = root.optJSONArray("photos").mapObjects { it.toPhoto() },
)

private inline fun <T> JSONArray?.mapObjects(transform: (JSONObject) -> T): List<T> =
    this?.let { array -> List(array.length()) { i -> transform(array.getJSONObject(i)) } } ?: emptyList()

private fun JSONObject.str(key: String): String? =
    if (has(key) && !isNull(key)) getString(key) else null

private fun JSONObject.dbl(key: String): Double? =
    if (has(key) && !isNull(key)) getDouble(key) else null

private fun JSONObject.int(key: String): Int? =
    if (has(key) && !isNull(key)) getInt(key) else null

private fun JSONObject.lng(key: String): Long? =
    if (has(key) && !isNull(key)) getLong(key) else null

private fun JSONObject.toExercise(): Exercise = Exercise(
    id = optLong("id", 0),
    name = getString("name"),
    primaryMuscleGroup = str("primaryMuscleGroup"),
    equipment = str("equipment"),
    notes = str("notes"),
    photoUri = str("photoUri"),
    active = optBoolean("active", true),
    createdAt = optLong("createdAt", 0),
)

private fun JSONObject.toTemplate(): WorkoutTemplate = WorkoutTemplate(
    id = optLong("id", 0),
    name = getString("name"),
    notes = str("notes"),
    active = optBoolean("active", true),
    createdAt = optLong("createdAt", 0),
    updatedAt = optLong("updatedAt", 0),
)

private fun JSONObject.toTemplateExercise(): WorkoutTemplateExercise = WorkoutTemplateExercise(
    id = optLong("id", 0),
    templateId = optLong("templateId", 0),
    exerciseId = optLong("exerciseId", 0),
    orderIndex = optInt("orderIndex", 0),
    targetSets = int("targetSets"),
    targetRepsMin = int("targetRepsMin"),
    targetRepsMax = int("targetRepsMax"),
    restSeconds = int("restSeconds"),
    notes = str("notes"),
)

private fun JSONObject.toSession(): WorkoutSession = WorkoutSession(
    id = optLong("id", 0),
    templateId = lng("templateId"),
    startedAt = optLong("startedAt", 0),
    finishedAt = lng("finishedAt"),
    notes = str("notes"),
)

private fun JSONObject.toSessionExercise(): WorkoutSessionExercise = WorkoutSessionExercise(
    id = optLong("id", 0),
    sessionId = optLong("sessionId", 0),
    exerciseId = optLong("exerciseId", 0),
    orderIndex = optInt("orderIndex", 0),
)

private fun JSONObject.toSet(): WorkoutSet = WorkoutSet(
    id = optLong("id", 0),
    sessionExerciseId = optLong("sessionExerciseId", 0),
    setNumber = optInt("setNumber", 0),
    reps = optInt("reps", 0),
    weightKg = getDouble("weightKg"),
    rpe = dbl("rpe"),
    notes = str("notes"),
    completedAt = optLong("completedAt", 0),
)

private fun JSONObject.toMetric(): BodyMetricEntry = BodyMetricEntry(
    id = optLong("id", 0),
    date = LocalDate.parse(getString("date")),
    weightKg = dbl("weightKg"),
    bodyFatPercent = dbl("bodyFatPercent"),
    chestCm = dbl("chestCm"),
    waistCm = dbl("waistCm"),
    hipCm = dbl("hipCm"),
    leftArmCm = dbl("leftArmCm"),
    rightArmCm = dbl("rightArmCm"),
    leftThighCm = dbl("leftThighCm"),
    rightThighCm = dbl("rightThighCm"),
    notes = str("notes"),
)

private fun JSONObject.toPhoto(): BackupPhoto = BackupPhoto(
    originalPath = getString("originalPath"),
    base64 = getString("base64"),
)
