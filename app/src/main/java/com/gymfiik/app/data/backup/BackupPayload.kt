package com.gymfiik.app.data.backup

import com.gymfiik.app.domain.model.BodyMetricEntry
import com.gymfiik.app.domain.model.ChallengeMilestone
import com.gymfiik.app.domain.model.ChallengeType
import com.gymfiik.app.domain.model.DailyChallenge
import com.gymfiik.app.domain.model.DailyTask
import com.gymfiik.app.domain.model.Exercise
import com.gymfiik.app.domain.model.TaskCompletion
import com.gymfiik.app.domain.model.WaterLog
import com.gymfiik.app.domain.model.WeeklyChest
import com.gymfiik.app.domain.model.WorkoutSession
import com.gymfiik.app.domain.model.WorkoutSessionExercise
import com.gymfiik.app.domain.model.WorkoutSet
import com.gymfiik.app.domain.model.WorkoutSetType
import com.gymfiik.app.data.seed.SEED_EXERCISES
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

data class BackupImage(val base64: String)

data class BackupProfile(
    val photo: BackupImage? = null,
    val banner: BackupImage? = null,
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
    val profile: BackupProfile? = null,
    /** Tarefas/água (v9+); backups antigos não os têm e leem como vazios. */
    val dailyTasks: List<DailyTask> = emptyList(),
    val taskCompletions: List<TaskCompletion> = emptyList(),
    val waterLogs: List<WaterLog> = emptyList(),
    /** Desafios/baú (v10+); backups antigos leem como vazios. */
    val challenges: List<DailyChallenge> = emptyList(),
    val challengeMilestones: List<ChallengeMilestone> = emptyList(),
    val weeklyChests: List<WeeklyChest> = emptyList(),
)

/**
 * Backups written before Room v4 have no session name. Resolve it from the
 * ficha embedded in the same document; an explicit name is never overwritten.
 */
internal fun BackupPayload.withLegacySessionNames(): BackupPayload {
    val names = templates.associate { it.id to it.name }
    return copy(
        sessions = sessions.map { session ->
            if (session.templateName == null) {
                session.copy(templateName = session.templateId?.let(names::get))
            } else {
                session
            }
        },
    )
}

/** Serializes the payload to JSON bytes (the plaintext of the backup). */
fun BackupPayload.toJsonBytes(): ByteArray = toJson().toString().toByteArray(Charsets.UTF_8)

private const val SUPPORTED_PAYLOAD_VERSION = 1
private const val MAX_BACKUP_JSON_DEPTH = 32
private const val MAX_BACKUP_JSON_CONTAINERS = 100_000
private val SEED_EXERCISE_NAMES = SEED_EXERCISES.map { it.name }.toSet()
private val REQUIRED_ARRAYS = listOf(
    "exercises",
    "templates",
    "templateExercises",
    "sessions",
    "sessionExercises",
    "sets",
    "metrics",
    "photos",
)

/**
 * Parses a bounded JSON document. Android's parser is recursive and includes
 * the whole input in some syntax errors, so hostile input is rejected before
 * parsing and parser/schema failures are deliberately sanitized.
 */
fun parseBackupPayload(bytes: ByteArray): BackupPayload {
    checkJsonBudget(bytes)
    return try {
        val root = JSONObject(String(bytes, Charsets.UTF_8))
        requireSupportedRoot(root)
        validateBackupPayload(fromJson(root))
    } catch (e: CorruptBackupException) {
        throw e
    } catch (_: Exception) {
        throw CorruptBackupException("Conteúdo do backup inválido")
    }
}

private fun requireSupportedRoot(root: JSONObject) {
    if ((root.opt("version") as? Number)?.toInt() != SUPPORTED_PAYLOAD_VERSION) {
        throw CorruptBackupException("Versão do backup não suportada")
    }
    if (root.opt("exportedAt") !is Number || root.opt("accentArgb") !is Number) {
        throw CorruptBackupException("Cabeçalho do backup inválido")
    }
    REQUIRED_ARRAYS.forEach { field ->
        if (root.optJSONArray(field) == null) {
            throw CorruptBackupException("Estrutura do backup inválida")
        }
    }
}

