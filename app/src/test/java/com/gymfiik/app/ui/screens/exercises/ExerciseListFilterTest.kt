package com.gymfiik.app.ui.screens.exercises

import com.gymfiik.app.domain.model.Exercise
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Covers the exercise list search/filter (Task 10 follow-up): the
 * name query matches case- and accent-insensitively ("triceps" finds
 * "Tríceps"), the muscle-group/equipment facets filter on exact
 * catalog values, query and facets combine with AND, and the chip
 * options come out sorted and de-duplicated.
 */
class ExerciseListFilterTest {

    private val catalog = listOf(
        Exercise(id = 1, name = "Supino Reto", primaryMuscleGroup = "Peito", equipment = "Barra"),
        Exercise(id = 2, name = "Tríceps na Testeira", primaryMuscleGroup = "Tríceps", equipment = "Cabo"),
        Exercise(id = 3, name = "Rosca Direta", primaryMuscleGroup = "Braço", equipment = "Halter"),
        Exercise(id = 4, name = "Supino Inclinado", primaryMuscleGroup = "Peito", equipment = "Halter"),
        Exercise(id = 5, name = "Flexão de Braço", primaryMuscleGroup = "Peito"),
    )

    // normalizeSearchText ---------------------------------------------------

    @Test
    fun searchTextFoldsCaseAndDiacritics() {
        assertEquals("triceps na testeira", normalizeSearchText("Tríceps na Testeira"))
        assertEquals("supino", normalizeSearchText("SUPINO"))
    }

    // query ------------------------------------------------------------------

    @Test
    fun queryMatchesNameAsSubstringIgnoringCaseAndAccents() {
        val filtered = filterExercises(catalog, ExerciseListFilter(query = "triceps"))

        assertEquals(listOf(catalog[1]), filtered)
    }

    @Test
    fun queryMatchesMultipleExercises() {
        val filtered = filterExercises(catalog, ExerciseListFilter(query = "supino"))

        assertEquals(listOf(catalog[0], catalog[3]), filtered)
    }

    @Test
    fun blankQueryMatchesEverything() {
        val filtered = filterExercises(catalog, ExerciseListFilter(query = "   "))

        assertEquals(catalog, filtered)
    }

    // facets -----------------------------------------------------------------

    @Test
    fun muscleGroupFacetFiltersOnTheExactValue() {
        val filtered = filterExercises(catalog, ExerciseListFilter(muscleGroup = "Peito"))

        assertEquals(listOf(catalog[0], catalog[3], catalog[4]), filtered)
    }

    @Test
    fun equipmentFacetFiltersOnTheExactValue() {
        val filtered = filterExercises(catalog, ExerciseListFilter(equipment = "Halter"))

        assertEquals(listOf(catalog[2], catalog[3]), filtered)
    }

    @Test
    fun facetsExcludeExercisesWithoutTheField() {
        val byEquipment = filterExercises(catalog, ExerciseListFilter(equipment = "Cabo"))

        // Flexão de Braço has no equipment: not listed under any facet.
        assertTrue(byEquipment.all { it.equipment == "Cabo" })
    }

    @Test
    fun queryAndFacetsCombineWithAnd() {
        val filtered = filterExercises(
            catalog,
            ExerciseListFilter(query = "supino", muscleGroup = "Peito", equipment = "Halter"),
        )

        assertEquals(listOf(catalog[3]), filtered)
    }

    @Test
    fun filterThatMatchesNothingIsEmpty() {
        assertTrue(filterExercises(catalog, ExerciseListFilter(query = "agachamento")).isEmpty())
    }

    // ExerciseListFilter.isActive --------------------------------------------

    @Test
    fun isActiveReflectsEveryFacet() {
        assertFalse(ExerciseListFilter().isActive)
        assertTrue(ExerciseListFilter(query = "supino").isActive)
        assertTrue(ExerciseListFilter(muscleGroup = "Peito").isActive)
        assertTrue(ExerciseListFilter(equipment = "Barra").isActive)
        assertFalse(ExerciseListFilter(query = "   ").isActive)
    }

    // distinctFilterOptions --------------------------------------------------

    @Test
    fun optionsAreSortedDeduplicatedAndNotBlank() {
        val options = distinctFilterOptions(
            listOf("Cabo", null, "  ", " Barra ", "Halter", "Barra")
        )

        assertEquals(listOf("Barra", "Cabo", "Halter"), options)
    }

    @Test
    fun optionsAreEmptyWhenNothingIsFilled() {
        assertTrue(distinctFilterOptions(listOf(null, null)).isEmpty())
    }
}
