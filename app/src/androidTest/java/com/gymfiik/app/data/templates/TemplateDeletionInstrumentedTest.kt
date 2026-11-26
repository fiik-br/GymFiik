package com.gymfiik.app.data.templates

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.gymfiik.app.data.local.AppDatabase
import com.gymfiik.app.domain.model.Exercise
import com.gymfiik.app.domain.model.WorkoutTemplate
import com.gymfiik.app.domain.model.WorkoutTemplateExercise
import com.gymfiik.app.repository.ExerciseRepository
import com.gymfiik.app.repository.WorkoutRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TemplateDeletionInstrumentedTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private lateinit var database: AppDatabase
    private lateinit var exerciseRepository: ExerciseRepository
    private lateinit var repository: WorkoutRepository

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        exerciseRepository = ExerciseRepository(database.exerciseDao())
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
    fun deletingTemplatePreservesFinishedSession() = runBlocking {
        val templateId = createTemplateWithExercise()
        val sessionId = repository.startSession(templateId)
        val sessionExerciseId = repository.getSessionExercises(sessionId).single().id
        repository.logSet(sessionExerciseId, reps = 10, weightKg = 100.0)
        repository.finishSession(sessionId, "Treino concluído")

        repository.deleteTemplate(templateId)

        assertNull(repository.getTemplateById(templateId))
        val preserved = repository.observeSessions().first().single()
        assertEquals(sessionId, preserved.id)
        assertNull(preserved.templateId)
        assertEquals("Costas A", preserved.templateName)
        assertEquals(1, repository.getSetsForSession(sessionId).values.single().size)
    }

    @Test
    fun unfinishedSessionBlocksDeletion() = runBlocking {
        val templateId = createTemplateWithExercise()
        val sessionId = repository.startSession(templateId)

        val error = assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.deleteTemplate(templateId) }
        }

        assertEquals("Finalize o treino em andamento antes de excluir esta ficha.", error.message)
        assertNotNull(repository.getTemplateById(templateId))
        assertEquals(templateId, repository.getSessionById(sessionId)?.templateId)
    }

    private suspend fun createTemplateWithExercise(): Long {
        val exerciseId = exerciseRepository.saveExercise(
            Exercise(name = "Puxada", primaryMuscleGroup = "Costas"),
        )
        return repository.createTemplate(
            WorkoutTemplate(name = "Costas A"),
            listOf(WorkoutTemplateExercise(exerciseId = exerciseId, orderIndex = 0)),
        )
    }
}
