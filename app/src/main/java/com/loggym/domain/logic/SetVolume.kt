package com.loggym.domain.logic

import com.loggym.domain.model.Equipment
import com.loggym.domain.model.SessionExercise
import com.loggym.domain.model.SessionSet
import com.loggym.domain.model.TrackingType
import java.math.BigDecimal

/**
 * S16: volume (carga × repetições) de uma série concluída, fonte única para estatísticas e telas.
 * - carga × reps;
 * - UX-FB-14: dois halteres, duas polias, máquina de lados independentes, alternada ou unilateral contam × 2, sem acumular (a carga anotada é a de um lado);
 * - unilateral com divisão: esquerda + direita; lado incompleto não contribui com a série;
 * - séries de tempo não entram (a carga ali é só referência).
 * `null` = a série não contribui; zero é contribuição válida. `SET_VOLUME_SQL`, em `SessionDao`, replica a regra.
 */
object SetVolume {
    fun doubles(unilateral: Boolean, alternating: Boolean, equipment: Equipment?): Boolean =
        unilateral || alternating || equipment?.isPaired == true

    fun of(set: SessionSet, exercise: SessionExercise): BigDecimal? =
        of(set, exercise.trackingType, doubles(exercise.isUnilateral, exercise.isAlternating, exercise.equipment))

    fun of(set: SessionSet, type: TrackingType, doubled: Boolean): BigDecimal? {
        if (!set.isCompleted || type != TrackingType.WEIGHT_REPS) return null
        val left = product(set.weightKg, set.reps) ?: return null
        if (set.sidesSplit) return left.add(product(set.weightKgRight, set.repsRight) ?: return null)
        return if (doubled) left.multiply(BigDecimal.valueOf(2)) else left
    }

    private fun product(weight: Double?, reps: Int?): BigDecimal? {
        if (weight == null || reps == null || !weight.isFinite() || weight < 0.0 || reps < 0) return null
        return BigDecimal.valueOf(if (weight == 0.0) 0.0 else weight).multiply(BigDecimal.valueOf(reps.toLong()))
    }
}
