package com.loggym.domain.logic

import com.loggym.domain.model.SetSide
import java.time.Instant

/**
 * S16: cronômetro de uma série de tempo, no mesmo modelo do [RestTimer]: só instantes persistidos, nada em memória.
 *
 * [startedAt] é o instante em que a contagem começa (a preparação de [PREPARE_SECONDS] fica antes dele).
 * Fases: Preparando (3…1) → Contando (restante até a meta) → Extra (+tempo além da meta, até o usuário parar).
 *
 * Unilateral: com [sides] = 2, conta Esquerda (meta) → troca de [switchSeconds] → Direita (meta) e só então o extra.
 */
data class SetTimer(
    val setId: Long,
    val startedAt: Instant,
    val targetSeconds: Int,
    val sides: Int = 1,
    /** UX-FB-15: zero passa direto ao outro lado. */
    val switchSeconds: Int = SWITCH_SECONDS,
    /** S18: lado único cronometrado (o outro já foi confirmado ou será feito depois). */
    val side: SetSide? = null,
) {
    sealed interface Phase {
        data class Preparing(val secondsLeft: Long) : Phase
        /** [side]: 0 = único/esquerda, 1 = direita. */
        data class Counting(val side: Int, val remainingSeconds: Long, val progress: Float) : Phase
        data class Switching(val secondsLeft: Long) : Phase
        data class Overtime(val extraSeconds: Long) : Phase
    }

    private val targetMillis get() = targetSeconds * 1_000L
    private val totalMillis get() = targetMillis * sides + (sides - 1) * switchSeconds * 1_000L

    fun phase(now: Instant): Phase {
        val elapsed = now.toEpochMilli() - startedAt.toEpochMilli()
        if (elapsed < 0) return Phase.Preparing(ceilSeconds(-elapsed).coerceAtLeast(1))
        if (elapsed >= totalMillis) return Phase.Overtime((elapsed - totalMillis) / 1_000L)
        if (sides == 2 && elapsed >= targetMillis) {
            val afterFirst = elapsed - targetMillis
            val switchMillis = switchSeconds * 1_000L
            if (afterFirst < switchMillis) return Phase.Switching(ceilSeconds(switchMillis - afterFirst))
            val inSecond = afterFirst - switchMillis
            return Phase.Counting(1, ceilSeconds(targetMillis - inSecond), inSecond.toFloat() / targetMillis)
        }
        return Phase.Counting(if (side == SetSide.RIGHT) 1 else 0, ceilSeconds(targetMillis - elapsed), elapsed.toFloat() / targetMillis)
    }

    /** Tempo efetivo de cada lado (arredondado ao segundo), descontando preparação e troca; o extra fica no último lado. */
    fun sideDurations(now: Instant): List<Int> {
        val elapsed = (now.toEpochMilli() - startedAt.toEpochMilli()).coerceAtLeast(0)
        if (sides == 1) return listOf(roundSeconds(elapsed))
        val first = elapsed.coerceAtMost(targetMillis)
        val second = (elapsed - targetMillis - switchSeconds * 1_000L).coerceAtLeast(0)
        return listOf(roundSeconds(first), roundSeconds(second))
    }

    /** Instante da meta (fim do último lado), usado pelo alarme exato. */
    val targetReachedAt: Instant get() = startedAt.plusMillis(totalMillis)

    /** Atraso até a próxima mudança de segundo exibida, sem acumular deriva. */
    fun nextTickDelayMillis(now: Instant): Long {
        val elapsed = now.toEpochMilli() - startedAt.toEpochMilli()
        val mod = Math.floorMod(elapsed, 1_000L)
        return if (mod == 0L) 1_000L else 1_000L - mod
    }

    companion object {
        const val PREPARE_SECONDS = 3L
        const val SWITCH_SECONDS = 5

        fun start(setId: Long, now: Instant, targetSeconds: Int, sides: Int = 1, switchSeconds: Int = SWITCH_SECONDS,
            side: SetSide? = null): SetTimer = SetTimer(
            setId = setId,
            startedAt = Instant.ofEpochMilli(now.toEpochMilli()).plusSeconds(PREPARE_SECONDS),
            targetSeconds = targetSeconds.coerceAtLeast(1),
            sides = sides.coerceIn(1, 2),
            switchSeconds = switchSeconds.coerceAtLeast(0),
            side = side,
        )

        private fun ceilSeconds(millis: Long) = (millis + 999L) / 1_000L
        private fun roundSeconds(millis: Long) = ((millis + 500L) / 1_000L).toInt()
    }
}
