package com.gymfiik.app.repository

import com.gymfiik.app.data.local.dao.BodyMetricDao
import com.gymfiik.app.data.local.entities.BodyMetricEntryEntity
import com.gymfiik.app.domain.model.BodyMetricEntry
import com.gymfiik.app.domain.model.TextLimits
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/**
 * Covers the spec rule of the body metric registry (Task 9): besides
 * the mandatory date — guaranteed by the non-null
 * [BodyMetricEntry.date] type; the form always carries one — at least
 * one physical field must be filled. The rule ships in Task 5's
 * [validateBodyMetricEntry] and is re-enforced by
 * [BodyMetricsRepository.addEntry]; the form (Task 9) calls the same
 * function for immediate feedback.
 */
class BodyMetricsValidationTest {

    private val date = LocalDate.of(2026, 9, 24)

    @Test
    fun entryWithoutPhysicalFieldsIsInvalid() {
        val result = validateBodyMetricEntry(BodyMetricEntry(date = date))

        assertFalse(result.valid)
        assertEquals("Informe pelo menos uma medida ou peso", result.message)
    }

    @Test
    fun notesAloneDoNotCountAsAPhysicalField() {
        val result = validateBodyMetricEntry(
            BodyMetricEntry(date = date, notes = "voltei do corte")
        )

        assertFalse(result.valid)
        assertEquals("Informe pelo menos uma medida ou peso", result.message)
    }

    @Test
    fun weightAloneIsValid() {
        val result = validateBodyMetricEntry(
            BodyMetricEntry(date = date, weightKg = 82.5)
        )

        assertTrue(result.valid)
        assertNull(result.message)
    }

    @Test
    fun nonFinitePhysicalValuesAreRejected() {
        listOf(Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY).forEach { value ->
            assertFalse(validateBodyMetricEntry(BodyMetricEntry(date = date, weightKg = value)).valid)
            assertFalse(
                validateBodyMetricEntry(BodyMetricEntry(date = date, bodyFatPercent = value)).valid,
            )
            assertFalse(validateBodyMetricEntry(BodyMetricEntry(date = date, chestCm = value)).valid)
            assertFalse(validateBodyMetricEntry(BodyMetricEntry(date = date, waistCm = value)).valid)
            assertFalse(validateBodyMetricEntry(BodyMetricEntry(date = date, hipCm = value)).valid)
            assertFalse(validateBodyMetricEntry(BodyMetricEntry(date = date, leftArmCm = value)).valid)
            assertFalse(validateBodyMetricEntry(BodyMetricEntry(date = date, rightArmCm = value)).valid)
            assertFalse(validateBodyMetricEntry(BodyMetricEntry(date = date, leftThighCm = value)).valid)
            assertFalse(validateBodyMetricEntry(BodyMetricEntry(date = date, rightThighCm = value)).valid)
        }
    }

    @Test
    fun notesOverTheTextLimitAreRejected() {
        val result = validateBodyMetricEntry(
            BodyMetricEntry(
                date = date,
                weightKg = 82.5,
                notes = "a".repeat(TextLimits.NOTES + 1),
            )
        )

        assertFalse(result.valid)
        assertEquals(
            "Observações do registro: máximo de ${TextLimits.NOTES} caracteres",
            result.message,
        )
    }

    @Test
    fun everyPhysicalFieldAloneSatisfiesTheRule() {
        val singles = listOf(
            "peso" to BodyMetricEntry(date = date, weightKg = 82.5),
            "gordura corporal" to BodyMetricEntry(date = date, bodyFatPercent = 18.0),
            "peito" to BodyMetricEntry(date = date, chestCm = 102.0),
            "cintura" to BodyMetricEntry(date = date, waistCm = 84.0),
            "quadril" to BodyMetricEntry(date = date, hipCm = 98.0),
            "braço esquerdo" to BodyMetricEntry(date = date, leftArmCm = 36.0),
            "braço direito" to BodyMetricEntry(date = date, rightArmCm = 36.5),
            "coxa esquerda" to BodyMetricEntry(date = date, leftThighCm = 58.0),
            "coxa direita" to BodyMetricEntry(date = date, rightThighCm = 58.5),
        )

        singles.forEach { (name, entry) ->
            assertTrue(
                "esperava que '$name' isolado satisfizesse a regra",
                validateBodyMetricEntry(entry).valid
            )
        }
    }

    @Test
    fun repositoryRejectsEntryWithoutPhysicalFields() = runBlocking {
        val dao = FakeBodyMetricDao()
        val repository = BodyMetricsRepository(dao)

        try {
            repository.addEntry(BodyMetricEntry(date = date))
            fail("addEntry deveria recusar um registro sem campos físicos")
        } catch (e: IllegalArgumentException) {
            assertEquals("Informe pelo menos uma medida ou peso", e.message)
        }
        // Nothing leaked past the last line of defense.
        assertTrue(dao.rows.isEmpty())
    }

    @Test
    fun repositoryInsertsValidEntryAndReturnsItsId() = runBlocking {
        val dao = FakeBodyMetricDao()
        val repository = BodyMetricsRepository(dao)

        val id = repository.addEntry(
            BodyMetricEntry(date = date, weightKg = 82.5, notes = "de manhã, em jejum")
        )

        assertEquals(1L, id)
        val stored = dao.rows.single()
        // The mandatory date reaches persistence untouched.
        assertEquals(date, stored.date)
        assertEquals(82.5, stored.weightKg!!, 0.0)
        assertEquals("de manhã, em jejum", stored.notes)
    }

    @Test
    fun repositoryObservesEntriesAsDomainModels() = runBlocking {
        val dao = FakeBodyMetricDao()
        val repository = BodyMetricsRepository(dao)
        repository.addEntry(BodyMetricEntry(date = date, weightKg = 82.5))
        repository.addEntry(
            BodyMetricEntry(date = date.plusDays(1), chestCm = 102.0, notes = "pós-treino")
        )

        val entries = repository.observeEntries().first()

        assertEquals(listOf(1L, 2L), entries.map { it.id })
        val second = entries.single { it.id == 2L }
        assertEquals(date.plusDays(1), second.date)
        assertEquals(102.0, second.chestCm!!, 0.0)
        assertNull(second.weightKg)
        assertEquals("pós-treino", second.notes)
    }

    /**
     * In-memory [BodyMetricDao] — Room never runs in unit tests. The
     * real query orders by date DESC; the fake keeps insertion order,
     * which is enough for the mapping assertions above.
     */
    private class FakeBodyMetricDao : BodyMetricDao {
        val rows = mutableListOf<BodyMetricEntryEntity>()
        private val emissions = MutableStateFlow<List<BodyMetricEntryEntity>>(emptyList())

        override fun observeEntries(): Flow<List<BodyMetricEntryEntity>> = emissions

        override fun observeLatestEntry(): Flow<BodyMetricEntryEntity?> = emissions.map { rows ->
            rows.maxWithOrNull(compareBy({ it.date }, { it.id }))
        }

        override suspend fun insert(entry: BodyMetricEntryEntity): Long {
            val id = rows.size + 1L
            rows += entry.copy(id = id)
            emissions.value = rows.toList()
            return id
        }

        override suspend fun getAll(): List<BodyMetricEntryEntity> = rows.toList()

        override suspend fun deleteAll() {
            rows.clear()
            emissions.value = emptyList()
        }
    }
}
