package com.gymfiik.app.ui.components

import com.gymfiik.app.data.seed.SEED_EXERCISES
import com.gymfiik.app.domain.model.Exercise
import com.gymfiik.app.ui.screens.exercises.ExerciseListFilter
import com.gymfiik.app.ui.screens.exercises.matchesExerciseFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * O mapa de nomes localizados cobre exatamente o catálogo seed (nenhum
 * nome sem tradução, nenhuma tradução sobrando) e a busca do catálogo
 * também encontra o nome traduzido, não só o gravado em português.
 */
class ExerciseDisplayNameTest {

    @Test
    fun seedNamesAreFullyCoveredByLocalizedMap() {
        val seedNames = SEED_EXERCISES.map { it.name }.toSet()
        assertEquals(seedNames, SEED_EXERCISE_NAME_RES.keys)
        assertTrue(SEED_EXERCISE_NAME_RES.values.toSet().size == SEED_EXERCISE_NAME_RES.size)
    }

    @Test
    fun muscleGroupsAndEquipmentAreCovered() {
        SEED_EXERCISES.forEach { seed ->
            assertTrue(seed.muscleGroup in SEED_MUSCLE_GROUP_RES)
            assertTrue(seed.equipment in SEED_EQUIPMENT_RES)
        }
    }

    @Test
    fun searchMatchesBothStoredAndLocalizedName() {
        val stored = Exercise(id = 1, name = "Supino reto com barra")
        val filter = ExerciseListFilter(query = "bench")
        val resolver: (String) -> String = { if (it == stored.name) "Flat barbell bench press" else it }

        // Sem resolver, o nome gravado em português não encontra "bench".
        assertTrue(!matchesExerciseFilter(stored, filter) { "supino reto" })
        assertTrue(!matchesExerciseFilter(stored, ExerciseListFilter(query = "agachamento")) { "supino reto" })
        // Com o nome localizado do idioma ativo, a busca encontra.
        assertTrue(matchesExerciseFilter(stored, filter, resolver))
    }
}
