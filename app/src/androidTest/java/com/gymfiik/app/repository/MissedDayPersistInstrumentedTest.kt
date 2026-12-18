package com.gymfiik.app.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.gymfiik.app.data.local.AppDatabase
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MissedDayPersistInstrumentedTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private lateinit var database: AppDatabase
    private lateinit var repository: WorkoutRepository

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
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
    fun startedSessionKeepsMissedDay() = runBlocking {
        val missedEpochDay = 20454L // 2026-12-16
        val sessionId = repository.startSession(null, null, missedDayEpochDay = missedEpochDay)

        val session = database.workoutSessionDao().getSessionById(sessionId)!!
        assertEquals(missedEpochDay, session.missedDayEpochDay)
    }

    @Test
    fun normalSessionHasNullMissedDay() = runBlocking {
        val sessionId = repository.startSession(null, null, missedDayEpochDay = null)

        val session = database.workoutSessionDao().getSessionById(sessionId)!!
        assertNull(session.missedDayEpochDay)
    }

    @Test
    fun finishedSessionClearsMissedDay() = runBlocking {
        val missedEpochDay = 20454L
        val sessionId = repository.startSession(null, null, missedDayEpochDay = missedEpochDay)
        val session = database.workoutSessionDao().getSessionById(sessionId)!!
        assertEquals(missedEpochDay, session.missedDayEpochDay)

        repository.finishSession(sessionId, notes = null)
        val updated = database.workoutSessionDao().getSessionById(sessionId)!!
        assertNull(updated.missedDayEpochDay)
    }
}
