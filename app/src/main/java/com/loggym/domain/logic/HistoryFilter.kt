package com.loggym.domain.logic

import com.loggym.domain.model.MuscleGroup
import com.loggym.domain.model.SessionSummary
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

enum class HistoryPeriod { WEEK, MONTH, LAST_30_DAYS, CUSTOM }

/** Totais de uma ocorrência de exercício em um treino concluído. Série unilateral conta uma vez. */
data class HistoryExerciseTotals(
    val sessionId: Long,
    /** Identidade histórica; nula só em registros cujo exercício não foi identificado. */
    val exerciseId: Long?,
    val exerciseName: String,
    /** Grupo principal atual do exercício ou, se ele não existe mais, o do registro do treino. */
    val mainGroup: MuscleGroup?,
    val completedSets: Int,
    val volumeKg: Double?,
)

/** UX-FB-09: filtros combináveis do histórico; nulo não restringe. */
data class HistoryFilter(
    val period: HistoryPeriod? = null,
    val from: LocalDate? = null,
    val to: LocalDate? = null,
    val group: MuscleGroup? = null,
    val exerciseId: Long? = null,
    val workoutName: String? = null,
    val includePartials: Boolean = false,
) {
    val isActive: Boolean get() = period != null || group != null || exerciseId != null || workoutName != null

    /** Dias incluídos, com as duas pontas. A semana vai de segunda a domingo. */
    fun range(today: LocalDate): ClosedRange<LocalDate>? = when (period) {
        null -> null
        HistoryPeriod.WEEK -> today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).let { it..it.plusDays(6) }
        HistoryPeriod.MONTH -> today.withDayOfMonth(1)..today.with(TemporalAdjusters.lastDayOfMonth())
        HistoryPeriod.LAST_30_DAYS -> today.minusDays(29)..today
        HistoryPeriod.CUSTOM -> if (from == null || to == null) null else minOf(from, to)..maxOf(from, to)
    }

    /** Com grupo ou exercício, séries e volume de cada treino contam só o que corresponde ao filtro. */
    fun apply(sessions: List<SessionSummary>, totals: List<HistoryExerciseTotals>, today: LocalDate, zone: ZoneId): HistoryFilterResult {
        val range = range(today)
        val byExercise = group != null || exerciseId != null
        val matching = if (!byExercise) emptyMap() else totals.filter {
            it.completedSets > 0 && (group == null || it.mainGroup == group) && (exerciseId == null || it.exerciseId == exerciseId)
        }.groupBy { it.sessionId }
        val candidates = sessions.mapNotNull { session ->
            when {
                range != null && TrainingDays.dayOf(session.startedAt, zone) !in range -> null
                workoutName != null && session.workoutName != workoutName -> null
                !byExercise -> session
                else -> matching[session.id]?.let { rows ->
                    session.copy(completedSetCount = rows.sumOf { it.completedSets }, volumeKg = sum(rows.map { it.volumeKg }))
                }
            }
        }
        val included = candidates.filter { includePartials || !it.isPartial }
        return HistoryFilterResult(included, included.sumOf { it.completedSetCount }, sum(included.map { it.volumeKg }),
            hiddenPartials = candidates.size - included.size)
    }

    private fun sum(values: List<Double?>): Double? = values.filterNotNull().takeIf { it.isNotEmpty() }
        ?.fold(BigDecimal.ZERO) { acc, value -> acc + BigDecimal.valueOf(value) }?.setScale(2, RoundingMode.HALF_UP)?.toDouble()
}

data class HistoryFilterResult(
    val sessions: List<SessionSummary> = emptyList(),
    val setCount: Int = 0,
    /** Nulo quando nada contribuiu (distinto de zero). */
    val volumeKg: Double? = null,
    val hiddenPartials: Int = 0,
)
