package com.loggym.domain.model

import org.junit.Assert.*
import org.junit.Test

/** UX-FB-34: a maior participação do grupo e dos subgrupos, nunca a soma. */
class MuscleHierarchyTest {
    private val native = MuscleHierarchy.NATIVE
    private fun muscles(vararg factors: Pair<MuscleGroupId, Int>) = MuscleParticipations(mapOf(*factors), factors.first().first)

    @Test fun `grupo recebe a maior participacao dos subgrupos`() {
        val row = muscles(MuscleGroup.LATS to 100, MuscleGroup.UPPER_BACK to 50, MuscleGroup.BICEPS to 40)
        assertEquals(listOf(100, 100, 50, null, 40, null), listOf(MuscleGroup.BACK, MuscleGroup.LATS, MuscleGroup.UPPER_BACK, MuscleGroup.LOWER_BACK,
            MuscleGroup.BICEPS, MuscleGroup.TRAPS).map { native.contribution(row, it) })
        assertEquals(setOf(MuscleGroup.BACK, MuscleGroup.LATS, MuscleGroup.UPPER_BACK, MuscleGroup.BICEPS), native.contributing(row))
    }

    @Test fun `quem marca so o grupo nao entra em subgrupo, e fator zero nao contribui`() {
        assertNull(native.contribution(muscles(MuscleGroup.BACK to 100), MuscleGroup.LATS))
        val zero = muscles(MuscleGroup.LATS to 0, MuscleGroup.BICEPS to 50)
        assertNull(native.contribution(zero, MuscleGroup.BACK))
        assertEquals(setOf<MuscleGroupId>(MuscleGroup.BICEPS), native.contributing(zero))
    }

    @Test fun `subgrupo personalizado conta no grupo nativo e no personalizado`() {
        val core = CustomMuscleGroupId.new(); val obliques = CustomMuscleGroupId.new(); val deep = CustomMuscleGroupId.new()
        val hierarchy = MuscleHierarchy(listOf(CustomMuscleGroup(core, "Core"), CustomMuscleGroup(deep, "Profundos", parent = core),
            CustomMuscleGroup(obliques, "Oblíquos", isArchived = true, parent = MuscleGroup.ABS)))
        assertEquals(80, hierarchy.contribution(muscles(obliques to 80, MuscleGroup.ABS to 30), MuscleGroup.ABS))
        assertEquals(60, hierarchy.contribution(muscles(deep to 60), core))
        assertEquals(core, hierarchy.rootOf(deep)); assertEquals(core, hierarchy.rootOf(core))
    }

    @Test fun `ha so dois niveis e os 14 grupos originais mantem chaves e ordem`() {
        assertTrue(MuscleGroup.entries.all { it.parent?.parent == null })
        assertEquals(listOf("chest", "back", "traps", "shoulders", "biceps", "triceps", "forearms", "abs", "quads", "hamstrings", "glutes",
            "calves", "adductors", "abductors"), MuscleGroup.roots.map { it.key })
        assertEquals(mapOf("chest" to listOf("chest_upper", "chest_mid_lower"), "back" to listOf("lats", "upper_back", "lower_back"),
            "shoulders" to listOf("front_delts", "side_delts", "rear_delts")),
            MuscleGroup.entries.filter { it.parent != null }.groupBy({ it.parent!!.key }, { it.key }))
    }
}
