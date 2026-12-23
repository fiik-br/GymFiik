package com.gymfiik.app.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.gymfiik.app.data.seed.SEED_EXERCISES
import com.gymfiik.app.data.seed.applyCatalogSeed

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

/**
 * v4 → v5: o grupo legado `Costas` passa a se chamar `Dorsais`, e as
 * seis áreas novas entram no catálogo. A mesma rotina idempotente do
 * seed insere só o que falta, preservando exercícios e fichas do usuário;
 * no release nenhuma ficha de exemplo é criada.
 */
val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("UPDATE exercises SET primaryMuscleGroup = 'Dorsais' WHERE primaryMuscleGroup = 'Costas'")
        applyCatalogSeed(db)
    }
}

/**
 * v5 → v6: `sortOrder` permite arrastar fichas para reordenar, e `custom`
 * separa os exercícios do usuário do catálogo seed (que nunca são
 * excluídos fisicamente). Fichas antigas recebem a ordem alfabética que
 * o app já usava; exercícios com nome do seed ficam marcados como
 * não personalizados. O seed idempotente entra na mesma transação da
 * migração, como nas versões anteriores.
 */
val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE workout_templates ADD COLUMN sortOrder INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE exercises ADD COLUMN custom INTEGER NOT NULL DEFAULT 0")
        val names = db.query("SELECT id,name FROM workout_templates ORDER BY name").use { cursor ->
            buildList {
                while (cursor.moveToNext()) add(cursor.getLong(0) to cursor.getString(1))
            }
        }
        names.forEachIndexed { index, (id, _) ->
            db.execSQL("UPDATE workout_templates SET sortOrder=? WHERE id=?", arrayOf<Any>(index, id))
        }
        val seedNames = SEED_EXERCISES.map { it.name }.toSet()
        db.query("SELECT id,name FROM exercises").use { cursor ->
            val rows = buildList {
                while (cursor.moveToNext()) add(cursor.getLong(0) to cursor.getString(1))
            }
            rows.forEach { (id, name) ->
                db.execSQL(
                    "UPDATE exercises SET custom=? WHERE id=?",
                    arrayOf<Any>(if (name in seedNames) 0 else 1, id),
                )
            }
        }
        applyCatalogSeed(db)
    }
}

/**
 * Migração 6 -> 7: preenche `photoUri` dos exercícios padrão com as fotos
 * de demonstração empacotadas (assets/exercises), quando ainda estiver
 * nulo. Exercícios do usuário (custom) e os que já têm foto ficam
 * intocados.
 */
val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // Remove as fotos de demonstração empacotadas (assets) que foram
        // adicionadas e depois removidas; volta para `photoUri = NULL`.
        db.execSQL("UPDATE exercises SET photoUri = NULL WHERE photoUri LIKE 'asset:%'")
    }
}

/**
 * Migração 7 -> 8: cada ficha ganha os dias da semana em que se repete
 * (`weekdayMask`, bitmask Segunda..Domingo). Fichas antigas nascem com 0
 * ("sem dia fixo"), exatamente como o padrão fazia até aqui.
 */
val MIGRATION_7_8 = object : Migration(7, 8) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE workout_templates ADD COLUMN weekdayMask INTEGER NOT NULL DEFAULT 0")
    }
}

/**
 * Migração 8 -> 9: tarefas diárias com XP e registro de água. As tabelas
 * nascem vazias; o SQL espelha exatamente o schema gerado pelo Room.
 */
val MIGRATION_8_9 = object : Migration(8, 9) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `daily_tasks` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`title` TEXT NOT NULL, `weekdayMask` INTEGER NOT NULL DEFAULT 0, " +
                "`xp` INTEGER NOT NULL DEFAULT 25, `active` INTEGER NOT NULL, " +
                "`createdAt` INTEGER NOT NULL)",
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `task_completions` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`taskId` INTEGER NOT NULL, `date` INTEGER NOT NULL, `xpAwarded` INTEGER NOT NULL, " +
                "`completedAt` INTEGER NOT NULL, FOREIGN KEY(`taskId`) REFERENCES `daily_tasks`(`id`) " +
                "ON UPDATE NO ACTION ON DELETE NO ACTION )",
        )
        db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_task_completions_taskId_date` " +
                "ON `task_completions` (`taskId`, `date`)",
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `water_logs` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`date` INTEGER NOT NULL, `ml` INTEGER NOT NULL)",
        )
        db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_water_logs_date` ON `water_logs` (`date`)",
        )
    }
}

/**
 * Migração 9 -> 10: desafios pessoais, marcos pagos e baú semanal.
 * As tabelas nascem vazias; o SQL espelha o schema gerado pelo Room.
 */
val MIGRATION_9_10 = object : Migration(9, 10) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `daily_challenges` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`title` TEXT NOT NULL, `type` TEXT NOT NULL, `target` INTEGER NOT NULL, " +
                "`durationDays` INTEGER NOT NULL, `startDate` INTEGER NOT NULL, " +
                "`createdAt` INTEGER NOT NULL, `completedAt` INTEGER, `claimedAt` INTEGER)",
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `challenge_milestones` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`challengeId` INTEGER NOT NULL, `percent` INTEGER NOT NULL, `xpAwarded` INTEGER NOT NULL, " +
                "`claimedAt` INTEGER NOT NULL, FOREIGN KEY(`challengeId`) REFERENCES `daily_challenges`(`id`) " +
                "ON UPDATE NO ACTION ON DELETE NO ACTION )",
        )
        db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_challenge_milestones_challengeId_percent` " +
                "ON `challenge_milestones` (`challengeId`, `percent`)",
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `weekly_chests` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`weekStart` INTEGER NOT NULL, `rewardLabel` TEXT NOT NULL, `rewardXp` INTEGER NOT NULL, " +
                "`openedAt` INTEGER NOT NULL)",
        )
        db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_weekly_chests_weekStart` ON `weekly_chests` (`weekStart`)",
        )
    }
}

/**
 * Migração 10 -> 11: guarda na sessão em andamento o dia perdido
 * escolhido ao iniciar uma ficha de um dia anterior, para a pergunta
 * pós-treino não se perder ao voltar para a Home ou reiniciar o app.
 * Sessões antigas ficam com NULL (treino normal).
 */
val MIGRATION_10_11 = object : Migration(10, 11) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE workout_sessions ADD COLUMN missedDayEpochDay INTEGER")
    }
}

/**
 * Migração 11 -> 12: cada série ganha o tipo (aquecimento, principal,
 * back-off ou falha). Séries já registradas nascem como PRINCIPAL,
 * preservando o comportamento anterior.
 */
val MIGRATION_11_12 = object : Migration(11, 12) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE workout_sets ADD COLUMN setType TEXT NOT NULL DEFAULT 'PRINCIPAL'")
    }
}
