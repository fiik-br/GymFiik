package com.gymfiik.app.data.seed

import com.gymfiik.app.domain.model.MUSCLE_GROUPS
import com.gymfiik.app.domain.model.validateExerciseInput
import com.gymfiik.app.domain.model.validateNotes
import com.gymfiik.app.domain.model.validateWorkoutTemplateInput
import java.text.Normalizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Normaliza do mesmo jeito que o CatalogSeed faz, para achar duplicatas. */
private fun key(name: String): String =
    Normalizer.normalize(name, Normalizer.Form.NFD)
        .replace("\\p{Mn}+".toRegex(), "")
        .lowercase()

class CatalogSeedTest {

    /**
     * Piso do catálogo por área: um iniciante precisa de opções para
     * montar um treino sem cair em "só tenho este aqui". Nenhuma área
     * pode ficar abaixo disso.
     */
    private companion object {
        const val MINIMO_POR_AREA = 12
        const val EXERCICIOS_POR_AREA_NOVA = 6
        const val TOTAL_EXERCICIOS_BASE = 135
        const val TOTAL_EXERCICIOS_ADICIONADOS = 36

        /** Áreas adicionadas na v5: o catálogo ganha seis exercícios em cada uma. */
        val AREAS_NOVAS = setOf(
            "Lombar", "Trapézio", "Antebraço",
            "Adutores", "Abdutores", "Panturrilha",
        )
    }

    // ------------------------------------------------------------ exercício

    @Test
    fun `catalogo tem exercicios de todas as areas do corpo`() {
        val areas = SEED_EXERCISES.map { it.muscleGroup }.distinct()
        assertEquals(MUSCLE_GROUPS, areas)
    }

    @Test
    fun `catalogo cobre maquinas, pesos livres e calistenia`() {
        val equipamentos = SEED_EXERCISES.map { it.equipment }.distinct()
        listOf(
            "Barra", "Barra Smith", "Halter", "Kettlebell",
            "Máquina", "Polia", "Elástico", "Peso do corpo",
        ).forEach { equipamento ->
            assertTrue(
                "esperava equipamento $equipamento no catálogo",
                equipamentos.contains(equipamento),
            )
        }
    }

    @Test
    fun `toda area tem catalogo suficiente para montar um treino`() {
        val porArea = SEED_EXERCISES.groupBy { it.muscleGroup }
        porArea.forEach { (area, exercicios) ->
            if (area in AREAS_NOVAS) {
                assertEquals(
                    "\"$area\" deve ter exatamente $EXERCICIOS_POR_AREA_NOVA exercícios",
                    EXERCICIOS_POR_AREA_NOVA,
                    exercicios.size,
                )
            } else {
                assertTrue(
                    "\"$area\" tem só ${exercicios.size} exercício(s); mínimo $MINIMO_POR_AREA",
                    exercicios.size >= MINIMO_POR_AREA,
                )
            }
        }
        assertEquals(
            "todas as 14 áreas precisam de exercícios no catálogo",
            MUSCLE_GROUPS.size,
            porArea.size,
        )
    }

    @Test
    fun `v5 adiciona exatamente 36 exercicios nas seis areas novas`() {
        val porArea = SEED_EXERCISES.groupBy { it.muscleGroup }

        assertEquals(
            "as seis áreas novas devem estar no catálogo",
            AREAS_NOVAS.size,
            porArea.keys.count { it in AREAS_NOVAS },
        )
        assertEquals(
            "cada área nova contribui com seis exercícios",
            TOTAL_EXERCICIOS_ADICIONADOS,
            porArea.filterKeys { it in AREAS_NOVAS }.values.sumOf { it.size },
        )
        assertEquals(
            "catálogo = $TOTAL_EXERCICIOS_BASE anteriores + $TOTAL_EXERCICIOS_ADICIONADOS da v5",
            TOTAL_EXERCICIOS_BASE + TOTAL_EXERCICIOS_ADICIONADOS,
            SEED_EXERCISES.size,
        )
    }

    @Test
    fun `todo exercicio tem nome, area e equipamento`() {
        SEED_EXERCISES.forEach { exercise ->
            assertTrue("nome vazio", exercise.name.isNotBlank())
            assertTrue("área vazia em ${exercise.name}", exercise.muscleGroup.isNotBlank())
            assertTrue("equipamento vazio em ${exercise.name}", exercise.equipment.isNotBlank())
        }
    }

    @Test
    fun `nomes de exercicio sao unicos`() {
        val duplicados = SEED_EXERCISES.groupBy { key(it.name) }
            .filterValues { it.size > 1 }
            .keys
        assertEquals(emptySet<String>(), duplicados)
    }

    @Test
    fun `textos do seed respeitam os limites de entrada`() {
        SEED_EXERCISES.forEach { exercise ->
            val result = validateExerciseInput(
                exercise.name,
                exercise.notes,
                exercise.muscleGroup,
                exercise.equipment,
            )
            assertTrue(
                "\"${exercise.name}\": ${result.message}",
                result.valid,
            )
        }
        SEED_TEMPLATES.forEach { template ->
            val result = validateWorkoutTemplateInput(template.name, template.notes)
            assertTrue(
                "\"${template.name}\": ${result.message}",
                result.valid,
            )
            template.lines.forEach { line ->
                val notes = validateNotes(line.notes, "Observações do exercício")
                assertTrue(
                    "\"${template.name}\" / \"${line.exerciseName}\": ${notes.message}",
                    notes.valid,
                )
            }
        }
    }

