package com.gymfiik.app.repository

import com.gymfiik.app.data.local.dao.BodyMetricDao
import com.gymfiik.app.data.local.mappers.toDomain
import com.gymfiik.app.data.local.mappers.toEntity
import com.gymfiik.app.domain.model.BodyMetricEntry
import com.gymfiik.app.domain.model.ValidationResult
import com.gymfiik.app.domain.model.validateNotes
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Validates a body metric entry (spec rule): besides the mandatory
 * date — guaranteed by the non-null [BodyMetricEntry.date] type — at
 * least one physical field must be filled; notes alone are not enough.
 * The optional [BodyMetricEntry.notes] must also respect the free-text
 * limits (size and no control characters).
 *
 * Top-level so the form (Task 9) and its planned test
 * `BodyMetricsValidationTest` can call it directly.
 */
fun validateBodyMetricEntry(entry: BodyMetricEntry): ValidationResult {
    if (entry.weightKg == null &&
        entry.bodyFatPercent == null &&
        entry.chestCm == null &&
        entry.waistCm == null &&
        entry.hipCm == null &&
        entry.leftArmCm == null &&
        entry.rightArmCm == null &&
        entry.leftThighCm == null &&
        entry.rightThighCm == null
    ) {
        return ValidationResult(false, "Informe pelo menos uma medida ou peso")
    }
    return validateNotes(entry.notes, "Observações do registro")
}

/**
 * Repository for body metric history — the single Room access point
 * used by the body metrics ViewModels.
 *
 * Entries are append-only (the spec's Corpo actions only register and
 * list entries), so no update/delete flows are exposed. [addEntry]
 * enforces the "at least one physical field" rule and the text limits
 * as the last line of defense; ViewModels validate the same rules for
 * immediate UX feedback.
 */
class BodyMetricsRepository(private val dao: BodyMetricDao) {

    /** Observes all entries, most recent date first. */
    fun observeEntries(): Flow<List<BodyMetricEntry>> =
        dao.observeEntries().map { list -> list.map { it.toDomain() } }

    /**
     * Persists a new entry and returns its id.
     *
     * @throws IllegalArgumentException when no physical field is
     * filled (spec: "além da data, pelo menos um campo físico deve
     * ser preenchido") or the notes exceed the text limits.
     */
    suspend fun addEntry(entry: BodyMetricEntry): Long {
        val validation = validateBodyMetricEntry(entry)
        require(validation.valid) { validation.message ?: "Registro corporal inválido" }
        return dao.insert(entry.toEntity())
    }
}
