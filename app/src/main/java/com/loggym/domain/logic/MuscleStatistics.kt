package com.loggym.domain.logic

import com.loggym.domain.model.MuscleGroupId
import com.loggym.domain.model.MuscleHierarchy
import com.loggym.domain.model.MuscleParticipations
import com.loggym.domain.model.MuscleView
import com.loggym.domain.model.PerformedExercise
import com.loggym.domain.model.PlanVersion
import com.loggym.domain.model.WeekStart
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** Período das estatísticas por músculo: uma janela que termina hoje ou datas escolhidas. */
sealed interface StatisticsPeriod {
    /** Dias incluídos, com as duas pontas. */
    fun range(today: LocalDate): ClosedRange<LocalDate>

    /** Texto para o estado salvo e as rotas; [parse] lê de volta. */
    val key: String

    companion object {
        val DEFAULT: StatisticsPeriod = StatisticsWindow.DAYS_30

        /** Um texto inválido, ou de uma versão que não existe mais, volta ao padrão. */
        fun parse(key: String?): StatisticsPeriod = StatisticsWindow.entries.firstOrNull { it.name == key } ?: CustomPeriod.parse(key) ?: DEFAULT
    }
}

/** Janelas em dias corridos, com hoje incluído. */
enum class StatisticsWindow(val days: Int) : StatisticsPeriod {
    DAYS_7(7), DAYS_14(14), DAYS_30(30), DAYS_90(90);

    override fun range(today: LocalDate): ClosedRange<LocalDate> = today.minusDays(days - 1L)..today
    override val key: String get() = name
}

/** Datas escolhidas, com as duas pontas incluídas. */
data class CustomPeriod(val from: LocalDate, val to: LocalDate) : StatisticsPeriod, ProgressRange {
    init { require(!from.isAfter(to)) { "O início vem depois do fim." } }

    override fun range(today: LocalDate): ClosedRange<LocalDate> = from..to
    override fun includes(day: LocalDate, today: LocalDate) = day in from..to
    override val key: String get() = "$from$SEPARATOR$to"

