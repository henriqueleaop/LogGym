package com.loggym.domain.logic

import com.loggym.domain.logic.StatisticsFixtures.day
import com.loggym.domain.logic.StatisticsFixtures.done
import com.loggym.domain.logic.StatisticsFixtures.muscles
import com.loggym.domain.logic.StatisticsFixtures.sets
import com.loggym.domain.logic.StatisticsFixtures.version
import com.loggym.domain.model.*
import com.loggym.domain.model.MuscleGroup.*
import org.junit.Assert.*
import org.junit.Test
import java.math.BigDecimal
import java.time.ZoneOffset

/** UX-FB-35: séries por músculo. Hoje é quarta-feira, 23/12/2026. */
class MuscleStatisticsTest {
    private val today = day("12-23")
    private val press = muscles(CHEST to 100, TRICEPS to 50)
    private val row = muscles(LATS to 100, UPPER_BACK to 50, BICEPS to 50)
    private fun statistics(vararg rows: PerformedExercise, plan: PlanVersion? = null, hierarchy: MuscleHierarchy = MuscleHierarchy.NATIVE,
        weekStart: WeekStart = WeekStart.MONDAY) = MuscleStatistics(rows.toList(), PlanTargets(listOfNotNull(plan), ZoneOffset.UTC), hierarchy, today, ZoneOffset.UTC, weekStart)
    private fun same(expected: String, actual: BigDecimal?) =
        assertTrue("esperado $expected, veio $actual", actual != null && BigDecimal(expected).compareTo(actual) == 0)

    @Test fun directIsThePrimaryAndTheRestIsIndirect() {
        val stats = statistics(done(1, "12-23", 1, sets(4), press), done(1, "12-23", 2, sets(2), muscles(TRICEPS to 100)))
        val overview = stats.overview(StatisticsWindow.DAYS_7).associateBy { it.group }
        assertEquals(listOf(CHEST, TRICEPS), overview.keys.toList())
        same("4", overview.getValue(CHEST).perWeek.direct); same("0", overview.getValue(CHEST).perWeek.indirect)
        same("2", overview.getValue(TRICEPS).perWeek.direct); same("2", overview.getValue(TRICEPS).perWeek.indirect)
    }

    /** UX-FB-56: no agachamento o glúteo trabalha tanto quanto o quadríceps; com 0,99 já é indireto. */
    @Test fun fullParticipationIsDirectEvenWhenNotThePrimary() {
        val squat = muscles(VASTI to 100, GLUTE_MAX to 100, ADDUCTORS to 50)
        val stats = statistics(done(1, "12-21", 1, sets(4), squat, name = "Agachamento"), done(2, "12-23", 2, sets(2), muscles(VASTI to 100, GLUTE_MAX to 99), name = "Leg press"))
        val glutes = stats.detail(GLUTES, StatisticsWindow.DAYS_7)
        same("4", glutes.total.direct); same("1.98", glutes.total.indirect)
        same("4", glutes.parts.single().perWeek.direct); same("1.98", glutes.parts.single().perWeek.indirect)
        same("1", glutes.directDaysPerWeek); assertEquals(day("12-21"), glutes.overview.lastDirect)
        assertEquals(listOf("Agachamento" to true, "Leg press" to false), glutes.contributors.map { it.name to it.isDirect })
        same("2", stats.detail(ADDUCTORS, StatisticsWindow.DAYS_7).total.indirect); assertNull(stats.detail(ADDUCTORS, StatisticsWindow.DAYS_7).overview.lastDirect)
    }

    /** O principal continua direto com fator menor, e o grupo sem subgrupo segue a mesma regra. */
    @Test fun primaryBelowFullStaysDirectAndGroupWithoutSubgroupFollowsTheRule() {
        val stats = statistics(done(1, "12-23", 1, sets(5), MuscleParticipations(mapOf(CHEST to 80, BACK to 100, SHOULDERS to 50), CHEST)), done(1, "12-23", 2, sets(1), row))
        same("4", stats.detail(CHEST, StatisticsWindow.DAYS_7).total.direct)
        val back = stats.detail(BACK, StatisticsWindow.DAYS_7)
        same("5", back.parts.single { it.group == null }.perWeek.direct); same("0", back.parts.single { it.group == null }.perWeek.indirect)
        same("2.5", stats.detail(SHOULDERS, StatisticsWindow.DAYS_7).total.indirect)
    }