    // ---------------------------------------------------------------- ficha

    @Test
    fun `existe ficha para cada area do corpo`() {
        val exerciciosPorNome = SEED_EXERCISES.associateBy { it.name }
        val areasComFicha = SEED_TEMPLATES
            .flatMap { template -> template.lines.map { exerciciosPorNome[it.exerciseName] } }
            .mapNotNull { it?.muscleGroup }
            .distinct()
        val areasDoCatalogo = SEED_EXERCISES.map { it.muscleGroup }.distinct()
        assertEquals(areasDoCatalogo.toSet(), areasComFicha.toSet())
    }

    @Test
    fun `todo exercicio de alguma ficha existe no catalogo`() {
        val nomes = SEED_EXERCISES.map { it.name }.toSet()
        SEED_TEMPLATES.forEach { template ->
            template.lines.forEach { line ->
                assertTrue(
                    "\"${template.name}\" usa \"${line.exerciseName}\", que não está no catálogo",
                    nomes.contains(line.exerciseName),
                )
            }
        }
    }

    @Test
    fun `fichas tem nome e pelo menos dois exercicios`() {
        SEED_TEMPLATES.forEach { template ->
            assertTrue("nome vazio", template.name.isNotBlank())
            assertTrue(
                "\"${template.name}\" tem ${template.lines.size} exercício(s)",
                template.lines.size >= 2,
            )
        }
    }

    @Test
    fun `nomes de ficha sao unicos`() {
        val duplicadas = SEED_TEMPLATES.groupBy { key(it.name) }
            .filterValues { it.size > 1 }
            .keys
        assertEquals(emptySet<String>(), duplicadas)
    }

    @Test
    fun `linhas de treino sao progressivas com descanso`() {
        SEED_TEMPLATES.forEach { template ->
            template.lines.forEach { line ->
                assertTrue(
                    "\"${line.exerciseName}\" em \"${template.name}\" sem séries",
                    (line.targetSets ?: 0) > 0,
                )
                assertTrue(
                    "\"${line.exerciseName}\" em \"${template.name}\" sem descanso",
                    (line.restSeconds ?: 0) > 0,
                )
                assertTrue(
                    "\"${line.exerciseName}\" em \"${template.name}\" com reps invertidas",
                    line.targetRepsMax == null ||
                        line.targetRepsMin == null ||
                        line.targetRepsMin <= line.targetRepsMax,
                )
            }
        }
    }

    // -------------------------------------------------------------- resolve

    @Test
    fun `resolveSeed liga a linha ao id do exercicio`() {
        val seed = resolveSeed(
            exercises = listOf(SeedExercise("Supino", "Peito", "Barra")),
            templates = listOf(
                SeedTemplate(
                    "Peito A",
                    lines = listOf(SeedTemplateLine("Supino", 3, 8, 12, 90)),
                ),
            ),
        ) { name -> if (name == "Supino") 42L else null }

        val linha = seed.templates.single().lines.single()
        assertEquals(42L, linha.exerciseId)
        assertEquals(3, linha.targetSets)
        assertEquals(8, linha.targetRepsMin)
        assertEquals(12, linha.targetRepsMax)
        assertEquals(90, linha.restSeconds)
    }

    @Test
    fun `resolveSeed mantem a ordem das linhas`() {
        val seed = resolveSeed(
            exercises = listOf(
                SeedExercise("A", "Peito", "Barra"),
                SeedExercise("B", "Peito", "Halter"),
                SeedExercise("C", "Peito", "Polia"),
            ),
            templates = listOf(
                SeedTemplate("Ficha", lines = listOf(
                    SeedTemplateLine("C"),
                    SeedTemplateLine("A"),
                    SeedTemplateLine("B"),
                )),
            ),
        ) { name -> name.first().code.toLong() }

        assertEquals(listOf(67L, 65L, 66L), seed.templates.single().lines.map { it.exerciseId })
    }

    @Test(expected = IllegalArgumentException::class)
    fun `resolveSeed falha com exercicio duplicado`() {
        resolveSeed(
            exercises = listOf(
                SeedExercise("Supino", "Peito", "Barra"),
                SeedExercise("supino", "Peito", "Barra"),
            ),
            templates = emptyList(),
        ) { 1L }
    }

    @Test(expected = IllegalArgumentException::class)
    fun `resolveSeed falha quando a linha aponta para exercicio inexistente`() {
        resolveSeed(
            exercises = listOf(SeedExercise("Supino", "Peito", "Barra")),
            templates = listOf(
                SeedTemplate("Peito A", lines = listOf(SeedTemplateLine("Remonto"))),
            ),
        ) { name -> if (name == "Supino") 1L else null }
    }

    @Test
    fun `seed real resolve inteiro`() {
        val seed = resolveSeed(SEED_EXERCISES, SEED_TEMPLATES) { name ->
            SEED_EXERCISES.indexOfFirst { it.name == name }.takeIf { it >= 0 }?.toLong()
        }
        assertEquals(SEED_EXERCISES.size, seed.exercises.size)
        assertEquals(SEED_TEMPLATES.size, seed.templates.size)
        seed.templates.forEach { template ->
            assertTrue(
                "ficha \"${template.name}\" ficou sem linhas",
                template.lines.all { it.exerciseId > 0L },
            )
        }
    }
}