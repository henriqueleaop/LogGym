package com.loggym.domain.logic

import com.loggym.domain.model.SessionSummary
import org.junit.Assert.*
import org.junit.Test
import java.time.Duration
import java.time.Instant

class HistoryStatisticsTest {
    private val now = Instant.parse("2026-12-04T12:00:00Z")
    private fun session(id: Long, startedAt: Instant, seconds: Long? = 3_600) =
        SessionSummary(id, "Plano", "Divisão $id", startedAt, seconds?.let { startedAt.plusSeconds(it) })

    @Test fun emptyHistoryHasNoAverageNorLastSession() {
        val overview = HistoryStatistics.overview(emptyList(), now)
        assertEquals(0, overview.completedCount); assertEquals(0, overview.lastSevenDays); assertEquals(0, overview.lastThirtyDays)
        assertNull(overview.averageDurationSeconds); assertNull(overview.lastSession)
    }

    @Test fun movingWindowsIncludeTheirExactLimitsAndExcludeFutureStarts() {
        val sessions = listOf(
            session(1, now),
            session(2, now.minus(Duration.ofDays(7))),
            session(3, now.minus(Duration.ofDays(7)).minusMillis(1)),
            session(4, now.minus(Duration.ofDays(30))),
            session(5, now.minus(Duration.ofDays(30)).minusMillis(1)),
            session(6, now.plusSeconds(1)),
        )
        val overview = HistoryStatistics.overview(sessions, now)
        assertEquals(6, overview.completedCount)
        assertEquals(2, overview.lastSevenDays)
        assertEquals(4, overview.lastThirtyDays)
    }

    @Test fun averageIgnoresMissingAndNegativeDurations() {
        val sessions = listOf(session(1, now, 600), session(2, now, 1_201), session(3, now, null), session(4, now, -5))
        assertEquals(900L, HistoryStatistics.overview(sessions, now).averageDurationSeconds)
        assertNull(HistoryStatistics.overview(listOf(session(5, now, null)), now).averageDurationSeconds)
    }

    @Test fun lastSessionUsesStartThenIdIndependentlyOfListOrder() {
        val tie = now.minusSeconds(60)
        val sessions = listOf(session(9, now.minusSeconds(3_600)), session(3, tie), session(7, tie))
        assertEquals(7L, HistoryStatistics.overview(sessions, now).lastSession?.id)
        assertEquals(7L, HistoryStatistics.overview(sessions.reversed(), now).lastSession?.id)
    }

    /** S15: parcial conta presença (total, janelas, último), mas não entra na duração média. */
    @Test fun partialSessionsCountPresenceButNotAverageDuration() {
        val complete = session(1, now.minusSeconds(7_200), seconds = 3_000)
        val partial = session(2, now.minusSeconds(600), seconds = 300).copy(isPartial = true)
        val overview = HistoryStatistics.overview(listOf(complete, partial), now)
        assertEquals(2, overview.completedCount); assertEquals(2, overview.lastSevenDays)
        assertEquals(3_000L, overview.averageDurationSeconds)
        assertEquals(2L, overview.lastSession!!.id)
        assertNull(HistoryStatistics.overview(listOf(partial), now).averageDurationSeconds)
    }

    /** UX-FB-35: total e média por divisão em 30 dias, sem parciais, com o nome mais recente. */
    @Test fun durationsGroupCompleteWorkoutsByName() {
        fun named(id: Long, name: String, daysAgo: Long, seconds: Long?, partial: Boolean = false) =
            session(id, now.minus(Duration.ofDays(daysAgo)), seconds).copy(workoutName = name, isPartial = partial)
        val durations = HistoryStatistics.durations(listOf(named(1, "push ", 9, 3_000), named(2, "Push", 2, 5_000), named(3, "Legs", 3, 7_200),
            named(4, "Push", 1, 60, partial = true), named(5, "Push", 31, 9_000), named(6, "Legs", 1, null), named(7, "Legs", 1, -9)), now)!!
        assertEquals(15_200L, durations.totalSeconds)
        assertEquals(listOf(Triple("Push", 4_000L, 2), Triple("Legs", 7_200L, 1)), durations.workouts.map { Triple(it.workoutName, it.averageSeconds, it.count) })
        assertNull(HistoryStatistics.durations(listOf(named(4, "Push", 1, 60, partial = true)), now))
    }
}
