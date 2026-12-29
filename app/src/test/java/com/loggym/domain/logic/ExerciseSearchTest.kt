package com.loggym.domain.logic

import com.loggym.data.seed.NativeExercise
import com.loggym.data.seed.NativeExercises
import com.loggym.domain.model.Equipment
import com.loggym.domain.model.Exercise
import com.loggym.domain.model.ExerciseBase
import com.loggym.domain.model.VariationType
import com.loggym.domain.model.MuscleParticipations
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** UX-FB-33: a busca sobre o catálogo real. */
class ExerciseSearchTest {
    private val library = NativeExercises.available.mapIndexed { i, native -> native.toExercise(i + 1L) }.shuffled(java.util.Random(3))

    private fun NativeExercise.toExercise(id: Long) = Exercise(id, name, muscles, description, null, false, trackingType,
        isUnilateral, equipment, isAlternating, catalog = catalog)

    private fun find(query: String) = ExerciseSearch.search(library, query).map { it.name }

    @Test fun `traducao literal nao encontra nada`() {
        listOf("inseto", "inseto morto", "besouro", "bom dia", "exercicio concha", "pássaro", "repeticoes", "bilateral")
            .forEach { assertEquals(it, emptyList<String>(), find(it)) }
    }

    @Test fun `grafias do mesmo nome trazem primeiro o exato e depois as variacoes`() {
        listOf("mesa flexora", "Mesa Flexora", "mesaflexora", "Mesa-Flexora", "MESAFLEXORA").forEach {
            assertEquals(it, listOf("Mesa flexora", "Mesa flexora unilateral"), find(it))
        }
        listOf("crossover", "cross over", "Cross-over").forEach { assertEquals(it, "Crossover na polia", find(it).first()) }
        listOf("face pull", "facepull").forEach { assertEquals(it, setOf("Face pull na polia"), find(it).toSet()) }
    }

    @Test fun `nomes usados na academia em portugues e ingles encontram o exercicio certo primeiro`() {
        mapOf(
            "bench press" to "Supino reto com barra", "lat pulldown" to "Puxada frontal", "RDL" to "Levantamento terra romeno com barra",
            "hip thrust" to "Elevação pélvica", "leg extension" to "Cadeira extensora", "pec deck" to "Crucifixo na máquina",
            "voador" to "Crucifixo na máquina", "voador inverso" to "Crucifixo inverso na máquina", "serrote" to "Remada unilateral com halter",
            "puxada alta neutra" to "Puxada frontal com pegada neutra média", "skull crusher" to "Tríceps testa com barra",
            "deadlift" to "Levantamento terra com barra", "leg press 45" to "Leg press 45°",
            "panturrilha em pé" to "Panturrilha em pé na máquina", "barbell row" to "Remada curvada com barra",
        ).forEach { (query, name) -> assertEquals(query, name, find(query).firstOrNull()) }
    }

    /** Nomes que usuários cadastraram à mão por não achar o nativo. */
    @Test fun `nomes cadastrados a mao encontram o equivalente nativo`() {
        mapOf(
            "Panturrilha unilateral no leg horizontal" to "Panturrilha unilateral no leg press horizontal",
            "Panturrilha Leg Horizontal Unilateral" to "Panturrilha unilateral no leg press horizontal",
            "Puxada Alta Pronada" to "Puxada frontal", "Puxada Alta Neutra" to "Puxada frontal com pegada neutra média",
            "Remada Aberta Pronada" to "Remada baixa com pegada aberta na polia", "Iso High Row" to "Remada alta na máquina",
            "Rosca Direta Polia" to "Rosca direta na polia baixa", "Cross Polia Alta" to "Crossover na polia",
            "Rosca Martelo no Scott Unilateral" to "Rosca martelo Scott unilateral com halter",
            "Remada Aberta Barra T com Peito Apoiado" to "Remada cavalinho com apoio de peito",
            "RDL" to "Levantamento terra romeno com barra", "Búlgaro" to "Agachamento búlgaro com peso corporal",
        ).forEach { (query, name) -> assertEquals(query, name, find(query).firstOrNull()) }
    }

    @Test fun `ordem vai do exato ao nome, ao apelido e as caracteristicas`() {
        val supino = find("supino")
        assertEquals(listOf("Supino reto com barra", "Supino reto com halteres"), supino.take(2))
        assertTrue(supino.all { it.startsWith("Supino") })
        // Nome completo primeiro, mesmo havendo nomes mais curtos com os mesmos termos.
        assertTrue(find("rosca scott").first().startsWith("Rosca Scott com "))
        // "Remada" também é o começo de outra família: a busca não a esconde, mas quem tem o termo só na família vem depois.
        val row = find("puxada unilateral")
        assertEquals("Puxada unilateral na polia", row.first())
        assertTrue("Puxada vertical unilateral na máquina" in row)
        assertTrue(row.none { "unilateral" !in it })
    }

