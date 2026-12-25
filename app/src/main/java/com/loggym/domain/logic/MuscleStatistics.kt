package com.loggym.domain.logic

import com.loggym.domain.model.MuscleGroupId
import com.loggym.domain.model.MuscleHierarchy
import com.loggym.domain.model.MuscleParticipations
import com.loggym.domain.model.PerformedExercise
import com.loggym.domain.model.Plan
import com.loggym.domain.model.WeekStart
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** Janelas em dias corridos, com hoje incluído. */
enum class StatisticsWindow(val days: Int) {
    DAYS_7(7), DAYS_14(14), DAYS_30(30), DAYS_90(90);

    fun range(today: LocalDate): ClosedRange<LocalDate> = today.minusDays(days - 1L)..today
}

/**
 * Séries equivalentes de um grupo (séries × participação). Diretas são as dos exercícios em que ele é o principal;
 * indiretas, as demais. A soma é a mesma do filtro de grupo do Histórico.
 */
data class MuscleSets(val direct: BigDecimal, val indirect: BigDecimal) {
    val total: BigDecimal get() = direct + indirect

    operator fun plus(other: MuscleSets) = MuscleSets(direct + other.direct, indirect + other.indirect)

    fun perWeek(weeks: BigDecimal) = MuscleSets(direct.divide(weeks, SCALE, RoundingMode.HALF_UP), indirect.divide(weeks, SCALE, RoundingMode.HALF_UP))

    companion object {
        private const val SCALE = 4
        val ZERO = MuscleSets(BigDecimal.ZERO, BigDecimal.ZERO)
    }
}

data class MuscleWeek(val start: LocalDate, val sets: MuscleSets)

/** Um exercício que contribuiu com o grupo no período. */
data class MuscleContributor(val exerciseId: Long?, val name: String, val setCount: Int, val factor: Int, val isDirect: Boolean,
    val equivalentSets: BigDecimal)

data class MuscleOverview(
    val group: MuscleGroupId,
    /** Séries por semana na janela. */
    val perWeek: MuscleSets,
    /** Séries equivalentes de uma volta do plano ativo; nulo sem plano ativo. */
    val planned: BigDecimal?,
    /** Último dia com série direta em todo o histórico. */
    val lastDirect: LocalDate?,
)

/** Parte do grupo; [group] nulo reúne o que foi marcado só no principal ("sem subgrupo"). */
data class MusclePart(val group: MuscleGroupId?, val perWeek: MuscleSets)

data class MuscleDetail(
    val overview: MuscleOverview,
    /** Total no período, sem dividir por semana. */
    val total: MuscleSets,
    /** Séries por semana no período anterior de mesma duração; nulo se o histórico não o cobre inteiro. */
    val previousPerWeek: BigDecimal?,
    val weeks: List<MuscleWeek>,
    val parts: List<MusclePart>,
    val contributors: List<MuscleContributor>,
    /** Dias com série direta por semana. */
    val directDaysPerWeek: BigDecimal,
    /** Média de dias entre um dia com série direta e o seguinte; nula com menos de dois. */
    val averageInterval: BigDecimal?,
)

