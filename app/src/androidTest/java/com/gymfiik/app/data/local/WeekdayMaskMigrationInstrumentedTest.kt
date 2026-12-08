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
class WeekdayMaskMigrationInstrumentedTest {

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AppDatabase::class.java,
    )

    @Test
    fun migrationAddsWeekdayMaskDefaultingToAnyDay() {
        helper.createDatabase(DB_NAME, 7).use { db ->
            db.execSQL("INSERT INTO workout_templates (id,name,notes,active,createdAt,updatedAt) VALUES (1,'Segunda',NULL,1,1,1)")
        }
        helper.runMigrationsAndValidate(DB_NAME, 8, true, MIGRATION_7_8).use { db ->
            db.query("SELECT weekdayMask FROM workout_templates WHERE id=1").use {
                assertTrue(it.moveToFirst())
                assertEquals(0, it.getInt(0))
            }
        }
    }

    private companion object {
        const val DB_NAME = "weekday_mask_migration_test.db"
    }
}