    @Test fun `todos os termos precisam bater, em qualquer ordem, sem depender de genero, plural e ligacao`() {
        listOf("supino halteres", "halteres supino", "supino halter", "supino com halteres", "supino dumbbell").forEach { query ->
            val found = find(query)
            assertTrue(query, found.contains("Supino reto com halteres") && found.all { it.startsWith("Supino") })
        }
        assertTrue("Rosca inclinada com halteres" in find("rosca inclinado"))
        assertEquals(emptyList<String>(), find("supino inexistente"))
    }

    @Test fun `compara o comeco das palavras e nunca o meio`() {
        assertTrue(find("aixa").isEmpty()) // baixa, caixa
        assertTrue(find("ceps").isEmpty()) // bíceps, tríceps
        assertTrue("Tríceps corda na polia" in find("tri cor"))
    }

    @Test fun `erro de digitacao so vale quando nada foi encontrado`() {
        assertTrue(find("supnio").first().startsWith("Supino"))
        assertTrue(find("agachamneto livre").first() == "Agachamento livre")
        assertTrue(find("crucifxo").first().startsWith("Crucifixo"))
        // Com resultado exato, nada parecido entra junto.
        assertTrue(find("crucifixo").all { "Crucifixo" in it || "Crossover" in it })
        val similar = Exercise(9_001, "Remata livre", MuscleParticipations.NONE, null, null, true)
        assertFalse(similar in ExerciseSearch.search(library + similar, "remada"))
        assertEquals(listOf(similar), ExerciseSearch.search(listOf(similar), "remada"))
        assertEquals(emptyList<String>(), find("xyz"))
        assertTrue(ExerciseSearch.oneTypo("remda", "remada"))
        assertFalse(ExerciseSearch.oneTypo("remada", "puxada"))
        assertFalse(ExerciseSearch.oneTypo("supino", "supinado"))
    }

    @Test fun `personalizados seguem a mesma regra pelo nome e pelas caracteristicas`() {
        val mine = Exercise(9_000, "Remada da vó", MuscleParticipations.NONE, null, null, true, isUnilateral = true, equipment = Equipment.CABLE)
        fun has(query: String) = ExerciseSearch.search(library + mine, query).any { it.id == mine.id }
        assertTrue(listOf("remada da vó", "vo", "remada polia", "remada cable unilateral").all(::has))
        assertFalse(listOf("remada máquina", "mada", "remada halter").any(::has))
        assertEquals(mine.id, ExerciseSearch.search(library + mine, "Remada da vó").first().id)
    }

    /** UX-FB-58: vale também para quem deu outro nome à variação. */
    @Test
    fun `posicao e abertura dos pes sao encontradas juntas`() {
        val press = NativeExercises.byKey.getValue("leg_press").toExercise(900)
        fun mine(id: Long, vararg traits: com.loggym.domain.model.VariationTrait) =
            press.copy(id = id, name = "Leg press $id", isCustom = true, catalog = null, traits = com.loggym.domain.model.VariationTraits.of(*traits))
        val all = listOf(mine(1, com.loggym.domain.model.VariationTrait.FEET_LOW), mine(2, com.loggym.domain.model.VariationTrait.FEET_LOW, com.loggym.domain.model.VariationTrait.FEET_APART),
            mine(3, com.loggym.domain.model.VariationTrait.FEET_LOW, com.loggym.domain.model.VariationTrait.FEET_CLOSE))
        assertEquals(listOf(2L), ExerciseSearch.search(all, "leg press baixo afastado").map { it.id })
        assertEquals(listOf(3L), ExerciseSearch.search(all, "leg press baixo junto").map { it.id })
    }

    /** UX-FB-59: a manopla e o triângulo são pegadores diferentes. */
    @Test
    fun `manopla, cotovelo e apoio sao encontrados`() {
        fun mine(id: Long, vararg traits: com.loggym.domain.model.VariationTrait) = Exercise(id, "Remada $id", MuscleParticipations.NONE, null, null, true, isUnilateral = true,
            equipment = Equipment.CABLE, traits = com.loggym.domain.model.VariationTraits.of(*traits))
        val all = listOf(mine(1, com.loggym.domain.model.VariationTrait.SINGLE_HANDLE, com.loggym.domain.model.VariationTrait.ELBOW_TUCKED), mine(2, com.loggym.domain.model.VariationTrait.TRIANGLE, com.loggym.domain.model.VariationTrait.ELBOW_FLARED),
            mine(3, com.loggym.domain.model.VariationTrait.SWIVEL_HANDLE, com.loggym.domain.model.VariationTrait.CHEST_SUPPORTED), mine(4, com.loggym.domain.model.VariationTrait.UNSUPPORTED))
        fun ids(query: String) = ExerciseSearch.search(all, "remada $query").map { it.id }
        listOf("manopla", "estribo", "D handle", "d-handle").forEach { assertEquals(it, listOf(1L, 3L, 4L), ids(it)) }
        assertEquals(listOf(listOf(2L), listOf(1L), listOf(2L), listOf(3L)), listOf("triângulo", "rente", "aberta", "apoiada").map(::ids))
        // Na biblioteca, a de um braço na polia aparece; a de triângulo, não.
        find("remada estribo").let { found -> assertTrue("Remada baixa unilateral na polia" in found); assertFalse(NativeExercises.byKey.getValue("remada_baixa").name in found) }
        assertFalse("Não polui quem digita puxada", "Remada baixa unilateral na polia" in find("puxad"))
    }

