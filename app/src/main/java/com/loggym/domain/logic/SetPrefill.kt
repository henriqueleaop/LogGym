package com.loggym.domain.logic

import com.loggym.domain.model.SetSide

/**
 * Valores de uma série. S16: em séries de tempo a carga é opcional (referência, fora do volume). Em exercícios
 * unilaterais, sem [sidesSplit] os campos-base valem para cada lado; com divisão, os campos-base são a esquerda e
 * os `Right` a direita.
 */
data class SetValues(
    val weightKg: Double? = null,
    val reps: Int? = null,
    val durationSeconds: Int? = null,
    val sidesSplit: Boolean = false,
    val weightKgRight: Double? = null,
    val repsRight: Int? = null,
    val durationSecondsRight: Int? = null,
) {
    fun validate(type: com.loggym.domain.model.TrackingType, unilateral: Boolean = false) {
        for (weight in listOf(weightKg, weightKgRight)) require(weight == null || (weight.isFinite() && weight >= 0))
        for (count in listOf(reps, repsRight)) require(count == null || count >= 0)
        for (duration in listOf(durationSeconds, durationSecondsRight)) require(duration == null || duration > 0)
        if (type == com.loggym.domain.model.TrackingType.TIME) require(reps == null && repsRight == null)
        else require(durationSeconds == null && durationSecondsRight == null)
        if (!sidesSplit) require(weightKgRight == null && repsRight == null && durationSecondsRight == null)
        else require(unilateral) { "Divisão por lado só existe em exercício unilateral." }
    }
    fun isIncomplete(type: com.loggym.domain.model.TrackingType): Boolean =
        if (type == com.loggym.domain.model.TrackingType.TIME) durationSeconds == null || (sidesSplit && durationSecondsRight == null)
        else weightKg == null || reps == null || (sidesSplit && (weightKgRight == null || repsRight == null))

    /** Ajusta valores vindos de outro contexto (pré-preenchimento) ao modo do exercício atual. */
    fun fitTo(unilateral: Boolean): SetValues =
        if (unilateral || !sidesSplit) this else copy(sidesSplit = false, weightKgRight = null, repsRight = null, durationSecondsRight = null)

    /** Valores de um lado; sem divisão, os dois lados têm os mesmos valores. */
    fun side(side: SetSide): SideValues =
        if (sidesSplit && side == SetSide.RIGHT) SideValues(weightKgRight, repsRight, durationSecondsRight)
        else SideValues(weightKg, reps, durationSeconds)

    /** Troca só os valores de [side]; lados iguais voltam à forma sem divisão. */
    fun withSide(side: SetSide, values: SideValues): SetValues {
        val left = if (side == SetSide.LEFT) values else side(SetSide.LEFT)
        val right = if (side == SetSide.RIGHT) values else side(SetSide.RIGHT)
        return if (left == right) SetValues(left.weightKg, left.reps, left.durationSeconds)
            else SetValues(left.weightKg, left.reps, left.durationSeconds, true, right.weightKg, right.reps, right.durationSeconds)
    }

    /**
     * Carga aplicada a [side] de uma série pendente. O outro lado só recebe a mesma carga como sugestão se ainda não
     * tiver carga; lado já confirmado, repetições e duração nunca mudam.
     */
    fun withSideWeight(side: SetSide, weightKg: Double?, confirmed: SetSide?): SetValues {
        if (confirmed == side) return this
        val applied = withSide(side, side(side).copy(weightKg = weightKg))
        return applied.suggestingWeight(side, confirmed)
    }

    /** Sugere ao lado oposto, se pendente e sem carga, a carga de [side]. */
    fun suggestingWeight(side: SetSide, confirmed: SetSide?): SetValues {
        val other = side(side.other)
        return if (confirmed == side.other || other.weightKg != null) this
            else withSide(side.other, other.copy(weightKg = side(side).weightKg))
    }

    /**
     * UX-FB-62: leva carga e repetições de [side] ao lado oposto, se pendente, no lugar do que estava lá. O que falta em [side] não
     * apaga nada; zero vale. A duração fica de fora: é medida em cada lado.
     */
    fun mirroring(side: SetSide, confirmed: SetSide?): SetValues {
        if (confirmed == side.other) return this
        val from = side(side)
        val other = side(side.other)
        return withSide(side.other, other.copy(weightKg = from.weightKg ?: other.weightKg, reps = from.reps ?: other.reps))
    }

    companion object {
        val EMPTY = SetValues(weightKg = null, reps = null)
    }
}

data class SideValues(val weightKg: Double? = null, val reps: Int? = null, val durationSeconds: Int? = null)

/** Regras de pré-preenchimento das séries (seção 8). */
object SetPrefill {

    /**
     * Associa as séries da última sessão concluída às séries atuais pela posição ordinal (RF-69).
     * Faltantes começam vazias (RF-70, RF-72) e excedentes são ignoradas (RF-71).
     */
    fun build(targetSets: Int, previous: List<SetValues>): List<SetValues> =
        List(targetSets) { index -> previous.getOrNull(index) ?: SetValues.EMPTY }
}
