package com.loggym.domain.logic

import com.loggym.domain.model.MuscleParticipations
import com.loggym.domain.model.PerformedExercise
import com.loggym.domain.model.SessionSet
import com.loggym.domain.model.TrackingType
import java.time.Instant

/** Carga e repetições de uma série. Na série por lado, cada lado é uma marca. */
data class SetMark(val weightKg: Double, val reps: Int)

enum class RecordKind { LOAD, REPS, DURATION }

/** Um recorde batido em um treino. [mark] em carga e repetições; [durationSeconds] em tempo. */
data class ExerciseRecord(val exerciseId: Long, val name: String, val sessionId: Long, val startedAt: Instant, val kind: RecordKind,
    val mark: SetMark? = null, val durationSeconds: Int? = null,
    /** O que foi superado: a maior carga anterior, mais repetições naquela carga ou a maior duração. */
    val previousMark: SetMark? = null, val previousSeconds: Int? = null)

/** Mais repetições já feitas com uma carga e o primeiro treino em que isso aconteceu. */
data class LoadBest(val weightKg: Double, val reps: Int, val sessionId: Long, val startedAt: Instant)

/** Situação de um exercício na lista das Estatísticas. */
data class ExerciseStanding(
    val exerciseId: Long,
    val name: String,
    val trackingType: TrackingType,
    /** Treinos completos com o exercício; zero se ele só foi feito em treinos parciais, e então não há marcas. */
    val sessionCount: Int,
    val lastStartedAt: Instant,
    /** Melhor série de todas: a maior carga e, nela, mais repetições. */
    val bestMark: SetMark?,
    val bestDurationSeconds: Int?,
    val lastRecord: ExerciseRecord?,
    /** Treinos com o exercício desde o último recorde: 0 = foi no último. Nulo se ainda não houve recorde. */
    val sessionsSinceRecord: Int?,
    /** No último treino, fez todas as séries da meta e todas chegaram ao máximo de repetições. */
    val reachedTopOfTarget: Boolean,
    /** Classificação de [PerformedExercise.muscles], para filtrar por grupo mesmo quem saiu do cadastro. */
    val muscles: MuscleParticipations,
)

/**
 * UX-FB-35: recordes por identidade e tipo do exercício. Só treinos completos entram, como na evolução.
 *
 * - Carga: maior que todas as anteriores.
 * - Repetições: em uma carga já usada, mais do que em qualquer treino anterior com ela ou com uma maior. Assim, baixar a
 *   carga e fazer mais repetições não vira recorde.
 * - Tempo: a maior duração.
 *
 * O primeiro treino é a base de comparação, e não recorde. Cada exercício tem no máximo um recorde por treino, e o de
 * carga prevalece.
 */
object ExerciseRecords {
    /** Lados com carga e repetições informadas; ausente é diferente de zero. */
    fun marks(set: SessionSet): List<SetMark> = buildList {
        fun add(weight: Double?, reps: Int?) { if (weight != null && reps != null && reps > 0) add(SetMark(if (weight == 0.0) 0.0 else weight, reps)) }
        add(set.weightKg, set.reps)
        if (set.sidesSplit) add(set.weightKgRight, set.repsRight)
    }

    private fun duration(set: SessionSet): Int? =
        listOfNotNull(set.durationSeconds, set.durationSecondsRight.takeIf { set.sidesSplit }).filter { it > 0 }.maxOrNull()

    private val bestFirst = compareBy<SetMark> { it.weightKg }.thenBy { it.reps }

    /** Um treino completo do exercício, com todas as ocorrências reunidas. */
    private class Outing(rows: List<PerformedExercise>) {
        val row = rows.first()
        val marks = rows.flatMap { it.sets }.flatMap(::marks)
        val duration = rows.flatMap { it.sets }.mapNotNull(::duration).maxOrNull()
        val topOfTarget = rows.all { r ->
            val top = r.repMax
            top != null && r.sets.size >= r.targetSets && r.sets.all { set -> marks(set).let { sides ->
                sides.size == (if (set.sidesSplit) 2 else 1) && sides.all { it.reps >= top } } }
        }
    }

    private fun outings(rows: List<PerformedExercise>): List<Outing> = rows.filter { !it.isPartial && it.sets.isNotEmpty() }
        .groupBy { it.sessionId }.values.map(::Outing).sortedWith(compareBy<Outing> { it.row.startedAt }.thenBy { it.row.sessionId })

    private fun records(outings: List<Outing>): List<ExerciseRecord> {
        val best = HashMap<Double, Int>()
        var longest: Int? = null
        return outings.mapNotNull { outing ->
            val row = outing.row
            val id = row.exerciseId ?: return@mapNotNull null
            fun record(kind: RecordKind, mark: SetMark? = null, seconds: Int? = null, previousMark: SetMark? = null, previousSeconds: Int? = null) =
                ExerciseRecord(id, row.name, row.sessionId, row.startedAt, kind, mark, seconds, previousMark, previousSeconds)
            if (row.trackingType == TrackingType.TIME) {
                val now = outing.duration ?: return@mapNotNull null
                val before = longest
                longest = maxOf(now, before ?: now)
                return@mapNotNull if (before != null && now > before) record(RecordKind.DURATION, seconds = now, previousSeconds = before) else null
            }
            val top = outing.marks.maxWithOrNull(bestFirst) ?: return@mapNotNull null
            val result = when {
                best.isEmpty() -> null
                top.weightKg > best.keys.max() -> record(RecordKind.LOAD, top, previousMark = best.keys.max().let { SetMark(it, best.getValue(it)) })
                else -> outing.marks.filter { mark -> mark.weightKg in best &&
                    mark.reps > repsAtLeast(best, mark.weightKg) }.maxWithOrNull(bestFirst)?.let {
                    record(RecordKind.REPS, it, previousMark = SetMark(it.weightKg, repsAtLeast(best, it.weightKg))) }
            }
            outing.marks.forEach { best.merge(it.weightKg, it.reps, ::maxOf) }
            result
        }
    }