    private fun bases(query: String, own: List<Exercise> = emptyList(), extra: List<ExerciseBase> = emptyList()) =
        ExerciseSearch.bases(NativeExercises.bases + extra, own, query)

    /** UX-FB-30: a lista mostra pais; o texto que diz mais que o nome já aponta a variação. */
    @Test fun `busca por pai traz um resultado por pai e aponta a variacao descrita`() {
        assertEquals("rosca_de_biceps" to null, bases("rosca").first().let { it.base.key to it.variation })
        mapOf("rosca martelo" to ("rosca_de_biceps" to "martelo"), "mesa flexora" to ("flexao_de_joelhos" to "mesa_deitada"),
            "supino inclinado" to ("supino" to "inclinado"), "voador" to ("crucifixo" to "reto"), "stiff" to ("levantamento_terra" to "stiff"),
            "agachamento hack" to ("agachamento" to "hack")).forEach { (query, expected) ->
            assertEquals(query, expected, bases(query).first().let { it.base.key to it.variation?.typeId })
        }
        assertEquals(Equipment.CABLE, bases("rosca direta polia").first().variation?.equipment)
        for (query in listOf("rosca", "remada", "halter", "")) bases(query).map { it.base.key }.let { assertEquals(query, it.distinct(), it) }
        assertEquals(38, bases("").size)
    }

    @Test fun `pais do usuario entram na busca e os retirados so para quem tem variacao deles`() {
        val mine = ExerciseBase("base:x", "Remada da vó", null, isCustom = true)
        val variation = Exercise(1, "Remada da vó no quintal", MuscleParticipations.NONE, null, null, true, baseKey = mine.key,
            type = VariationType(null, "Quintal"))
        assertEquals(mine.key, bases("remada da vó", extra = listOf(mine)).first().base.key)
        assertEquals("nome:quintal", bases("quintal", listOf(variation), listOf(mine)).single().variation?.typeId)
        assertEquals(emptyList<Any>(), bases("burpee"))
        val burpee = NativeExercises.all.first { it.catalog.parentKey == "burpee" }
        assertEquals("burpee", bases("burpee", listOf(burpee.toExercise(2).copy(baseKey = "burpee"))).single().base.key)
    }

    /** UX-FB-60: nome que serve para dois exercícios mostra os dois; apelido e sigla chegam ao mesmo lugar, com ou sem acento. */
    @Test fun `nome ambiguo mostra as opcoes e o pegador tem varios nomes`() {
        assertTrue(bases("remada alta").map { it.base.key }.containsAll(listOf("remada_alta_para_ombros", "remada")))
        assertEquals("alta_costas", bases("remada alta").single { it.base.key == "remada" }.variation?.typeId)
        assertEquals("supino" to "vertical", bases("supino vertical").first().let { it.base.key to it.variation?.typeId })
        for (query in listOf("manopla d", "d handle", "estribo", "pegador crossover", "manopla individual")) {
            assertTrue(query, "Remada baixa unilateral na polia" in find(query)); assertFalse(query, NativeExercises.byKey.getValue("remada_baixa").name in find(query)) }
        assertEquals(find("tríceps francês"), find("triceps frances"))
        for ((query, base) in listOf("tibialis raise" to "dorsiflexao_de_tornozelo", "trap bar" to "levantamento_terra", "stiff" to "levantamento_terra", "face pull" to "face_pull")) assertEquals(query, base, bases(query).first().base.key)
    }

    @Test fun `sem texto devolve a lista como veio`() {
        assertEquals(library, ExerciseSearch.search(library, "   "))
    }

    /** Quem digita o nome ou um apelido completo sempre vê o exercício entre os exatos. */
    @Test fun `todo nome e apelido do catalogo encontra o proprio exercicio primeiro`() {
        val byName = library.associateBy { it.name }
        val lost = library.flatMap { exercise -> (listOf(exercise.name) + exercise.catalog!!.aliases).map { it to exercise.name } }
            .filter { (query, name) ->
                val phrase = ExerciseSearch.wordsOf(query)
                val exact = find(query).takeWhile { found -> (listOf(found) + byName.getValue(found).catalog!!.aliases)
                    .any { ExerciseSearch.Phrase(it).isExactly(phrase) } }
                name !in exact
            }
        assertEquals(emptyList<Pair<String, String>>(), lost)
    }
}
