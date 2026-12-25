package com.loggym.domain.logic

import com.loggym.domain.logic.StatisticsFixtures.day
import com.loggym.domain.logic.StatisticsFixtures.done
import com.loggym.domain.logic.StatisticsFixtures.muscles
import com.loggym.domain.logic.StatisticsFixtures.planned
import com.loggym.domain.logic.StatisticsFixtures.session
import com.loggym.domain.logic.StatisticsFixtures.sets
import com.loggym.domain.model.*
import com.loggym.domain.model.MuscleGroup.*
import org.junit.Assert.*
import org.junit.Test
import java.time.ZoneOffset

/** UX-FB-35: previsto × feito. Hoje é quarta-feira, 23/12/2026; a semana começou na segunda, 21. */
class PlanAdherenceTest {
    private fun of(period: PlanPeriod, sessions: List<SessionSummary>, planned: List<Pair<Long, PlannedExercise>>, performed: List<PerformedExercise>,
        weekStart: WeekStart = WeekStart.MONDAY) = PlanAdherence.ofPeriod(period, sessions, planned.map { SessionPlannedExercise(it.first, it.second) }, performed,
        MuscleHierarchy.NATIVE, day("12-23"), ZoneOffset.UTC, weekStart)

    @Test fun setsAreCappedAtTheTargetAndExtrasDoNotHelpAnotherExercise() {
        val result = PlanAdherence.ofSession(1, listOf(planned(1, 10, 3), planned(2, 20, 4)),
            listOf(done(1, "12-22", 10, sets(5), planned = 1), done(1, "12-22", 20, sets(2), planned = 2)))!!
        assertEquals(7 to 5, result.planned to result.done)
        assertEquals(listOf(20L), result.missing.map { it.planned.exerciseId })
    }

    @Test fun substituteCountsTogetherWithTheOriginal() {
        val result = PlanAdherence.ofSession(1, listOf(planned(1, 10, 4)), listOf(done(1, "12-22", 10, sets(1), planned = 1), done(1, "12-22", 30, sets(3), planned = 1)))!!
        assertEquals(4, result.done); assertEquals(listOf("E30"), result.items.single().replacements); assertTrue(result.added.isEmpty())
    }

    @Test fun addedExerciseIsListedAndNeverCounts() {
        val result = PlanAdherence.ofSession(1, listOf(planned(1, 10, 4)), listOf(done(1, "12-22", 40, sets(4))))!!
        assertEquals(0, result.done); assertEquals(listOf("E40"), result.added)
    }

    @Test fun missingDataIsNotZero() {
        assertNull(PlanAdherence.ofSession(1, emptyList(), listOf(done(1, "12-22", 10, sets(3)))))
        val old = of(PlanPeriod.THIS_WEEK, listOf(session(1, "12-22")), emptyList(), listOf(done(1, "12-22", 10, sets(3))))
        assertNull(old.total); assertEquals(1, old.sessionsWithoutData); assertTrue(old.sessions.isEmpty())
        val none = of(PlanPeriod.THIS_WEEK, emptyList(), emptyList(), emptyList())
        assertNull(none.total); assertEquals(0, none.sessionsWithoutData)
    }

    /** Abdominal do Legs feito no Push da mesma semana: a semana conta, o treino do Legs continua mostrando a falta. */
    @Test fun workDoneAheadInTheSameWeekCompensates() {
        val planned = listOf(1L to planned(1, 10, 3), 2L to planned(2, 20, 3), 2L to planned(3, 50, 2))
        val performed = listOf(done(1, "12-21", 10, sets(3), planned = 1), done(1, "12-21", 50, sets(2)), done(2, "12-22", 20, sets(3), planned = 2))
        val week = of(PlanPeriod.THIS_WEEK, listOf(session(1, "12-21"), session(2, "12-22")), planned, performed)
        assertEquals(PlannedCount(8, 8), week.total); assertTrue(week.skipped.isEmpty())
        assertEquals(listOf(2L to 3, 1L to 3), week.sessions.map { it.first.id to it.second.done })
    }

