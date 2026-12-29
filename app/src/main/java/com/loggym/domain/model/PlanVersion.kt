package com.loggym.domain.model

import java.time.Instant

/** UX-FB-40: o plano ativo durante um intervalo. [endedAt] nulo é a versão vigente; [planId] pode não existir mais. */
data class PlanVersion(
    val id: Long,
    val planId: Long,
    val planName: String,
    val startedAt: Instant,
    val endedAt: Instant?,
    val exercises: List<PlanVersionExercise>,
) {
    /** Séries de uma volta por todas as divisões. */
    val totalSets: Int get() = exercises.sumOf { it.targetSets }
}

/** [muscles] é a classificação atual do exercício ou, se ele não existe mais, a última gravada na versão. */
data class PlanVersionExercise(val exerciseId: Long, val name: String, val muscles: MuscleParticipations, val targetSets: Int,
    /** A que valia quando a versão foi gravada. */
    val recordedMuscles: MuscleParticipations = muscles)
