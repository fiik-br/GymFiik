package com.gymfiik.app.data.local

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DailyMigrationInstrumentedTest {

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AppDatabase::class.java,
    )

    @Test
    fun migrationCreatesDailyTables() {
        helper.createDatabase(DB_NAME, 8).use { /* schema v8 sem as tabelas novas */ }
        helper.runMigrationsAndValidate(DB_NAME, 9, true, MIGRATION_8_9).use { db ->
            db.execSQL(
                "INSERT INTO daily_tasks (title, weekdayMask, xp, active, createdAt) " +
                    "VALUES ('Tomar whey', 1, 25, 1, 1)",
            )
            db.execSQL(
                "INSERT INTO task_completions (taskId, date, xpAwarded, completedAt) " +
                    "VALUES (1, 20819, 25, 1)",
            )
            db.execSQL("INSERT INTO water_logs (date, ml) VALUES (20819, 500)")

            db.query("SELECT COUNT(*) FROM daily_tasks").use {
                assertTrue(it.moveToFirst()); assertEquals(1, it.getInt(0))
            }
            db.query("SELECT xpAwarded FROM task_completions WHERE taskId = 1").use {
                assertTrue(it.moveToFirst()); assertEquals(25, it.getInt(0))
            }
            db.query("SELECT ml FROM water_logs WHERE date = 20819").use {
                assertTrue(it.moveToFirst()); assertEquals(500, it.getInt(0))
            }
        }
    }

    private companion object {
        const val DB_NAME = "daily_migration_test.db"
    }
}