    /** Mais repetições já feitas com [weightKg] ou mais. */
    private fun repsAtLeast(best: Map<Double, Int>, weightKg: Double): Int = best.filterKeys { it >= weightKg }.values.max()

    /** Melhor série: a maior carga e, nela, mais repetições. */
    fun best(rows: List<PerformedExercise>): SetMark? = rows.flatMap { it.sets }.flatMap(::marks).maxWithOrNull(bestFirst)
    fun longest(rows: List<PerformedExercise>): Int? = rows.flatMap { it.sets }.mapNotNull(::duration).maxOrNull()

    private fun byExercise(performed: List<PerformedExercise>) = performed.filter { it.exerciseId != null }.groupBy { it.exerciseId to it.trackingType }

    /** Todos os recordes, do mais antigo ao mais recente. */
    fun all(performed: List<PerformedExercise>): List<ExerciseRecord> = byExercise(performed).values.flatMap { records(outings(it)) }
        .sortedWith(compareBy<ExerciseRecord> { it.startedAt }.thenBy { it.sessionId }.thenBy(alphabetical()) { it.name })

    /** Recordes de um treino, na ordem em que os exercícios foram feitos. */
    fun ofSession(performed: List<PerformedExercise>, sessionId: Long): List<ExerciseRecord> {
        val here = performed.filter { it.sessionId == sessionId && it.exerciseId != null }.map { it.exerciseId to it.trackingType }.distinct()
        val others = byExercise(performed)
        return here.mapNotNull { key -> records(outings(others.getValue(key))).firstOrNull { it.sessionId == sessionId } }
    }

    fun standings(performed: List<PerformedExercise>): List<ExerciseStanding> = byExercise(performed).mapNotNull { (key, rows) ->
        val outings = outings(rows)
        // Feito só em treinos parciais: aparece entre os exercícios feitos, sem recordes nem marcas.
        val last = outings.lastOrNull() ?: return@mapNotNull rows.filter { it.sets.isNotEmpty() }.maxByOrNull { it.startedAt }?.let {
            ExerciseStanding(key.first!!, it.name, key.second, 0, it.startedAt, null, null, null, null, false, it.muscles)
        }
        val record = records(outings).lastOrNull()
        ExerciseStanding(key.first!!, last.row.name, key.second, outings.size, last.row.startedAt,
            bestMark = outings.flatMap { it.marks }.maxWithOrNull(bestFirst).takeIf { key.second == TrackingType.WEIGHT_REPS },
            bestDurationSeconds = outings.mapNotNull { it.duration }.maxOrNull().takeIf { key.second == TrackingType.TIME },
            lastRecord = record,
            sessionsSinceRecord = record?.let { found -> outings.size - 1 - outings.indexOfFirst { it.row.sessionId == found.sessionId } },
            reachedTopOfTarget = last.topOfTarget, muscles = last.row.muscles)
    }.sortedWith(compareByDescending<ExerciseStanding> { it.lastStartedAt }.thenBy(alphabetical()) { it.name })

    /** Mais repetições em cada carga usada, da maior para a menor carga. */
    fun bestByLoad(performed: List<PerformedExercise>): List<LoadBest> {
        val best = java.util.TreeMap<Double, LoadBest>(reverseOrder())
        outings(performed).filter { it.row.trackingType == TrackingType.WEIGHT_REPS }.forEach { outing ->
            outing.marks.forEach { mark ->
                if (mark.reps > (best[mark.weightKg]?.reps ?: 0)) best[mark.weightKg] = LoadBest(mark.weightKg, mark.reps, outing.row.sessionId, outing.row.startedAt)
            }
        }
        return best.values.toList()
    }

    /** Cargas usadas, da que aparece em mais treinos para a que aparece em menos; no empate, a maior. */
    fun loads(performed: List<PerformedExercise>): List<Double> = outings(performed).flatMap { outing -> outing.marks.map { it.weightKg }.distinct() }
        .groupingBy { it }.eachCount().entries.sortedWith(compareByDescending<Map.Entry<Double, Int>> { it.value }.thenByDescending { it.key }).map { it.key }

    /** Melhor série de cada treino com exatamente [weightKg]; treinos sem essa carga são omitidos. */
    fun repsAt(performed: List<PerformedExercise>, weightKg: Double): List<ProgressValue> = outings(performed).mapNotNull { outing ->
        outing.marks.filter { it.weightKg == weightKg }.maxOfOrNull { it.reps }?.let { ProgressValue(outing.row.sessionId, outing.row.startedAt, it.toDouble()) }
    }
}
