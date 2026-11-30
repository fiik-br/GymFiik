package com.gymfiik.app.ui.screens.session

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.gymfiik.app.data.local.AppDatabase
import com.gymfiik.app.data.local.entities.ExerciseEntity
import com.gymfiik.app.data.local.entities.WorkoutSessionEntity
import com.gymfiik.app.data.local.entities.WorkoutSessionExerciseEntity
import com.gymfiik.app.repository.WorkoutRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SetRemovalInstrumentedTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private lateinit var database: AppDatabase
    private lateinit var repository: WorkoutRepository

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        repository = WorkoutRepository(database.workoutTemplateDao(), database.workoutSessionDao(), database)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun deletingMiddleSetRenumbersAndRecalculatesRanking() = runBlocking {
        val (sessionId, lineId) = sessionWithExercise()
        repository.logSet(lineId, reps = 10, weightKg = 90.0)
        val removed = repository.logSet(lineId, reps = 10, weightKg = 100.0)
        repository.logSet(lineId, reps = 8, weightKg = 110.0)

        repository.deleteSet(removed.id)

        val remaining = database.workoutSessionDao().getSetsForSessionExercise(lineId)
        assertEquals(listOf(1, 2), remaining.map { it.setNumber })
        assertEquals(listOf(90.0, 110.0), remaining.map { it.weightKg })
        repository.finishSession(sessionId)
        assertEquals(1_940L, repository.observeRankingPoints().first())
    }

    @Test
    fun finishedSessionSetCannotBeDeleted() = runBlocking {
        val (sessionId, lineId) = sessionWithExercise()
        val set = repository.logSet(lineId, reps = 10, weightKg = 90.0)
        repository.finishSession(sessionId)

        val error = runCatching { repository.deleteSet(set.id) }.exceptionOrNull()
        assertTrue(error is IllegalArgumentException)
        assertEquals(1, database.workoutSessionDao().getSetsForSessionExercise(lineId).size)
    }

    private suspend fun sessionWithExercise(): Pair<Long, Long> {
        val exerciseId = database.exerciseDao().insert(
            ExerciseEntity(
                name = "Supino teste",
                primaryMuscleGroup = "Peito",
                equipment = null,
                notes = null,
                photoUri = null,
                active = true,
                createdAt = 1L,
                custom = true,
            ),
        )
        val sessionId = database.workoutSessionDao().insertSession(
            WorkoutSessionEntity(templateId = null, startedAt = 1L, finishedAt = null, notes = null)
        )
        val lineId = database.workoutSessionDao().insertSessionExercise(
            WorkoutSessionExerciseEntity(sessionId = sessionId, exerciseId = exerciseId, orderIndex = 0)
        )
        return sessionId to lineId
    }
}
