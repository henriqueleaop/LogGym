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
    fun `na busca, familias e variacoes seguem a relevancia - UX-FB-33`() {
        val natives = com.loggym.data.seed.NativeExercises.available.mapIndexed { i, native ->
            exercise(i + 1L, native.name, native.primaryGroup).copy(catalog = native.catalog)
        }
        val found = filterExercises(natives, "remada alta", null)
        val tree = com.loggym.ui.components.exerciseTree(found, searching = true)
        assertEquals(listOf("Remada alta na máquina", "Remada alta na polia", "Remada alta com barra", "Remada alta com halteres",
            "Remada alta unilateral na máquina").toSet(), found.take(5).map { it.name }.toSet())
        assertEquals(found.first().name, tree.families.first().variants.first().name)
        assertEquals("Remada", com.loggym.ui.components.exerciseTree(filterExercises(natives, "high row", null), searching = true).families.first().name)
        // Sem busca, a mesma lista volta à ordem alfabética das famílias.
        val names = com.loggym.ui.components.exerciseTree(found).families.map { it.name }
        assertEquals(names.sortedWith(java.text.Collator.getInstance(java.util.Locale.forLanguageTag("pt-BR"))), names)
    }

    @Test
    fun `arvore agrupa por pai em ordem alfabetica e separa personalizados - S18`() {
        val catalog = com.loggym.data.seed.NativeExercises.available.mapIndexed { i, native ->
            exercise(i + 1L, native.name, native.primaryGroup).copy(catalog = native.catalog)
        }
        val mine = exercise(5_000, "Meu supino", MuscleGroup.CHEST).copy(isCustom = true)
        val tree = com.loggym.ui.components.exerciseTree(catalog.shuffled(java.util.Random(7)) + mine)
        assertEquals(listOf(mine), tree.custom)
        assertEquals(65, tree.families.size)
        assertEquals(421, tree.families.sumOf { it.variants.size })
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
