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
    fun `na busca, as variacoes seguem a relevancia - UX-FB-33`() {
        val natives = com.loggym.data.seed.NativeExercises.available.mapIndexed { i, native ->
            exercise(i + 1L, native.name, native.primaryGroup).copy(catalog = native.catalog)
        }
        assertEquals(setOf("Remada alta na máquina", "Remada alta na polia", "Remada alta com barra", "Remada alta com halteres",
            "Remada alta unilateral na máquina"), filterExercises(natives, "remada alta", null).take(5).map { it.name }.toSet())
        assertEquals("Remada", filterExercises(natives, "high row", null).first().catalog!!.parentName)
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
