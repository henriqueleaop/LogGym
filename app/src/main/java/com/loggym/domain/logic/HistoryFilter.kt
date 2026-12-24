package com.loggym.domain.logic

import com.loggym.domain.model.MuscleGroupId
import com.loggym.domain.model.MuscleHierarchy
import com.loggym.domain.model.MuscleParticipations
import com.loggym.domain.model.SessionSummary
import com.loggym.domain.model.WeekStart
import java.math.BigDecimal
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
    /** Classificação atual do exercício ou, se ele não existe mais, a última gravada no treino. */
    val muscles: MuscleParticipations,
    val completedSets: Int,
    val volumeKg: Double?,
)

/** UX-FB-09: filtros combináveis do histórico; nulo não restringe. */
data class HistoryFilter(
    val period: HistoryPeriod? = null,
    val from: LocalDate? = null,
    val to: LocalDate? = null,
    val group: MuscleGroupId? = null,
    val exerciseId: Long? = null,
    val workoutName: String? = null,
    val includePartials: Boolean = false,
) {
    val isActive: Boolean get() = period != null || group != null || exerciseId != null || workoutName != null

    /** Dias incluídos, com as duas pontas. A semana começa no dia escolhido nas Configurações. */
    fun range(today: LocalDate, weekStart: WeekStart = WeekStart.DEFAULT): ClosedRange<LocalDate>? = when (period) {
        null -> null
        HistoryPeriod.WEEK -> weekStart.weekOf(today).let { it..it.plusDays(6) }
        HistoryPeriod.MONTH -> today.withDayOfMonth(1)..today.with(TemporalAdjusters.lastDayOfMonth())
        HistoryPeriod.LAST_30_DAYS -> today.minusDays(29)..today
        HistoryPeriod.CUSTOM -> if (from == null || to == null) null else minOf(from, to)..maxOf(from, to)
    }

    /**
     * Com grupo ou exercício, cada treino conta só as ocorrências que atendem a todos os filtros. Um grupo entra quando
     * participa com fator acima de zero, e então as séries e o volume já calculados são multiplicados pelo fator
     * (UX-FB-23). Um grupo principal inclui os subgrupos, conforme a [hierarchy]. Sem grupo, valem os números reais.
     */
    fun apply(sessions: List<SessionSummary>, totals: List<HistoryExerciseTotals>, today: LocalDate, zone: ZoneId,
        weekStart: WeekStart = WeekStart.DEFAULT, hierarchy: MuscleHierarchy = MuscleHierarchy.NATIVE): HistoryFilterResult {
        val range = range(today, weekStart)
        fun contribution(row: HistoryExerciseTotals) = group?.let { hierarchy.contribution(row.muscles, it) }
        fun factor(row: HistoryExerciseTotals): BigDecimal =
            if (group == null) BigDecimal.ONE else BigDecimal.valueOf(contribution(row)!!.toLong(), 2)
        val byExercise = group != null || exerciseId != null
        val matching = if (!byExercise) emptyMap() else totals.filter {
            it.completedSets > 0 && (group == null || contribution(it) != null) && (exerciseId == null || it.exerciseId == exerciseId)
        }.groupBy { it.sessionId }
        val candidates = sessions.mapNotNull { session ->
            when {
                range != null && TrainingDays.dayOf(session.startedAt, zone) !in range -> null
                workoutName != null && session.workoutName != workoutName -> null
                !byExercise -> HistoryFilterRow(session, session.completedSetCount, session.completedSetCount.toBigDecimal(), session.volumeKg?.let(BigDecimal::valueOf))
                else -> matching[session.id]?.let { rows ->
                    HistoryFilterRow(session, rows.sumOf { it.completedSets },
                        rows.sumOf { it.completedSets.toBigDecimal() * factor(it) },
                        sum(rows.map { row -> row.volumeKg?.let { BigDecimal.valueOf(it) * factor(row) } }))
                }
            }
        }
        val included = candidates.filter { includePartials || !it.session.isPartial }
        return HistoryFilterResult(included, hiddenPartials = candidates.size - included.size)
    }
}

/** Nulo quando nada contribuiu (distinto de zero). */
private fun sum(values: List<BigDecimal?>): BigDecimal? = values.filterNotNull().takeIf { it.isNotEmpty() }?.sumOf { it }

/**
 * Um treino no resultado, com o que nele corresponde ao filtro. [session] continua com os totais reais do treino.
 * Os valores são exatos; o arredondamento é só de exibição.
 */
data class HistoryFilterRow(
    val session: SessionSummary,
    /** Séries realmente concluídas. */
    val setCount: Int,
    /** Séries × fator do grupo filtrado; igual a [setCount] sem filtro de grupo. */
    val equivalentSets: BigDecimal,
    val volumeKg: BigDecimal?,
)

data class HistoryFilterResult(val rows: List<HistoryFilterRow> = emptyList(), val hiddenPartials: Int = 0) {
    val setCount: Int get() = rows.sumOf { it.setCount }
    val equivalentSets: BigDecimal get() = rows.sumOf { it.equivalentSets }
    val volumeKg: BigDecimal? get() = sum(rows.map { it.volumeKg })
}
