package com.gymfiik.app.data.local

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MissedDayMigrationInstrumentedTest {

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AppDatabase::class.java,
    )

    @Test
    fun migrationAddsMissedDayDefaultingToNull() {
        helper.createDatabase(DB_NAME, 10).use { db ->
            db.execSQL(
                "INSERT INTO workout_sessions (id,templateId,templateName,startedAt,finishedAt,notes) " +
                    "VALUES (1,NULL,NULL,100,NULL,NULL)",
            )
        }
        helper.runMigrationsAndValidate(DB_NAME, 11, true, MIGRATION_10_11).use { db ->
            db.query("SELECT missedDayEpochDay FROM workout_sessions WHERE id=1").use {
                assertTrue(it.moveToFirst())
                assertNull(it.getString(0))
            }
            db.execSQL("UPDATE workout_sessions SET missedDayEpochDay = 20800 WHERE id=1")
            db.query("SELECT missedDayEpochDay FROM workout_sessions WHERE id=1").use {
                assertTrue(it.moveToFirst())
                assertEquals(20800L, it.getLong(0))
            }
        }
    }

    private companion object {
        const val DB_NAME = "missed_day_migration_test.db"
    }
}
