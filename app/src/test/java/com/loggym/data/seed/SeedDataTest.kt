package com.loggym.data.seed

import com.loggym.domain.logic.ExerciseNames
import com.loggym.domain.model.MuscleGroup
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
    fun `catalogo oferece 48 exercicios pai e nenhuma chave publicada se perde - UX-FB-30`() {
        val all = NativeExercises.available
        assertEquals(357, all.size)
        assertEquals(658, NativeExercises.all.size)
        assertEquals(655, NativeExercises.all.count { it.catalogVersion <= 5 })
        assertEquals(421, NativeExercises.all.filter { it.catalogVersion <= 5 }.count { !it.asOf(5).isRetired })
        assertEquals(652, NativeExercises.all.count { it.catalogVersion <= 4 })
        val families = all.groupBy { it.catalog.parentKey }
        assertEquals(48, families.size)
        assertEquals(families.keys, NativeExercises.bases.filterNot { it.isRetired }.map { it.key }.toSet())
        families.forEach { (key, variations) ->
            assertEquals("Nome do pai $key", 1, variations.map { it.catalog.parentName }.toSet().size)
            assertEquals("Grupo do pai $key", 1, variations.map { it.catalog.mainGroup }.toSet().size)
        }
        assertEquals("Dois pais com o mesmo nome", 48, all.map { ExerciseNames.comparisonKey(it.catalog.parentName) }.toSet().size)
        // Sem equipamento informado, continuam só para quem já usa; o mesmo movimento é oferecido com o equipamento.
        assertEquals(setOf("agachamento_bulgaro", "crucifixo_inverso"), usedByPeople.filterNot { key -> all.any { it.key == key } }.toSet())
        assertTrue(PlanTemplates.all.flatMap { it.workouts }.flatMap { it.exercises }.none { NativeExercises.byKey.getValue(it.nativeKey).isRetired })
    }

    /** UX-FB-30: a combinação identifica a variação; tudo o que é oferecido precisa ser alcançável pelos seletores. */
    @Test
    fun `cada combinacao e unica e todo tipo oferecido tem combinacoes do mesmo registro`() {
        assertEquals(NativeExercises.all.size, NativeExercises.all.map { it.combination }.toSet().size)
        NativeExercises.all.forEach { native ->
            val base = NativeExercises.basesByKey.getValue(native.catalog.parentKey)
            assertEquals(native.key, native.catalog.type.name, NativeExercises.typeName(base.key, native.catalog.type.key!!))
            if (!native.isRetired) assertTrue(native.key, native.equipment != null && !base.isRetired && native.catalog.type in base.types)
        }
        NativeExercises.bases.filterNot { it.isRetired }.forEach { base ->
            assertTrue(base.name, base.types.isNotEmpty() && base.types.map { it.name }.toSet().size == base.types.size)
            base.types.forEach { type ->
                val common = base.commonOf(type)
                assertEquals("${base.name} ${type.name}", 1, common.map { it.trackingType }.toSet().size)
            }
            assertEquals(base.name, base.common.size, base.types.sumOf { base.commonOf(it).size })
        }
    }

    /** UX-FB-42: dividir um grupo não muda quanto cada série conta para ele, nem o principal do exercício. */
    @Test
    fun `subgrupos mantem a conta de cada grupo principal`() {
        val hierarchy = com.loggym.domain.model.MuscleHierarchy.NATIVE
        fun roots(native: NativeExercise) = native.muscles.groups.map(hierarchy::rootOf).toSet().associateWith { hierarchy.contribution(native.muscles, it) }
        NativeExercises.all.forEach { native ->
            assertEquals(native.key, roots(native.asOf(6)), roots(native))
            assertEquals(native.key, hierarchy.rootOf(native.asOf(6).primaryGroup), hierarchy.rootOf(native.primaryGroup))
            // Marca-se o grupo ou os subgrupos dele, nunca os dois.
            assertTrue(native.key, native.muscles.groups.none { group -> group in native.muscles.groups.mapNotNull { (it as MuscleGroup).parent } })
        }
        // Nenhum subgrupo fica sem exercício que o trabalhe.
        assertEquals(emptySet<MuscleGroup>(), MuscleGroup.entries.filter { it.parent != null }.toSet() - NativeExercises.available.flatMap { it.muscles.groups }.toSet())
    }

    /** O volume dos treinos já feitos depende do equipamento e da execução: nem a v6 nem a v7 mudam o que cada um conta. */
    @Test
    fun `equipamentos novos nao mudam o volume publicado`() {
        fun doubles(native: NativeExercise) = com.loggym.domain.logic.SetVolume.doubles(native.isUnilateral, native.isAlternating, native.equipment)
        NativeExercises.all.filter { it.catalogVersion <= 5 }.forEach { assertEquals(it.key, doubles(it.asOf(5)), doubles(it)) }
        assertEquals(setOf(Equipment.DUMBBELLS, Equipment.CABLES, Equipment.MACHINE_INDEPENDENT, Equipment.MACHINE_STACK_INDEPENDENT, Equipment.MACHINE_PLATES_INDEPENDENT),
            Equipment.entries.filter { it.isPaired }.toSet())
        // Lados independentes dobram: nenhum nativo pode ganhar esse detalhe sem a pessoa escolher.
        assertTrue(NativeExercises.all.none { it.equipment?.isMachine == true && it.equipment != Equipment.MACHINE })
    }

    /** Exercícios com uso real nos dois backups analisados na revisão do catálogo. */
    private val usedByPeople = listOf(
        "abdominal_na_maquina", "agachamento_bulgaro", "cadeira_abdutora", "cadeira_adutora",
        "cadeira_extensora", "cadeira_flexora", "crossover", "crossover_na_polia_baixa",
        "crucifixo_inverso", "crucifixo_inverso_na_maquina", "crucifixo_maquina", "desenvolvimento_alternado_com_halteres",
        "desenvolvimento_halteres", "elevacao_de_pernas_na_cadeira_romana", "elevacao_lateral", "elevacao_lateral_na_maquina",
        "elevacao_lateral_sentada_com_halteres", "elevacao_lateral_unilateral_na_polia", "leg_press", "mesa_flexora",
        "paralelas", "prancha_lateral", "pullover_halter", "puxada_frontal_com_pegada_neutra_media",
        "puxada_unilateral_na_polia", "remada_alta_unilateral_na_maquina_para_costas", "remada_baixa", "remada_baixa_unilateral_na_polia",
        "remada_cavalinho_com_apoio_de_peito", "remada_unilateral_na_maquina", "rosca_alternada", "rosca_bayesian_na_polia",
        "rosca_inclinada_alternada_com_halteres", "rosca_martelo", "rosca_martelo_alternada_com_halteres", "rosca_scott_unilateral_com_halter",
        "stiff", "supino_inclinado_halteres", "supino_vertical_na_maquina", "triceps_corda",
        "triceps_frances", "triceps_frances_unilateral_com_halter", "triceps_polia", "triceps_unilateral_na_polia",
    )

    /** UX-FB-34: a classificação por subgrupo não muda os totais dos grupos principais. */
    @Test
    fun `subgrupos somam no grupo o mesmo que a classificacao publicada`() {
        val hierarchy = com.loggym.domain.model.MuscleHierarchy.NATIVE
        NativeExercises.available.filter { it.published != null }.forEach { native ->
            val old = native.asOf(4)
            com.loggym.domain.model.MuscleGroup.roots.forEach { root ->
                assertEquals("${native.name}/$root", old.muscles.factors[root] ?: 0, hierarchy.contribution(native.muscles, root) ?: 0)
            }
            assertEquals(native.name, old.primaryGroup, native.primaryGroup.parent ?: native.primaryGroup)
            // Grupo ou subgrupos, nunca os dois.
            assertTrue(native.name, native.muscleGroups.none { it.parent != null && it.parent in native.muscleGroups })
        }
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
        check(named("na máquina", "leg press")) { it.equipment == Equipment.MACHINE }
        check(named("no Smith")) { it.equipment == Equipment.SMITH }
        check(named("com barra W")) { it.equipment == Equipment.EZ_BAR || it.name.contains("na polia") }
        check(named("com kettlebell")) { it.equipment == Equipment.KETTLEBELL }
        check(named("com elástico", "miniband")) { it.equipment == Equipment.BAND }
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
