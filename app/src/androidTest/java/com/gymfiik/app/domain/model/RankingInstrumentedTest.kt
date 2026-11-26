package com.gymfiik.app.domain.model

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.gymfiik.app.data.local.AppDatabase
import com.gymfiik.app.repository.ExerciseRepository
import com.gymfiik.app.repository.WorkoutRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RankingInstrumentedTest {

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
    fun rankingUsesFinishedSetsOnlyAndDoesNotDuplicate() = runBlocking {
        val exerciseId = exerciseRepository.saveExercise(
            Exercise(name = "Supino reto", primaryMuscleGroup = "Peito"),
        )
        val templateId = repository.createTemplate(
            WorkoutTemplate(name = "A"),
            listOf(WorkoutTemplateExercise(exerciseId = exerciseId, orderIndex = 0)),
        )
        val sessionId = repository.startSession(templateId)
        val sessionExerciseId = repository.getSessionExercises(sessionId).single().id
        repository.logSet(sessionExerciseId, reps = 10, weightKg = 100.0)
        repository.logSet(sessionExerciseId, reps = 20, weightKg = 0.0)

        assertEquals(0, repository.observeRankingPoints().first())

        repository.finishSession(sessionId, null)

        assertEquals(1100, repository.observeRankingPoints().first())
        assertEquals(1100, repository.observeRankingPoints().first())
    }
}
