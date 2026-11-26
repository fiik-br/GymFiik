package com.gymfiik.app.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.gymfiik.app.data.local.entities.ExerciseEntity
import com.gymfiik.app.data.local.entities.WorkoutSessionEntity
import com.gymfiik.app.data.local.entities.WorkoutSessionExerciseEntity
import com.gymfiik.app.data.local.entities.WorkoutSetEntity
import com.gymfiik.app.data.local.entities.WorkoutTemplateEntity
import com.gymfiik.app.data.local.entities.WorkoutTemplateExerciseEntity
import com.gymfiik.app.repository.WorkoutRepository
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WorkoutSessionBatchReadInstrumentedTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private lateinit var database: AppDatabase

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun batchSetsMatchIndividualReadsForEverySessionExercise() = runBlocking<Unit> {
        val firstExercise = insertExercise("Supino")
        val secondExercise = insertExercise("Agachamento")
        val templateId = database.workoutTemplateDao().insertTemplate(
            WorkoutTemplateEntity(name = "Ficha A", notes = null, active = true, createdAt = 1L, updatedAt = 1L),
        )
        database.workoutTemplateDao().insertTemplateExercise(
            WorkoutTemplateExerciseEntity(
                templateId = templateId,
                exerciseId = firstExercise,
                orderIndex = 0,
                targetSets = null,
                targetRepsMin = null,
                targetRepsMax = null,
                restSeconds = null,
                notes = null,
            ),
        )
        database.workoutTemplateDao().insertTemplateExercise(
            WorkoutTemplateExerciseEntity(
                templateId = templateId,
                exerciseId = secondExercise,
                orderIndex = 1,
                targetSets = null,
                targetRepsMin = null,
                targetRepsMax = null,
                restSeconds = null,
                notes = null,
            ),
        )
        val repository = WorkoutRepository(
            database.workoutTemplateDao(),
            database.workoutSessionDao(),
            database,
        )
        val sessionId = repository.startSession(templateId, notes = null)
        val lines = repository.getSessionExercises(sessionId)
        val repeatedLineId = database.workoutSessionDao().insertSessionExercise(
            WorkoutSessionExerciseEntity(sessionId = sessionId, exerciseId = firstExercise, orderIndex = 2),
        )
        database.workoutSessionDao().insertSet(set(lines[0].id, 1, 10, 50.0))
        database.workoutSessionDao().insertSet(set(lines[0].id, 2, 8, 60.0))
        database.workoutSessionDao().insertSet(set(repeatedLineId, 1, 12, 40.0))
        val otherSession = database.workoutSessionDao().insertSession(
            WorkoutSessionEntity(templateId = null, startedAt = 2L, finishedAt = 3L, notes = null),
        )
        val otherLine = database.workoutSessionDao().insertSessionExercise(
            WorkoutSessionExerciseEntity(sessionId = otherSession, exerciseId = firstExercise, orderIndex = 0),
        )
        database.workoutSessionDao().insertSet(set(otherLine, 1, 5, 100.0))

        val batch = repository.getSetsForSession(sessionId)

        lines.forEach { line ->
            assertEquals(repository.getSetsForSessionExercise(line.id), batch[line.id].orEmpty())
        }
        assertEquals(repository.getSetsForSessionExercise(repeatedLineId), batch[repeatedLineId].orEmpty())
        assertEquals(2, batch.getValue(lines[0].id).size)
        assertEquals(emptyList<Any>(), batch[lines[1].id].orEmpty())
        assertFalse(batch.values.flatten().any { it.sessionExerciseId == otherLine })
    }

    private suspend fun insertExercise(name: String): Long =
        database.exerciseDao().insert(
            ExerciseEntity(
                name = name,
                primaryMuscleGroup = null,
                equipment = null,
                notes = null,
                photoUri = null,
                active = true,
                createdAt = 1L,
            ),
        )

    private fun set(sessionExerciseId: Long, number: Int, reps: Int, weight: Double) = WorkoutSetEntity(
        sessionExerciseId = sessionExerciseId,
        setNumber = number,
        reps = reps,
        weightKg = weight,
        rpe = null,
        notes = null,
        completedAt = number.toLong(),
    )
}
