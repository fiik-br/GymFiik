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
class MuscleGroupMigrationInstrumentedTest {

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AppDatabase::class.java,
    )

    @Test
    fun migrationRenamesExistingMuscleGroup() {
        helper.createDatabase(DB_NAME, 4).use { db ->
            db.execSQL("INSERT INTO exercises (id,name,primaryMuscleGroup,equipment,notes,photoUri,active,createdAt) VALUES (1,'Puxada','Costas','Polia',NULL,NULL,1,1)")
        }
        helper.runMigrationsAndValidate(DB_NAME, 5, true, MIGRATION_4_5).use { db ->
            db.query("SELECT primaryMuscleGroup FROM exercises WHERE id=1").use {
                assertTrue(it.moveToFirst())
                assertEquals("Dorsais", it.getString(0))
            }
        }
    }

    private companion object {
        const val DB_NAME = "muscle_group_migration_test.db"
    }
}
