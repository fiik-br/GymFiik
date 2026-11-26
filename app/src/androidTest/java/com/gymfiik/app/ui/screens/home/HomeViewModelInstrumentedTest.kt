package com.gymfiik.app.ui.screens.home

import android.content.Context
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.gymfiik.app.data.local.AppDatabase
import com.gymfiik.app.data.local.entities.BodyMetricEntryEntity
import com.gymfiik.app.data.local.entities.WorkoutSessionEntity
import com.gymfiik.app.data.local.entities.WorkoutTemplateEntity
import com.gymfiik.app.repository.BodyMetricsRepository
import com.gymfiik.app.repository.WorkoutRepository
import java.time.LocalDate
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HomeViewModelInstrumentedTest {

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
    fun homeReadsOnlySummaryRowsAndKeepsArchivedTemplateTitle() = runBlocking<Unit> {
        val templateId = database.workoutTemplateDao().insertTemplate(
            WorkoutTemplateEntity(
                name = "Ficha arquivada",
                notes = null,
                active = false,
                createdAt = 1L,
                updatedAt = 1L,
            ),
        )
        val ongoingId = database.workoutSessionDao().insertSession(
            WorkoutSessionEntity(
                templateId = null,
                startedAt = 1_000L,
                finishedAt = null,
                notes = null,
            ),
        )
        val finishedId = database.workoutSessionDao().insertSession(
            WorkoutSessionEntity(
                templateId = templateId,
                startedAt = 2_000L,
                finishedAt = 3_000L,
                notes = null,
            ),
        )
        database.bodyMetricDao().insert(metric(LocalDate.of(2026, 1, 1), 80.0))
        val latestMetricId = database.bodyMetricDao().insert(
            metric(LocalDate.of(2026, 11, 18), 81.0),
        )
        val sessionDao = database.workoutSessionDao()

        assertEquals(ongoingId, sessionDao.observeLatestUnfinishedSession().first()?.id)
        assertEquals(finishedId, sessionDao.observeLatestFinishedSession().first()?.id)
        assertEquals(latestMetricId, database.bodyMetricDao().observeLatestEntry().first()?.id)

        val workoutRepository = WorkoutRepository(
            database.workoutTemplateDao(),
            sessionDao,
            database,
        )
        val viewModel = HomeViewModel(workoutRepository, BodyMetricsRepository(database.bodyMetricDao()))
        val state = viewModel.state.first { it.loaded }

        assertEquals(ongoingId, state.ongoing?.id)
        assertEquals(finishedId, state.lastSession?.id)
        assertEquals("Ficha arquivada", state.lastSessionTitle)
        assertEquals(latestMetricId, state.latestBodyMetric?.id)
        viewModel.viewModelScope.cancel()
    }

    private fun metric(date: LocalDate, weightKg: Double) = BodyMetricEntryEntity(
        date = date,
        weightKg = weightKg,
        bodyFatPercent = null,
        chestCm = null,
        waistCm = null,
        hipCm = null,
        leftArmCm = null,
        rightArmCm = null,
        leftThighCm = null,
        rightThighCm = null,
        notes = null,
    )
}
