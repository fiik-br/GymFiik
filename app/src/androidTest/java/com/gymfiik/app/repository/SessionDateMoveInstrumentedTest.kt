package com.gymfiik.app.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.gymfiik.app.data.local.AppDatabase
import com.gymfiik.app.data.local.entities.WorkoutSessionEntity
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SessionDateMoveInstrumentedTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private lateinit var database: AppDatabase
    private lateinit var repository: WorkoutRepository
    private val zone: ZoneId = ZoneId.systemDefault()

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
    fun finishedSessionMovesToMissedDateKeepingDuration() = runBlocking {
        val start = LocalDate.of(2026, 12, 17)
            .atTime(18, 30)
            .atZone(zone)
            .toInstant()
            .toEpochMilli()
        val finish = start + 45 * 60_000L
        val sessionId = database.workoutSessionDao().insertSession(
            WorkoutSessionEntity(
                templateId = null,
                startedAt = start,
                finishedAt = finish,
                notes = "manter",
            ),
        )

        repository.moveSessionToDate(sessionId, LocalDate.of(2026, 12, 16))

        val moved = database.workoutSessionDao().getSessionById(sessionId)!!
        assertEquals(
            LocalDate.of(2026, 12, 16),
            Instant.ofEpochMilli(moved.startedAt).atZone(zone).toLocalDate(),
        )
        assertEquals(45 * 60_000L, moved.finishedAt!! - moved.startedAt)
        assertEquals("manter", moved.notes)
    }

    @Test
    fun ongoingSessionCannotBeMoved() = runBlocking {
        val sessionId = database.workoutSessionDao().insertSession(
            WorkoutSessionEntity(
                templateId = null,
                startedAt = System.currentTimeMillis(),
                finishedAt = null,
                notes = null,
            ),
        )

        val error = runCatching {
            repository.moveSessionToDate(sessionId, LocalDate.of(2026, 12, 16))
        }.exceptionOrNull()

        assertTrue(error is IllegalArgumentException)
        assertNull(database.workoutSessionDao().getSessionById(sessionId)!!.finishedAt)
    }

    @Test
    fun missingSessionFails() = runBlocking {
        val error = runCatching {
            repository.moveSessionToDate(9999L, LocalDate.of(2026, 12, 16))
        }.exceptionOrNull()

        assertTrue(error is IllegalArgumentException)
    }
}