private fun checkJsonBudget(bytes: ByteArray) {
    var depth = 0
    var containers = 0
    var inString = false
    var escaped = false
    bytes.forEach { byte ->
        when {
            escaped -> escaped = false
            inString && byte == '\\'.code.toByte() -> escaped = true
            byte == '"'.code.toByte() -> inString = !inString
            !inString && (byte == '{'.code.toByte() || byte == '['.code.toByte()) -> {
                depth++
                containers++
                if (depth > MAX_BACKUP_JSON_DEPTH || containers > MAX_BACKUP_JSON_CONTAINERS) {
                    throw CorruptBackupException("Backup excede os limites de estrutura")
                }
            }
            !inString && (byte == '}'.code.toByte() || byte == ']'.code.toByte()) -> depth--
        }
    }
}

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
    put("dailyTasks", JSONArray(dailyTasks.map { it.toJson() }))
    put("taskCompletions", JSONArray(taskCompletions.map { it.toJson() }))
    put("waterLogs", JSONArray(waterLogs.map { it.toJson() }))
    put("challenges", JSONArray(challenges.map { it.toJson() }))
    put("challengeMilestones", JSONArray(challengeMilestones.map { it.toJson() }))
    put("weeklyChests", JSONArray(weeklyChests.map { it.toJson() }))
    profile?.let { value ->
        put("profile", JSONObject().apply {
            value.photo?.let { put("photo", JSONObject().put("base64", it.base64)) }
            value.banner?.let { put("banner", JSONObject().put("base64", it.base64)) }
        })
    }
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
    put("custom", custom)
}

