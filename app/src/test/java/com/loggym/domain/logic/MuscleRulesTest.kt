package com.loggym.domain.logic

import com.loggym.data.seed.NativeExercises
import com.loggym.domain.model.*
import com.loggym.domain.model.Equipment.*
import com.loggym.domain.model.MuscleGroup.*
import com.loggym.domain.model.VariationTrait.*
import org.junit.Assert.*
import org.junit.Test

/**
 * UX-FB-60: a participação sai do tipo, do equipamento e das características. Os casos R01 a R40 são os da revisão estrutural de
 * 28/12/2026; os que faltam aqui estão nos testes da escolha, da busca, do catálogo e do cadastro.
 */
class MuscleRulesTest {
    private fun rules(base: String) = NativeExercises.basesByKey.getValue(base).muscleRules
    private fun suggest(base: String, type: String, equipment: Equipment?, vararg traits: VariationTrait): SuggestedMuscles {
        assertTrue("$base/$type", NativeExercises.basesByKey.getValue(base).types.any { it.key == type })
        return MuscleRules.suggest(rules(base), type, equipment, VariationTraits.of(*traits))!!
    }
    private fun factors(base: String, type: String, equipment: Equipment?, vararg traits: VariationTrait) = suggest(base, type, equipment, *traits).muscles.factors
    private fun primary(base: String, type: String, equipment: Equipment?, vararg traits: VariationTrait) = suggest(base, type, equipment, *traits).muscles.primary

    /** O catálogo não tem participação escrita à mão: cada linha, oferecida ou retirada, é o que as regras dizem dela. */
    @Test fun `toda variacao do catalogo tem a participacao das regras`() {
        val wrong = NativeExercises.all.filter { native ->
            native.muscles != MuscleRules.suggest(rules(native.catalog.parentKey), native.catalog.type.key, native.equipment, native.traits)?.muscles }
        assertEquals(emptyList<String>(), wrong.map { it.key })
    }

    /** Toda combinação que as regras sabem diferenciar tem resposta, sem contradição e sem número impossível. */
    @Test fun `nenhuma combinacao fica sem resposta nem com regras em conflito`() {
        var checked = 0
        NativeExercises.bases.forEach { base ->
            val conditions = base.muscleRules.flatMap { it.conditions }
            val traits = conditions.filterIsInstance<RuleCondition.AnyTrait>().flatMap { it.options }.distinct().groupBy { it.kind }
            val equipment = (conditions.filterIsInstance<RuleCondition.AnyEquipment>().flatMap { it.options } + null + DUMBBELLS + CABLE).distinct()
            val combinations = traits.values.fold(listOf(emptyList<VariationTrait>())) { found, options -> found.flatMap { one -> listOf(one) + options.map { one + it } } }
                .map { VariationTraits.of(*it.toTypedArray()) }
            (base.types.map { it.key } + NativeExercises.all.filter { it.catalog.parentKey == base.key }.map { it.catalog.type.key }).distinct().forEach { type ->
                for (item in equipment) for (combination in combinations) {
                    val label = "${base.key}/$type/$item/${combination.encode()}"
                    assertEquals(label, emptyList<String>(), MuscleRules.conflicts(base.muscleRules, type, item, combination))
                    val found = MuscleRules.suggest(base.muscleRules, type, item, combination)
                    assertNotNull(label, found)
                    val muscles = found!!.muscles
                    assertEquals("$label: o principal participa inteiro", 100, muscles.factors[muscles.primary])
                    assertTrue(label, muscles.factors.values.all { it in 1..100 } && muscles.groups.none { it in MuscleGroup.legacy } && found.reasons.isNotEmpty())
                    assertTrue("$label: grupo e parte dele ao mesmo tempo", muscles.groups.none { MuscleHierarchy.NATIVE.rootOf(it) != it && MuscleHierarchy.NATIVE.rootOf(it) in muscles.groups })
                    checked++
                }
            }
        }
        assertTrue("$checked", checked > 50_000)
    }

