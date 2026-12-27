package com.loggym.domain.logic

import com.loggym.domain.logic.StatisticsFixtures.at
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
import java.time.ZoneId
import java.time.ZoneOffset

/** UX-FB-40: cada período é comparado com a meta que valia nele. Hoje é quarta-feira, 23/12/2026. */
class PlanTargetsTest {
    private val back = muscles(BACK to 100)
    private val ten = version(1, "12-01", "12-15", back to 10)
    private val fifteen = version(2, "12-15", null, back to 15)
    private fun targets(vararg versions: PlanVersion, selected: Long? = null) = PlanTargets(versions.toList(), ZoneOffset.UTC, selected)
    private fun PlanTargets.sets(from: String, to: String) = perWeek(day(from)..day(to)) { it.totalSets.toBigDecimal() }
    private fun same(expected: String, actual: BigDecimal?) =
        assertTrue("esperado $expected, veio $actual", actual != null && BigDecimal(expected).compareTo(actual) == 0)

    /** O caso que motivou a regra: 10 séries de costas viram 15, e o passado continua comparado com 10. */
    @Test fun raisingTheTargetDoesNotRewriteThePast() {
        val before = targets(ten.copy(endedAt = null)).sets("12-01", "12-14")
        val after = targets(ten, fifteen)
        same("10", before); same("10", after.sets("12-01", "12-14")); same("15", after.sets("12-15", "12-23"))
    }

    @Test fun mixedPeriodIsWeightedByTheDaysOfEachTarget() {
        same("12.5", targets(ten, fifteen).sets("12-08", "12-21"))
        same("14", targets(ten, fifteen).sets("12-13", "12-22"))
    }

    /** No dia da mudança vale a versão do fim do dia; a que começou e acabou no mesmo dia não chega a valer. */
    @Test fun changeDayBelongsToTheVersionInForceAtItsEnd() {
        same("15", targets(ten, fifteen).sets("12-15", "12-15"))
        val brief = version(2, "12-15", "12-15", back to 40)
        val last = version(3, "12-15", null, back to 15)
        val all = targets(ten, brief, last)
        assertEquals(listOf(3L, 1L), all.spans.map { it.version.id }); same("15", all.sets("12-15", "12-16"))
        assertEquals(day("12-01") to day("12-14"), all.spans.last().let { it.from to it.to })
    }

    @Test fun daysWithoutAVersionLeaveTheAverageInsteadOfCountingAsZero() {
        val later = version(2, "12-20", null, back to 20)
        val all = targets(ten, later)
        assertNull(all.sets("12-15", "12-19")); assertNull(all.sets("11-01", "11-30")); assertNull(targets().sets("12-01", "12-23"))
        same("10", all.sets("11-01", "12-17"))
        same("15", all.sets("12-14", "12-20"))
        assertEquals(day("12-01"), all.since); assertNull(targets().since)
    }

    @Test fun chosenVersionIsUsedForAnyPeriodAndAMissingOneFallsBack() {
        val chosen = targets(ten, fifteen, selected = 1)
        assertEquals(1L, chosen.selected?.version?.id); same("10", chosen.sets("12-15", "12-23")); same("10", chosen.sets("01-01", "01-31"))
        val missing = targets(ten, fifteen, selected = 99)
        assertNull(missing.selected); same("15", missing.sets("12-15", "12-23"))
    }

    @Test fun daysFollowTheDeviceZone() {
        // 15/12 às 01:00 em UTC ainda é 14/12 em Brasília.
        val early = java.time.Instant.parse("2026-12-15T01:00:00Z")
        val versions = listOf(ten.copy(endedAt = early), fifteen.copy(startedAt = early))
        assertEquals(day("12-14"), PlanTargets(versions, ZoneId.of("America/Sao_Paulo")).spans.first().from)
        assertEquals(day("12-15"), PlanTargets(versions, ZoneOffset.UTC).spans.first().from)
    }

    private fun statistics(vararg versions: PlanVersion, selected: Long? = null, rows: List<PerformedExercise> = listOf(done(1, "12-01", 1, sets(8), back))) =
        MuscleStatistics(rows, targets(*versions, selected = selected), MuscleHierarchy.NATIVE, day("12-23"), ZoneOffset.UTC)
    private fun custom(from: String, to: String) = CustomPeriod(day(from), day(to))

    /** A meta usa os mesmos dias da média: sem dias futuros nem anteriores ao primeiro treino. */
    @Test fun planUsesTheSameDaysAsTheAverage() {
        val future = statistics(ten, fifteen).overview(custom("12-08", "12-31")).single()
        // 08 a 14 com 10 e 15 a 23 com 15; os dias depois de hoje não entram.
        assertEquals(0, BigDecimal("12.8125").compareTo(future.planned))
        val old = version(1, "11-01", "12-15", back to 10)
        val late = statistics(old, fifteen, rows = listOf(done(1, "12-08", 1, sets(8), back))).overview(custom("11-01", "12-21")).single()
        same("12.5", late.planned)
    }

    @Test fun chartShowsTheTargetOfEachWeekAndNoneByMonth() {
        val weeks = statistics(ten, fifteen).detail(BACK, StatisticsWindow.DAYS_30).weeks.associate { it.start to it.planned }
        assertNull(weeks[day("11-23")])
        same("10", weeks[day("12-07")]); same("15", weeks[day("12-21")])
        // 14/12 com 10 e 15 a 20/12 com 15.
        same("14.2857", weeks[day("12-14")])
        assertTrue(statistics(ten, fifteen).detail(BACK, custom("01-01", "12-23")).weeks.all { it.planned == null })
        assertTrue(statistics(ten, fifteen, selected = 1).detail(BACK, StatisticsWindow.DAYS_30).weeks.all { it.planned!!.compareTo(BigDecimal.TEN) == 0 })
    }

    @Test fun recordStartIsReportedOnlyWhenPartOfThePeriodPrecedesIt() {
        val rows = listOf(done(1, "11-01", 1, sets(8), back))
        assertEquals(day("12-01"), statistics(ten, fifteen, rows = rows).targetsSince(StatisticsWindow.DAYS_30))
        assertNull(statistics(ten, fifteen, rows = rows).targetsSince(StatisticsWindow.DAYS_14))
        assertNull(statistics(ten, fifteen, selected = 1, rows = rows).targetsSince(StatisticsWindow.DAYS_30))
        assertNull(statistics(rows = rows).targetsSince(StatisticsWindow.DAYS_30))
    }

    /** Um grupo só do plano antigo aparece no período em que ele valeu, e não depois. */
    @Test fun untrainedGroupsComeFromTheVersionsOfThePeriod() {
        val legs = version(1, "12-01", "12-15", muscles(QUADS to 100) to 6)
        val stats = statistics(legs, fifteen, rows = listOf(done(1, "12-01", 1, sets(1), muscles(CHEST to 100))))
        assertEquals(setOf(CHEST, QUADS), stats.overview(custom("12-01", "12-10")).map { it.group }.toSet())
        assertEquals(listOf(BACK), stats.overview(custom("12-16", "12-23")).map { it.group })
        assertEquals(at("12-15"), legs.endedAt)
    }
}
