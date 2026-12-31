package com.loggym.domain.logic

import com.loggym.domain.model.MuscleGroupId
import com.loggym.domain.model.MuscleHierarchy
import com.loggym.domain.model.PerformedExercise
import com.loggym.domain.model.PlannedExercise
import com.loggym.domain.model.SessionPlannedExercise
import com.loggym.domain.model.SessionSummary
import com.loggym.domain.model.TrackingType
import com.loggym.domain.model.WeekStart
import java.time.LocalDate
import java.time.ZoneId

enum class PlanPeriod(val weeks: Int) { THIS_WEEK(1), FOUR_WEEKS(4), TWELVE_WEEKS(12) }

/** Séries feitas de um item previsto, inclusive pelo substituto. */
data class PlannedItemResult(val planned: PlannedExercise, val linkedSets: Int, val replacements: List<String>) {
    /** Série a mais não compensa outro exercício. */
    val done: Int get() = minOf(linkedSets, planned.targetSets)
}

data class SessionAdherence(val sessionId: Long, val items: List<PlannedItemResult>, val added: List<String>) {
    val planned: Int get() = items.sumOf { it.planned.targetSets }
    val done: Int get() = items.sumOf { it.done }
    val missing: List<PlannedItemResult> get() = items.filter { it.done < it.planned.targetSets }
}

data class PlannedCount(val planned: Int, val done: Int) {
    val percent: Int get() = if (planned == 0) 0 else Math.floorDiv(done * 100, planned)
    operator fun plus(other: PlannedCount) = PlannedCount(planned + other.planned, done + other.done)
}

data class MuscleAdherence(val group: MuscleGroupId?, val count: PlannedCount)
data class SkippedExercise(val name: String, val skipped: Int, val planned: Int)
data class ExerciseSwap(val from: String, val to: String, val times: Int)
data class AddedExercise(val name: String, val times: Int)

data class PeriodAdherence(
    /** Soma das semanas, por exercício, em qualquer divisão; nula se nenhum treino do período tem o planejado. */
    val total: PlannedCount?,
    val muscles: List<MuscleAdherence>,
    val skipped: List<SkippedExercise>,
    val swaps: List<ExerciseSwap>,
    val added: List<AddedExercise>,
    /** Do mais recente ao mais antigo. */
    val sessions: List<Pair<SessionSummary, SessionAdherence>>,
    /** Treinos do período feitos antes de o app guardar o previsto. */
    val sessionsWithoutData: Int,
)

/**
 * UX-FB-35: séries previstas e feitas. O previsto é a cópia feita ao iniciar o treino, então mudar o plano depois não
 * altera nada aqui. Uma divisão que não foi iniciada não aparece, porque o plano não tem dias fixos.
 */
object PlanAdherence {
    /** Nulo sem o planejado: é falta de dado, e não zero. */
    fun ofSession(sessionId: Long, planned: List<PlannedExercise>, performed: List<PerformedExercise>): SessionAdherence? {
        if (planned.isEmpty()) return null
        val ids = planned.mapTo(HashSet()) { it.id }
        val linked = performed.filter { it.plannedId in ids }.groupBy { it.plannedId }
        return SessionAdherence(sessionId, planned.sortedBy { it.position }.map { item ->
            val rows = linked[item.id].orEmpty()
            PlannedItemResult(item, rows.sumOf { it.sets.size }, rows.filter { it.exerciseId != item.exerciseId }.map { it.name })
        }, performed.filter { it.plannedId !in ids }.map { it.name })
    }