    /** O grupo vale a maior participação entre os subgrupos, nunca a soma. */
    @Test fun groupTakesTheLargestSubgroupAndListsEachPart() {
        val detail = statistics(done(1, "12-23", 1, sets(4), row), done(1, "12-23", 2, sets(2), muscles(BACK to 100))).detail(BACK, StatisticsWindow.DAYS_7)
        same("6", detail.total.direct); same("0", detail.total.indirect)
        assertEquals(listOf(LATS, UPPER_BACK, null), detail.parts.map { it.group })
        same("4", detail.parts[0].perWeek.direct); same("2", detail.parts[1].perWeek.indirect); same("2", detail.parts[2].perWeek.direct)
        assertTrue(statistics(done(1, "12-23", 1, sets(4), press)).detail(CHEST, StatisticsWindow.DAYS_7).parts.isEmpty())
    }

    /**
     * UX-FB-60: quatro anos de treino com o catálogo inteiro. O grupo recebe, em cada série, a maior participação entre os subgrupos,
     * recalculada aqui de outro jeito; a ordem dos registros não importa, e a conta cabe folgada no tempo de abrir a tela.
     */
    @Test fun fourYearsOfWorkoutsStayExactAndFast() {
        val profiles = com.loggym.data.seed.NativeExercises.all.map { it.muscles }
        val rows = (0 until 1_000).flatMap { session -> (0 until 7).map { i -> val n = session * 7 + i
            done(session + 1L, "12-23", n % profiles.size + 1L, sets(4), profiles[n % profiles.size]).copy(startedAt = today.minusDays(session * 14L / 10).atTime(12, 0).toInstant(ZoneOffset.UTC)) } }
        val period = CustomPeriod(today.minusYears(4), today); val stats = statistics(*rows.toTypedArray())
        lateinit var overview: List<MuscleOverview>; lateinit var views: List<MuscleViewOverview>
        val millis = kotlin.system.measureTimeMillis { overview = stats.overview(period); views = stats.views(period); overview.forEach { stats.detail(it.group, period) } }
        assertTrue("levou $millis ms", millis < 5_000)
        val roots = MuscleGroup.entries.filter { it.parent == null }
        for (group in roots) {
            val total = rows.sumOf { row -> 4 * (row.muscles.factors.filterKeys { it == group || (it as MuscleGroup).parent == group }.values.maxOrNull() ?: 0) }
            val detail = stats.detail(group, period)
            same(BigDecimal.valueOf(total.toLong(), 2).toPlainString(), detail.total.total)
            assertEquals(0, detail.total.total.compareTo(detail.total.direct + detail.total.indirect))
        }
        val shuffled = statistics(*rows.shuffled(java.util.Random(7)).toTypedArray())
        assertEquals(overview.associate { it.group to it.perWeek }, shuffled.overview(period).associate { it.group to it.perWeek })
        assertEquals(views.map { it.view to it.perWeek }, shuffled.views(period).map { it.view to it.perWeek })
    }

    @Test fun zeroFactorNeverCountsEvenAsPrimary() {
        val stats = statistics(done(1, "12-23", 1, sets(4), MuscleParticipations(mapOf(CHEST to 0, TRICEPS to 100), CHEST)))
        assertEquals(listOf(TRICEPS), stats.overview(StatisticsWindow.DAYS_7).map { it.group })
        val chest = stats.detail(CHEST, StatisticsWindow.DAYS_7)
        same("0", chest.total.total); assertNull(chest.overview.lastDirect); assertTrue(chest.contributors.isEmpty())
        same("4", stats.detail(TRICEPS, StatisticsWindow.DAYS_7).total.direct)
    }

