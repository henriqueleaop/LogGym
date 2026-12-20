package com.loggym.domain.model

/**
 * Definição reutilizável de um movimento (seção 19, conceito 1).
 * Não carrega metas de séries/repetições: isso pertence a [WorkoutExercise].
 */
data class Exercise(
    val id: Long,
    val name: String,
    val muscleGroups: Set<MuscleGroup>,
    val description: String?,
    /** RF-133: observação curta do usuário. */
    val userNote: String?,
    /** RF-12: distingue exercícios personalizados dos nativos. */
    val isCustom: Boolean,
    val trackingType: TrackingType = TrackingType.WEIGHT_REPS,
    /** S16: um lado por vez. */
    val isUnilateral: Boolean = false,
    val equipment: Equipment? = null,
    /** Um lado de cada vez, alternando a cada repetição; valores únicos por série. */
    val isAlternating: Boolean = false,
    /** Grupo escolhido como principal; use [mainGroup] para agrupar. */
    val primaryGroup: MuscleGroup? = null,
    /** Pré-preenchimento neste exercício: nulo segue a preferência geral. */
    val prefillOverride: Boolean? = null,
) {
    val mainGroup: MuscleGroup? get() = primaryGroup?.takeIf { it in muscleGroups } ?: muscleGroups.minByOrNull { it.ordinal }

    /** Repetições prescritas para cada lado. */
    val isPerSide: Boolean get() = isUnilateral || isAlternating
}
