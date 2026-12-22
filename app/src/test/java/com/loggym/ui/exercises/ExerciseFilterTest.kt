package com.loggym.ui.exercises

import com.loggym.domain.model.MuscleParticipations
import com.loggym.domain.model.Exercise
import com.loggym.domain.model.MuscleGroup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExerciseFilterTest {

    private val supino = exercise(1, "Supino reto com barra", MuscleGroup.CHEST, MuscleGroup.TRICEPS)
    private val triceps = exercise(2, "Tríceps na polia", MuscleGroup.TRICEPS)
    private val stiff = exercise(3, "Stiff", MuscleGroup.HAMSTRINGS, MuscleGroup.GLUTES)
    private val all = listOf(supino, triceps, stiff)

    @Test
    fun `sem filtros retorna todos`() {
        assertEquals(all, filterExercises(all, query = "  ", group = null))
    }

    @Test
    fun `busca ignora acentos e maiusculas`() {
        assertEquals(listOf(triceps), filterExercises(all, query = "TRICEPS", group = null))
        assertEquals(listOf(supino), filterExercises(all, query = "reto", group = null))
    }

    @Test
    fun `filtro usa so o grupo principal, sem repetir quem trabalha o grupo como coadjuvante - S18`() {
        assertEquals(listOf(triceps), filterExercises(all, query = "", group = MuscleGroup.TRICEPS))
    }

    @Test
    fun `busca e grupo combinados`() {
        assertEquals(listOf(triceps), filterExercises(all, query = "polia", group = MuscleGroup.TRICEPS))
        assertEquals(emptyList<Exercise>(), filterExercises(all, query = "stiff", group = MuscleGroup.CHEST))
    }

    @Test
    fun `busca nativa encontra por pai, apelido e etiqueta, com as palavras em qualquer ordem - S18`() {
        val natives = com.loggym.data.seed.NativeExercises.all.mapIndexed { i, native ->
            exercise(i + 1L, native.name, native.primaryGroup).copy(catalog = native.catalog)
        }
        fun find(query: String) = filterExercises(natives, query, null).map { it.name }
        val bySearch = find("halteres supino")
        assertTrue(bySearch.isNotEmpty() && bySearch.all { "supino" in it.lowercase() })
        val parent = natives.first { it.name != it.catalog!!.parentName }
        assertTrue(parent.name in find(parent.catalog!!.parentName))
        val aliased = natives.first { it.catalog!!.aliases.isNotEmpty() }
        assertTrue(aliased.name in find(aliased.catalog!!.aliases.first().uppercase()))
        assertEquals(emptyList<String>(), find("supino inexistente"))
    }

    @Test
    fun `arvore agrupa por pai em ordem alfabetica e separa personalizados - S18`() {
        val catalog = com.loggym.data.seed.NativeExercises.all.mapIndexed { i, native ->
            exercise(i + 1L, native.name, native.primaryGroup).copy(catalog = native.catalog)
        }
        val mine = exercise(5_000, "Meu supino", MuscleGroup.CHEST).copy(isCustom = true)
        val tree = com.loggym.ui.components.exerciseTree(catalog.shuffled(java.util.Random(7)) + mine)
        assertEquals(listOf(mine), tree.custom)
        assertEquals(71, tree.families.size)
        assertEquals(652, tree.families.sumOf { it.variants.size })
        val collator = java.text.Collator.getInstance(java.util.Locale.forLanguageTag("pt-BR"))
        assertEquals(tree.families.map { it.name }.sortedWith(collator), tree.families.map { it.name })
        tree.families.forEach { family ->
            assertEquals(family.name, setOf(family.name), family.variants.map { it.catalog!!.parentName }.toSet())
            assertEquals(family.name, 1, family.variants.map { it.browseGroup }.toSet().size)
        }
    }

    private fun exercise(id: Long, name: String, vararg groups: MuscleGroup) = Exercise(
        id = id,
        name = name,
        muscles = MuscleParticipations.of(*groups),
        description = null,
        userNote = null,
        isCustom = false,
    )
}
