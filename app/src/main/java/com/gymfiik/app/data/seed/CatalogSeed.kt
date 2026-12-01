package com.gymfiik.app.data.seed

import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.gymfiik.app.BuildConfig
import java.text.Normalizer

/**
 * Linha de ficha já com o id do exercício resolvido — o que o
 * `workout_template_exercises` precisa para gravar a associação.
 */
internal data class ResolvedSeedLine(
    val exerciseId: Long,
    val targetSets: Int?,
    val targetRepsMin: Int?,
    val targetRepsMax: Int?,
    val restSeconds: Int?,
    val notes: String?,
)

/** Ficha seed com todas as linhas apontando para exercícios existentes. */
internal data class ResolvedSeedTemplate(
    val name: String,
    val notes: String?,
    val lines: List<ResolvedSeedLine>,
)

/** Seed resolvida: exercises a inserir + fichas com as linhas prontas. */
internal data class ResolvedSeed(
    val exercises: List<SeedExercise>,
    val templates: List<ResolvedSeedTemplate>,
)

/**
 * Liga as linhas das fichas aos ids dos exercícios pelo nome.
 *
 * Falha alto de propósito: exercício duplicado no catálogo ou linha
 * apontando para um nome que não existe é bug no dado do seed, e
 * prefere estourar na criação do banco do que gravar uma ficha
 * quebrada.
 */
internal fun resolveSeed(
    exercises: List<SeedExercise>,
    templates: List<SeedTemplate>,
    idOfExercise: (String) -> Long?,
): ResolvedSeed {
    // Mesma chave de [exerciseKey] que o insert usa, para dois nomes que
    // só diferem em caixa/acento contarem como o mesmo exercício.
    val names = mutableSetOf<String>()
    exercises.forEach { exercise ->
        require(names.add(exerciseKey(exercise.name))) {
            "Seed com exercício duplicado: \"${exercise.name}\""
        }
    }

    val resolvedTemplates = templates.map { template ->
        ResolvedSeedTemplate(
            name = template.name,
            notes = template.notes,
            lines = template.lines.map { line ->
                val exerciseId = requireNotNull(idOfExercise(line.exerciseName)) {
                    "Ficha \"${template.name}\" usa o exercício inexistente \"${line.exerciseName}\""
                }
                ResolvedSeedLine(
                    exerciseId = exerciseId,
                    targetSets = line.targetSets,
                    targetRepsMin = line.targetRepsMin,
                    targetRepsMax = line.targetRepsMax,
                    restSeconds = line.restSeconds,
                    notes = line.notes,
                )
            },
        )
    }

    return ResolvedSeed(exercises = exercises, templates = resolvedTemplates)
}

/**
 * Grava o catálogo de exercícios e, quando [seedTemplates] está ligado,
 * as fichas iniciais direto no `SupportSQLiteDatabase` — o mesmo caminho
 * usado pelo [CatalogSeedCallback] (banco novo) e pela
 * [CATALOG_SEED_MIGRATION] (banco que já existia), então há um único
 * lugar que sabe criar o seed.
 *
 * O release nasce com `seedTemplates = false`: só o catálogo de
 * exercícios é semeado, sem fichas de exemplo. Debug, testes e
 * `releaseTest` mantêm as fichas para exercitar os fluxos completos.
 *
 * É idempotente e preserva o que é do usuário: exercício e ficha com
 * o mesmo nome de um seed são reaproveitados em vez de duplicados, e
 * ficha já existente nunca é sobrescrita. Não há foto no seed, então
 * nada é gravado em `photoUri`.
 *
 * Room já roda `onCreate`/`migrate` dentro de transação, então o seed
 * entra junto com o resto — ou não entra.
 */
