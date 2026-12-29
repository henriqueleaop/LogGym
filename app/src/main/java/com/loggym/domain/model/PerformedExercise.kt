package com.loggym.domain.model

import java.time.Instant

/**
 * UX-FB-35: um exercício feito em um treino concluído, só com as séries concluídas. É a base de músculos, recordes e
 * aderência, para que as três contas partam dos mesmos dados.
 */
data class PerformedExercise(
    val sessionId: Long,
    val startedAt: Instant,
    /** Treino parcial conta no volume por músculo e no plano; fica fora de recordes e evolução. */
    val isPartial: Boolean,
    /** Referência fraca; nula só em registros cujo exercício não foi identificado. */
    val exerciseId: Long?,
    val name: String,
    /** Classificação atual do exercício ou, se ele não existe mais, a última gravada no treino. */
    val muscles: MuscleParticipations,
    val trackingType: TrackingType,
    /** Meta usada no treino. */
    val targetSets: Int,
    /** Nulo em exercício de tempo. */
    val repMax: Int?,
    /** [PlannedExercise] que originou este exercício, inclusive como substituto. */
    val plannedId: Long?,
    val sets: List<SessionSet>,
    val origin: WorkoutOrigin = WorkoutOrigin(),
    /** UX-FB-60: a classificação que valia no dia do treino. */
    val recordedMuscles: MuscleParticipations = muscles,
    val loadMode: LoadMode? = null,
)

/**
 * Plano e divisão de um treino, como estavam ao iniciá-lo. Os ids são referências fracas: o plano pode não existir mais.
 * [color] acompanha a cor da divisão.
 */
data class WorkoutOrigin(val planId: Long? = null, val planName: String = "", val workoutId: Long? = null, val workoutName: String = "",
    val color: Int = LegacyWorkoutColors.toRgb(null, null, workoutName))

/** O que estava previsto em um treino concluído. Um treino sem nenhum destes não tem o dado (anterior à 0.9.2). */
data class SessionPlannedExercise(val sessionId: Long, val exercise: PlannedExercise, val recordedMuscles: MuscleParticipations = exercise.muscles)

/** As ocorrências com série concluída, para as mesmas contas em um treino só. */
fun Session.performedExercises(): List<PerformedExercise> = exercises.map { exercise ->
    PerformedExercise(id, startedAt, isPartial, exercise.exerciseId, exercise.name, exercise.muscles, exercise.trackingType,
        exercise.target.targetSets, exercise.target.repMax, exercise.plannedId, exercise.sets.filter { it.isCompleted },
        WorkoutOrigin(sourcePlanId, planName, sourceWorkoutId, workoutName,
            color = workoutColor ?: LegacyWorkoutColors.toRgb(null, null, workoutName)), loadMode = exercise.loadMode)
}.filter { it.sets.isNotEmpty() }
