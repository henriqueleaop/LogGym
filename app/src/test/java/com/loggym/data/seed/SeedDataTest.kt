package com.loggym.data.seed

import com.loggym.domain.logic.ExerciseNames
import com.loggym.domain.model.Equipment
import com.loggym.domain.model.InputRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SeedDataTest {

    @Test
    fun `chaves dos exercicios nativos sao unicas`() {
        val keys = NativeExercises.all.map { it.key }

        assertEquals(keys.size, keys.toSet().size)
    }

    @Test
    fun `templates referenciam apenas exercicios nativos existentes`() {
        val nativeKeys = NativeExercises.all.map { it.key }.toSet()
        val missing = PlanTemplates.all
            .flatMap { it.workouts }
            .flatMap { it.exercises }
            .map { it.nativeKey }
            .filterNot { it in nativeKeys }

        assertTrue("Chaves inexistentes: $missing", missing.isEmpty())
    }

    @Test
    fun `oferece as estruturas decididas - RF-36 e RF-144`() {
        assertEquals(setOf("full_body", "ppl", "upper_lower", "bro_split"), PlanTemplates.all.map { it.key }.toSet())
    }

    @Test
    fun `catalogo tem as 652 variacoes de 71 exercicios pai - S18`() {
        val all = NativeExercises.all
        assertEquals(652, all.size)
        assertEquals(67, all.count { it.trackingType == com.loggym.domain.model.TrackingType.TIME })
        val families = all.groupBy { it.catalog.parentKey }
        assertEquals(71, families.size)
        families.forEach { (key, variations) ->
            assertEquals("Nome do pai $key", 1, variations.map { it.catalog.parentName }.toSet().size)
            assertEquals("Grupo do pai $key", 1, variations.map { it.catalog.mainGroup }.toSet().size)
        }
        assertEquals("Dois pais com o mesmo nome", 71, all.map { ExerciseNames.comparisonKey(it.catalog.parentName) }.toSet().size)
    }

    /** Quem já usava o app não pode perder histórico nem plano: as chaves publicadas continuam no catálogo. */
    @Test
    fun `chaves publicadas continuam validas - S18`() {
        val published = NativeExercises.all.filter { it.catalogVersion < 3 }
        assertEquals(62, published.size)
        assertEquals(published.map { it.key }.toSet(), published.mapNotNull { NativeExercises.byKey[it.key]?.key }.toSet())
    }

    /** Um cabo independente em cada mão; os demais usam uma polia só, com barra, corda, triângulo ou uma alça. */
    private val pairedCables = setOf("crossover", "crossover_na_polia_media", "crossover_na_polia_baixa", "crucifixo_reto_na_polia",
        "crucifixo_inverso_na_polia", "elevacao_lateral_na_polia_dupla", "supino_em_pe_na_polia", "supino_reto_na_polia",
        "desenvolvimento_na_polia", "rosca_biceps_na_polia_alta")

    @Test
    fun `duas polias so nos exercicios com um cabo em cada mao, que continuam bilaterais - RF-220`() {
        val paired = NativeExercises.all.filter { it.equipment == Equipment.CABLES }
        assertEquals(pairedCables, paired.map { it.key }.toSet())
        assertTrue(paired.none { it.isUnilateral || it.isAlternating })
        assertEquals(75, NativeExercises.all.count { it.equipment == Equipment.CABLE })
    }

    @Test
    fun `equipamento e execucao concordam com o nome - UX-FB-14`() {
        val all = NativeExercises.all
        fun named(vararg parts: String) = all.filter { exercise -> parts.any { exercise.name.contains(it, ignoreCase = true) } }
        fun check(list: List<NativeExercise>, ok: (NativeExercise) -> Boolean) {
            assertTrue(list.isNotEmpty())
            assertEquals(emptyList<String>(), list.filterNot(ok).map { it.name })
        }
        check(named("com halteres")) { it.equipment == Equipment.DUMBBELLS }
        check(all.filter { it.name.endsWith("com halter") }) { it.equipment == Equipment.DUMBBELL }
        check(named("na polia", "para a polia")) { it.equipment == Equipment.CABLE || it.key in pairedCables }
        check(named("na máquina", "no Smith", "leg press")) { it.equipment == Equipment.MACHINE }
        check(named("unilateral")) { it.isUnilateral }
        // Em prancha e corda naval "alternado" é o movimento, não uma carga em cada mão.
        check(named("alternad").filter { it.equipment != null }) { it.isAlternating || it.isUnilateral }
        check(all) { !(it.isAlternating && it.isUnilateral) }
    }

    @Test
    fun `todo nativo tem ao menos um grupo e descricao - RF-130 e RF-134`() {
        val invalid = NativeExercises.all.filter { it.muscleGroups.isEmpty() || it.description.isBlank() }

        assertTrue("Nativos incompletos: ${invalid.map { it.key }}", invalid.isEmpty())
    }

    @Test
    fun `nomes nativos sao unicos ignorando maiusculas e espacos - RF-132`() {
        val keys = NativeExercises.all.map { ExerciseNames.comparisonKey(it.name) }

        assertEquals(keys.size, keys.toSet().size)
    }

    @Test
    fun `chaves nativas seguem o formato estavel - RF-148`() {
        val invalid = NativeExercises.all.map { it.key }.filterNot { it.matches(Regex("[a-z0-9_]+")) }

        assertTrue("Chaves inválidas: $invalid", invalid.isEmpty())
    }

    @Test
    fun `todo treino de template respeita 4 a 6 exercicios e 12 a 20 series - RF-144`() {
        val outOfRange = PlanTemplates.all.flatMap { template ->
            template.workouts
                .filterNot { workout ->
                    workout.exercises.size in InputRules.TEMPLATE_EXERCISES_PER_WORKOUT &&
                        workout.exercises.sumOf { it.target.targetSets } in InputRules.TEMPLATE_SETS_PER_WORKOUT
                }
                .map { "${template.key}/${it.name}" }
        }

        assertTrue("Treinos fora da regra: $outOfRange", outOfRange.isEmpty())
    }

    @Test
    fun `template nao repete exercicio dentro do mesmo treino`() {
        val repeated = PlanTemplates.all.flatMap { template ->
            template.workouts
                .filter { workout -> workout.exercises.map { it.nativeKey }.let { it.size != it.toSet().size } }
                .map { "${template.key}/${it.name}" }
        }

        assertTrue("Treinos com repetição: $repeated", repeated.isEmpty())
    }

    @Test
    fun `todo template tem ao menos uma divisao com exercicios - RF-39`() {
        PlanTemplates.all.forEach { template ->
            assertTrue(template.workouts.isNotEmpty())
            assertTrue(template.workouts.all { it.exercises.isNotEmpty() })
        }
    }
}
