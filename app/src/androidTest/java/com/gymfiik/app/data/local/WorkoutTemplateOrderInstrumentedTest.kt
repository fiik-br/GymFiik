package com.gymfiik.app.data.local

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.gymfiik.app.data.local.entities.ExerciseEntity
import com.gymfiik.app.data.local.entities.WorkoutTemplateEntity
import com.gymfiik.app.domain.model.WorkoutTemplate
import com.gymfiik.app.domain.model.WorkoutTemplateExercise
import com.gymfiik.app.repository.WorkoutRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WorkoutTemplateOrderInstrumentedTest {

    private lateinit var database: AppDatabase
    private lateinit var repository: WorkoutRepository

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AppDatabase::class.java,
        ).build()
        repository = WorkoutRepository(
            database.workoutTemplateDao(),
            database.workoutSessionDao(),
            database,
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun newTemplatesAppendAndActiveTemplatesKeepManualOrder() = runBlocking {
        val exerciseId = database.exerciseDao().insert(
            ExerciseEntity(
                name = "Exercício",
                primaryMuscleGroup = null,
                equipment = null,
                notes = null,
                photoUri = null,
                active = true,
                createdAt = 1L,
                custom = true,
            ),
        )
        suspend fun create(name: String): Long = repository.createTemplate(
            WorkoutTemplate(name = name, sortOrder = 999),
            listOf(WorkoutTemplateExercise(exerciseId = exerciseId)),
        )

        val segunda = create("Segunda")
        val quinta = create("Quinta")
        val terca = create("Terça")
        assertEquals(
            listOf(0, 1, 2),
            database.workoutTemplateDao().getAllTemplates().map { it.sortOrder },
        )
        val archived = database.workoutTemplateDao().insertTemplate(
            WorkoutTemplateEntity(
                name = "Arquivada",
                notes = null,
                active = false,
                createdAt = 1L,
                updatedAt = 1L,
                sortOrder = 50,
            ),
        )

        repository.reorderTemplates(listOf(terca, segunda, quinta))

        val active = repository.observeActiveTemplates().first()
        assertEquals(listOf(terca, segunda, quinta), active.map { it.id })
        assertEquals(listOf(0, 1, 2), active.map { it.sortOrder })
        assertEquals(50, repository.getTemplateById(archived)!!.sortOrder)
    }
}