    @Test fun customSubgroupCountsInItsParent() {
        val id = CustomMuscleGroupId.new()
        val stats = statistics(done(1, "12-23", 1, sets(3), muscles(id to 100)), hierarchy = MuscleHierarchy(listOf(CustomMuscleGroup(id, "Soleo", parent = CALVES))))
        same("3", stats.detail(CALVES, StatisticsWindow.DAYS_7).total.direct)
        assertEquals(listOf(CALVES), stats.overview(StatisticsWindow.DAYS_7).map { it.group })
    }

    /** A janela inclui hoje: 7 dias vão de 17 a 23/12. */
    @Test fun windowEdges() {
        val stats = statistics(done(1, "12-17", 1, sets(1), press), done(2, "12-16", 1, sets(10), press), done(3, "11-01", 1, sets(5), press))
        same("1", stats.detail(CHEST, StatisticsWindow.DAYS_7).total.direct)
        same("11", stats.detail(CHEST, StatisticsWindow.DAYS_14).total.direct)
    }

    /** Quem começou há dez dias divide por dez dias, não por trinta; o mínimo é uma semana. */
    @Test fun averageUsesTheTimeSinceTheFirstWorkout() {
        val recent = statistics(done(1, "12-14", 1, sets(10), press))
        assertEquals("7", SessionMetrics.formatAverage(recent.overview(StatisticsWindow.DAYS_30).first().perWeek.direct))
        same("10", statistics(done(1, "12-22", 1, sets(10), press)).overview(StatisticsWindow.DAYS_30).first().perWeek.direct)
        val old = statistics(done(1, "10-01", 1, sets(1), press), done(2, "12-23", 1, sets(30), press))
        assertEquals("7", SessionMetrics.formatAverage(old.overview(StatisticsWindow.DAYS_30).first().perWeek.direct))
    }

    @Test fun planLapSumsEveryWorkoutAndShowsUntrainedGroups() {
        val lap = version(1, "12-01", null, press to 4, row to 3, press to 2)
        val overview = statistics(done(1, "12-23", 1, sets(1), press), plan = lap).overview(StatisticsWindow.DAYS_7).associateBy { it.group }
        same("6", overview.getValue(CHEST).planned); same("3", overview.getValue(TRICEPS).planned)
        same("3", overview.getValue(BACK).planned); same("0", overview.getValue(BACK).perWeek.total); assertNull(overview.getValue(BACK).lastDirect)
        assertNull(statistics(done(1, "12-23", 1, sets(1), press)).overview(StatisticsWindow.DAYS_7).first().planned)
    }

    /** Sem histórico para o período anterior inteiro não há comparação: seria com semanas em que não havia registro. */
    @Test fun previousPeriodNeedsFullCoverage() {
        fun previous(first: String) = statistics(done(1, first, 1, sets(1), press), done(2, "12-15", 1, sets(4), press), done(3, "12-20", 1, sets(6), press))
            .detail(CHEST, StatisticsWindow.DAYS_7).previousPerWeek
        same("5", previous("12-10")); assertNull(previous("12-11"))
        same("4", previous("12-09"))
    }

    @Test fun weeksFollowTheChosenStartAndEndInTheCurrentOne() {
        val rows = arrayOf(done(1, "12-20", 1, sets(2), press), done(2, "12-21", 1, sets(3), press))
        val monday = statistics(*rows).detail(CHEST, StatisticsWindow.DAYS_7).weeks
        assertEquals(12, monday.size); assertEquals(day("12-21"), monday.last().start)
        same("3", monday.last().sets.total); same("2", monday[10].sets.total)
        same("5", statistics(*rows, weekStart = WeekStart.SUNDAY).detail(CHEST, StatisticsWindow.DAYS_7).weeks.last().sets.total)
    }

    @Test fun frequencyCountsOnlyDirectDays() {
        val detail = statistics(done(1, "12-17", 1, sets(1), press), done(1, "12-17", 3, sets(1), press), done(2, "12-19", 2, sets(1), muscles(BICEPS to 100, CHEST to 50)),
            done(3, "12-23", 1, sets(1), press)).detail(CHEST, StatisticsWindow.DAYS_7)
        same("2", detail.directDaysPerWeek); same("6", detail.averageInterval); assertEquals(today, detail.overview.lastDirect)
        assertNull(statistics(done(1, "12-23", 1, sets(1), press)).detail(CHEST, StatisticsWindow.DAYS_7).averageInterval)
    }

