package com.gymfiik.app.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.gymfiik.app.data.local.AppDatabase
import com.gymfiik.app.data.local.entities.ExerciseEntity
import com.gymfiik.app.data.local.entities.WorkoutSessionEntity
import com.gymfiik.app.data.local.entities.WorkoutSessionExerciseEntity
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ExerciseDeletionInstrumentedTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private lateinit var database: AppDatabase
    private lateinit var repository: ExerciseRepository

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        repository = ExerciseRepository(database.exerciseDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun unusedCustomExerciseIsPhysicallyDeleted() = runBlocking {
        val id = database.exerciseDao().insert(customExercise("Exercício livre"))

        assertEquals(DeleteOutcome.DELETED, repository.deleteCustomExercise(id))
        assertNull(database.exerciseDao().getById(id))
    }

    @Test
    fun usedCustomExerciseIsDeactivated() = runBlocking {
        val exerciseId = database.exerciseDao().insert(customExercise("Exercício usado"))
        val sessionId = database.workoutSessionDao().insertSession(
            WorkoutSessionEntity(
                templateId = null,
                startedAt = 1L,
                finishedAt = 2L,
                notes = null,
            ),
        )
        database.workoutSessionDao().insertSessionExercise(
            WorkoutSessionExerciseEntity(sessionId = sessionId, exerciseId = exerciseId, orderIndex = 0)
        )

        assertEquals(DeleteOutcome.DEACTIVATED, repository.deleteCustomExercise(exerciseId))
        assertFalse(database.exerciseDao().getById(exerciseId)!!.active)
    }

    private fun customExercise(name: String) = ExerciseEntity(
        name = name,
        primaryMuscleGroup = "Peito",
        equipment = null,
        notes = null,
        photoUri = null,
        active = true,
        createdAt = 1L,
        custom = true,
    )
}