    @Test fun `regras citam fonte, motivo e so o que existe`() {
        val all = NativeExercises.bases.flatMap { it.muscleRules }
        assertEquals("ids únicos", all.size, all.map { it.id }.toSet().size)
        all.forEach { rule ->
            assertTrue(rule.id, rule.evidence.isNotEmpty() && rule.reason.endsWith("."))
            if (rule.isProfile) assertEquals(rule.id, 100, rule.factors[rule.primary])
        }
    }

    /** R01, R02, R03 e R36: decide o caminho do braço, não a peça nem a orientação da mão. */
    @Test fun `remada rente ao quadril e do latissimo e aberta ao peito e do meio das costas`() {
        val close = suggest("remada", "baixa", CABLE, NEUTRAL, SINGLE_HANDLE, ELBOW_TUCKED, PULL_HIP)
        assertEquals(LATS, close.muscles.primary)
        assertEquals(listOf(100, 50, 50, 50), listOf(LATS, RHOMBOIDS, TRAPS_MID_LOWER, REAR_DELTS).map { close.muscles.factors[it] })
        assertEquals(emptyList<TraitKind>(), close.asks); assertTrue(close.reasons.isNotEmpty())
        val open = suggest("remada", "baixa", CABLE, NEUTRAL, SINGLE_HANDLE, ELBOW_FLARED, PULL_CHEST)
        assertEquals(RHOMBOIDS, open.muscles.primary)
        assertEquals(listOf(50, 100, 100, 100), listOf(LATS, RHOMBOIDS, TRAPS_MID_LOWER, REAR_DELTS).map { open.muscles.factors[it] })
        assertEquals(close.muscles, suggest("remada", "baixa", CABLE, PRONATED, ELBOW_TUCKED, PULL_HIP).muscles)
        assertEquals("Neutra não quer dizer fechada", factors("remada", "sentada", MACHINE), factors("remada", "sentada", MACHINE, NEUTRAL))
    }

    /** R04. */
    @Test fun `apoiar o tronco so tira a lombar`() {
        val free = factors("remada", "curvada", DUMBBELLS, ELBOW_FLARED, UNSUPPORTED, TRUNK_HORIZONTAL)
        assertEquals(50, free[LOWER_BACK])
        assertEquals(free - LOWER_BACK, factors("remada", "curvada", DUMBBELLS, ELBOW_FLARED, CHEST_SUPPORTED, TRUNK_HORIZONTAL))
    }

    /** R05. */
    @Test fun `sem saber o cotovelo a remada pergunta e confia menos`() {
        val unknown = suggest("remada", "baixa", CABLE, NEUTRAL)
        assertEquals(listOf(TraitKind.ELBOW), unknown.asks)
        assertTrue(unknown.confidence < suggest("remada", "baixa", CABLE, NEUTRAL, ELBOW_TUCKED).confidence)
    }

    /** UX-FB-67: o triângulo, ou a pegada fechada e neutra, já diz por onde passa o cotovelo; informar outro caminho vale mais. */
    @Test fun `pegada fechada e neutra ja vale como cotovelo rente`() {
        for ((type, equipment) in listOf("baixa" to CABLE, "sentada" to MACHINE, "cavalinho" to BARBELL, "cavalinho_com_apoio" to MACHINE)) {
            val tucked = factors("remada", type, equipment, ELBOW_TUCKED)
            for (grip in listOf(listOf(NARROW, NEUTRAL), listOf(TRIANGLE))) for (pull in listOf(null, PULL_HIP, PULL_ABDOMEN)) {
                val found = suggest("remada", type, equipment, *(grip + listOfNotNull(pull)).toTypedArray()); val label = "$type $grip $pull"
                assertEquals(label, tucked, found.muscles.factors); assertEquals(label, LATS, found.muscles.primary)
                assertEquals(label, mapOf(TraitKind.ELBOW to ELBOW_TUCKED), found.presumed); assertEquals(label, emptyList<TraitKind>(), found.asks)
            }
        }
        val told = suggest("remada", "baixa", CABLE, TRIANGLE, ELBOW_FLARED)
        assertEquals(RHOMBOIDS, told.muscles.primary); assertTrue(told.presumed.isEmpty())
        assertTrue("O que a pessoa disse não é dedução", suggest("remada", "baixa", CABLE, TRIANGLE, ELBOW_TUCKED).presumed.isEmpty())
        // Fechada sem ser neutra, neutra sem ser fechada, ou puxada ao peito: não dá para deduzir.
        for (unsure in listOf(listOf(NARROW), listOf(NEUTRAL), listOf(NARROW, PRONATED), listOf(TRIANGLE, PULL_CHEST), listOf(TRIANGLE, WIDE))) {
            val found = suggest("remada", "baixa", CABLE, *unsure.toTypedArray())
            assertTrue("$unsure", found.presumed.isEmpty()); assertEquals("$unsure", listOf(TraitKind.ELBOW), found.asks)
        }
    }

