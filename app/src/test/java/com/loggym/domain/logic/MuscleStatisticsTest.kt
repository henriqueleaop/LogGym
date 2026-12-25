package com.loggym.domain.logic

import com.loggym.domain.logic.StatisticsFixtures.day
import com.loggym.domain.logic.StatisticsFixtures.done
import com.loggym.domain.logic.StatisticsFixtures.muscles
import com.loggym.domain.logic.StatisticsFixtures.plan
import com.loggym.domain.logic.StatisticsFixtures.sets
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
    private fun statistics(vararg rows: PerformedExercise, plan: Plan? = null, hierarchy: MuscleHierarchy = MuscleHierarchy.NATIVE,
        weekStart: WeekStart = WeekStart.MONDAY) = MuscleStatistics(rows.toList(), plan, hierarchy, today, ZoneOffset.UTC, weekStart)
    private fun same(expected: String, actual: BigDecimal?) =
        assertTrue("esperado $expected, veio $actual", actual != null && BigDecimal(expected).compareTo(actual) == 0)

    @Test fun directIsThePrimaryAndTheRestIsIndirect() {
        val stats = statistics(done(1, "12-23", 1, sets(4), press), done(1, "12-23", 2, sets(2), muscles(TRICEPS to 100)))
        val overview = stats.overview(StatisticsWindow.DAYS_7).associateBy { it.group }
        assertEquals(listOf(CHEST, TRICEPS), overview.keys.toList())
        same("4", overview.getValue(CHEST).perWeek.direct); same("0", overview.getValue(CHEST).perWeek.indirect)
        same("2", overview.getValue(TRICEPS).perWeek.direct); same("2", overview.getValue(TRICEPS).perWeek.indirect)
    }

    /** O grupo vale a maior participação entre os subgrupos, nunca a soma. */
    @Test fun groupTakesTheLargestSubgroupAndListsEachPart() {
        val detail = statistics(done(1, "12-23", 1, sets(4), row), done(1, "12-23", 2, sets(2), muscles(BACK to 100))).detail(BACK, StatisticsWindow.DAYS_7)
        same("6", detail.total.direct); same("0", detail.total.indirect)
        assertEquals(listOf(LATS, UPPER_BACK, null), detail.parts.map { it.group })
        same("4", detail.parts[0].perWeek.direct); same("2", detail.parts[1].perWeek.indirect); same("2", detail.parts[2].perWeek.direct)
        assertTrue(statistics(done(1, "12-23", 1, sets(4), press)).detail(CHEST, StatisticsWindow.DAYS_7).parts.isEmpty())
    }

    @Test fun zeroFactorNeverCountsEvenAsPrimary() {
        val stats = statistics(done(1, "12-23", 1, sets(4), MuscleParticipations(mapOf(CHEST to 0, TRICEPS to 100), CHEST)))
        assertEquals(listOf(TRICEPS), stats.overview(StatisticsWindow.DAYS_7).map { it.group })
        val chest = stats.detail(CHEST, StatisticsWindow.DAYS_7)
        same("0", chest.total.total); assertNull(chest.overview.lastDirect); assertTrue(chest.contributors.isEmpty())
        same("4", stats.detail(TRICEPS, StatisticsWindow.DAYS_7).total.indirect)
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
        val lap = plan(listOf(press to 4, row to 3), listOf(press to 2))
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

    @Test fun nothingWithoutWorkoutsOrPlan() {
        assertTrue(statistics().overview(StatisticsWindow.DAYS_30).isEmpty())
        same("0", statistics().detail(CHEST, StatisticsWindow.DAYS_30).total.total)
    }
}