    @Test fun workInAnotherWeekDoesNotCompensate() {
        val planned = listOf(1L to planned(1, 10, 3), 2L to planned(2, 50, 2))
        val performed = listOf(done(1, "12-20", 10, sets(3), planned = 1), done(1, "12-20", 50, sets(2)))
        val sessions = listOf(session(1, "12-20"), session(2, "12-22"))
        val weeks = of(PlanPeriod.FOUR_WEEKS, sessions, planned, performed)
        assertEquals(PlannedCount(5, 3), weeks.total); assertEquals(listOf(SkippedExercise("E50", 1, 1)), weeks.skipped)
        // Com a semana começando no domingo, dia 20 e dia 22 são a mesma semana.
        assertEquals(PlannedCount(5, 5), of(PlanPeriod.FOUR_WEEKS, sessions, planned, performed, WeekStart.SUNDAY).total)
    }

    /** Previsto em duas divisões: as séries a mais de uma cobrem a outra, mas só até onde alcançam. */
    @Test fun sameExerciseInTwoWorkoutsIsSummedInTheWeek() {
        val planned = listOf(1L to planned(1, 10, 3), 2L to planned(2, 10, 3))
        val sessions = listOf(session(1, "12-21"), session(2, "12-22"))
        val covered = of(PlanPeriod.THIS_WEEK, sessions, planned, listOf(done(1, "12-21", 10, sets(5), planned = 1)))
        assertEquals(PlannedCount(6, 5), covered.total); assertTrue(covered.skipped.isEmpty())
        val missed = of(PlanPeriod.THIS_WEEK, sessions, planned, listOf(done(1, "12-21", 10, sets(3), planned = 1)))
        assertEquals(PlannedCount(6, 3), missed.total); assertEquals(listOf(SkippedExercise("E10", 1, 2)), missed.skipped)
    }

    @Test fun periodStartsAtTheWeekAndPartialWorkoutsCount() {
        val planned = listOf(1L to planned(1, 10, 3), 2L to planned(2, 10, 3), 3L to planned(3, 10, 3))
        val sessions = listOf(session(1, "11-30"), session(2, "11-29"), session(3, "12-21", partial = true))
        assertEquals(PlannedCount(3, 0), of(PlanPeriod.THIS_WEEK, sessions, planned, emptyList()).total)
        assertEquals(PlannedCount(6, 0), of(PlanPeriod.FOUR_WEEKS, sessions, planned, emptyList()).total)
        assertEquals(PlannedCount(9, 0), of(PlanPeriod.TWELVE_WEEKS, sessions, planned, emptyList()).total)
    }

    @Test fun musclesUseOnlyThePrimaryGroupAndSwapsAreCounted() {
        val planned = listOf(1L to planned(1, 10, 3, muscles(LATS to 100, BICEPS to 50)), 1L to planned(2, 20, 2), 2L to planned(3, 10, 3, muscles(LATS to 100)))
        val performed = listOf(done(1, "12-21", 30, sets(3), planned = 1), done(2, "12-22", 30, sets(1), planned = 3), done(2, "12-22", 60, sets(1)))
        val week = of(PlanPeriod.THIS_WEEK, listOf(session(1, "12-21"), session(2, "12-22")), planned, performed)
        assertEquals(listOf(BACK to PlannedCount(6, 4), null to PlannedCount(2, 0)), week.muscles.map { it.group to it.count })
        assertEquals(listOf(ExerciseSwap("E10", "E30", 2)), week.swaps); assertEquals(listOf(AddedExercise("E60", 1)), week.added)
    }

    @Test fun percentNeverRoundsUpToComplete() {
        assertEquals(listOf(99, 100, 0, 0), listOf(PlannedCount(200, 199), PlannedCount(3, 3), PlannedCount(3, 0), PlannedCount(0, 0)).map { it.percent })
    }
}
