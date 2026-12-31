package com.gymfiik.app.repository

import androidx.room.withTransaction
import com.gymfiik.app.data.local.AppDatabase
import com.gymfiik.app.data.local.dao.WorkoutSessionDao
import com.gymfiik.app.data.local.dao.WorkoutTemplateDao
import com.gymfiik.app.data.local.entities.WorkoutTemplateEntity
import com.gymfiik.app.data.local.entities.WorkoutTemplateExerciseEntity
import com.gymfiik.app.data.local.mappers.toDomain
import com.gymfiik.app.data.local.mappers.toEntity
import com.gymfiik.app.domain.model.ExerciseLastSet
import com.gymfiik.app.domain.model.ExerciseProgressPoint
import com.gymfiik.app.domain.model.SessionVolumePoint
import com.gymfiik.app.domain.model.TemplateSetProgress
import com.gymfiik.app.domain.model.WorkoutSession
import com.gymfiik.app.domain.model.WorkoutSessionExercise
import com.gymfiik.app.domain.model.WorkoutSet
import com.gymfiik.app.domain.model.WorkoutSetType
import com.gymfiik.app.domain.model.WorkoutTemplate
import com.gymfiik.app.domain.model.WorkoutTemplateExercise
import com.gymfiik.app.domain.model.validateNotes
import com.gymfiik.app.domain.model.validateTemplateExerciseTargets
import com.gymfiik.app.domain.model.validateWorkoutSetNumbers
import com.gymfiik.app.domain.model.validateWorkoutTemplateInput
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.roundToLong
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/**
 * Merges an incoming ficha edit into the persisted row: editable
 * fields (name, notes) come from the caller, while identity and
 * lifecycle (`createdAt`, `active`) are preserved from [existing]. A
 * caller that constructs a domain object without loading it first
 * (defaults: `active = true`, `createdAt = now`) can therefore
 * neither falsify the creation date nor silently reactivate an
 * archived ficha — flipping the active state is only possible through
 * [WorkoutRepository.archiveTemplate]/[WorkoutRepository.reactivateTemplate].
 * `updatedAt` is set to the provided edit moment.
 */
internal fun mergeTemplateUpdate(
    existing: WorkoutTemplateEntity,
    incoming: WorkoutTemplate,
    updatedAt: Long
): WorkoutTemplateEntity = existing.copy(
    name = incoming.name,
    notes = incoming.notes,
    weekdayMask = incoming.weekdayMask,
    updatedAt = updatedAt
)

/**
 * Merges an incoming targeted edit of one ficha exercise line into
 * the persisted row (Task 4 review follow-up): target fields
 * (séries/reps/descanso) and notes come from the caller, while
 * identity, ficha membership and the stable order (`id`,
 * `templateId`, `orderIndex`) are preserved from [existing] — a
 * targeted edit can therefore never move a line or smuggle it into
 * another ficha. Reordering has its own primitive
 * ([WorkoutRepository.moveTemplateExercise]).
 */
internal fun mergeTemplateExerciseUpdate(
    existing: WorkoutTemplateExerciseEntity,
    incoming: WorkoutTemplateExercise
): WorkoutTemplateExerciseEntity = existing.copy(
    exerciseId = incoming.exerciseId,
    targetSets = incoming.targetSets,
    targetRepsMin = incoming.targetRepsMin,
    targetRepsMax = incoming.targetRepsMax,
    restSeconds = incoming.restSeconds,
    notes = incoming.notes
)

/**
 * Pure reorder behind [WorkoutRepository.moveTemplateExercise]:
 * removes the line with [templateExerciseId] from its current
 * position, reinserts it at [toPosition] (clamped to the list) and
 * renumbers every line back to a unique, stable `0..n-1` sequence.
 * Lines whose `orderIndex` did not change are returned as the exact
 * same instances so the caller can skip needless writes.
 */
internal fun reorderTemplateExerciseLines(
    lines: List<WorkoutTemplateExerciseEntity>,
    templateExerciseId: Long,
    toPosition: Int
): List<WorkoutTemplateExerciseEntity> {
    val fromIndex = lines.indexOfFirst { it.id == templateExerciseId }
    if (fromIndex == -1) return lines
    val targetIndex = toPosition.coerceIn(0, lines.size - 1)
    if (fromIndex == targetIndex) return lines
    val reordered = lines.toMutableList()
    reordered.add(targetIndex, reordered.removeAt(fromIndex))
    return reordered.mapIndexed { index, line ->
        if (line.orderIndex == index) line else line.copy(orderIndex = index)
    }
}

/**
 * Builds the ficha lines that mirror a finished session: exercises
 * that already were in the ficha keep their targets/rest/notes;
 * exercises added during the session get targets derived from what
 * was actually logged (sets performed, min/max reps), so the ficha
 * reflects the workout the user just did.
 */
