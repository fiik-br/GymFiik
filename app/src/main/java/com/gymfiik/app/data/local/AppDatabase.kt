package com.gymfiik.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.gymfiik.app.data.local.dao.BodyMetricDao
import com.gymfiik.app.data.local.dao.ExerciseDao
import com.gymfiik.app.data.local.dao.WorkoutSessionDao
import com.gymfiik.app.data.local.dao.WorkoutTemplateDao
import com.gymfiik.app.data.local.entities.BodyMetricEntryEntity
import com.gymfiik.app.data.local.entities.ExerciseEntity
import com.gymfiik.app.data.local.entities.WorkoutSessionEntity
import com.gymfiik.app.data.local.entities.WorkoutSessionExerciseEntity
import com.gymfiik.app.data.local.entities.WorkoutSetEntity
import com.gymfiik.app.data.local.entities.WorkoutTemplateEntity
import com.gymfiik.app.data.local.entities.WorkoutTemplateExerciseEntity

@Database(
    entities = [
        ExerciseEntity::class,
        WorkoutTemplateEntity::class,
        WorkoutTemplateExerciseEntity::class,
        WorkoutSessionEntity::class,
        WorkoutSessionExerciseEntity::class,
        WorkoutSetEntity::class,
        BodyMetricEntryEntity::class
    ],
    // v2: adiciona o seed do catálogo e das fichas (ver CatalogSeed.kt).
    // v3: amplia o seed do catálogo (ver CatalogSeed.kt).
    version = 3,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun exerciseDao(): ExerciseDao
    abstract fun workoutTemplateDao(): WorkoutTemplateDao
    abstract fun workoutSessionDao(): WorkoutSessionDao
    abstract fun bodyMetricDao(): BodyMetricDao
}