    internal companion object {
        private const val SEPARATOR = "_"

        fun parse(key: String?): CustomPeriod? = runCatching {
            val (from, to) = key!!.split(SEPARATOR).map(LocalDate::parse)
            CustomPeriod(from, to)
        }.getOrNull()
    }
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

/** Uma coluna do gráfico. */
data class MuscleWeek(val start: LocalDate, val sets: MuscleSets,
    /** Meta semanal dos dias da coluna; nula nas colunas por mês, porque a meta é por semana, e nos dias sem registro. */
    val planned: BigDecimal? = null)

/** O que as colunas mostram: as últimas semanas do calendário ou o período escolhido, por semana ou por mês. */
enum class MuscleChart { LAST_WEEKS, PERIOD_WEEKS, PERIOD_MONTHS }

/** Um exercício que contribuiu com o grupo no período. */
data class MuscleContributor(val exerciseId: Long?, val name: String, val setCount: Int, val factor: Int, val isDirect: Boolean,
    val equivalentSets: BigDecimal)

data class MuscleOverview(
    val group: MuscleGroupId,
    /** Séries por semana no período. */
    val perWeek: MuscleSets,
    /** Séries equivalentes de uma volta do plano, conforme [PlanTargets]; nulo sem meta registrada no período. */
    val planned: BigDecimal?,
    /** Último dia com série direta em todo o histórico. */
    val lastDirect: LocalDate?,
)

/** UX-FB-60: as mesmas séries vistas por função. */
data class MuscleViewOverview(val view: MuscleView, val perWeek: MuscleSets, val planned: BigDecimal?)

/** Parte do grupo; [group] nulo reúne o que foi marcado só no principal ("sem subgrupo"). */
data class MusclePart(val group: MuscleGroupId?, val perWeek: MuscleSets)

data class MuscleDetail(
    val overview: MuscleOverview,
    /** Total no período, sem dividir por semana. */
    val total: MuscleSets,
    /** Séries por semana no período anterior de mesma duração; nulo se o histórico não o cobre inteiro. */
    val previousPerWeek: BigDecimal?,
    val chart: MuscleChart,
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
    private val targets: PlanTargets,
    private val hierarchy: MuscleHierarchy,
    private val today: LocalDate,
    private val zone: ZoneId,
    private val weekStart: WeekStart = WeekStart.DEFAULT,
) {
    private val days: Map<PerformedExercise, LocalDate> = java.util.IdentityHashMap<PerformedExercise, LocalDate>(performed.size)
        .apply { performed.forEach { put(it, TrainingDays.dayOf(it.startedAt, zone)) } }
    private val firstDay: LocalDate? = days.values.filter { !it.isAfter(today) }.minOrNull()

    /**
     * Semanas pelas quais dividir o período. Quem começou depois do início dele divide só pelo tempo desde o primeiro
     * treino, para a média não cair por dias em que ainda não usava o app; o mínimo é uma semana.
     */
    fun weeksIn(period: StatisticsPeriod): BigDecimal {
        val range = period.range(today)
        val start = maxOf(range.start, firstDay ?: today)
        return weeks(ChronoUnit.DAYS.between(start, minOf(range.endInclusive, today)) + 1)
    }

    private fun weeks(days: Long): BigDecimal = BigDecimal.valueOf(days.coerceAtLeast(7)).divide(BigDecimal.valueOf(7), 8, RoundingMode.HALF_UP)

    /** Grupos principais com séries no período ou nas metas dele, do maior volume para o menor. */
    fun overview(period: StatisticsPeriod): List<MuscleOverview> {
        val rows = inside(period.range(today))
        val roots = (rows.map { it.muscles } + targets.within(counted(period)).flatMap { (version, _) -> version.exercises.map { it.muscles } })
            .flatMapTo(LinkedHashSet()) { hierarchy.contributing(it).map(hierarchy::rootOf) }
        return roots.map { overview(it, period, rows) }
            .sortedWith(compareByDescending<MuscleOverview> { it.perWeek.total }.thenByDescending { it.planned ?: BigDecimal.ZERO }
                .thenBy(MuscleGroupId.order) { it.group })
    }

    /** Só as funções com alguma série ou meta no período, da maior para a menor. */
    fun views(period: StatisticsPeriod): List<MuscleViewOverview> {
        val rows = inside(period.range(today))
        val weeks = weeksIn(period)
        return MuscleView.entries.mapNotNull { view ->
            val sets = rows.fold(MuscleSets.ZERO) { sum, row ->
                val factor = view.contribution(row.muscles) ?: return@fold sum
                val sets = equivalent(row.sets.size, factor)
                sum + if (factor == MuscleParticipations.FULL || row.muscles.primary in view.members) MuscleSets(sets, BigDecimal.ZERO) else MuscleSets(BigDecimal.ZERO, sets)
            }
            val planned = targets.perWeek(counted(period)) { version -> version.exercises.sumOf { equivalent(it.targetSets, view.contribution(it.muscles) ?: 0) } }
            if (sets.total.signum() == 0 && (planned == null || planned.signum() == 0)) null else MuscleViewOverview(view, sets.perWeek(weeks), planned)
        }.sortedByDescending { it.perWeek.total }
    }

    fun detail(group: MuscleGroupId, period: StatisticsPeriod): MuscleDetail {
        val range = period.range(today)
        val rows = inside(range)
        val weeks = weeksIn(period)
        val direct = rows.filter { isDirect(it.muscles, group) }.mapTo(java.util.TreeSet()) { days.getValue(it) }
        val length = ChronoUnit.DAYS.between(range.start, range.endInclusive) + 1
        val before = range.start.minusDays(length)..range.start.minusDays(1)
        val (chart, columns) = if (period is CustomPeriod) columns(group, period, rows) else MuscleChart.LAST_WEEKS to lastWeeks(group)
        return MuscleDetail(
            overview = overview(group, period, rows),
            total = sum(rows, group),
            previousPerWeek = if (firstDay == null || firstDay.isAfter(before.start)) null
                else sum(inside(before), group).perWeek(weeks(length)).total,
            chart = chart,
            weeks = columns,
            parts = parts(group, rows, weeks),
            contributors = contributors(group, rows),
            directDaysPerWeek = BigDecimal.valueOf(direct.size.toLong()).divide(weeks, 4, RoundingMode.HALF_UP),
            averageInterval = if (direct.size < 2) null else
                BigDecimal.valueOf(ChronoUnit.DAYS.between(direct.first(), direct.last())).divide(BigDecimal.valueOf(direct.size - 1L), 4, RoundingMode.HALF_UP),
        )
    }

    /** Os dias pelos quais [weeksIn] divide: a meta usa os mesmos, para os dois números falarem do mesmo tempo. */
    private fun counted(period: StatisticsPeriod): ClosedRange<LocalDate> {
        val range = period.range(today)
        val end = minOf(range.endInclusive, today)
        return minOf(maxOf(range.start, firstDay ?: today), end)..end
    }

    /** Primeiro dia com meta, quando parte do período é anterior a ele; nulo se a comparação cobre tudo ou é com uma versão só. */
    fun targetsSince(period: StatisticsPeriod): LocalDate? =
        targets.since?.takeIf { targets.selected == null && counted(period).start.isBefore(it) }

    /** Semanas do calendário até hoje, sem relação com a janela escolhida. */
    private fun lastWeeks(group: MuscleGroupId): List<MuscleWeek> {
        val thisWeek = weekStart.weekOf(today)
        return (WEEKS - 1 downTo 0).map { ago ->
            val start = thisWeek.minusWeeks(ago.toLong())
            val range = start..minOf(start.plusDays(6), today)
            MuscleWeek(start, sum(inside(range), group), planned(group, range))
        }
    }

    /** O período escolhido inteiro, e só ele: as colunas somam o total. Períodos longos vão por mês, para caber na tela. */
    private fun columns(group: MuscleGroupId, period: CustomPeriod, rows: List<PerformedExercise>): Pair<MuscleChart, List<MuscleWeek>> {
        val byMonth = ChronoUnit.WEEKS.between(weekStart.weekOf(period.from), weekStart.weekOf(period.to)) >= MAX_WEEKS
        fun column(day: LocalDate) = if (byMonth) day.withDayOfMonth(1) else weekStart.weekOf(day)
        val sets = rows.groupBy { column(days.getValue(it)) }
        val columns = generateSequence(column(period.from)) { if (byMonth) it.plusMonths(1) else it.plusWeeks(1) }.takeWhile { !it.isAfter(period.to) }
            .map {
                val start = maxOf(it, period.from)
                val end = minOf(it.plusDays(6), period.to, today)
                MuscleWeek(start, sum(sets[it].orEmpty(), group), if (byMonth || start.isAfter(end)) null else planned(group, start..end))
            }.toList()
        return (if (byMonth) MuscleChart.PERIOD_MONTHS else MuscleChart.PERIOD_WEEKS) to columns
    }

    private fun overview(group: MuscleGroupId, period: StatisticsPeriod, rows: List<PerformedExercise>) = MuscleOverview(
        group, sum(rows, group).perWeek(weeksIn(period)), planned(group, counted(period)),
        performed.filter { isDirect(it.muscles, group) }.map(days::getValue).filter { !it.isAfter(today) }.maxOrNull())

    /** Uma volta completa pelas divisões do plano, na média do intervalo. */
    private fun planned(group: MuscleGroupId, range: ClosedRange<LocalDate>): BigDecimal? = targets.perWeek(range) { version: PlanVersion ->
        version.exercises.sumOf { equivalent(it.targetSets, hierarchy.contribution(it.muscles, group) ?: 0) }
    }

    private fun inside(range: ClosedRange<LocalDate>) = performed.filter { days.getValue(it) in range }

    /** UX-FB-56: direta é a série em que o músculo é o principal ou participa por inteiro, tanto quanto ele. */
    private fun isDirect(muscles: MuscleParticipations, group: MuscleGroupId): Boolean {
        val factor = hierarchy.contribution(muscles, group) ?: return false
        return factor == MuscleParticipations.FULL || muscles.primary.let { it == group || (it != null && hierarchy.parentOf(it) == group) }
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
            val factor = row.muscles.contribution(group) ?: return@fold sum
            val sets = equivalent(row.sets.size, factor)
            sum + if (row.muscles.primary == group || factor == MuscleParticipations.FULL) MuscleSets(sets, BigDecimal.ZERO) else MuscleSets(BigDecimal.ZERO, sets)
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
            }.sortedWith(compareByDescending<MuscleContributor> { it.equivalentSets }.thenBy(alphabetical()) { it.name })

    companion object {
        /** Semanas do gráfico, incluindo a atual. */
        const val WEEKS = 12

        /** Acima disso as colunas de um período escolhido são meses. */
        const val MAX_WEEKS = 26

        private fun equivalent(sets: Int, factor: Int): BigDecimal = BigDecimal.valueOf(sets.toLong() * factor, 2)
    }
}
