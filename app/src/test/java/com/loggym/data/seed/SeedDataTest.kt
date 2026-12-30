package com.loggym.data.seed

import com.loggym.domain.logic.ExerciseNames
import com.loggym.domain.model.MuscleGroup
import com.loggym.domain.model.Equipment
import com.loggym.domain.model.InputRules
import com.loggym.domain.model.VariationTrait
import com.loggym.domain.model.VariationTraits
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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
    fun `catalogo oferece 38 exercicios pai de forca e nenhuma chave publicada se perde - UX-FB-30 e UX-FB-42`() {
        val all = NativeExercises.available
        assertEquals(328, all.size)
        assertEquals(698, NativeExercises.all.size)
        assertEquals(658 to 357, NativeExercises.all.filter { it.catalogVersion <= 7 }.let { old -> old.size to old.count { !it.asOf(7).isRetired } })
        assertEquals(655, NativeExercises.all.count { it.catalogVersion <= 5 })
        assertEquals(421, NativeExercises.all.filter { it.catalogVersion <= 5 }.count { !it.asOf(5).isRetired })
        assertEquals(652, NativeExercises.all.count { it.catalogVersion <= 4 })
        val families = all.groupBy { it.catalog.parentKey }
        assertEquals(38, families.size)
        assertEquals(families.keys, NativeExercises.bases.filterNot { it.isRetired }.map { it.key }.toSet())
        families.forEach { (key, variations) ->
            assertEquals("Nome do pai $key", 1, variations.map { it.catalog.parentName }.toSet().size)
            assertEquals("Grupo do pai $key", 1, variations.map { it.catalog.mainGroup }.toSet().size)
        }
        assertEquals("Dois pais com o mesmo nome", 38, all.map { ExerciseNames.comparisonKey(it.catalog.parentName) }.toSet().size)
        // Sem equipamento informado, continuam só para quem já usa; o mesmo movimento é oferecido com o equipamento.
        assertEquals(setOf("agachamento_bulgaro", "crucifixo_inverso"), usedByPeople.filterNot { key -> all.any { it.key == key } }.toSet())
        assertTrue(PlanTemplates.all.flatMap { it.workouts }.flatMap { it.exercises }.none { NativeExercises.byKey.getValue(it.nativeKey).isRetired })
    }

    /** UX-FB-43: o apoio só faz sentido como escolha entre dois ou mais, sem nomes repetidos. */
    @Test
    fun `cada movimento com apoio tem opcoes distintas`() {
        assertEquals(setOf("abdominal"), NativeExercises.bases.filter { it.details.isNotEmpty() }.map { it.key }.toSet())
        NativeExercises.bases.forEach { base ->
            assertTrue(base.key, base.details.keys.all { NativeExercises.typeName(base.key, it) != null })
            base.details.entries.groupBy { it.value.movement }.forEach { (movement, options) ->
                assertTrue("${base.name} $movement", options.size > 1)
                assertEquals("${base.name} $movement", options.size, options.map { it.value.name }.toSet().size)
            }
            assertTrue(base.key, base.types.none { it.id !in base.details && base.details.values.any { d -> d.movement == it.name } })
        }
    }

    /** UX-FB-48: um tipo da v8 que dizia a pegada tem um só destino, e nenhum destino junta dois tipos. */
    @Test
    fun `caracteristicas saem do tipo sem unir variacoes nem mudar chaves publicadas`() {
        val moved = NativeExercises.traitsOfOldTypes
        assertEquals(42, moved.size)
        assertEquals(moved.size, moved.entries.map { Triple(it.key.baseKey, it.value.first, it.value.second) }.toSet().size)
        assertEquals("baixa" to VariationTraits.of(VariationTrait.SUPINATED), moved[NativeExercise.Placement("remada", "baixa_supinada")])
        NativeExercises.all.filter { it.typeBeforeTraits != null }.forEach { native ->
            assertEquals(native.key, native.catalog.type.key to native.asOf(9).traits, moved[NativeExercise.Placement(native.catalog.parentKey, native.typeBeforeTraits!!)])
            assertEquals(native.key, native.typeBeforeTraits, native.asOf(8).catalog.type.key)
            assertEquals("Mudou de pai e de tipo: a conversão não saberia em que ordem", null, native.beforeRegroup)
        }
        // O pai e o tipo de quem não dizia característica continuam os mesmos.
        assertTrue(NativeExercises.all.filter { it.typeBeforeTraits == null }.all { it.asOf(8).catalog == it.catalog })
        // Uma opção que a tela esconde ou que o equipamento não tem nunca está no catálogo.
        NativeExercises.available.forEach { native ->
            val info = NativeExercises.basesByKey.getValue(native.catalog.parentKey).typeInfo.getValue(native.catalog.type.key!!)
            assertTrue(native.key, native.traits.all.none { it.kind in info.impliedKinds || it in info.otherTypes || !it.kind.fits(native.equipment) })
        }
    }

    /** UX-FB-47: título curto e detalhes juntos identificam a variação; nada do nome completo se perde. */
    @Test
    fun `titulo curto e unico por tipo e cabe em duas linhas`() {
        // Contra as retiradas, que ainda podem estar em uso, basta que o título e os detalhes juntos difiram.
        assertEquals(NativeExercises.all.size, NativeExercises.all.map { it.combination.copy(baseKey = "", typeId = ExerciseNames.comparisonKey(it.catalog.title)) }.toSet().size)
        val titles = NativeExercises.available.groupBy { ExerciseNames.comparisonKey(it.catalog.title) }
        titles.forEach { (title, natives) -> assertEquals(title, 1, natives.map { it.catalog.parentKey to it.catalog.type.key }.toSet().size) }
        val longest = NativeExercises.available.maxBy { it.catalog.title.length }.catalog.title
        assertTrue(longest, longest.length <= 45)
        fun title(key: String) = NativeExercises.byKey.getValue(key).catalog.title
        assertEquals(listOf("Remada cavalinho com apoio de peito", "Puxada frontal", "Barra fixa", "Tríceps na polia", "Leg press 45°"),
            listOf("remada_cavalinho_com_apoio_de_peito", "puxada_frontal_supinada", "barra_fixa", "triceps_corda", "leg_press").map(::title))
        // Pegada, pegador ou altura no nome completo aparecem na linha de detalhes ou no próprio título.
        val hints = mapOf("supinad" to VariationTrait.SUPINATED, "neutra" to VariationTrait.NEUTRAL, "pegada aberta" to VariationTrait.WIDE, "pegada fechada" to VariationTrait.NARROW,
            "corda" to VariationTrait.ROPE, "barra V" to VariationTrait.V_BAR, "triângulo" to VariationTrait.TRIANGLE, "polia alta" to VariationTrait.PULLEY_HIGH,
            "polia média" to VariationTrait.PULLEY_MID, "polia baixa" to VariationTrait.PULLEY_LOW)
        NativeExercises.available.forEach { native -> hints.forEach { (words, trait) ->
            if (words in native.name) assertTrue("${native.name}: $words", trait in native.traits || words in native.catalog.title)
        } }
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

    /** Onde cada grupo contava até a v11: braquial e tibial ainda eram subgrupos. */
    private fun publishedRoot(group: MuscleGroup) = when (group) {
        MuscleGroup.BRACHIALIS -> MuscleGroup.BICEPS
        MuscleGroup.TIBIALIS -> MuscleGroup.CALVES
        else -> group.parent ?: group
    }
    private fun publishedTotals(native: NativeExercise) =
        native.muscles.factors.entries.groupBy({ publishedRoot(it.key as MuscleGroup) }, { it.value }).mapValues { it.value.max() }

    /** UX-FB-42: dividir um grupo não muda quanto cada série conta para ele, nem o principal do exercício. */
    @Test
    fun `subgrupos mantem a conta de cada grupo principal`() {
        NativeExercises.all.map { it.asOf(9) }.forEach { native ->
            assertEquals(native.key, publishedTotals(native.asOf(6)), publishedTotals(native))
            assertEquals(native.key, publishedRoot(native.asOf(6).primaryGroup), publishedRoot(native.primaryGroup))
            // Marca-se o grupo ou os subgrupos dele, nunca os dois.
            assertTrue(native.key, native.muscles.groups.none { group -> group in native.muscles.groups.mapNotNull { (it as MuscleGroup).parent } })
        }
        // Só ficam sem exercício os que o app já dividiu e as cabeças do bíceps, que nenhum estudo separa por tipo de rosca.
        assertEquals(MuscleGroup.legacy.filter { it.parent != null }.toSet() + setOf(MuscleGroup.BICEPS_LONG, MuscleGroup.BICEPS_SHORT),
            MuscleGroup.entries.filter { it.parent != null }.toSet() - NativeExercises.available.flatMap { it.muscles.groups }.toSet())
    }

    /** UX-FB-50: o que tem evidência direta fica preso aqui; o motivo de cada linha está na decisão. */
    @Test
    fun `participacao segue os criterios da revisao por evidencia`() {
        fun factors(key: String) = NativeExercises.byKey.getValue(key).muscles.let { muscles -> muscles.primary to muscles.factors.mapKeys { (it.key as MuscleGroup).name } }
        val squat = factors("agachamento_livre")
        assertEquals(MuscleGroup.VASTI to mapOf("VASTI" to 100, "GLUTE_MAX" to 100, "ADDUCTOR_MAGNUS" to 50), squat)
        assertEquals(MuscleGroup.GLUTE_MAX to mapOf("GLUTE_MAX" to 100, "LOWER_BACK" to 100, "HAMSTRINGS_BIARTICULAR" to 50, "VASTI" to 50, "ADDUCTOR_MAGNUS" to 50), factors("levantamento_terra"))
        assertEquals(MuscleGroup.CHEST_MID_LOWER to mapOf("CHEST_MID_LOWER" to 100, "TRICEPS_LATERAL_MEDIAL" to 100, "FRONT_DELTS" to 50), factors("paralelas"))
        val offered = NativeExercises.available
        fun of(base: String) = offered.filter { it.catalog.parentKey == base }
        // Sentada, a panturrilha não faz o gastrocnêmio crescer; em pé, os dois crescem.
        of("panturrilha").forEach { native ->
            val seated = "sentada" in native.name
            assertEquals(native.name, if (seated) null else 100, native.muscles.factors[MuscleGroup.GASTROCNEMIUS]); assertEquals(native.name, 100, native.muscles.factors[MuscleGroup.SOLEUS])
        }
        assertTrue(of("elevacao_pelvica").all { it.muscles.factors == mapOf(MuscleGroup.GLUTE_MAX to 100) })
        assertTrue(of("remada").all { MuscleGroup.TRAPS_MID_LOWER in it.muscles.factors && MuscleGroup.REAR_DELTS in it.muscles.factors })
        // O reto femoral quase não cresce quando quadril e joelho estendem juntos: só conta onde o quadril fica parado.
        listOf("leg_press", "agachamento_bulgaro", "afundo_e_passada", "subida_no_banco").flatMap(::of).forEach { assertNull(it.name, it.muscles.factors[MuscleGroup.RECTUS_FEMORIS]) }
        assertTrue(of("extensao_de_joelhos").all { it.muscles.factors[MuscleGroup.RECTUS_FEMORIS] == 100 })
        assertEquals(MuscleGroup.VASTI to mapOf("VASTI" to 100, "GLUTE_MAX" to 100, "ADDUCTOR_MAGNUS" to 100), factors("leg_press"))
        // Cotovelo aberto leva o trabalho do dorsal para o meio das costas; junto ao corpo, o contrário.
        fun row(key: String) = factors(key).second.let { listOf(it["LATS"], it["RHOMBOIDS"], it["TRAPS_MID_LOWER"]) }
        listOf("remada_sentada_na_maquina_com_pegada_aberta", "remada_baixa_com_pegada_aberta_na_polia", "remada_cavalinho_com_apoio_de_peito").forEach { assertEquals(it, listOf(50, 100, 100), row(it)) }
        listOf("remada_curvada", "remada_sentada_na_maquina").forEach { assertEquals(it, listOf(100, 100, 50), row(it)) }
        listOf("remada_baixa", "remada_unilateral", "remada_sentada_na_maquina_com_pegada_neutra").forEach { assertEquals(it, listOf(100, 50, 50), row(it)) }
        of("remada").filter { com.loggym.domain.model.VariationTrait.WIDE in it.traits }.forEach { assertEquals(it.name, 50, it.muscles.factors[MuscleGroup.LATS]) }
        // Nenhum estudo separa as cabeças do bíceps por tipo de rosca: o catálogo marca o músculo inteiro.
        assertTrue(offered.none { MuscleGroup.BICEPS_LONG in it.muscles.factors || MuscleGroup.BICEPS_SHORT in it.muscles.factors })
        // Rosca neutra: braquial. Pronada: braquiorradial.
        assertEquals(setOf(MuscleGroup.BICEPS, MuscleGroup.BRACHIALIS, MuscleGroup.BRACHIORADIALIS), of("rosca_de_biceps").map { it.primaryGroup }.toSet())
        of("rosca_de_biceps").forEach { assertEquals(it.name, if ("inversa" in it.name) MuscleGroup.BRACHIORADIALIS else if ("martelo" in it.name || "neutra" in it.name) MuscleGroup.BRACHIALIS else MuscleGroup.BICEPS, it.primaryGroup) }
        // O mesmo movimento com ou sem carga trabalha os mesmos músculos.
        listOf("paralelas" to "mergulho_nas_paralelas_com_carga", "prancha" to "prancha_com_anilha").forEach { (free, loaded) -> assertEquals(free, factors(free), factors(loaded)) }
        // Só 1 e 0,5: não há estudo que sustente valores mais finos.
        assertEquals(setOf(100, 50), offered.flatMap { it.muscles.factors.values }.toSet())
        // A revisão muda só a participação, e só do que é oferecido.
        val changed = NativeExercises.all.filter { it.asOf(11).muscles != it.asOf(9).muscles }
        val corrected = NativeExercises.all.filter { it.asOf(11).muscles != it.asOf(10).muscles }
        assertEquals(72, corrected.size); assertTrue(corrected.none { it.isRetired })
        assertEquals(163, changed.size); assertTrue(changed.none { it.isRetired })
        NativeExercises.all.map { it.asOf(11) }.forEach { native -> val old = native.asOf(9)
            assertEquals(native, old.copy(traits = native.traits, muscleGroups = native.muscleGroups, fullGroups = native.fullGroups)) }
    }

    /** UX-FB-56 e UX-FB-60: a v12 muda participação, equipamento e características, e nunca o que identifica ou registra um exercício. */
    @Test
    fun `v12 so muda o que a revisao estrutural pediu`() {
        val old = NativeExercises.all.filter { it.catalogVersion < 12 }
        assertEquals(666, old.size)
        old.forEach { native -> val before = native.asOf(11)
            assertEquals(native.key, listOf(native.key, native.name, native.catalog.parentKey, native.catalog.type.key, native.trackingType, native.isUnilateral, native.isAlternating),
                listOf(before.key, before.name, before.catalog.parentKey, before.catalog.type.key, before.trackingType, before.isUnilateral, before.isAlternating)) }
        assertEquals(setOf(Equipment.TRAP_BAR, Equipment.SAFETY_BAR, Equipment.LANDMINE, Equipment.SUSPENSION), old.filter { it.equipment != it.asOf(11).equipment }.map { it.equipment }.toSet())
        // Voltaram a ser oferecidos; nenhum deixou de ser.
        assertEquals(setOf("afundo_lateral", "afundo_lateral_com_halter", "rotacao_externa_de_ombro_deitado_com_halter", "abducao_de_quadril_sentada_com_miniband", "dead_bug",
            "panturrilha_no_hack", "rotacao_externa_de_ombro_com_elastico", "rotacao_interna_de_ombro_com_elastico"), old.filter { it.isRetired != it.asOf(11).isRetired }.onEach { assertFalse(it.key, it.isRetired) }.map { it.key }.toSet())
        // Nenhum nativo marca um grupo que o app já dividiu em outros mais precisos.
        assertTrue(NativeExercises.all.none { native -> native.muscles.groups.any { it in MuscleGroup.legacy } })
        assertEquals(setOf("punho_e_antebraco", "pegada"), NativeExercises.available.filter { MuscleGroup.FOREARM_EXTENSORS in it.muscleGroups }.map { it.catalog.parentKey }.toSet())
        assertEquals(listOf(MuscleGroup.GLUTES, MuscleGroup.TIBIALIS, MuscleGroup.BICEPS, MuscleGroup.HIP_FLEXORS, MuscleGroup.TRAPS),
            listOf("abducao_de_quadril", "dorsiflexao_de_tornozelo", "rosca_de_biceps", "flexao_de_quadril", "escapulas").map { NativeExercises.basesByKey.getValue(it).mainGroup })
    }

    /** UX-FB-59: triângulo e barra reta vinham do exercício bilateral. O app não diz qual é o pegador: a pessoa informa. */
    @Test
    fun `exercicios de um braco nao trazem pegador de duas maos`() {
        val changed = NativeExercises.all.filter { it.traits != it.asOf(11).traits }
        assertEquals(mapOf("remada_baixa_unilateral_na_polia" to "handle=triangle", "triceps_unilateral_na_polia" to "handle=straight_bar"),
            changed.filter { it.traits.isEmpty }.associate { it.key to it.asOf(11).traits.encode() })
        // UX-FB-60: nestas duas, a descrição já dizia o caminho do cotovelo.
        assertEquals(mapOf("remada_sentada_na_maquina_com_pegada_neutra" to "elbow=tucked,grip=neutral", "remada_sentada_na_maquina_com_pegada_aberta" to "elbow=flared,width=wide"),
            changed.filterNot { it.traits.isEmpty }.associate { it.key to it.traits.encode() })
        assertTrue(NativeExercises.available.filter { it.isUnilateral }.none { native -> native.traits.all.any { it.isTwoHanded || it == VariationTrait.STRAIGHT_BAR } })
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

    /** UX-FB-42: os abdominais são tipos de um pai só, e cardio não é oferecido, mas continua válido para quem já usa. */
    @Test
    fun `abdominais ficam em um pai e cardio sai da escolha`() {
        val abs = MuscleGroup.ABS
        assertEquals(setOf("abdominal"), NativeExercises.available.filter { (it.primaryGroup.parent ?: it.primaryGroup) == abs }.map { it.catalog.parentKey }.toSet())
        val offered = NativeExercises.basesByKey.getValue("abdominal")
        assertEquals(21, offered.types.size)
        listOf("esteira", "bicicleta", "eliptico", "escada_ergometrica", "remo_ergometrico", "pular_corda", "prancha", "dead_bug").forEach { key ->
            val base = NativeExercises.basesByKey.getValue(key)
            assertTrue(key, base.isRetired && base.common.isEmpty() && base.types.isEmpty())
        }
        assertEquals("Lateral", NativeExercises.typeName("prancha", "lateral")); assertEquals("Prancha lateral", NativeExercises.typeName("abdominal", "prancha_lateral"))
        // Cada tipo antigo tem um só destino, válido no pai novo.
        NativeExercises.all.filter { it.beforeRegroup != null }.groupBy { it.beforeRegroup }.values.forEach { moved ->
            assertEquals(moved.first().key, 1, moved.map { it.catalog.type.key }.toSet().size)
        }
    }

    /** UX-FB-42: os principais exercícios de musculação, pelo nome que se usa na academia, levam à variação certa. */
    @Test
    fun `principais exercicios de musculacao sao encontrados pela busca`() {
        val missing = mainExercises.lines().filter { it.isNotBlank() }.map { it.trim().split(" = ") }.filter { (query, key) ->
            val expected = NativeExercises.byKey.getValue(key)
            val found = com.loggym.domain.logic.ExerciseSearch.bases(NativeExercises.bases, emptyList(), query).firstOrNull()
            expected.isRetired || found?.base?.key != expected.catalog.parentKey || (found.variation != null && found.variation != expected.combination)
        }
        assertEquals(emptyList<List<String>>(), missing)
    }

    private val mainExercises = """
        supino reto = supino_reto
        supino inclinado com halteres = supino_inclinado_halteres
        supino declinado = supino_declinado
        supino na máquina = supino_vertical_na_maquina
        supino articulado = supino_convergente_na_maquina
        supino fechado = supino_reto_com_barra_e_pegada_fechada
        voador = crucifixo_maquina
        peck deck = crucifixo_maquina
        crossover = crossover
        crucifixo inclinado na polia = crucifixo_inclinado_na_polia
        flexão de braços = flexao_bracos
        paralelas = paralelas
        tríceps banco = mergulho_banco
        pullover na polia = pulldown_bracos_estendidos
        puxada frontal = puxada_frontal
        puxada atrás = puxada_atras
        puxada supinada = puxada_frontal_supinada
        puxada triângulo = puxada_frontal_com_triangulo
        barra fixa = barra_fixa
        remada curvada = remada_curvada
        remada baixa = remada_baixa
        remada serrote = remada_unilateral
        remada cavalinho = remada_cavalinho
        remada articulada = remada_sentada_na_maquina
        encolhimento = encolhimento_halteres
        hiperextensão lombar = hiperextensao_lombar
        desenvolvimento militar = desenvolvimento_militar
        desenvolvimento arnold = desenvolvimento_arnold
        desenvolvimento na máquina = desenvolvimento_na_maquina
        elevação lateral = elevacao_lateral
        elevação frontal = elevacao_frontal
        voador inverso = crucifixo_inverso_na_maquina
        face pull = face_pull
        remada alta = remada_alta
        manguito = rotacao_externa_de_ombro_na_polia
        rosca direta = rosca_direta
        rosca alternada = rosca_alternada
        rosca martelo = rosca_martelo
        rosca scott = rosca_scott_com_barra_w
        rosca concentrada = rosca_concentrada
        rosca inversa = rosca_inversa_com_barra
        rosca 45 = rosca_inclinada_com_halteres
        tríceps corda = triceps_corda
        tríceps testa = triceps_testa
        tríceps francês = triceps_frances
        tríceps coice = triceps_coice_unilateral_com_halter
        rosca de punho = rosca_de_punho_unilateral_com_halter
        agachamento livre = agachamento_livre
        agachamento smith = agachamento_no_smith
        hack = hack
        agachamento sumô = agachamento_sumo_com_barra
        agachamento goblet = agachamento_goblet_com_halter
        búlgaro = agachamento_bulgaro_com_halteres
        avanço = afundo_halteres
        passada = passada_caminhando
        leg press 45 = leg_press
        leg press horizontal = leg_press_horizontal
        cadeira extensora = cadeira_extensora
        mesa flexora = mesa_flexora
        cadeira flexora = cadeira_flexora
        flexora em pé = flexora_em_pe_unilateral
        levantamento terra = levantamento_terra
        stiff = stiff
        terra romeno = terra_romeno
        terra sumô = levantamento_terra_sumo
        good morning = good_morning_com_barra
        hip thrust = elevacao_pelvica
        glúteo na polia = gluteo_coice_unilateral_na_polia
        cadeira abdutora = cadeira_abdutora
        cadeira adutora = cadeira_adutora
        step up = subida_no_banco_com_peso_corporal
        panturrilha em pé = panturrilha_em_pe
        panturrilha sentado = panturrilha_sentado
        panturrilha no leg press = panturrilha_leg_press
        abdominal supra = abdominal_crunch
        abdominal infra = abdominal_reverso
        abdominal oblíquo = abdominal_obliquo_no_solo
        abdominal na polia = abdominal_polia
        abdominal na máquina = abdominal_na_maquina
        abdominal remador = abdominal_remador
        elevação de pernas = elevacao_pernas
        prancha = prancha
        prancha lateral = prancha_lateral
        abdominal com roda = abdominal_com_roda
        pallof = pallof_press_na_polia
        rotação de tronco = rotacao_de_tronco_na_maquina
    """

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
        NativeExercises.available.filter { it.published != null }.map { it.asOf(9) }.forEach { native ->
            val old = native.asOf(4)
            assertEquals(native.name, old.muscles.factors, publishedTotals(native))
            assertEquals(native.name, old.primaryGroup, publishedRoot(native.primaryGroup))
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
        "desenvolvimento_na_polia", "rosca_biceps_na_polia_alta", "crucifixo_inclinado_na_polia", "elevacao_em_y_na_polia")

    @Test
    fun `duas polias so nos exercicios com um cabo em cada mao, que continuam bilaterais - RF-220`() {
        val paired = NativeExercises.all.filter { it.equipment == Equipment.CABLES }
        assertEquals(pairedCables, paired.map { it.key }.toSet())
        assertTrue(paired.none { it.isUnilateral || it.isAlternating })
        assertEquals(80, NativeExercises.all.count { it.equipment == Equipment.CABLE })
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

    /** UX-FB-68: o Full Body tinha só 1,5 série de posterior de coxa, PPL e Bro Split não tinham abdômen, e o Upper / Lower, ombro posterior. */
    @Test
    fun `nenhum plano pronto esquece posterior de coxa, abdomen ou ombro posterior`() {
        fun direct(plan: String, group: MuscleGroup) = PlanTemplates.byKey(plan)!!.workouts.flatMap { it.exercises }.sumOf { item ->
            if (NativeExercises.byKey.getValue(item.nativeKey).muscles.factors.any { (it.key as MuscleGroup).let { one -> one.parent ?: one } == group && it.value == 100 }) item.target.targetSets else 0 }
        fun rearDelts(plan: String) = PlanTemplates.byKey(plan)!!.workouts.flatMap { it.exercises }.sumOf { item ->
            if (NativeExercises.byKey.getValue(item.nativeKey).muscles.factors[MuscleGroup.REAR_DELTS] == 100) item.target.targetSets else 0 }
        assertEquals(mapOf("full_body" to 6, "bro_split" to 3, "ppl" to 6, "upper_lower" to 3), PlanTemplates.all.associate { it.key to direct(it.key, MuscleGroup.HAMSTRINGS) })
        PlanTemplates.all.forEach { assertEquals(it.key, 3, direct(it.key, MuscleGroup.ABS)) }
        listOf("bro_split", "ppl", "upper_lower").forEach { assertEquals(it, 3, rearDelts(it)) }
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