    /** R08 e R09. */
    @Test fun `puxada e barra sao do latissimo em qualquer pegada`() {
        for (grip in listOf(PRONATED, NEUTRAL, SEMI_SUPINATED, SUPINATED)) {
            assertEquals(LATS, primary("puxada_vertical", "frontal", CABLE, grip)); assertEquals(50, factors("puxada_vertical", "frontal", CABLE, grip)[BICEPS])
            assertEquals(factors("barra_fixa", "tradicional", BODYWEIGHT), factors("barra_fixa", "tradicional", BODYWEIGHT, grip))
            assertTrue("A tela diz por que a pegada não muda", suggest("barra_fixa", "tradicional", BODYWEIGHT, grip).reasons.size > 1)
        }
    }

    /** R10 e R11. */
    @Test fun `angulo de empurrar muda a parte do peito e o ombro`() {
        assertEquals(CHEST_MID_LOWER, primary("supino", "reto", BARBELL)); assertEquals(CHEST_UPPER, primary("supino", "inclinado", BARBELL, BENCH_45))
        assertEquals(FRONT_DELTS, primary("desenvolvimento", "sentado", DUMBBELLS))
        assertEquals("Supino vertical empurra à frente", CHEST_MID_LOWER, primary("supino", "vertical", MACHINE))
        assertEquals("Quase em pé já é do ombro", FRONT_DELTS, primary("supino", "inclinado", DUMBBELLS, BENCH_75))
        assertEquals(100, factors("supino", "reto", BARBELL, NARROW)[TRICEPS_LATERAL_MEDIAL])
    }

    /** R12. */
    @Test fun `elevacao lateral na polia nao muda a conta pelo trajeto`() {
        val behind = suggest("elevacao_lateral", "por_tras_do_corpo", CABLE, PULLEY_HAND, ROUTE_BEHIND)
        assertEquals(mapOf(SIDE_DELTS to 100), behind.muscles.factors)
        assertEquals(behind.muscles, suggest("elevacao_lateral", "em_pe", CABLE, PULLEY_LOW, ROUTE_FRONT).muscles)
    }

    /** R13, R14 e R37. */
    @Test fun `a rosca muda pela pegada e nao pela posicao do braco`() {
        assertEquals(listOf(BICEPS, BRACHIALIS, BRACHIORADIALIS), listOf(SUPINATED, NEUTRAL, PRONATED).map { primary("rosca_de_biceps", "scott", EZ_BAR, it) })
        assertEquals(factors("rosca_de_biceps", "martelo", DUMBBELLS), factors("rosca_de_biceps", "scott", DUMBBELL, NEUTRAL))
        assertEquals(factors("rosca_de_biceps", "scott", CABLE, SUPINATED, ARM_FRONT), factors("rosca_de_biceps", "bayesian", CABLE, SUPINATED, ARM_BEHIND))
        listOf(SUPINATED, NEUTRAL, PRONATED).forEach { assertFalse(FOREARM_EXTENSORS in factors("rosca_de_biceps", "scott", EZ_BAR, it)) }
    }

    /** R15 e R16. */
    @Test fun `a cabeca longa do triceps segue a posicao do braco sem sumir`() {
        assertEquals(mapOf(TRICEPS_LATERAL_MEDIAL to 100, TRICEPS_LONG to 100), factors("extensao_de_triceps", "polia", CABLE, ARM_SIDE))
        assertEquals(TRICEPS_LONG, primary("extensao_de_triceps", "frances", CABLE, ARM_OVERHEAD))
        for (equipment in listOf(CABLE, DUMBBELL)) assertEquals(TRICEPS_LATERAL_MEDIAL to 100, suggest("extensao_de_triceps", "coice", equipment, ARM_BEHIND).muscles.let { it.primary to it.factors[TRICEPS_LONG] })
        assertEquals("Atrás do corpo, nem o francês tem a cabeça longa como principal", TRICEPS_LATERAL_MEDIAL, primary("extensao_de_triceps", "frances", CABLE, ARM_BEHIND))
    }