private fun WorkoutTemplate.toJson(): JSONObject = JSONObject().apply {
    put("id", id)
    put("name", name)
    notes?.let { put("notes", it) }
    put("active", active)
    put("createdAt", createdAt)
    put("updatedAt", updatedAt)
    put("sortOrder", sortOrder)
    if (weekdayMask != 0) put("weekdayMask", weekdayMask)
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
    templateName?.let { put("templateName", it) }
    put("startedAt", startedAt)
    finishedAt?.let { put("finishedAt", it) }
    notes?.let { put("notes", it) }
    missedDayEpochDay?.let { put("missedDayEpochDay", it) }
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
    put("setType", setType.name)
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


private fun DailyTask.toJson(): JSONObject = JSONObject().apply {
    put("id", id)
    put("title", title)
    put("weekdayMask", weekdayMask)
    put("xp", xp)
    put("active", active)
    put("createdAt", createdAt)
}

private fun TaskCompletion.toJson(): JSONObject = JSONObject().apply {
    put("id", id)
    put("taskId", taskId)
    put("date", date.toString())
    put("xpAwarded", xpAwarded)
    put("completedAt", completedAt)
}

private fun WaterLog.toJson(): JSONObject = JSONObject().apply {
    put("id", id)
    put("date", date.toString())
    put("ml", ml)
}

// --------------------------------------------------------------------
// JSON reading
// --------------------------------------------------------------------

private fun fromJson(root: JSONObject): BackupPayload = BackupPayload(
    version = root.optInt("version", 1),
    exportedAt = root.optLong("exportedAt", 0L),
    accentArgb = root.optInt("accentArgb", 0xFF1A1B23.toInt()),
    exercises = root.optJSONArray("exercises").mapObjects { it.toExercise() },
    templates = root.optJSONArray("templates").toTemplates(),
    templateExercises = root.optJSONArray("templateExercises").mapObjects { it.toTemplateExercise() },
    sessions = root.optJSONArray("sessions").mapObjects { it.toSession() },
    sessionExercises = root.optJSONArray("sessionExercises").mapObjects { it.toSessionExercise() },
    sets = root.optJSONArray("sets").mapObjects { it.toSet() },
    metrics = root.optJSONArray("metrics").mapObjects { it.toMetric() },
    photos = root.optJSONArray("photos").mapObjects { it.toPhoto() },
    dailyTasks = root.optJSONArray("dailyTasks").mapObjects { it.toDailyTask() },
    taskCompletions = root.optJSONArray("taskCompletions").mapObjects { it.toTaskCompletion() },
    waterLogs = root.optJSONArray("waterLogs").mapObjects { it.toWaterLog() },
    challenges = root.optJSONArray("challenges").mapObjects { it.toDailyChallenge() },
    challengeMilestones = root.optJSONArray("challengeMilestones").mapObjects { it.toChallengeMilestone() },
    weeklyChests = root.optJSONArray("weeklyChests").mapObjects { it.toWeeklyChest() },
    profile = root.optJSONObject("profile")?.let { profile ->
        BackupProfile(
            photo = profile.optJSONObject("photo")?.let { BackupImage(it.getString("base64")) },
            banner = profile.optJSONObject("banner")?.let { BackupImage(it.getString("base64")) },
        )
    },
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

/** Assigns old backups the alphabetical order used before Room v6. */
private fun JSONArray?.toTemplates(): List<WorkoutTemplate> {
    val array = this ?: return emptyList()
    val objects = List(array.length()) { array.getJSONObject(it) }
    val templates = objects.map { it.toTemplate() }
    val alphabeticalOrder = templates.indices.sortedWith(
        compareBy<Int> { templates[it].name }.thenBy { templates[it].id },
    ).mapIndexed { order, index -> index to order }.toMap()
    return templates.mapIndexed { index, template ->
        val json = objects[index]
        if (json.has("sortOrder") && !json.isNull("sortOrder")) {
            template
        } else {
            template.copy(sortOrder = alphabeticalOrder.getValue(index))
        }
    }
}

private fun JSONObject.toExercise(): Exercise = Exercise(
    id = optLong("id", 0),
    name = getString("name"),
    primaryMuscleGroup = str("primaryMuscleGroup"),
    equipment = str("equipment"),
    notes = str("notes"),
    photoUri = str("photoUri"),
    active = optBoolean("active", true),
    createdAt = optLong("createdAt", 0),
    custom = if (has("custom") && !isNull("custom")) {
        getBoolean("custom")
    } else {
        getString("name") !in SEED_EXERCISE_NAMES
    },
)

private fun JSONObject.toTemplate(): WorkoutTemplate = WorkoutTemplate(
    id = optLong("id", 0),
    name = getString("name"),
    notes = str("notes"),
    active = optBoolean("active", true),
    createdAt = optLong("createdAt", 0),
    updatedAt = optLong("updatedAt", 0),
    sortOrder = optInt("sortOrder", 0),
    weekdayMask = optInt("weekdayMask", 0),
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
    templateName = str("templateName"),
    startedAt = optLong("startedAt", 0),
    finishedAt = lng("finishedAt"),
    notes = str("notes"),
    missedDayEpochDay = lng("missedDayEpochDay"),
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
    setType = WorkoutSetType.fromStorage(str("setType")),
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

private fun JSONObject.toDailyTask(): DailyTask = DailyTask(
    id = optLong("id", 0),
    title = getString("title"),
    weekdayMask = optInt("weekdayMask", 0),
    xp = optInt("xp", 25),
    active = optBoolean("active", true),
    createdAt = optLong("createdAt", 0),
)

private fun JSONObject.toTaskCompletion(): TaskCompletion = TaskCompletion(
    id = optLong("id", 0),
    taskId = optLong("taskId", 0),
    date = LocalDate.parse(getString("date")),
    xpAwarded = optInt("xpAwarded", 0),
    completedAt = optLong("completedAt", 0),
)

private fun JSONObject.toWaterLog(): WaterLog = WaterLog(
    id = optLong("id", 0),
    date = LocalDate.parse(getString("date")),
    ml = optInt("ml", 0),
)

private fun DailyChallenge.toJson(): JSONObject = JSONObject().apply {
    put("id", id)
    put("title", title)
    put("type", type.name)
    put("target", target)
    put("durationDays", durationDays)
    put("startDate", startDate.toString())
    put("createdAt", createdAt)
    completedAt?.let { put("completedAt", it) }
    claimedAt?.let { put("claimedAt", it) }
}

private fun ChallengeMilestone.toJson(): JSONObject = JSONObject().apply {
    put("id", id)
    put("challengeId", challengeId)
    put("percent", percent)
    put("xpAwarded", xpAwarded)
    put("claimedAt", claimedAt)
}

private fun WeeklyChest.toJson(): JSONObject = JSONObject().apply {
    put("id", id)
    put("weekStart", weekStart.toString())
    put("rewardLabel", rewardLabel)
    put("rewardXp", rewardXp)
    put("openedAt", openedAt)
}

private fun JSONObject.toDailyChallenge(): DailyChallenge = DailyChallenge(
    id = optLong("id", 0),
    title = getString("title"),
    type = runCatching { ChallengeType.valueOf(optString("type")) }
        .getOrElse { ChallengeType.SESSIONS },
    target = optInt("target", 0),
    durationDays = optInt("durationDays", 7),
    startDate = LocalDate.parse(getString("startDate")),
    createdAt = optLong("createdAt", 0),
    completedAt = if (has("completedAt") && !isNull("completedAt")) optLong("completedAt") else null,
    claimedAt = if (has("claimedAt") && !isNull("claimedAt")) optLong("claimedAt") else null,
)

private fun JSONObject.toChallengeMilestone(): ChallengeMilestone = ChallengeMilestone(
    id = optLong("id", 0),
    challengeId = optLong("challengeId", 0),
    percent = optInt("percent", 0),
    xpAwarded = optInt("xpAwarded", 0),
    claimedAt = optLong("claimedAt", 0),
)

private fun JSONObject.toWeeklyChest(): WeeklyChest = WeeklyChest(
    id = optLong("id", 0),
    weekStart = LocalDate.parse(getString("weekStart")),
    rewardLabel = optString("rewardLabel"),
    rewardXp = optInt("rewardXp", 0),
    openedAt = optLong("openedAt", 0),
)
