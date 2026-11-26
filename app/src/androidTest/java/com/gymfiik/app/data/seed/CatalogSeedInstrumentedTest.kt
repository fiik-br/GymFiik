package com.gymfiik.app.data.seed

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.gymfiik.app.data.local.AppDatabase
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Contrato do seed por build: o release nasce só com o catálogo de
 * exercícios, enquanto debug/teste continuam com as fichas de exemplo.
 */
@RunWith(AndroidJUnit4::class)
class CatalogSeedInstrumentedTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun releaseSeedCreatesExercisesWithoutWorkoutTemplates() {
        withSeededDatabase(seedTemplates = false) { database ->
            val exercises = runBlocking { database.exerciseDao().getAll() }
            val templates = runBlocking { database.workoutTemplateDao().getAllTemplates() }
            val templateExercises = runBlocking {
                database.workoutTemplateDao().getAllTemplateExercises()
            }

            assertTrue("o catálogo de exercícios continua no release", exercises.isNotEmpty())
            assertTrue("o release não deve nascer com fichas de exemplo", templates.isEmpty())
            assertEquals("nenhuma linha de ficha deve sobrar", 0, templateExercises.size)
        }
    }

    @Test
    fun developmentSeedKeepsExampleTemplates() {
        withSeededDatabase(seedTemplates = true) { database ->
            val exercises = runBlocking { database.exerciseDao().getAll() }
            val templates = runBlocking { database.workoutTemplateDao().getAllTemplates() }
            val templateExercises = runBlocking {
                database.workoutTemplateDao().getAllTemplateExercises()
            }

            assertTrue(exercises.isNotEmpty())
            assertTrue(templates.isNotEmpty())
            assertTrue(templateExercises.isNotEmpty())
        }
    }

    private fun withSeededDatabase(seedTemplates: Boolean, block: (AppDatabase) -> Unit) {
        val database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .addCallback(CatalogSeedCallback(seedTemplates = seedTemplates))
            .build()
        try {
            database.openHelper.writableDatabase.query("SELECT 1").close()
            block(database)
        } finally {
            database.close()
        }
    }
}