internal fun templateLinesFromSession(
    templateId: Long,
    templateLines: List<WorkoutTemplateExercise>,
    sessionExercises: List<WorkoutSessionExercise>,
    setsBySessionExercise: Map<Long, List<WorkoutSet>>,
): List<WorkoutTemplateExercise> {
    val firstByExercise = LinkedHashMap<Long, WorkoutTemplateExercise>()
    templateLines.forEach { line -> firstByExercise.putIfAbsent(line.exerciseId, line) }
    return sessionExercises.mapIndexed { index, line ->
        val sets = setsBySessionExercise[line.id].orEmpty()
        firstByExercise[line.exerciseId]?.copy(
            id = 0,
            templateId = templateId,
            orderIndex = index,
        ) ?: WorkoutTemplateExercise(
            templateId = templateId,
            exerciseId = line.exerciseId,
            orderIndex = index,
            targetSets = sets.size.coerceAtLeast(1),
            targetRepsMin = sets.minOfOrNull { it.reps },
            targetRepsMax = sets.maxOfOrNull { it.reps },
        )
    }
}

/**
 * Repository for workout templates (fichas) and workout sessions —
 * the single Room access point used by the ficha, session and history
 * ViewModels.
 *
 * History preservation rules (spec + design):
 * - Templates are never physically deleted. Archiving
 *   ([archiveTemplate]) and reactivating ([reactivateTemplate]) only
 *   flip the `active` flag, so sessions started from a ficha keep a
 *   valid reference; the database additionally blocks the delete via
 *   its foreign keys. No hard-delete method is exposed.
 * - Starting a session copies the ficha's exercise list into the
 *   session ([startSession]), so editing or reordering the ficha
 *   later never rewrites the recorded history.
 * - Sessions and logged sets are append-only: there is no update or
 *   delete flow for recorded sets or finished sessions.
 *
 * ViewModels still validate input for immediate UX feedback; this
 * repository re-checks the spec rules as the last line of defense
 * before persisting, throwing [IllegalArgumentException] with a
 * user-presentable Portuguese message.
 *
 * @param database Used for `withTransaction` so multi-row writes
 * (template creation/replacement, session start, set logging) are
 * atomic.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class WorkoutRepository(
    private val templateDao: WorkoutTemplateDao,
    private val sessionDao: WorkoutSessionDao,
    private val database: AppDatabase,
    private val settingsRepository: SettingsRepository? = null,
) {

    /**
     * Aquecimento conta para ranking/volume/progresso? Sem settings (testes
     * que constroem o repositório com 3 DAOs) o padrão é excluir, igual ao
     * padrão do app.
     */
    private fun includeWarmupsFlow(): Flow<Boolean> =
        settingsRepository?.warmupSetsCountForRanking ?: flowOf(false)

    // ------------------------------------------------------------------
    // Templates (fichas)
    // ------------------------------------------------------------------

    /** Observes active fichas in their manual order, with name as a stable tie-breaker. */
    fun observeActiveTemplates(): Flow<List<WorkoutTemplate>> =
        templateDao.observeActiveTemplates().map { list -> list.map { it.toDomain() } }

    /** Observes every ficha, including archived ones (for reactivation). */
    fun observeAllTemplates(): Flow<List<WorkoutTemplate>> =
        templateDao.observeAllTemplates().map { list -> list.map { it.toDomain() } }

    /** Returns one ficha by id, or null when it does not exist. */
    suspend fun getTemplateById(id: Long): WorkoutTemplate? =
        templateDao.getTemplateById(id)?.toDomain()

    /** Active fichas (one-shot read used by the daily local reminders). */
    suspend fun getActiveTemplates(): List<WorkoutTemplate> =
        templateDao.getActiveTemplates().map { it.toDomain() }

    /** Returns the ordered exercise lines of a ficha. */
    suspend fun getTemplateExercises(templateId: Long): List<WorkoutTemplateExercise> =
        templateDao.getTemplateExercises(templateId).map { it.toDomain() }

    /**
     * Persists the manual order of every active ficha atomically. Archived
     * fichas keep their positions and cannot be included in [ids].
     */
    suspend fun reorderTemplates(ids: List<Long>) = database.withTransaction {
        val activeIds = templateDao.getActiveTemplateIds()
        require(ids.size == activeIds.size && ids.toSet() == activeIds.toSet()) {
            "A ordem deve incluir cada ficha ativa exatamente uma vez"
        }
        ids.forEachIndexed { index, id ->
            templateDao.updateTemplateSortOrder(id, index)
        }
    }

    /**
     * Creates a ficha with its ordered exercise list and returns the
     * new template id. Exercise order is normalized to `0..n-1`
     * (unique and stable).
     *
     * @throws IllegalArgumentException when the name is blank, a text
     * exceeds the limits, or the list is empty (spec: "nome
     * obrigatório", "pelo menos 1 exercício").
     */
    suspend fun createTemplate(
        template: WorkoutTemplate,
        exercises: List<WorkoutTemplateExercise>
    ): Long {
        val validation = validateWorkoutTemplateInput(template.name, template.notes)
        require(validation.valid) { validation.message ?: "Ficha inválida" }
        require(exercises.isNotEmpty()) { "A ficha precisa de pelo menos um exercício" }
        exercises.forEach { requireValidTemplateExercise(it) }

        val now = System.currentTimeMillis()
        return database.withTransaction {
            val templateId = templateDao.insertTemplate(
                template
                    .copy(
                        id = 0,
                        createdAt = now,
                        updatedAt = now,
                        sortOrder = templateDao.getMaxSortOrder() + 1,
                    )
                    .toEntity()
            )
            insertOrderedExercises(templateId, exercises)
            templateId
        }
    }

    /**
     * Updates a ficha (name/notes). The stored `createdAt` and
     * `active` are preserved from the persisted row (see
     * [mergeTemplateUpdate]), so an edit can never falsify the
     * creation date or silently reactivate an archived ficha;
     * `updatedAt` is bumped to now. Flipping the active state is only
     * possible through the dedicated [archiveTemplate]/
     * [reactivateTemplate] flows.
     *
     * @throws IllegalArgumentException when the name is blank, a text
     * exceeds the limits, or the ficha does not exist.
     */
    suspend fun updateTemplate(template: WorkoutTemplate) {
        val validation = validateWorkoutTemplateInput(template.name, template.notes)
        require(validation.valid) { validation.message ?: "Ficha inválida" }
        require(template.id != 0L) { "Ficha sem id não pode ser atualizada" }
        val existing = requireNotNull(templateDao.getTemplateById(template.id)) {
            "Ficha ${template.id} não encontrada"
        }
        templateDao.updateTemplate(
            mergeTemplateUpdate(existing, template, updatedAt = System.currentTimeMillis())
        )
    }

    /**
     * Archive flow (soft delete): hides the ficha from the active
     * list while every session recorded from it stays intact.
     *
     * @throws IllegalArgumentException when the ficha does not exist.
     */
    suspend fun archiveTemplate(templateId: Long): Unit =
        setTemplateActive(templateId, active = false)

    /** Reactivation flow: makes an archived ficha active again. */
    suspend fun reactivateTemplate(templateId: Long): Unit =
        setTemplateActive(templateId, active = true)

    /**
     * Permanently removes a ficha and its lines. Finished sessions keep their
     * exercises and sets, and their snapshot name remains available after the
     * template reference is detached. An ongoing workout blocks the operation.
     */
    suspend fun deleteTemplate(templateId: Long) = database.withTransaction {
        val template = requireNotNull(templateDao.getTemplateById(templateId)) {
            "Ficha $templateId não encontrada"
        }
        require(sessionDao.getUnfinishedSessionForTemplate(templateId) == null) {
            "Finalize o treino em andamento antes de excluir esta ficha."
        }
        sessionDao.detachFinishedSessionsFromTemplate(templateId)
        templateDao.getTemplateExercises(templateId).forEach {
            templateDao.deleteTemplateExercise(it)
        }
        templateDao.deleteTemplate(template)
    }

    private suspend fun setTemplateActive(templateId: Long, active: Boolean) {
        val existing = requireNotNull(templateDao.getTemplateById(templateId)) {
            "Ficha $templateId não encontrada"
        }
        templateDao.updateTemplate(
            existing.copy(active = active, updatedAt = System.currentTimeMillis())
        )
    }

    /**
     * Atomically replaces the whole ordered exercise list of a ficha.
     * This single primitive covers adding, removing and reordering
     * exercises, and editing targets (séries/reps/descanso) and
     * per-exercise notes: the caller builds the final list and saves
     * it once. Order is normalized to `0..n-1` (unique and stable) and
     * ids are regenerated (nothing references template exercise rows,
     * so reinserting is history-safe).
     *
     * @throws IllegalArgumentException when the list is empty, a line
     * is invalid, or the ficha does not exist.
     */
    suspend fun replaceTemplateExercises(
        templateId: Long,
        exercises: List<WorkoutTemplateExercise>
    ) {
        require(templateId != 0L) { "Ficha inválida" }
        require(exercises.isNotEmpty()) { "A ficha precisa de pelo menos um exercício" }
        exercises.forEach { requireValidTemplateExercise(it) }

        database.withTransaction {
            requireNotNull(templateDao.getTemplateById(templateId)) {
                "Ficha $templateId não encontrada"
            }
            templateDao
                .getTemplateExercises(templateId)
                .forEach { templateDao.deleteTemplateExercise(it) }
            insertOrderedExercises(templateId, exercises)
        }
    }

    /**
     * Removes a single exercise line from a ficha. Recorded sessions
     * are untouched (their exercises are copies made at session start).
     *
     * @throws IllegalArgumentException when the line is not found in
     * the given ficha.
     */
    suspend fun removeTemplateExercise(templateId: Long, templateExerciseId: Long) {
        val existing = templateDao
            .getTemplateExercises(templateId)
            .firstOrNull { it.id == templateExerciseId }
        requireNotNull(existing) {
            "Exercício $templateExerciseId não encontrado na ficha $templateId"
        }
        templateDao.deleteTemplateExercise(existing)
    }

    /**
     * Targeted, in-place update of a single exercise line of a ficha
     * (Task 4 review follow-up): edits targets (séries/reps/descanso)
     * and notes without delete+reinsert. Identity, ficha membership
     * and order are preserved (see [mergeTemplateExerciseUpdate]) and
     * the ficha's `updatedAt` is bumped. Recorded sessions keep their
     * own copies, so history is untouched.
     *
     * @throws IllegalArgumentException when the line does not belong
     * to the given ficha, the targets are invalid or the notes exceed
     * the text limits.
     */
    suspend fun updateTemplateExercise(
        templateId: Long,
        templateExercise: WorkoutTemplateExercise
    ) {
        require(templateId != 0L) { "Ficha inválida" }
        require(templateExercise.id != 0L) { "Exercício da ficha sem id não pode ser atualizado" }
        requireValidTemplateExercise(templateExercise)

        database.withTransaction {
            val existing = templateDao
                .getTemplateExerciseById(templateExercise.id)
                ?.takeIf { it.templateId == templateId }
            requireNotNull(existing) {
                "Exercício ${templateExercise.id} não encontrado na ficha $templateId"
            }
            templateDao.updateTemplateExercise(
                mergeTemplateExerciseUpdate(existing, templateExercise)
            )
            touchTemplate(templateId)
        }
    }

    /**
     * Targeted reorder (Task 4 review follow-up): moves one exercise
     * line to a new position, rewriting the `orderIndex` of the
     * affected rows in place with the DAO update primitive — no
     * delete+reinsert. Order is renormalized to a unique, stable
     * `0..n-1` sequence and the ficha's `updatedAt` is bumped.
     *
     * @throws IllegalArgumentException when the ficha has no
     * exercises or the line does not belong to it.
     */
    suspend fun moveTemplateExercise(
        templateId: Long,
        templateExerciseId: Long,
        toPosition: Int
    ) {
        require(templateId != 0L) { "Ficha inválida" }
        require(templateExerciseId != 0L) { "Exercício da ficha inválido" }

        database.withTransaction {
            val lines = templateDao.getTemplateExercises(templateId)
            require(lines.isNotEmpty()) { "Ficha $templateId não tem exercícios" }
            require(lines.any { it.id == templateExerciseId }) {
                "Exercício $templateExerciseId não encontrado na ficha $templateId"
            }
            val oldOrder = lines.associateBy { it.id }
            reorderTemplateExerciseLines(lines, templateExerciseId, toPosition)
                .forEach { line ->
                    if (oldOrder.getValue(line.id).orderIndex != line.orderIndex) {
                        templateDao.updateTemplateExercise(line)
                    }
                }
            touchTemplate(templateId)
        }
    }

    /** Bumps `updatedAt` of an existing ficha, preserving every other field. */
    private suspend fun touchTemplate(templateId: Long) {
        val template = requireNotNull(templateDao.getTemplateById(templateId)) {
            "Ficha $templateId não encontrada"
        }
        templateDao.updateTemplate(
            template.copy(updatedAt = System.currentTimeMillis())
        )
    }

    /**
     * Re-checks the target rules and the notes limits before persisting
     * a line (last line of defense).
     */
    private fun requireValidTemplateExercise(line: WorkoutTemplateExercise) {
        val targets = validateTemplateExerciseTargets(
            line.targetSets,
            line.targetRepsMin,
            line.targetRepsMax,
            line.restSeconds
        )
        require(targets.valid) { targets.message ?: "Alvo inválido" }
        val notes = validateNotes(line.notes, "Observações do exercício")
        require(notes.valid) { notes.message ?: "Observações inválidas" }
    }

    private suspend fun insertOrderedExercises(
        templateId: Long,
        exercises: List<WorkoutTemplateExercise>
    ) {
        exercises.forEachIndexed { index, exercise ->
            templateDao.insertTemplateExercise(
                exercise
                    .copy(id = 0, templateId = templateId, orderIndex = index)
                    .toEntity()
            )
        }
    }

    // ------------------------------------------------------------------
    // Sessions (treinos) and history
    // ------------------------------------------------------------------

    /** Observes all sessions, most recent first. */
    fun observeSessions(): Flow<List<WorkoutSession>> =
        sessionDao.observeSessions().map { list -> list.map { it.toDomain() } }

    fun observeLatestUnfinishedSession(): Flow<WorkoutSession?> =
        sessionDao.observeLatestUnfinishedSession().map { it?.toDomain() }

    fun observeLatestFinishedSession(): Flow<WorkoutSession?> =
        sessionDao.observeLatestFinishedSession().map { it?.toDomain() }

    fun observeTemplateSetProgress(): Flow<Map<Long, TemplateSetProgress>> =
        includeWarmupsFlow().flatMapLatest { include ->
            sessionDao.observeTemplateSetProgress(include).map { rows ->
                rows.associate {
                    it.templateId to TemplateSetProgress(it.completedSets, it.targetSets)
                }
            }
        }

    /**
     * Observes every logged set of finished sessions with its session
     * date — the input of the profile volume chart. Read-only like the
     * rest of the history surface.
     */
    fun observeSessionVolume(): Flow<List<SessionVolumePoint>> =
        includeWarmupsFlow().flatMapLatest { include ->
            sessionDao.observeSessionVolume(include).map { rows ->
                rows.map {
                    SessionVolumePoint(it.sessionId, it.startedAt, it.exerciseName, it.weightKg, it.reps)
                }
            }
        }

    /** Total de pontos do ranking, derivado apenas de sessões concluídas. */
    fun observeRankingPoints(): Flow<Long> =
        includeWarmupsFlow().flatMapLatest { include ->
            sessionDao.observeRankingPoints(include).map { (it ?: 0.0).roundToLong() }
        }

    /** XP acumulado do Companheiro (tarefas, marcos de desafio e baús). */
    fun observeTotalXp(): Flow<Int> =
        sessionDao.observeTotalXp().map { it ?: 0 }


    /** Returns one session by id, or null when it does not exist. */
    suspend fun getSessionById(id: Long): WorkoutSession? =
        sessionDao.getSessionById(id)?.toDomain()

    /**
     * Returns the most recent session still running (`finishedAt`
     * null), or null when no workout is in progress. The session
     * screen uses it to resume an ongoing workout instead of silently
     * starting a second concurrent one (spec: "nenhuma ação comum
     * deve falhar em silêncio").
     */
    suspend fun getOngoingSession(): WorkoutSession? =
        sessionDao.getLatestUnfinishedSession()?.toDomain()

    /** Returns the exercises executed in a session, in template order. */
    suspend fun getSessionExercises(sessionId: Long): List<WorkoutSessionExercise> =
        sessionDao.getSessionExercises(sessionId).map { it.toDomain() }

    /** How [exerciseId] was performed last time (any finished session
     * other than [excludeSessionId]), or null when it was never
     * trained — feeds the first-set pre-fill in the workout screen.
     */
    suspend fun getLastSetForExercise(
        exerciseId: Long,
        excludeSessionId: Long = -1L,
    ): ExerciseLastSet? = sessionDao
        .getLastSetForExercise(exerciseId, excludeSessionId)
        ?.let { ExerciseLastSet(weightKg = it.weightKg, reps = it.reps, rpe = it.rpe) }

    /**
     * When each ficha was last trained (templateId → session start),
     * for the "treinei há N dias" hint on the ficha list.
     */
    fun observeLastWorkoutByTemplate(): Flow<Map<Long, Long>> =
        sessionDao.observeLastSessionByTemplate()
            .map { rows -> rows.associate { it.templateId to it.lastStartedAt } }

    /** Exercises performed in any finished session (history filter chips). */
    fun observeExercisesUsedInSessions(): Flow<List<Long>> =
        sessionDao.observeExercisesUsedInSessions()

    /** Sessions where [exerciseId] was performed, most recent first. */
    fun observeSessionsForExercise(exerciseId: Long): Flow<List<WorkoutSession>> =
        sessionDao.observeSessionsForExercise(exerciseId).map { list -> list.map { it.toDomain() } }

    /** Heaviest set per session for [exerciseId], oldest first (chart points). */
    fun observeExerciseProgress(exerciseId: Long): Flow<List<ExerciseProgressPoint>> =
        includeWarmupsFlow().flatMapLatest { include ->
            sessionDao.observeExerciseProgress(exerciseId, include).map { rows ->
                rows.map { ExerciseProgressPoint(it.startedAt, it.bestWeightKg) }
            }
        }

    /** Heaviest set in finished sessions before [excludeSessionId] (recordes do resumo). */
    suspend fun getBestWeightForExercise(exerciseId: Long, excludeSessionId: Long): Double? {
        val includeWarmups = settingsRepository?.warmupSetsCountForRanking?.first() ?: false
        return sessionDao.getBestWeightForExerciseExcluding(exerciseId, excludeSessionId, includeWarmups)
    }

    /**
     * True when the best counted set of [exerciseId] in the finished
     * session [sessionId] beats every earlier finished session. Warms
     * follow the same preference as ranking/records.
     */
    suspend fun isPersonalRecordInSession(
        exerciseId: Long,
        sessionId: Long,
        sessionStartedAt: Long,
        sets: List<WorkoutSet>,
    ): Boolean {
        val includeWarmups = settingsRepository?.warmupSetsCountForRanking?.first() ?: false
        val counted = if (includeWarmups) sets else sets.filterNot { it.setType == WorkoutSetType.WARMUP }
        val bestToday = counted.maxOfOrNull { it.weightKg }
        if (bestToday == null || bestToday <= 0.0) return false
        val previous = sessionDao.getBestWeightForExerciseBefore(
            exerciseId = exerciseId,
            excludeSessionId = sessionId,
            beforeStartedAt = sessionStartedAt,
            includeWarmups = includeWarmups,
        )
        return com.gymfiik.app.domain.model.isPersonalRecord(bestToday, previous)
    }

    /** Heaviest set ever logged for [exerciseId] (null when never trained). */
    fun observeBestWeightForExercise(exerciseId: Long): Flow<Double?> =
        includeWarmupsFlow().flatMapLatest { include ->
            sessionDao.observeBestWeightForExercise(exerciseId, include)
        }

    /** Best estimated 1RM for [exerciseId] (Epley, null when never trained). */
    fun observeBestEstimatedOneRmForExercise(exerciseId: Long): Flow<Double?> =
        includeWarmupsFlow().flatMapLatest { include ->
            sessionDao.observeBestEstimatedOneRmForExercise(exerciseId, include)
        }

    /**
     * Loads every finished session with its exercises and sets for the
     * history CSV export. Reads the full tables once — the same shape
     * the backup already reads, and bounded by the local dataset.
     */
    suspend fun getFinishedSessionsForExport(): List<com.gymfiik.app.domain.model.HistoryExportSession> {
        val sessions = sessionDao.getAllSessions().map { it.toDomain() }
            .filter { it.finishedAt != null }
        val templateNames = templateDao.getAllTemplates().associate { it.id to it.name }
        val exercisesById = database.exerciseDao().getAll()
            .map { it.toDomain() }
            .associateBy { it.id }
        val linesBySession = sessionDao.getAllSessionExercises()
            .map { it.toDomain() }
            .groupBy { it.sessionId }
        val setsByLine = sessionDao.getAllSets()
            .map { it.toDomain() }
            .groupBy { it.sessionExerciseId }
        return sessions.map { session ->
            com.gymfiik.app.domain.model.HistoryExportSession(
                session = session,
                templateName = session.templateName
                    ?: session.templateId?.let { templateNames[it] },
                exercises = linesBySession[session.id].orEmpty()
                    .sortedBy { it.orderIndex }
                    .map { line ->
                        com.gymfiik.app.domain.model.HistoryExportExercise(
                            exercise = exercisesById[line.exerciseId],
                            sets = setsByLine[line.id].orEmpty().sortedBy { it.setNumber },
                        )
                    },
            )
        }
    }

    /** True when at least one workout was finished in [start, end). */
    suspend fun hasFinishedSessionBetween(start: Long, end: Long): Boolean =
        sessionDao.countFinishedSessionsBetween(start, end) > 0

    /** Returns the logged sets of one session exercise, by set number. */
    suspend fun getSetsForSessionExercise(sessionExerciseId: Long): List<WorkoutSet> =
        sessionDao.getSetsForSessionExercise(sessionExerciseId).map { it.toDomain() }

    /** Reads all sets of a session once and groups them by session exercise. */
    suspend fun getSetsForSession(sessionId: Long): Map<Long, List<WorkoutSet>> =
        sessionDao.getSetsForSession(sessionId).map { it.toDomain() }
            .groupBy { it.sessionExerciseId }

    /**
     * Starts a workout session and returns the new session id.
     *
     * When [templateId] points to a ficha, its exercises are copied
     * into the session in template order — the executed list stays
     * stable even if the ficha is edited later. Only active fichas can
     * start a session (the archived ones must be reactivated first).
     * A null [templateId] starts a free/ad-hoc session with no
     * pre-populated exercises.
     *
     * @throws IllegalArgumentException when the ficha does not exist,
     * is archived, has no exercises, or the notes exceed the limits.
     */
    suspend fun startSession(
        templateId: Long?,
        notes: String? = null,
        missedDayEpochDay: Long? = null,
    ): Long {
        val notesValidation = validateNotes(notes, "Observações do treino")
        require(notesValidation.valid) { notesValidation.message ?: "Observações inválidas" }

        val template = templateId?.let { id ->
            val found = requireNotNull(templateDao.getTemplateById(id)) {
                "Ficha $id não encontrada"
            }
            require(found.active) { "Ficha ${found.name} está arquivada" }
            found
        }

        return database.withTransaction {
            val sessionId = sessionDao.insertSession(
                WorkoutSession(
                    templateId = template?.id,
                    templateName = template?.name,
                    notes = notes,
                    missedDayEpochDay = missedDayEpochDay,
                ).toEntity()
            )
            if (template != null) {
                val templateExercises = templateDao.getTemplateExercises(template.id)
                require(templateExercises.isNotEmpty()) {
                    "Ficha ${template.name} não tem exercícios"
                }
                templateExercises.forEach { templateExercise ->
                    sessionDao.insertSessionExercise(
                        WorkoutSessionExercise(
                            sessionId = sessionId,
                            exerciseId = templateExercise.exerciseId,
                            orderIndex = templateExercise.orderIndex
                        ).toEntity()
                    )
                }
            }
            sessionId
        }
    }

    /**
     * Logs a set (série) for a session exercise and returns it with
     * the persisted id. [WorkoutSet.setNumber] is assigned
     * automatically as the next sequential number, so numbering stays
     * gap-free even after concurrent UI actions.
     *
     * @throws IllegalArgumentException when reps is not positive,
     * weight is negative, [rpe] is outside `1..10` (spec: "campos
     * numéricos inválidos") or the notes exceed the limits.
     */
    suspend fun logSet(
        sessionExerciseId: Long,
        reps: Int,
        weightKg: Double,
        rpe: Double? = null,
        notes: String? = null,
        setType: WorkoutSetType = WorkoutSetType.PRINCIPAL,
    ): WorkoutSet {
        require(reps > 0) { "Repetições devem ser maiores que zero" }
        val numbers = validateWorkoutSetNumbers(weightKg, rpe)
        require(numbers.valid) { numbers.message ?: "Valores da série inválidos" }
        val notesValidation = validateNotes(notes, "Observações da série")
        require(notesValidation.valid) { notesValidation.message ?: "Observações inválidas" }

        return database.withTransaction {
            val setNumber = sessionDao
                .getSetsForSessionExercise(sessionExerciseId)
                .size + 1
            val set = WorkoutSet(
                sessionExerciseId = sessionExerciseId,
                setNumber = setNumber,
                reps = reps,
                weightKg = weightKg,
                rpe = rpe,
                notes = notes,
                setType = setType,
            )
            val id = sessionDao.insertSet(set.toEntity())
            set.copy(id = id)
        }
    }

    /** Deletes a set only while its session is active and compacts the remaining numbers. */
    suspend fun deleteSet(setId: Long) = database.withTransaction {
        val set = requireNotNull(sessionDao.getSetById(setId)) { "Série não encontrada" }
        val exercise = requireNotNull(sessionDao.getSessionExerciseById(set.sessionExerciseId)) {
            "Exercício da série não encontrado"
        }
        val session = requireNotNull(sessionDao.getSessionById(exercise.sessionId)) {
            "Sessão não encontrada"
        }
        require(session.finishedAt == null) { "Séries de treinos concluídos não podem ser excluídas" }
        sessionDao.deleteSetById(setId)
        sessionDao.getSetsForSessionExercise(exercise.id).forEachIndexed { index, remaining ->
            val number = index + 1
            if (remaining.setNumber != number) {
                sessionDao.updateSet(remaining.copy(setNumber = number))
            }
        }
    }

    /**
     * Adds an exercise to an ongoing session (appended at the end).
     * The same exercise may appear twice, like in a ficha, because
     * rest periods can split it into two blocks.
     *
     * @throws IllegalArgumentException when the session is finished,
     * does not exist, or the exercise is not in the catalog.
     */
    suspend fun addExerciseToSession(sessionId: Long, exerciseId: Long): WorkoutSessionExercise =
        database.withTransaction {
            requireUnfinishedSession(sessionId)
            requireNotNull(database.exerciseDao().getById(exerciseId)) {
                "Exercício $exerciseId não encontrado"
            }
            val nextOrder = (sessionDao.getSessionExercises(sessionId).maxOfOrNull { it.orderIndex } ?: -1) + 1
            val line = WorkoutSessionExercise(
                sessionId = sessionId,
                exerciseId = exerciseId,
                orderIndex = nextOrder,
            )
            line.copy(id = sessionDao.insertSessionExercise(line.toEntity()))
        }

    /**
     * Removes one exercise (and its logged sets) from an ongoing
     * session and renumbers the remaining order. Finished history is
     * never touched. Undo is the caller's job: the screen confirms
     * before calling when the exercise already has sets.
     *
     * @throws IllegalArgumentException when the session is finished
     * or the exercise line does not belong to an ongoing session.
     */
    suspend fun removeExerciseFromSession(sessionExerciseId: Long) =
        database.withTransaction {
            val line = requireNotNull(sessionDao.getSessionExerciseById(sessionExerciseId)) {
                "Exercício da sessão não encontrado"
            }
            requireUnfinishedSession(line.sessionId)
            sessionDao.deleteSetsForSessionExercise(line.id)
            sessionDao.deleteSessionExerciseById(line.id)
            sessionDao.getSessionExercises(line.sessionId).forEachIndexed { index, remaining ->
                if (remaining.orderIndex != index) {
                    sessionDao.updateSessionExercise(remaining.copy(orderIndex = index))
                }
            }
        }

    /**
     * Move uma sessão concluída para [targetDate] — a pessoa fez o
     * treino de um dia anterior e escolheu contá-lo para o dia perdido.
     * Mantém o horário de início e a duração; sessões em andamento não
     * podem ser remarcadas.
     *
     * @throws IllegalArgumentException quando a sessão não existe ou
     * ainda não foi concluída.
     */
    suspend fun moveSessionToDate(sessionId: Long, targetDate: LocalDate) =
        database.withTransaction {
            val existing = requireNotNull(sessionDao.getSessionById(sessionId)) {
                "Sessão $sessionId não encontrada"
            }
            require(existing.finishedAt != null) { "Só é possível remarcar um treino concluído" }
            val (newStart, newFinish) = shiftSessionMillisToDate(
                startedAt = existing.startedAt,
                finishedAt = existing.finishedAt,
                targetDate = targetDate,
            )
            if (newStart != existing.startedAt || newFinish != existing.finishedAt) {
                sessionDao.updateSession(
                    existing.copy(startedAt = newStart, finishedAt = newFinish),
                )
            }
        }

    private suspend fun requireUnfinishedSession(sessionId: Long) {
        val session = requireNotNull(sessionDao.getSessionById(sessionId)) {
            "Sessão $sessionId não encontrada"
        }
        require(session.finishedAt == null) { "Esta sessão já foi concluída" }
    }

    /**
     * Finishes a session. `finishedAt` is set only on the first
     * finish, so re-finishing never rewrites history; when [notes] is
     * provided it replaces the session notes, otherwise the existing
     * notes are kept.
     *
     * When [applySessionToTemplate] is true (the user answered "yes"
     * in the finish dialog), the ficha that started the session is
     * rewritten in the same transaction to mirror the exercises
     * actually performed — added/removed during the workout included.
     * Free sessions have no ficha to update and ignore the flag.
     *
     * @throws IllegalArgumentException when the session does not exist,
     * the notes exceed the limits, or applying would empty the ficha.
     */
    suspend fun finishSession(
        sessionId: Long,
        notes: String? = null,
        applySessionToTemplate: Boolean = false,
    ) {
        val notesValidation = validateNotes(notes, "Observações do treino")
        require(notesValidation.valid) { notesValidation.message ?: "Observações inválidas" }

        database.withTransaction {
            val existing = requireNotNull(sessionDao.getSessionById(sessionId)) {
                "Sessão $sessionId não encontrada"
            }
            val templateId = existing.templateId
            if (applySessionToTemplate && templateId != null) {
                val sessionExercises = sessionDao.getSessionExercises(sessionId).map { it.toDomain() }
                require(sessionExercises.isNotEmpty()) {
                    "A sessão ficou sem exercícios: mantenha a ficha original"
                }
                val template = requireNotNull(templateDao.getTemplateById(templateId)) {
                    "Ficha $templateId não encontrada"
                }
                val setsByLine = sessionDao.getSetsForSession(sessionId)
                    .map { it.toDomain() }
                    .groupBy { it.sessionExerciseId }
                val newLines = templateLinesFromSession(
                    templateId = templateId,
                    templateLines = templateDao.getTemplateExercises(templateId).map { it.toDomain() },
                    sessionExercises = sessionExercises,
                    setsBySessionExercise = setsByLine,
                )
                templateDao.getTemplateExercises(templateId)
                    .forEach { templateDao.deleteTemplateExercise(it) }
                insertOrderedExercises(templateId, newLines)
                templateDao.updateTemplate(
                    template.copy(updatedAt = System.currentTimeMillis()),
                )
            }
            if (existing.finishedAt == null || notes != null) {
                sessionDao.updateSession(
                    existing.copy(
                        finishedAt = existing.finishedAt ?: System.currentTimeMillis(),
                        notes = notes ?: existing.notes,
                        // A pergunta pós-treino usa o estado em memória;
                        // a sessão concluída não guarda mais pendência.
                        missedDayEpochDay = null,
                    )
                )
            }
        }
    }
}

/**
 * Desloca o início/fim de uma sessão para que o início caia em
 * [targetDate], preservando o horário local e a duração. Devolve os
 * valores originais quando a sessão já está na data pedida.
 */
internal fun shiftSessionMillisToDate(
    startedAt: Long,
    finishedAt: Long?,
    targetDate: LocalDate,
    zone: ZoneId = ZoneId.systemDefault(),
): Pair<Long, Long?> {
    val start = Instant.ofEpochMilli(startedAt).atZone(zone)
    val days = ChronoUnit.DAYS.between(start.toLocalDate(), targetDate)
    if (days == 0L) return startedAt to finishedAt
    val shiftedStart = start.plusDays(days).toInstant().toEpochMilli()
    val shiftedFinish = finishedAt?.let {
        Instant.ofEpochMilli(it).atZone(zone).plusDays(days).toInstant().toEpochMilli()
    }
    return shiftedStart to shiftedFinish
}
