package com.loggym.domain.logic

import com.loggym.domain.model.LoadMode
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
    val previousMark: SetMark? = null, val previousSeconds: Int? = null, val loadMode: LoadMode? = null)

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
    /** Melhor série de todas: a carga mais difícil e, nela, mais repetições. */
    val bestMark: SetMark?,
    val bestDurationSeconds: Int?,
    val lastRecord: ExerciseRecord?,
    /** Treinos com o exercício desde o último recorde: 0 = foi no último. Nulo se ainda não houve recorde. */
    val sessionsSinceRecord: Int?,
    /** No último treino, fez todas as séries da meta e todas chegaram ao máximo de repetições. */
    val reachedTopOfTarget: Boolean,
    /** Classificação de [PerformedExercise.muscles], para filtrar por grupo mesmo quem saiu do cadastro. */
    val muscles: MuscleParticipations,
    /** Como a carga de [bestMark] foi anotada. */
    val loadMode: LoadMode? = null,
)

/**
 * UX-FB-35: recordes por identidade e tipo do exercício. Só treinos completos entram, como na evolução.
 *
 * - Carga: maior que todas as anteriores.
 * - Repetições: em uma carga já usada, mais do que em qualquer treino anterior com ela ou com uma maior. Assim, baixar a
 *   carga e fazer mais repetições não vira recorde.
 * - Tempo: a maior duração.
 *
 * Placas sem quilos não têm recorde nem melhor série (UX-FB-60). A ajuda da máquina tem, ao contrário: menos ajuda é mais difícil,
 * e "maior", nas regras acima, quer dizer menor (UX-FB-73). E a carga de um lado nunca é comparada com a total: cada jeito de anotar
 * tem os próprios recordes.
 *
 * O primeiro treino é a base de comparação, e não recorde. Cada exercício tem no máximo um recorde por treino, e o de
 * carga prevalece.
 */
object ExerciseRecords {
    private val PerformedExercise.isComparable: Boolean get() = loadMode?.isComparable != false

    /** Lados com carga e repetições informadas; ausente é diferente de zero. */
    fun marks(set: SessionSet): List<SetMark> = buildList {
        fun add(weight: Double?, reps: Int?) { if (weight != null && reps != null && reps > 0) add(SetMark(if (weight == 0.0) 0.0 else weight, reps)) }
        add(set.weightKg, set.reps)
        if (set.sidesSplit) add(set.weightKgRight, set.repsRight)
    }

    private fun duration(set: SessionSet): Int? =
        listOfNotNull(set.durationSeconds, set.durationSecondsRight.takeIf { set.sidesSplit }).filter { it > 0 }.maxOrNull()

    /** Da pior para a melhor série, com as cargas anotadas do jeito [mode]. */
    fun order(mode: LoadMode?): Comparator<SetMark> = compareBy<SetMark> { LoadMode.effort(mode, it.weightKg) }.thenBy { it.reps }

    /** Um treino completo do exercício, com todas as ocorrências reunidas. */
    private class Outing(rows: List<PerformedExercise>) {
        val row = rows.first()
        val marks = rows.flatMap { it.sets }.flatMap(::marks)
        /** As que podem ser comparadas entre si. */
        val ranked = if (row.isComparable) marks else emptyList()
        val order = order(row.loadMode)
        val duration = rows.flatMap { it.sets }.mapNotNull(::duration).maxOrNull()
        val topOfTarget = rows.all { r ->
            val top = r.repMax
            top != null && r.sets.size >= r.targetSets && r.sets.all { set -> marks(set).let { sides ->
                sides.size == (if (set.sidesSplit) 2 else 1) && sides.all { it.reps >= top } } }
        }
    }

    private fun outings(rows: List<PerformedExercise>): List<Outing> = rows.filter { !it.isPartial && it.sets.isNotEmpty() }
        .groupBy { it.sessionId }.values.map(::Outing).sortedWith(compareBy<Outing> { it.row.startedAt }.thenBy { it.row.sessionId })

    /** Os treinos com a carga anotada do mesmo jeito que no último: só entre eles o mesmo número quer dizer a mesma carga. */
    private fun sameMode(performed: List<PerformedExercise>): List<Outing> = outings(performed).let { all -> all.filter { it.row.loadMode == all.last().row.loadMode } }

