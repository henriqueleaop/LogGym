package com.loggym.ui.exercises

import com.loggym.domain.model.Exercise
import com.loggym.domain.model.MuscleGroup
import org.junit.Assert.assertEquals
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
    fun `filtro por grupo inclui exercicios com qualquer grupo correspondente - P2`() {
        assertEquals(listOf(supino, triceps), filterExercises(all, query = "", group = MuscleGroup.TRICEPS))
    }

    @Test
    fun `busca e grupo combinados`() {
        assertEquals(listOf(triceps), filterExercises(all, query = "polia", group = MuscleGroup.TRICEPS))
        assertEquals(emptyList<Exercise>(), filterExercises(all, query = "stiff", group = MuscleGroup.CHEST))
    }

    @Test
    fun `secoes usam o grupo principal na ordem dada e deixam sem grupo por ultimo - UX-FB-13`() {
        val none = exercise(4, "Livre")
        val chosen = supino.copy(id = 5, primaryGroup = MuscleGroup.TRICEPS)
        val stale = supino.copy(id = 6, primaryGroup = MuscleGroup.ABS)
        val sections = com.loggym.ui.components.exerciseSections(listOf(none) + all + chosen + stale,
            listOf(MuscleGroup.TRICEPS, MuscleGroup.HAMSTRINGS, MuscleGroup.CHEST, MuscleGroup.GLUTES))
        assertEquals(listOf(MuscleGroup.TRICEPS to listOf(triceps, chosen), MuscleGroup.HAMSTRINGS to listOf(stiff),
            MuscleGroup.CHEST to listOf(supino, stale), null to listOf(none)), sections)
    }

    private fun exercise(id: Long, name: String, vararg groups: MuscleGroup) = Exercise(
        id = id,
        name = name,
        muscleGroups = groups.toSet(),
        description = null,
        userNote = null,
        isCustom = false,
    )
}