    /** R17, R18 e R19: pés, trilho e encosto convivem; quem muda a conta é a profundidade. */
    @Test fun `leg press so muda pela profundidade`() {
        val plain = factors("leg_press", "45", MACHINE)
        assertEquals(mapOf(VASTI to 100, GLUTE_MAX to 100, ADDUCTOR_MAGNUS to 100), plain)
        for (feet in listOf(FEET_LOW, FEET_HIGH, FEET_CENTERED)) for (stance in listOf(FEET_CLOSE, FEET_APART)) for (back in listOf(BACKREST_90, BACKREST_MID, BACKREST_RECLINED))
            assertEquals(plain, factors("leg_press", "45", MACHINE_PLATES, feet, stance, back))
        assertEquals(plain, factors("leg_press", "45", MACHINE, FEET_LOW, FEET_APART, DEPTH_DEEP))
        assertEquals(mapOf(VASTI to 100, GLUTE_MAX to 50, ADDUCTOR_MAGNUS to 50), factors("leg_press", "45", MACHINE, DEPTH_PARTIAL))
        assertEquals(listOf(TraitKind.DEPTH), suggest("leg_press", "45", MACHINE).asks)
    }

    /** R20. */
    @Test fun `extensora trabalha vastos e reto femoral com qualquer encosto`() {
        for (back in listOf(BACKREST_90, BACKREST_RECLINED)) suggest("extensao_de_joelhos", "tradicional", MACHINE, back).let {
            assertEquals(mapOf(VASTI to 100, RECTUS_FEMORIS to 100), it.muscles.factors); assertTrue(it.reasons.size > 1) }
    }

    /** R21. */
    @Test fun `bulgaro responde a passada e ao tronco`() {
        fun of(vararg traits: VariationTrait) = suggest("agachamento_bulgaro", "tradicional", DUMBBELLS, *traits).muscles.let { Triple(it.primary, it.factors[VASTI], it.factors[GLUTE_MAX]) }
        assertEquals(Triple(GLUTE_MAX, 100, 100), of(STEP_LONG, INCLINED)); assertEquals(Triple(VASTI, 100, 100), of(STEP_SHORT, TRUNK_UPRIGHT))
        assertEquals(Triple(VASTI, 100, 100), of()); assertEquals(Triple(GLUTE_MAX, 100, 100), of(STEP_LONG))
    }

    /** R22, R23 e R24. */
    @Test fun `panturrilha depende do joelho e o tibial e outro musculo`() {
        val both = mapOf(GASTROCNEMIUS to 100, SOLEUS to 100)
        assertEquals(both, factors("panturrilha", "leg_press_horizontal", MACHINE)); assertEquals(both, factors("panturrilha", "em_pe", MACHINE, KNEE_STRAIGHT))
        assertEquals(mapOf(SOLEUS to 100), factors("panturrilha", "sentada", MACHINE)); assertEquals(both, factors("panturrilha", "sentada", MACHINE, KNEE_MODERATE))
        assertEquals(mapOf(SOLEUS to 100), factors("panturrilha", "em_pe", MACHINE, KNEE_BENT))
        assertEquals(mapOf(TIBIALIS to 100), factors("dorsiflexao_de_tornozelo", "tib_bar", PLATE))
    }

    /** R25. */
    @Test fun `dobrar o quadril nao trabalha a cabeca curta e a flexora trabalha`() {
        factors("levantamento_terra", "romeno", BARBELL).let { assertEquals(listOf(100, 100, null), listOf(HAMSTRINGS_BIARTICULAR, GLUTE_MAX, BICEPS_FEMORIS_SHORT).map(it::get)) }
        for (type in listOf("mesa_deitada", "cadeira_sentada")) assertEquals(100, factors("flexao_de_joelhos", type, MACHINE)[BICEPS_FEMORIS_SHORT])
    }

