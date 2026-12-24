package com.loggym.domain.model

/**
 * UX-FB-23: grupos trabalhados por um exercício e quanto cada um participa de uma série, em centésimos inteiros
 * (100 = 1,00). A soma pode passar de 100. Fator 0 fica configurado, mas não contribui.
 */
data class MuscleParticipations(val factors: Map<MuscleGroupId, Int>, val primary: MuscleGroupId?) {
    init {
        require(factors.values.all { it in 0..FULL }) { "O fator vai de 0 a 1." }
        require(if (factors.isEmpty()) primary == null else primary in factors) { "O principal precisa ser um dos grupos." }
    }

    val groups: Set<MuscleGroupId> get() = factors.keys

    /** Fator deste exato grupo, sem os subgrupos ([MuscleHierarchy.contribution]), quando ele contribui; nulo se não participa ou se o fator é zero. */
    fun contribution(group: MuscleGroupId): Int? = factors[group]?.takeIf { it > 0 }

    companion object {
        const val FULL = 100
        const val SECONDARY = 50
        val NONE = MuscleParticipations(emptyMap(), null)

        /** Principal gravado, quando pertence aos grupos; senão, o primeiro na ordem fixa (regra anterior à v11). */
        fun resolve(factors: Map<MuscleGroupId, Int>, primary: MuscleGroupId?) =
            MuscleParticipations(factors, primary?.takeIf { it in factors } ?: factors.keys.minWithOrNull(MuscleGroupId.order))

        /** Fatores padrão: principal 1,00 e os demais 0,50. */
        fun defaults(groups: Set<MuscleGroupId>, primary: MuscleGroupId? = null): MuscleParticipations {
            val main = primary?.takeIf { it in groups } ?: groups.minWithOrNull(MuscleGroupId.order)
            return MuscleParticipations(groups.associateWith { if (it == main) FULL else SECONDARY }, main)
        }

        fun of(vararg groups: MuscleGroupId, primary: MuscleGroupId? = null) = defaults(groups.toSet(), primary)
    }
}
