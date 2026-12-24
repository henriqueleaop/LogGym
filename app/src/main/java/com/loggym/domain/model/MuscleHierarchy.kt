package com.loggym.domain.model

/**
 * UX-FB-34: grupos principais e seus subgrupos, em dois níveis. É a única regra de contagem por grupo do app: um grupo
 * recebe a **maior** participação entre ele e os seus subgrupos, e não a soma. Uma remada com Dorsais 1 e Parte superior
 * 0,5 vale uma série de Costas. Quem marca só o grupo conta nele e em nenhum subgrupo.
 */
class MuscleHierarchy(custom: List<CustomMuscleGroup> = emptyList()) {
    private val parents = custom.mapNotNull { group -> group.parent?.let { group.id to it } }.toMap()

    fun parentOf(group: MuscleGroupId): MuscleGroupId? = if (group is MuscleGroup) group.parent else parents[group]

    fun rootOf(group: MuscleGroupId): MuscleGroupId = parentOf(group) ?: group

    /** Fator que vale para [group]; nulo se ele não participa ou se o fator é zero. */
    fun contribution(muscles: MuscleParticipations, group: MuscleGroupId): Int? =
        muscles.factors.filterKeys { it == group || parentOf(it) == group }.values.maxOrNull()?.takeIf { it > 0 }

    /** Grupos em que o exercício conta, com os principais dos subgrupos marcados. */
    fun contributing(muscles: MuscleParticipations): Set<MuscleGroupId> =
        muscles.groups.filter { muscles.contribution(it) != null }.flatMapTo(LinkedHashSet()) { listOf(rootOf(it), it) }

    /** Navegação da biblioteca: um grupo reúne os subgrupos; um subgrupo só quem o tem como principal. */
    fun matches(exercise: Exercise, group: MuscleGroupId): Boolean =
        if (parentOf(group) == null) exercise.browseGroup?.let(::rootOf) == group else exercise.mainGroup == group

    companion object {
        /** Só os grupos nativos. */
        val NATIVE = MuscleHierarchy()
    }
}