    @Test fun contributorsJoinSessionsOfTheSameExercise() {
        val contributors = statistics(done(1, "12-20", 1, sets(2), press, name = "Antigo"), done(2, "12-23", 1, sets(3), press, name = "Supino"),
            done(2, "12-23", 2, sets(2), muscles(TRICEPS to 100), partial = true, name = "Corda")).detail(TRICEPS, StatisticsWindow.DAYS_7).contributors
        assertEquals(listOf("Supino", "Corda"), contributors.map { it.name })
        assertEquals(listOf(5, 50, false), contributors[0].let { listOf(it.setCount, it.factor, it.isDirect) }); same("2.5", contributors[0].equivalentSets)
        assertEquals(listOf(2, 100, true), contributors[1].let { listOf(it.setCount, it.factor, it.isDirect) })
    }

    private fun custom(from: String, to: String) = CustomPeriod(day(from), day(to))

    /** As duas pontas entram, a média divide pelas semanas do período e o anterior tem a mesma duração. */
    @Test fun customPeriodUsesOnlyItsDays() {
        val stats = statistics(done(1, "10-01", 1, sets(1), press), done(7, "10-26", 1, sets(2), press), done(2, "11-02", 1, sets(4), press), done(3, "11-08", 1, sets(2), press),
            done(4, "11-09", 1, sets(3), press), done(5, "11-22", 1, sets(5), press), done(6, "11-23", 1, sets(9), press))
        val detail = stats.detail(CHEST, custom("11-09", "11-22"))
        same("8", detail.total.direct); same("4", detail.overview.perWeek.direct); same("4", detail.overview.perWeek.total)
        // 26/10 a 08/11: 8 séries em duas semanas, com treinos nas duas pontas.
        same("4", detail.previousPerWeek)
        assertEquals(listOf(8), detail.contributors.map { it.setCount })
        same("1", detail.directDaysPerWeek); same("13", detail.averageInterval)
        // A última série direta é a de todo o histórico, não a do período.
        assertEquals(day("11-23"), detail.overview.lastDirect)
        same("4", stats.overview(custom("11-09", "11-22")).first { it.group == CHEST }.perWeek.direct)
        assertTrue(stats.overview(custom("11-10", "11-21")).isEmpty())
    }

    /** Menos de uma semana vale uma semana; dias antes do primeiro treino ou depois de hoje não diluem a média. */
    @Test fun customAverageIgnoresDaysWithoutTheApp() {
        val stats = statistics(done(1, "12-10", 1, sets(4), press), done(2, "12-20", 1, sets(6), press))
        same("6", stats.detail(CHEST, custom("12-20", "12-20")).overview.perWeek.direct)
        same("5", stats.detail(CHEST, custom("10-01", "12-23")).overview.perWeek.direct)
        same("5", stats.detail(CHEST, custom("12-10", "12-31")).overview.perWeek.direct)
        assertNull(stats.detail(CHEST, custom("12-20", "12-20").copy(from = day("12-12"))).previousPerWeek)
        val empty = stats.detail(CHEST, custom("01-01", "01-31"))
        same("0", empty.total.total); assertTrue(empty.contributors.isEmpty()); assertNull(empty.averageInterval)
    }

    /** As colunas cobrem só o período e somam o total dele. */
    @Test fun customChartCoversExactlyThePeriod() {
        val stats = statistics(done(1, "11-02", 1, sets(7), press), done(2, "11-04", 1, sets(2), press), done(3, "11-15", 1, sets(3), press), done(4, "11-18", 1, sets(4), press),
            done(5, "11-19", 1, sets(8), press))
        // 04/11 é quarta; as semanas começam na segunda.
        val detail = stats.detail(CHEST, custom("11-04", "11-18"))
        assertEquals(MuscleChart.PERIOD_WEEKS, detail.chart)
        assertEquals(listOf("11-04", "11-09", "11-16").map(::day), detail.weeks.map { it.start })
        listOf("2", "3", "4").zip(detail.weeks).forEach { (expected, week) -> same(expected, week.sets.total) }
        same("9", detail.total.total)
        assertEquals(MuscleChart.LAST_WEEKS, stats.detail(CHEST, StatisticsWindow.DAYS_90).chart)
    }

