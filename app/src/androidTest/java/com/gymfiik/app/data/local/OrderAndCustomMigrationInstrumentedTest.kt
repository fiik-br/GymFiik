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
class OrderAndCustomMigrationInstrumentedTest {

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AppDatabase::class.java,
    )

    @Test
    fun migrationAddsOrderAndCustomFlag() {
        helper.createDatabase(DB_NAME, 5).use { db ->
            db.execSQL("INSERT INTO workout_templates (id,name,notes,active,createdAt,updatedAt) VALUES (1,'Segunda',NULL,1,1,1)")
            db.execSQL("INSERT INTO workout_templates (id,name,notes,active,createdAt,updatedAt) VALUES (2,'Quinta',NULL,1,1,1)")
            db.execSQL("INSERT INTO exercises (id,name,primaryMuscleGroup,equipment,notes,photoUri,active,createdAt) VALUES (1,'Meu exercicio','Peito',NULL,NULL,NULL,1,1)")
        }
        helper.runMigrationsAndValidate(DB_NAME, 6, true, MIGRATION_5_6).use { db ->
            db.query("SELECT name FROM workout_templates ORDER BY sortOrder").use {
                assertTrue(it.moveToFirst()); assertEquals("Quinta", it.getString(0))
            }
            db.query("SELECT custom FROM exercises WHERE id=1").use {
                assertTrue(it.moveToFirst()); assertEquals(1, it.getInt(0))
            }
        }
    }

    private companion object {
        const val DB_NAME = "order_and_custom_migration_test.db"
    }
}