    /** R26 e R29: a mesma máquina, dois movimentos. */
    @Test fun `quem se mexe decide a lombar e a elevacao de pernas`() {
        assertEquals(mapOf(LOWER_BACK to 100), factors("extensao_lombar", "banco_romano", BODYWEIGHT, MOTION_SPINE))
        assertEquals(GLUTE_MAX, primary("extensao_lombar", "banco_romano", BODYWEIGHT, MOTION_HIP)); assertEquals(listOf(TraitKind.MOTION), suggest("extensao_lombar", "banco_romano", BODYWEIGHT).asks)
        assertEquals(RECTUS_ABDOMINIS, primary("abdominal", "pernas_na_barra_fixa", BODYWEIGHT, MOTION_SPINE)); assertEquals(HIP_FLEXORS, primary("abdominal", "pernas_na_barra_fixa", BODYWEIGHT, MOTION_HIP))
        assertEquals(listOf(TraitKind.MOTION), suggest("abdominal", "pernas_na_barra_fixa", BODYWEIGHT).asks)
    }

    /** R27, R28 e R30. */
    @Test fun `cada acao vai para o musculo dela`() {
        assertEquals(mapOf(EXTERNAL_ROTATORS to 100), factors("rotacao_de_ombro", "externa", CABLE)); assertEquals(mapOf(SUBSCAPULARIS to 100), factors("rotacao_de_ombro", "interna", CABLE))
        assertEquals(mapOf(GLUTE_MED_MIN to 100), factors("abducao_de_quadril", "cadeira_tronco_inclinado", MACHINE))
        assertEquals(CHEST_MID_LOWER, primary("pullover", "tradicional", DUMBBELL)); assertEquals(LATS, primary("pullover", "bracos_estendidos", CABLE))
        assertFalse(CHEST_MID_LOWER in factors("pullover", "bracos_estendidos", CABLE))
    }

    /** R31. */
    @Test fun `sem movimento conhecido nao ha sugestao`() {
        assertNull(MuscleRules.suggest(rules("remada"), null, CABLE, VariationTraits.NONE)); assertNull(MuscleRules.suggest(emptyList(), "baixa", CABLE, VariationTraits.NONE))
        // Um tipo da pessoa parte da variação parecida e ainda responde ao cotovelo.
        val like = MuscleParticipations(mapOf(LATS to 100, BICEPS to 25), LATS)
        val open = MuscleRules.suggest(rules("remada"), null, CABLE, VariationTraits.of(ELBOW_FLARED), like)!!.muscles
        assertEquals(listOf(50, 100, 25), listOf(LATS, RHOMBOIDS, BICEPS).map { open.factors[it] })
    }

    /** R32 e R39. */
    @Test fun `material da manopla e placas ou anilhas nao mudam musculo`() {
        val known = factors("remada", "baixa", CABLE, ELBOW_TUCKED)
        for (handle in listOf(SINGLE_HANDLE, SWIVEL_HANDLE, STRAP_HANDLE)) assertEquals(known, factors("remada", "baixa", CABLE, ELBOW_TUCKED, handle))
        val machine = factors("supino", "reto", MACHINE)
        for (kind in Equipment.entries.filter { it.isMachine }) assertEquals(machine, factors("supino", "reto", kind))
    }

