package com.loggym.domain.model

import com.loggym.domain.logic.RestTimer
import java.time.Instant

enum class SessionStatus { DRAFT, COMPLETED }

/**
 * O que efetivamente aconteceu (seção 1). Todos os nomes e metas são snapshots
 * copiados no início da sessão (RF-61, RF-129), nunca referências vivas ao plano.
 */
data class Session(
    val id: Long,
    val status: SessionStatus,
    val planName: String,
    val workoutName: String,
    val startedAt: Instant,
    val finishedAt: Instant?,
    val restTimer: RestTimer?,
    val exercises: List<SessionExercise>,
    /** Referência fraca à divisão de origem (sem FK); usada na Home para indicar o treino em andamento. */
    val sourceWorkoutId: Long? = null,
    val sourcePlanId: Long? = null,
    /** S15: registro parcial (somente sessões concluídas). */
    val isPartial: Boolean = false,
    /** S16: cronômetro da série de tempo em andamento (no máximo um por treino). */
    val setTimer: com.loggym.domain.logic.SetTimer? = null,
    /** UX-FB-25: snapshot RGB da cor da divisão. */
    val workoutColor: Int? = null,
    /** UX-FB-15: [restTimer] é o descanso entre os lados de uma série. */
    val restBetweenSides: Boolean = false,
    /** S18: série que originou [restTimer]. */
    val restSetId: Long? = null,
) {
    val completedSetCount: Int get() = exercises.sumOf { it.completedSetCount }
    /** Séries unilaterais com só um lado confirmado: ainda não contam como série. */
    val halfDoneSetCount: Int get() = exercises.sumOf { e -> if (e.isUnilateral) e.sets.count { it.confirmedSide != null } else 0 }
    val pendingSetCount: Int get() = exercises.sumOf { exercise -> exercise.sets.count { !it.isCompleted } }
}

/** Fotografia histórica da prescrição unida à execução (seção 19, conceito 3). */
data class SessionExercise(
    val id: Long,
    /** Referência fraca ao exercício de origem, usada só para o pré-preenchimento (RF-68). */
    val exerciseId: Long?,
    val name: String,
    val muscles: MuscleParticipations,
    val position: Int,
    val target: ExerciseTarget,
    val sets: List<SessionSet>,
    val trackingType: TrackingType = target.trackingType,
    /** S16: "unilateral" do exercício quando o treino foi feito; no treino em andamento, a do cadastro. */
    val isUnilateral: Boolean = false,
    /** 0.6.1: anotação do usuário sobre o exercício neste treino. */
    val note: String? = null,
    val equipment: Equipment? = null,
    val isAlternating: Boolean = false,
    /** UX-FB-35: [PlannedExercise] que originou este exercício, inclusive como substituto; nulo se acrescentado ou sem o dado. */
    val plannedId: Long? = null,
    /** UX-FB-60: como a carga deste treino foi anotada; nulo segue equipamento e execução. */
    val loadMode: LoadMode? = null,
) {
    val isPerSide: Boolean get() = isUnilateral || isAlternating
    val completedSetCount: Int get() = sets.count { it.isCompleted }
    val isCompleted: Boolean get() = sets.isNotEmpty() && sets.all { it.isCompleted }
}

/** UX-FB-35: o que a divisão previa quando o treino começou. Trocas, remoções e metas mudadas depois não o alteram. */
data class PlannedExercise(
    val id: Long,
    /** Referência fraca ao exercício previsto. */
    val exerciseId: Long,
    val name: String,
    val muscles: MuscleParticipations,
    val position: Int,
    val trackingType: TrackingType,
    val targetSets: Int,
    /** Nulas em exercício de tempo. */
    val repMin: Int?,
    val repMax: Int?,
    /** Nula em carga e repetições. */
    val targetDurationSeconds: Int?,
)

data class SessionSet(
    val id: Long,
    val position: Int,
    val weightKg: Double?,
    val reps: Int?,
    val isCompleted: Boolean,
    val durationSeconds: Int? = null,
    /** S16 (unilateral): com divisão, os campos-base são a esquerda e os `Right` a direita. */
    val sidesSplit: Boolean = false,
    val weightKgRight: Double? = null,
    val repsRight: Int? = null,
    val durationSecondsRight: Int? = null,
    /** S18: único lado confirmado de uma série unilateral pendente; a série concluída tem os dois. */
    val confirmedSide: SetSide? = null,
    /** UX-FB-35: hora em que a série foi marcada como concluída; nula sem o dado. */
    val completedAt: Instant? = null,
) {
    fun isConfirmed(side: SetSide): Boolean = isCompleted || confirmedSide == side
}

data class SessionSummary(
    val id: Long,
    val planName: String,
    val workoutName: String,
    val startedAt: Instant,
    val finishedAt: Instant?,
    /** S15: registro parcial conta presença, mas não métricas. */
    val isPartial: Boolean = false,
    val exerciseCount: Int = 0,
    val completedSetCount: Int = 0,
    /** Volume Load das séries concluídas de carga/repetições; nulo quando nada contribuiu (distinto de 0). */
    val volumeKg: Double? = null,
    /** UX-FB-25: cor RGB do treino (snapshot da divisão). */
    val workoutColor: Int = LegacyWorkoutColors.toRgb(null, null, workoutName),
)