/** UX-FB-35: volume por músculo. Funções puras; a regra de contagem por grupo é a de [MuscleHierarchy]. */
class MuscleStatistics(
    private val performed: List<PerformedExercise>,
    private val plan: Plan?,
    private val hierarchy: MuscleHierarchy,
    private val today: LocalDate,
    private val zone: ZoneId,
    private val weekStart: WeekStart = WeekStart.DEFAULT,
) {
    private val days: Map<PerformedExercise, LocalDate> = java.util.IdentityHashMap<PerformedExercise, LocalDate>(performed.size)
        .apply { performed.forEach { put(it, TrainingDays.dayOf(it.startedAt, zone)) } }
    private val firstDay: LocalDate? = days.values.filter { !it.isAfter(today) }.minOrNull()

    /**
     * Semanas pelas quais dividir a janela. Quem começou depois do início dela divide só pelo tempo desde o primeiro
     * treino, para a média não cair por dias em que ainda não usava o app; o mínimo é uma semana.
     */
    fun weeksIn(window: StatisticsWindow): BigDecimal {
        val since = firstDay?.let { ChronoUnit.DAYS.between(it, today) + 1 } ?: 0
        return BigDecimal.valueOf(since.coerceIn(7L, window.days.toLong())).divide(BigDecimal.valueOf(7), 8, RoundingMode.HALF_UP)
    }

    /** Grupos principais com séries na janela ou no plano ativo, do maior volume para o menor. */
    fun overview(window: StatisticsWindow): List<MuscleOverview> {
        val inWindow = inside(window.range(today))
        val roots = (inWindow.map { it.muscles } + plannedExercises().map { it.first })
            .flatMapTo(LinkedHashSet()) { hierarchy.contributing(it).map(hierarchy::rootOf) }
        return roots.map { overview(it, window, inWindow) }
            .sortedWith(compareByDescending<MuscleOverview> { it.perWeek.total }.thenByDescending { it.planned ?: BigDecimal.ZERO }
                .thenBy(MuscleGroupId.order) { it.group })
    }

    fun detail(group: MuscleGroupId, window: StatisticsWindow): MuscleDetail {
        val range = window.range(today)
        val rows = inside(range)
        val weeks = weeksIn(window)
        val direct = rows.filter { isDirect(it.muscles, group) }.mapTo(java.util.TreeSet()) { days.getValue(it) }
        val before = range.start.minusDays(window.days.toLong())..range.start.minusDays(1)
        val thisWeek = weekStart.weekOf(today)
        return MuscleDetail(
            overview = overview(group, window, rows),
            total = sum(rows, group),
            previousPerWeek = if (firstDay == null || firstDay.isAfter(before.start)) null
                else sum(inside(before), group).perWeek(BigDecimal.valueOf(window.days.toLong()).divide(BigDecimal.valueOf(7), 8, RoundingMode.HALF_UP)).total,
            weeks = (WEEKS - 1 downTo 0).map { ago ->
                val start = thisWeek.minusWeeks(ago.toLong())
                MuscleWeek(start, sum(inside(start..minOf(start.plusDays(6), today)), group))
            },
            parts = parts(group, rows, weeks),
            contributors = contributors(group, rows),
            directDaysPerWeek = BigDecimal.valueOf(direct.size.toLong()).divide(weeks, 4, RoundingMode.HALF_UP),
            averageInterval = if (direct.size < 2) null else
                BigDecimal.valueOf(ChronoUnit.DAYS.between(direct.first(), direct.last())).divide(BigDecimal.valueOf(direct.size - 1L), 4, RoundingMode.HALF_UP),
        )
    }

    private fun overview(group: MuscleGroupId, window: StatisticsWindow, rows: List<PerformedExercise>) = MuscleOverview(
        group, sum(rows, group).perWeek(weeksIn(window)), planned(group),
        performed.filter { isDirect(it.muscles, group) }.map(days::getValue).filter { !it.isAfter(today) }.maxOrNull())

    /** Uma volta completa pelas divisões do plano ativo. */
    private fun planned(group: MuscleGroupId): BigDecimal? = if (plan == null) null else
        plannedExercises().sumOf { (muscles, sets) -> equivalent(sets, hierarchy.contribution(muscles, group) ?: 0) }

    private fun plannedExercises(): List<Pair<MuscleParticipations, Int>> =
        plan?.workouts.orEmpty().flatMap { it.exercises }.map { it.exercise.muscles to it.target.targetSets }

    private fun inside(range: ClosedRange<LocalDate>) = performed.filter { days.getValue(it) in range }

    private fun isDirect(muscles: MuscleParticipations, group: MuscleGroupId): Boolean {
        val primary = muscles.primary ?: return false
        return (primary == group || hierarchy.parentOf(primary) == group) && hierarchy.contribution(muscles, group) != null
    }

    private fun sum(rows: List<PerformedExercise>, group: MuscleGroupId): MuscleSets = rows.fold(MuscleSets.ZERO) { sum, row ->
        val sets = equivalent(row.sets.size, hierarchy.contribution(row.muscles, group) ?: return@fold sum)
        sum + if (isDirect(row.muscles, group)) MuscleSets(sets, BigDecimal.ZERO) else MuscleSets(BigDecimal.ZERO, sets)
    }

    /** Vazio quando nenhum exercício usou um subgrupo. As partes não somam o total: nele vale a maior participação. */
    private fun parts(group: MuscleGroupId, rows: List<PerformedExercise>, weeks: BigDecimal): List<MusclePart> {
        val used = rows.flatMapTo(LinkedHashSet()) { row -> row.muscles.groups.filter { hierarchy.parentOf(it) == group && row.muscles.contribution(it) != null } }
        if (used.isEmpty()) return emptyList()
        val parts = used.map { MusclePart(it, sum(rows, it).perWeek(weeks)) }
        val none = rows.fold(MuscleSets.ZERO) { sum, row ->
            val sets = equivalent(row.sets.size, row.muscles.contribution(group) ?: return@fold sum)
            sum + if (row.muscles.primary == group) MuscleSets(sets, BigDecimal.ZERO) else MuscleSets(BigDecimal.ZERO, sets)
        }
        return parts.sortedWith(compareByDescending<MusclePart> { it.perWeek.total }.thenBy(MuscleGroupId.order) { it.group!! }) +
            listOfNotNull(MusclePart(null, none.perWeek(weeks)).takeIf { none.total.signum() > 0 })
    }

    private fun contributors(group: MuscleGroupId, rows: List<PerformedExercise>): List<MuscleContributor> =
        rows.filter { hierarchy.contribution(it.muscles, group) != null }
            .groupBy { it.exerciseId ?: it.name }.values.map { same ->
                val latest = same.maxBy { it.startedAt }
                MuscleContributor(latest.exerciseId, latest.name, same.sumOf { it.sets.size }, hierarchy.contribution(latest.muscles, group)!!,
                    isDirect(latest.muscles, group), sum(same, group).total)
            }.sortedWith(compareByDescending<MuscleContributor> { it.equivalentSets }.thenBy { it.name })

    companion object {
        /** Semanas do gráfico, incluindo a atual. */
        const val WEEKS = 12

        private fun equivalent(sets: Int, factor: Int): BigDecimal = BigDecimal.valueOf(sets.toLong() * factor, 2)
    }
}