    @Test fun longPeriodsAreShownByMonth() {
        val stats = statistics(done(1, "01-20", 1, sets(2), press), done(2, "12-01", 1, sets(3), press), done(3, "12-23", 1, sets(4), press))
        val detail = stats.detail(CHEST, custom("01-15", "12-23"))
        assertEquals(MuscleChart.PERIOD_MONTHS, detail.chart); assertEquals(12, detail.weeks.size)
        assertEquals(day("01-15"), detail.weeks.first().start); same("2", detail.weeks.first().sets.total); same("7", detail.weeks.last().sets.total)
        same("0", detail.weeks[5].sets.total); same("9", detail.total.total)
        // 26 semanas do calendário ainda cabem; 27 já não.
        assertEquals(26, stats.detail(CHEST, custom("06-29", "12-23")).weeks.size)
        assertEquals(MuscleChart.PERIOD_MONTHS, stats.detail(CHEST, custom("06-28", "12-23")).chart)
    }

    @Test fun periodKeysReadBackAndInvalidOnesFallToTheDefault() {
        (StatisticsWindow.entries + custom("11-04", "11-18")).forEach { assertEquals(it, StatisticsPeriod.parse(it.key)) }
        listOf(null, "", "DAYS_8", "2026-11-04", "2026-11-18_2026-11-04", "2026-13-01_2026-13-02").forEach { assertEquals(it, StatisticsWindow.DAYS_30, StatisticsPeriod.parse(it)) }
        assertEquals("O início vem depois do fim.", assertThrows(IllegalArgumentException::class.java) { custom("11-18", "11-04") }.message)
    }

    @Test fun nothingWithoutWorkoutsOrPlan() {
        assertTrue(statistics().overview(StatisticsWindow.DAYS_30).isEmpty())
        same("0", statistics().detail(CHEST, StatisticsWindow.DAYS_30).total.total)
    }

    /** UX-FB-60: cada série entra uma vez na função, com a maior participação; o que é direto segue a mesma regra dos grupos. */
    @Test fun functionViewsTakeTheLargestMemberOncePerSet() {
        val curl = muscles(BICEPS to 100, BRACHIALIS to 100, BRACHIORADIALIS to 50); val pull = muscles(LATS to 100, BICEPS to 50, BRACHIALIS to 50, RHOMBOIDS to 50, TRAPS_MID_LOWER to 50)
        val hinge = muscles(HAMSTRINGS_BIARTICULAR to 100, GLUTE_MAX to 100, ADDUCTOR_MAGNUS to 50, LOWER_BACK to 50)
        val stats = statistics(done(1, "12-23", 1, sets(3), curl), done(1, "12-23", 2, sets(4), pull), done(1, "12-23", 3, sets(2), hinge), done(1, "12-23", 4, sets(5), muscles(BACK to 100)),
            plan = version(1, "12-01", null, curl to 3, pull to 4))
        val views = stats.views(StatisticsWindow.DAYS_7).associateBy { it.view }
        same("3", views.getValue(MuscleView.ELBOW_FLEXORS).perWeek.direct); same("2", views.getValue(MuscleView.ELBOW_FLEXORS).perWeek.indirect); same("5", views.getValue(MuscleView.ELBOW_FLEXORS).planned)
        same("2", views.getValue(MuscleView.SCAPULAR_RETRACTORS).perWeek.indirect); same("2", views.getValue(MuscleView.HIP_EXTENSORS).perWeek.direct); same("1", views.getValue(MuscleView.CORE).perWeek.total)
        assertFalse("Sem série nem meta não aparece", MuscleView.HIP_ABDUCTORS in views.keys)
        // Os grupos não mudam por causa das funções.
        same("5", stats.overview(StatisticsWindow.DAYS_7).single { it.group == BICEPS }.perWeek.total)
    }
}
