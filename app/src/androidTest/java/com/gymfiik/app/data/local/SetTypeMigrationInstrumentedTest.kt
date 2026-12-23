package com.gymfiik.app.data.local

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SetTypeMigrationInstrumentedTest {

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AppDatabase::class.java,
    )

    @Test
    fun migrationAddsSetTypeDefaultingToPrincipal() {
        helper.createDatabase(DB_NAME, 11).use { db ->
            db.execSQL(
                "INSERT INTO workout_sessions (id,templateId,templateName,startedAt,finishedAt,notes,missedDayEpochDay) " +
                    "VALUES (1,NULL,NULL,100,200,NULL,NULL)",
            )
            db.execSQL(
                "INSERT INTO exercises (id,name,primaryMuscleGroup,equipment,notes,photoUri,active,createdAt,custom) " +
                    "VALUES (1,'Supino',NULL,NULL,NULL,NULL,1,1,0)",
            )
            db.execSQL(
                "INSERT INTO workout_session_exercises (id,sessionId,exerciseId,orderIndex) " +
                    "VALUES (1,1,1,0)",
            )
            db.execSQL(
                "INSERT INTO workout_sets (id,sessionExerciseId,setNumber,reps,weightKg,rpe,notes,completedAt) " +
                    "VALUES (1,1,1,10,20.0,NULL,NULL,150)",
            )
        }
        helper.runMigrationsAndValidate(DB_NAME, 12, true, MIGRATION_11_12).use { db ->
            db.query("SELECT setType FROM workout_sets WHERE id=1").use {
                it.moveToFirst()
                assertEquals("PRINCIPAL", it.getString(0))
            }
            db.execSQL("UPDATE workout_sets SET setType = 'WARMUP' WHERE id = 1")
            db.query("SELECT setType FROM workout_sets WHERE id=1").use {
                it.moveToFirst()
                assertEquals("WARMUP", it.getString(0))
            }
        }
    }

    private companion object {
        const val DB_NAME = "set_type_migration_test.db"
    }
}