    private fun records(outings: List<Outing>): List<ExerciseRecord> {
        val bests = HashMap<LoadMode?, HashMap<Double, Int>>()
        var longest: Int? = null
        return outings.mapNotNull { outing ->
            val row = outing.row
            val id = row.exerciseId ?: return@mapNotNull null
            fun record(kind: RecordKind, mark: SetMark? = null, seconds: Int? = null, previousMark: SetMark? = null, previousSeconds: Int? = null) =
                ExerciseRecord(id, row.name, row.sessionId, row.startedAt, kind, mark, seconds, previousMark, previousSeconds, row.loadMode)
            if (row.trackingType == TrackingType.TIME) {
                val now = outing.duration ?: return@mapNotNull null
                val before = longest
                longest = maxOf(now, before ?: now)
                return@mapNotNull if (before != null && now > before) record(RecordKind.DURATION, seconds = now, previousSeconds = before) else null
            }
            val best = bests.getOrPut(row.loadMode) { HashMap() }
            fun effort(weightKg: Double) = LoadMode.effort(row.loadMode, weightKg)
            /** Mais repetições já feitas com esta carga ou com uma mais difícil. */
            fun repsAtLeast(weightKg: Double): Int = best.filterKeys { effort(it) >= effort(weightKg) }.values.max()
            val top = outing.ranked.maxWithOrNull(outing.order) ?: return@mapNotNull null
            val hardest = best.keys.maxByOrNull(::effort)
            val result = when {
                hardest == null -> null
                effort(top.weightKg) > effort(hardest) -> record(RecordKind.LOAD, top, previousMark = SetMark(hardest, best.getValue(hardest)))
                else -> outing.ranked.filter { mark -> mark.weightKg in best &&
                    mark.reps > repsAtLeast(mark.weightKg) }.maxWithOrNull(outing.order)?.let {
                    record(RecordKind.REPS, it, previousMark = SetMark(it.weightKg, repsAtLeast(it.weightKg))) }
            }
            outing.ranked.forEach { best.merge(it.weightKg, it.reps, ::maxOf) }
            result
        }
    }

    /** Melhor série: a carga mais difícil e, nela, mais repetições. As cargas de [rows] precisam estar anotadas do mesmo jeito. */
    fun best(rows: List<PerformedExercise>): SetMark? = rows.filter { it.isComparable }.flatMap { it.sets }.flatMap(::marks).maxWithOrNull(order(rows.firstOrNull()?.loadMode))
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
            // Só as anotadas do mesmo jeito que a última: 20 kg de cada lado não perde para 30 kg no total.
            bestMark = outings.filter { it.row.loadMode == last.row.loadMode }.flatMap { it.ranked }.maxWithOrNull(last.order).takeIf { key.second == TrackingType.WEIGHT_REPS },
            bestDurationSeconds = outings.mapNotNull { it.duration }.maxOrNull().takeIf { key.second == TrackingType.TIME },
            lastRecord = record,
            sessionsSinceRecord = record?.let { found -> outings.size - 1 - outings.indexOfFirst { it.row.sessionId == found.sessionId } },
            reachedTopOfTarget = last.topOfTarget, muscles = last.row.muscles, loadMode = last.row.loadMode)
    }.sortedWith(compareByDescending<ExerciseStanding> { it.lastStartedAt }.thenBy(alphabetical()) { it.name })

    /** Mais repetições em cada carga usada, da mais difícil para a mais fácil. */
    fun bestByLoad(performed: List<PerformedExercise>): List<LoadBest> {
        val outings = sameMode(performed)
        val mode = outings.lastOrNull()?.row?.loadMode
        val best = java.util.TreeMap<Double, LoadBest>(compareByDescending { LoadMode.effort(mode, it) })
        outings.filter { it.row.trackingType == TrackingType.WEIGHT_REPS }.forEach { outing ->
            outing.ranked.forEach { mark ->
                if (mark.reps > (best[mark.weightKg]?.reps ?: 0)) best[mark.weightKg] = LoadBest(mark.weightKg, mark.reps, outing.row.sessionId, outing.row.startedAt)
            }
        }
        return best.values.toList()
    }

    /** Cargas usadas, da que aparece em mais treinos para a que aparece em menos; no empate, a mais difícil. */
    fun loads(performed: List<PerformedExercise>): List<Double> = sameMode(performed).let { all -> all.flatMap { outing -> outing.marks.map { it.weightKg }.distinct() }
        .groupingBy { it }.eachCount().entries.sortedWith(compareByDescending<Map.Entry<Double, Int>> { it.value }
            .thenByDescending { LoadMode.effort(all.last().row.loadMode, it.key) }).map { it.key } }

    /** Melhor série de cada treino com exatamente [weightKg]; treinos sem essa carga são omitidos. */
    fun repsAt(performed: List<PerformedExercise>, weightKg: Double): List<ProgressValue> = sameMode(performed).mapNotNull { outing ->
        outing.marks.filter { it.weightKg == weightKg }.maxOfOrNull { it.reps }?.let { ProgressValue(outing.row.sessionId, outing.row.startedAt, it.toDouble()) }
    }
}