    /** UX-FB-68: sem estudo que mostre um músculo parado, a característica não o tira da conta. */
    @Test fun `angulo, polia e escapulas nao zeram quem ainda ajuda`() {
        val flat = factors("supino", "reto", BARBELL)
        assertEquals(flat, factors("supino", "declinado", BARBELL)); assertEquals(50, flat[CHEST_UPPER])
        assertEquals(mapOf(FRONT_DELTS to 100, CHEST_UPPER to 100, CHEST_MID_LOWER to 50, TRICEPS_LATERAL_MEDIAL to 50), factors("supino", "inclinado", BARBELL, BENCH_60))
        assertEquals("Quase em pé é um desenvolvimento, que também não conta o resto do peito", mapOf(FRONT_DELTS to 100, CHEST_UPPER to 50, TRICEPS_LATERAL_MEDIAL to 50),
            factors("supino", "inclinado", BARBELL, BENCH_90))
        assertEquals(mapOf(CHEST_MID_LOWER to 100, CHEST_UPPER to 50, FRONT_DELTS to 50), factors("crucifixo", "crossover", CABLES, PULLEY_HIGH))
        for ((base, type, scapula) in listOf(Triple("face_pull", "tradicional", SCAPULA_ACTIVE), Triple("crucifixo_inverso", "em_pe", SCAPULA_FIXED))) suggest(base, type, CABLE, scapula).let {
            assertEquals(base, mapOf(REAR_DELTS to 100, RHOMBOIDS to 50, TRAPS_MID_LOWER to 50), it.muscles.factors); assertTrue("$base diz por que não muda", it.reasons.size > 1) }
        assertEquals(mapOf(HIP_FLEXORS to 100, RECTUS_ABDOMINIS to 50, OBLIQUES to 50), factors("abdominal", "pernas_na_barra_fixa", BODYWEIGHT, MOTION_HIP))
    }

    /** UX-FB-68: o mesmo estudo vale igual para exercícios parecidos. */
    @Test fun `maquinas de agachar, adutora, puxada inclinada e martelo seguem os estudos`() {
        for (type in listOf("hack", "pendulo", "v_squat")) {
            assertEquals(type, factors("agachamento", "livre", BARBELL), factors("agachamento", type, MACHINE))
            assertEquals(type, 50, factors("agachamento", type, MACHINE, DEPTH_PARTIAL)[GLUTE_MAX])
        }
        suggest("aducao_de_quadril", "cadeira_adutora", MACHINE).muscles.let { assertEquals(ADDUCTORS_OTHER, it.primary); assertEquals(mapOf(ADDUCTORS_OTHER to 100, ADDUCTOR_MAGNUS to 50), it.factors) }
        assertEquals(factors("puxada_vertical", "frontal", CABLE) + (REAR_DELTS to 50), factors("puxada_vertical", "frontal", CABLE, INCLINED))
        assertEquals(mapOf(BRACHIALIS to 100, BRACHIORADIALIS to 100, BICEPS to 50), factors("rosca_de_biceps", "martelo", DUMBBELLS))
        assertEquals(50, factors("rosca_de_biceps", "direta", BARBELL)[BRACHIORADIALIS])
    }

    private fun rule(id: String, factor: Int, primary: MuscleGroup? = null, priority: Int = 10, isProfile: Boolean = false, group: MuscleGroup = LATS) =
        MuscleRule(id, "x", emptySet(), emptyList(), isProfile, mapOf(group to factor), primary, priority, RuleConfidence.MEDIUM, listOf("E"), "$id.", emptyList())

    /** R35. */
    @Test fun `regras iguais que discordam sao apontadas e nenhuma vence pela ordem do arquivo`() {
        val profile = rule("PERFIL", 100, RHOMBOIDS, 0, true, RHOMBOIDS)
        val all = listOf(profile, rule("A", 50), rule("B", 75))
        assertEquals(listOf("A × B"), MuscleRules.conflicts(all, "t", null, VariationTraits.NONE))
        val results = listOf(all, all.reversed()).map { MuscleRules.suggest(it, "t", null, VariationTraits.NONE)!!.muscles }
        assertEquals(MuscleParticipations(mapOf(RHOMBOIDS to 100), RHOMBOIDS), results[0]); assertEquals(results[0], results[1])
        val ranked = listOf(profile, rule("ALTA", 75, priority = 20), rule("BAIXA", 50))
        listOf(ranked, ranked.reversed()).forEach { assertEquals(75, MuscleRules.suggest(it, "t", null, VariationTraits.NONE)!!.muscles.factors[LATS]) }
    }

    @Test fun `ordem das caracteristicas nao muda nada`() {
        val traits = listOf(ELBOW_FLARED, PULL_FACE, WIDE, UNSUPPORTED, INCLINED)
        assertEquals(factors("remada", "sentada", CABLE, *traits.toTypedArray()), factors("remada", "sentada", CABLE, *traits.reversed().toTypedArray()))
        assertEquals(REAR_DELTS, primary("remada", "sentada", CABLE, ELBOW_FLARED, PULL_FACE))
    }
}
