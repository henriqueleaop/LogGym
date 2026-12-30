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

    /** UX-FB-56: direta é a série em que o músculo é o principal ou participa por inteiro, tanto quanto ele. */
    fun isDirect(muscles: MuscleParticipations, group: MuscleGroupId): Boolean {
        val factor = contribution(muscles, group) ?: return false
        return factor == MuscleParticipations.FULL || muscles.primary.let { it == group || (it != null && parentOf(it) == group) }
    }

    /** Grupos em que o exercício conta, com os principais dos subgrupos marcados. */
    fun contributing(muscles: MuscleParticipations): Set<MuscleGroupId> =
        muscles.groups.filter { muscles.contribution(it) != null }.flatMapTo(LinkedHashSet()) { listOf(rootOf(it), it) }

    /**
     * Navegação da biblioteca: um grupo reúne os exercícios da família dele e quem o tem, ou a uma parte dele, como principal. A rosca
     * martelo está em Bíceps com as outras roscas e também em Braquial; o levantamento terra, em Posteriores de coxa e em Glúteos. Um
     * subgrupo, só quem o tem como principal.
     */
    fun matches(exercise: Exercise, group: MuscleGroupId): Boolean = exercise.mainGroup == group || exercise.mainGroup?.let(::rootOf) == group || exercise.browseGroup?.let(::rootOf) == group

    /**
     * Classificação depois de excluir os grupos de [removed], cada um com o principal que herda o lugar dele (nulo = nenhum).
     * O que continua existindo conta exatamente o mesmo: o principal só assume o fator quando nenhuma outra parte dele já
     * alcança esse valor, e por isso pode ficar marcado junto com subgrupos. Os fatores não somam 1, então não há sobra a
     * repartir: sem herdeiro, a participação sai e as dos outros grupos não mudam.
     */
    fun without(muscles: MuscleParticipations, removed: Map<out MuscleGroupId, MuscleGroupId?>): MuscleParticipations {
        val factors = LinkedHashMap(muscles.factors - removed.keys)
        fun family(root: MuscleGroupId) = factors.filterKeys { it == root || parentOf(it) == root }
        fun heirOf(group: MuscleGroupId) = removed[group]?.takeUnless { it in removed }
        muscles.factors.filterKeys { it in removed }.forEach { (group, factor) ->
            val heir = heirOf(group) ?: return@forEach
            val reached = family(heir).values.maxOrNull()
            if (reached == null || factor > reached) factors[heir] = factor
        }
        // Sem o principal, assume a maior participação do mesmo grupo; sem ele, a maior que restou.
        val primary = muscles.primary?.takeIf { it in factors } ?: muscles.primary?.let { old ->
            (heirOf(old)?.let(::family) ?: factors).entries
                .minWithOrNull(compareByDescending<Map.Entry<MuscleGroupId, Int>> { it.value }.thenBy(MuscleGroupId.order) { it.key })?.key
        }
        return MuscleParticipations(factors, primary)
    }

    companion object {
        /** Só os grupos nativos. */
        val NATIVE = MuscleHierarchy()
    }
}
