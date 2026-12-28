package com.loggym.domain.model

import java.time.Instant

/** Carga, repetições ou duração de uma série; o que não foi registrado fica nulo. */
data class LastSet(val weightKg: Double? = null, val reps: Int? = null, val durationSeconds: Int? = null) {
    companion object {
        /** A mais pesada; na mesma carga, a de mais repetições ou mais longa. */
        val HEAVIEST: Comparator<LastSet> = compareBy({ it.weightKg ?: -1.0 }, { it.reps ?: -1 }, { it.durationSeconds ?: -1 })
    }
}

/** UX-FB-48: o que já foi feito em uma variação, só com treinos concluídos. */
data class ExerciseTraining(val last: Instant, val workouts: Int, /** Melhor série do último treino. */ val best: LastSet?)
