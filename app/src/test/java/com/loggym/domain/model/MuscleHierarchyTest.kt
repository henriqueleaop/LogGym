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

    /** Todas as combinações de fatores: excluir o subgrupo não muda a contagem de nada que continua existindo. */
    @Test fun `excluir um subgrupo preserva o total do grupo e das outras partes`() {
        val teres = CustomMuscleGroupId.new()
        val before = MuscleHierarchy(listOf(CustomMuscleGroup(teres, "Redondo", parent = MuscleGroup.BACK))); val after = MuscleHierarchy.NATIVE
        val steps = listOf(null, 0, 30, 50, 80, 100)
        for (own in steps.filterNotNull()) for (root in steps) for (lats in steps) for (upper in steps) for (biceps in listOf(null, 50)) {
            val factors = listOf(teres to own, MuscleGroup.BACK to root, MuscleGroup.LATS to lats, MuscleGroup.UPPER_BACK to upper, MuscleGroup.BICEPS to biceps)
                .mapNotNull { (group, factor) -> factor?.let { group to it } }.toMap<MuscleGroupId, Int>()
            for (primary in factors.keys) {
                val old = MuscleParticipations(factors, primary); val new = after.without(old, mapOf(teres to MuscleGroup.BACK))
                MuscleGroup.entries.forEach { assertEquals("$old $it", before.contribution(old, it), after.contribution(new, it)) }
                assertFalse(teres in new.groups)
                // Só o grupo pai pode mudar de valor, e o principal continua no mesmo grupo.
                assertEquals(factors - teres - MuscleGroup.BACK, new.factors - MuscleGroup.BACK)
                assertEquals(before.rootOf(primary), after.rootOf(new.primary!!))
                if (primary != teres) assertEquals(primary, new.primary)
            }
        }
    }

    @Test fun `excluir um grupo tira so a participacao dele, e quem ficava so nele fica sem grupo`() {
        val core = CustomMuscleGroupId.new(); val deep = CustomMuscleGroupId.new()
        val hierarchy = MuscleHierarchy(listOf(CustomMuscleGroup(core, "Core"), CustomMuscleGroup(deep, "Profundos", parent = core)))
        val removed = mapOf(core to null, deep to core)
        assertEquals(MuscleParticipations.NONE, hierarchy.without(muscles(deep to 100, core to 20), removed))
        // As outras participações não crescem para "completar" a que saiu; a maior vira a principal.
        assertEquals(muscles(MuscleGroup.ABS to 60, MuscleGroup.GLUTES to 30),
            hierarchy.without(muscles(deep to 100, MuscleGroup.GLUTES to 30, MuscleGroup.ABS to 60), removed))
        val untouched = muscles(MuscleGroup.ABS to 60)
        assertEquals(untouched, hierarchy.without(untouched, removed))
    }

    /** UX-FB-56: a martelo aparece com as outras roscas e também em Braquial; um composto não entra nos coadjuvantes. */
    @Test fun `filtro acha pela familia e pelo grupo principal do exercicio`() {
        fun native(key: String) = com.loggym.data.seed.NativeExercises.byKey.getValue(key).let {
            Exercise(1, it.name, it.muscles, null, null, isCustom = false, catalog = it.catalog, baseKey = it.catalog.parentKey, type = it.catalog.type) }
        fun groups(key: String) = MuscleGroup.entries.filter { this.native.matches(native(key), it) }
        assertEquals(listOf(MuscleGroup.BICEPS, MuscleGroup.BRACHIALIS), groups("rosca_martelo"))
        assertEquals(listOf(MuscleGroup.BICEPS), groups("rosca_direta"))
        assertEquals(listOf(MuscleGroup.GLUTES, MuscleGroup.GLUTE_MED_MIN), groups("cadeira_abdutora"))
        assertEquals(listOf(MuscleGroup.QUADS, MuscleGroup.VASTI), groups("agachamento_livre"))
        assertEquals(listOf(MuscleGroup.HAMSTRINGS, MuscleGroup.GLUTES, MuscleGroup.GLUTE_MAX), groups("levantamento_terra").sortedByDescending { it.parent == null })
    }

    @Test fun `ha so dois niveis e as chaves e a ordem publicadas nao mudam`() {
        assertTrue(MuscleGroup.entries.all { it.parent?.parent == null })
        assertEquals(listOf("chest", "back", "traps", "shoulders", "biceps", "triceps", "forearms", "abs", "quads", "hamstrings", "glutes",
            "calves", "adductors", "abductors"), MuscleGroup.original.map { it.key })
        assertEquals(MuscleGroup.original, MuscleGroup.original.sortedBy { it.ordinal })
        // UX-FB-56 e UX-FB-60: braquial, tibial, serrátil e flexores do quadril são grupos; os já divididos só existem onde foram marcados.
        assertEquals(listOf("chest", "back", "traps", "shoulders", "serratus", "biceps", "brachialis", "triceps", "forearms", "abs", "hip_flexors", "quads", "hamstrings", "glutes",
            "calves", "tibialis", "adductors"), MuscleGroup.roots.map { it.key })
        assertEquals(listOf(MuscleGroup.UPPER_BACK, MuscleGroup.ROTATOR_CUFF, MuscleGroup.ABDUCTORS), MuscleGroup.entries - MuscleGroup.offered.toSet())
        assertEquals(MuscleGroup.ABDUCTORS, MuscleGroup.fromKey("abductors"))
        assertEquals(mapOf("chest" to listOf("chest_upper", "chest_mid_lower"), "back" to listOf("lats", "rhomboids", "upper_back", "lower_back"),
            "shoulders" to listOf("front_delts", "side_delts", "rear_delts", "external_rotators", "subscapularis", "rotator_cuff"), "traps" to listOf("traps_upper", "traps_mid_lower"),
            "biceps" to listOf("biceps_long", "biceps_short"), "triceps" to listOf("triceps_long", "triceps_lateral_medial"),
            "forearms" to listOf("forearm_flexors", "forearm_extensors", "brachioradialis", "pronators", "supinator"), "abs" to listOf("rectus_abdominis", "obliques", "deep_core"),
            "quads" to listOf("rectus_femoris", "vasti"), "hamstrings" to listOf("hamstrings_biarticular", "biceps_femoris_short"), "glutes" to listOf("glute_max", "glute_med_min"),
            "calves" to listOf("gastrocnemius", "soleus"), "adductors" to listOf("adductor_magnus", "adductors_other")),
            MuscleGroup.entries.filter { it.parent != null }.groupBy({ it.parent!!.key }, { it.key }))
    }
}
