package com.gymfiik.app.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * v3 → v4: stores the ficha name on the session itself. Finished workouts
 * keep the name they started with even after the ficha is renamed or
 * deleted; free workouts keep a null name.
 */
val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE workout_sessions ADD COLUMN templateName TEXT")
        db.execSQL(
            "UPDATE workout_sessions SET templateName = (" +
                "SELECT name FROM workout_templates " +
                "WHERE workout_templates.id = workout_sessions.templateId" +
                ") WHERE templateId IS NOT NULL",
        )
    }
}
