package com.gymfiik.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.gymfiik.app.data.local.dao.BodyMetricDao
import com.gymfiik.app.data.local.dao.ChallengeDao
import com.gymfiik.app.data.local.dao.DailyDao
import com.gymfiik.app.data.local.dao.ExerciseDao
import com.gymfiik.app.data.local.dao.WorkoutSessionDao
import com.gymfiik.app.data.local.dao.WorkoutTemplateDao
import com.gymfiik.app.data.local.entities.BodyMetricEntryEntity
import com.gymfiik.app.data.local.entities.ChallengeMilestoneEntity
import com.gymfiik.app.data.local.entities.DailyChallengeEntity
import com.gymfiik.app.data.local.entities.DailyTaskEntity
import com.gymfiik.app.data.local.entities.ExerciseEntity
import com.gymfiik.app.data.local.entities.TaskCompletionEntity
import com.gymfiik.app.data.local.entities.WaterLogEntity
import com.gymfiik.app.data.local.entities.WeeklyChestEntity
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
        BodyMetricEntryEntity::class,
        DailyTaskEntity::class,
        TaskCompletionEntity::class,
        WaterLogEntity::class,
        DailyChallengeEntity::class,
        ChallengeMilestoneEntity::class,
        WeeklyChestEntity::class
    ],
    // v2: adiciona o seed do catálogo e das fichas (ver CatalogSeed.kt).
    // v3: amplia o seed do catálogo (ver CatalogSeed.kt).
    // v5: renomeia Costas para Dorsais e amplia o catálogo para 14 áreas
    // (ver DatabaseMigrations.kt).
    // v6: ordem manual das fichas (sortOrder) e marcação de exercícios
    // personalizados (custom) — ver MIGRATION_5_6.
    // v8: dias da semana de repetição de cada ficha (weekdayMask) —
    // ver MIGRATION_7_8.
    // v9: tarefas diárias com XP e registro de água — ver MIGRATION_8_9.
    // v10: desafios pessoais, marcos pagos e baú semanal —
    // ver MIGRATION_9_10; v11: dia perdido da sessão em andamento —
    // ver MIGRATION_10_11; v12: tipo da série (aquecimento, principal,
    // back-off, falha) — ver MIGRATION_11_12.
    version = 12,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun exerciseDao(): ExerciseDao
    abstract fun dailyDao(): DailyDao
    abstract fun challengeDao(): ChallengeDao
    abstract fun workoutTemplateDao(): WorkoutTemplateDao
    abstract fun workoutSessionDao(): WorkoutSessionDao
    abstract fun bodyMetricDao(): BodyMetricDao
}
