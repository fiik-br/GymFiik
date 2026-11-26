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
    val physicalValues = listOf(
        "Peso (kg)" to entry.weightKg,
        "Gordura corporal (%)" to entry.bodyFatPercent,
        "Peito (cm)" to entry.chestCm,
        "Cintura (cm)" to entry.waistCm,
        "Quadril (cm)" to entry.hipCm,
        "Braço esquerdo (cm)" to entry.leftArmCm,
        "Braço direito (cm)" to entry.rightArmCm,
        "Coxa esquerda (cm)" to entry.leftThighCm,
        "Coxa direita (cm)" to entry.rightThighCm,
    )
    physicalValues.forEach { (label, value) ->
        if (value != null && !value.isFinite()) {
            return ValidationResult(false, "$label deve ser um número finito")
        }
        if (value != null && value <= 0.0) {
            return ValidationResult(false, "$label deve ser maior que zero")
        }
    }
    if (entry.bodyFatPercent != null && entry.bodyFatPercent > 100.0) {
        return ValidationResult(false, "Gordura corporal (%) deve ser no máximo 100")
    }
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

    /** Observes only the latest entry for the Home summary. */
    fun observeLatestEntry(): Flow<BodyMetricEntry?> =
        dao.observeLatestEntry().map { it?.toDomain() }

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