internal fun applyCatalogSeed(
    db: SupportSQLiteDatabase,
    now: Long = System.currentTimeMillis(),
    seedTemplates: Boolean = BuildConfig.SEED_WORKOUT_TEMPLATES,
) {
    val exerciseIdByName = existingExerciseIdsByName(db)

    SEED_EXERCISES.forEach { exercise ->
        val key = exerciseKey(exercise.name)
        if (!exerciseIdByName.containsKey(key)) {
            val photoUri = SEED_EXERCISE_PHOTOS[exercise.name]
            exerciseIdByName[key] = db.insertAndGetId(
                "INSERT INTO exercises " +
                    "(name, primaryMuscleGroup, equipment, notes, photoUri, active, createdAt) " +
                    "VALUES (?, ?, ?, ?, ?, 1, ?)",
                arrayOf<Any?>(exercise.name, exercise.muscleGroup, exercise.equipment, exercise.notes, photoUri, now),
            )
        }
    }

    if (!seedTemplates) return

    val seed = resolveSeed(SEED_EXERCISES, SEED_TEMPLATES) { name ->
        exerciseIdByName[exerciseKey(name)]
    }

    seed.templates.forEach { template ->
        if (existingTemplateId(db, template.name) != null) return@forEach
        val templateId = db.insertAndGetId(
            "INSERT INTO workout_templates (name, notes, active, createdAt, updatedAt) " +
                "VALUES (?, ?, 1, ?, ?)",
            arrayOf<Any?>(template.name, template.notes, now, now),
        )
        template.lines.forEachIndexed { orderIndex, line ->
            db.execSQL(
                "INSERT INTO workout_template_exercises " +
                    "(templateId, exerciseId, orderIndex, targetSets, targetRepsMin, " +
                    "targetRepsMax, restSeconds, notes) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                arrayOf<Any?>(
                    templateId,
                    line.exerciseId,
                    orderIndex.toLong(),
                    line.targetSets,
                    line.targetRepsMin,
                    line.targetRepsMax,
                    line.restSeconds,
                    line.notes,
                ),
            )
        }
    }
}

/** Executa um INSERT e devolve o id gerado (`last_insert_rowid`). */
private fun SupportSQLiteDatabase.insertAndGetId(sql: String, args: Array<out Any?>): Long {
    execSQL(sql, args)
    return query("SELECT last_insert_rowid()").use { cursor ->
        check(cursor.moveToFirst()) { "INSERT não retornou id" }
        cursor.getLong(0)
    }
}

/**
 * Room callback: banco recém-criado já nasce com o catálogo e, nos
 * builds de desenvolvimento/teste, com as fichas de exemplo.
 */
internal class CatalogSeedCallback(
    private val seedTemplates: Boolean = BuildConfig.SEED_WORKOUT_TEMPLATES,
) : RoomDatabase.Callback() {
    override fun onCreate(db: SupportSQLiteDatabase) {
        applyCatalogSeed(db, seedTemplates = seedTemplates)
    }
}

/**
 * Migração 1 → 2: quem já usava o app antes do seed recebe o catálogo
 * e as fichas sem perder nada que já tinha (mesma rotina do
 * [CatalogSeedCallback], e igualmente idempotente). No release, as
 * fichas de exemplo continuam de fora.
 */
internal val CATALOG_SEED_MIGRATION = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        applyCatalogSeed(db)
    }
}

/**
 * Migração 2 → 3: amplia o catálogo com os exercícios que entraram
 * depois. Roda a mesma rotina idempotente, então só o que falta é
 * inserido — o que o usuário já tem (inclusive renaming nos seed)
 * fica como está. No release, as fichas de exemplo continuam de fora.
 */
internal val CATALOG_EXPANSION_MIGRATION = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        applyCatalogSeed(db)
    }
}

/**
 * Chave de comparação de nomes: sem caixa e sem acento, para o seed
 * reaproveitar um exercício que o usuário digitou ("Supino reto" casa
 * com "supino reto"). Mesma normalização da busca do catálogo, mas
 * local: a camada de dados não depende da de UI.
 */
private fun exerciseKey(name: String): String =
    Normalizer.normalize(name, Normalizer.Form.NFD)
        .replace("\\p{Mn}+".toRegex(), "")
        .lowercase()

private fun existingExerciseIdsByName(db: SupportSQLiteDatabase): MutableMap<String, Long> {
    val ids = mutableMapOf<String, Long>()
    db.query("SELECT id, name FROM exercises").use { cursor ->
        val idIndex = cursor.getColumnIndexOrThrow("id")
        val nameIndex = cursor.getColumnIndexOrThrow("name")
        while (cursor.moveToNext()) {
            ids[exerciseKey(cursor.getString(nameIndex))] = cursor.getLong(idIndex)
        }
    }
    return ids
}

private fun existingTemplateId(db: SupportSQLiteDatabase, name: String): Long? {
    return db.query("SELECT id FROM workout_templates WHERE name = ? LIMIT 1", arrayOf(name)).use { cursor ->
        if (cursor.moveToFirst()) cursor.getLong(0) else null
    }
}