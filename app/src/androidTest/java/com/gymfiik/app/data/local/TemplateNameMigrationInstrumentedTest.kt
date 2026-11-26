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
class TemplateNameMigrationInstrumentedTest {

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AppDatabase::class.java,
    )

    @Test
    fun migrationBackfillsTemplateNameAndKeepsFreeSessionNull() {
        helper.createDatabase(DB_NAME, 3).use { db ->
            db.execSQL(
                "INSERT INTO workout_templates " +
                    "(id,name,notes,active,createdAt,updatedAt) VALUES (1,'Costas A',NULL,1,100,100)",
            )
            db.execSQL(
                "INSERT INTO workout_sessions " +
                    "(id,templateId,startedAt,finishedAt,notes) VALUES (7,1,1000,2000,NULL)",
            )
            db.execSQL(
                "INSERT INTO workout_sessions " +
                    "(id,templateId,startedAt,finishedAt,notes) VALUES (8,NULL,3000,4000,NULL)",
            )
        }

        helper.runMigrationsAndValidate(DB_NAME, 4, true, MIGRATION_3_4).use { db ->
            db.query("SELECT templateName FROM workout_sessions WHERE id=7").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("Costas A", cursor.getString(0))
            }
            db.query("SELECT templateName FROM workout_sessions WHERE id=8").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertTrue(cursor.isNull(0))
            }
        }
    }

    private companion object {
        const val DB_NAME = "template_name_migration_test.db"
    }
}