    fun ofPeriod(period: PlanPeriod, sessions: List<SessionSummary>, planned: List<SessionPlannedExercise>, performed: List<PerformedExercise>,
        hierarchy: MuscleHierarchy, today: LocalDate, zone: ZoneId, weekStart: WeekStart = WeekStart.DEFAULT): PeriodAdherence {
        val from = weekStart.weekOf(today).minusWeeks(period.weeks - 1L)
        val plannedBySession = planned.groupBy({ it.sessionId }, { it.exercise })
        val performedBySession = performed.groupBy { it.sessionId }
        val inPeriod = sessions.filter { TrainingDays.dayOf(it.startedAt, zone) in from..today }
            .sortedWith(compareByDescending<SessionSummary> { it.startedAt }.thenByDescending { it.id })
        val measured = inPeriod.mapNotNull { session ->
            ofSession(session.id, plannedBySession[session.id].orEmpty(), performedBySession[session.id].orEmpty())?.let { session to it }
        }
        val items = inPeriod.groupBy { weekStart.weekOf(TrainingDays.dayOf(it.startedAt, zone)) }.values.flatMap { week ->
            val ids = week.mapTo(HashSet()) { it.id }
            weekItems(measured.filter { it.first.id in ids }.reversed().map { it.second }, week.flatMap { performedBySession[it.id].orEmpty() })
        }
        return PeriodAdherence(
            total = if (items.isEmpty()) null else items.fold(PlannedCount(0, 0)) { sum, item -> sum + item.count },
            muscles = items.groupBy { item -> item.exercise.muscles.primary?.let(hierarchy::rootOf) }
                .map { (group, rows) -> MuscleAdherence(group, rows.fold(PlannedCount(0, 0)) { sum, row -> sum + row.count }) }
                .sortedWith(compareByDescending<MuscleAdherence> { it.count.planned }.thenBy(nullsLast(MuscleGroupId.order)) { it.group }),
            skipped = items.groupBy { it.key }.values.map { rows -> SkippedExercise(rows.last().exercise.name, rows.sumOf { it.skipped }, rows.sumOf { it.times }) }
                .filter { it.skipped > 0 }.sortedWith(compareByDescending<SkippedExercise> { it.skipped }.thenBy { it.planned }.thenBy(alphabetical()) { it.name }),
            swaps = measured.flatMap { (_, session) -> session.items.flatMap { item -> item.replacements.distinct().map { item.planned.name to it } } }
                .groupingBy { it }.eachCount().map { (pair, times) -> ExerciseSwap(pair.first, pair.second, times) }
                .sortedWith(compareByDescending<ExerciseSwap> { it.times }.thenBy(alphabetical()) { it.from }.thenBy(alphabetical()) { it.to }),
            added = measured.flatMap { it.second.added.distinct() }.groupingBy { it }.eachCount().map { (name, times) -> AddedExercise(name, times) }
                .sortedWith(compareByDescending<AddedExercise> { it.times }.thenBy(alphabetical()) { it.name }),
            sessions = measured,
            sessionsWithoutData = inPeriod.size - measured.size,
        )
    }

    private data class Key(val exerciseId: Long, val type: TrackingType)

    /** Um exercício previsto em uma semana, somando todas as divisões em que estava. */
    private class WeekItem(val key: Key, val exercise: PlannedExercise, val count: PlannedCount, val times: Int, val skipped: Int)

    /**
     * Conta por exercício na semana inteira: as séries ligadas ao previsto, mais as do mesmo exercício feitas por fora
     * dele. É assim que o abdominal do Legs adiantado no Push conta. [sessions] vem do mais antigo ao mais recente.
     */
    private fun weekItems(sessions: List<SessionAdherence>, performed: List<PerformedExercise>): List<WeekItem> {
        val linkedIds = sessions.flatMapTo(HashSet()) { session -> session.items.map { it.planned.id } }
        return sessions.flatMap { it.items }.groupBy { Key(it.planned.exerciseId, it.planned.trackingType) }.map { (key, items) ->
            val target = items.sumOf { it.planned.targetSets }
            val outside = performed.filter { it.plannedId !in linkedIds && it.exerciseId == key.exerciseId && it.trackingType == key.type }.sumOf { it.sets.size }
            var spare = outside + items.sumOf { maxOf(0, it.linkedSets - it.planned.targetSets) }
            val skipped = items.count { item ->
                if (item.linkedSets > 0) return@count false
                val compensated = spare > 0
                spare -= minOf(spare, item.planned.targetSets)
                !compensated
            }
            WeekItem(key, items.last().planned, PlannedCount(target, minOf(target, items.sumOf { it.linkedSets } + outside)), items.size, skipped)
        }
    }
}
