package com.loggym.domain.logic

import com.loggym.domain.model.TrackingType
import org.junit.Assert.*
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

class ExerciseProgressTest {
    private val today = LocalDate.of(2026, 12, 19)
    private fun point(id: Long, day: String, weight: Double?, volume: Double? = null) =
        ExerciseProgressPoint(id, Instant.parse("${day}T12:00:00Z"), weight, volume, null)

    @Test fun `periodo inclui o dia limite, ordena e omite ausente sem virar zero`() {
        val points = listOf(point(3, "2026-12-10", 0.0), point(1, "2026-09-19", 40.0), point(2, "2026-10-01", null, 10.0), point(0, "2026-09-18", 99.0))
        fun ids(metric: ProgressMetric, period: ProgressPeriod) =
            ExerciseProgress.series(points, metric, period, today, ZoneOffset.UTC).map { it.sessionId to it.value }
        assertEquals(listOf(1L to 40.0, 3L to 0.0), ids(ProgressMetric.MAX_WEIGHT, ProgressPeriod.THREE_MONTHS))
        assertEquals(listOf(0L to 99.0, 1L to 40.0, 3L to 0.0), ids(ProgressMetric.MAX_WEIGHT, ProgressPeriod.ALL))
        assertEquals(listOf(2L to 10.0), ids(ProgressMetric.VOLUME, ProgressPeriod.ALL))
        assertEquals(emptyList<Any>(), ids(ProgressMetric.MAX_DURATION, ProgressPeriod.ALL))
        assertEquals(listOf(ProgressMetric.MAX_DURATION), ProgressMetric.available(TrackingType.TIME))
    }

    @Test fun `marcas sao redondas, crescentes e cobrem os valores`() {
        assertEquals(listOf(40.0, 50.0, 60.0), ExerciseProgress.ticks(42.5, 60.0))
        for ((min, max) in listOf(0.0 to 0.0, 60.0 to 60.0, 0.0 to 3.0, 59.75 to 60.25, 1_234.0 to 9_876.5, 30.0 to 95.0, 2.5 to 400.0)) {
            val ticks = ExerciseProgress.ticks(min, max)
            assertTrue("$min..$max $ticks", ticks.size in 2..6 && ticks.first() >= 0.0)
            assertTrue("$min..$max $ticks", ticks.first() <= min + 1e-6 && ticks.last() >= max - 1e-6)
            assertTrue(ticks.zipWithNext().all { (a, b) -> b > a })
        }
    }
}
