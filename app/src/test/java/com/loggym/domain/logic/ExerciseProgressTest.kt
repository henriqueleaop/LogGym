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

    @Test fun `datas escolhidas incluem as duas pontas e voltam do estado salvo`() {
        val points = listOf(point(1, "2026-08-31", 1.0), point(2, "2026-09-01", 2.0), point(3, "2026-09-30", 3.0), point(4, "2026-10-01", 4.0))
        val september = CustomPeriod(LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30))
        assertEquals(listOf(2L, 3L), ExerciseProgress.series(points, ProgressMetric.MAX_WEIGHT, september, today, ZoneOffset.UTC).map { it.sessionId })
        for (range in ProgressPeriod.entries + september) assertEquals(range, ProgressRange.parse(range.key))
        for (key in listOf(null, "", "DAYS_30", "2026-09-30_2026-09-01")) assertEquals("$key", ProgressRange.DEFAULT, ProgressRange.parse(key))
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

    /** UX-FB-73. */
    @Test fun `com ajuda da maquina a metrica e a menor ajuda e o grafico sobe quando ela cai`() {
        val help = com.loggym.domain.model.LoadMode.ASSISTANCE
        assertEquals(listOf(ProgressMetric.MIN_ASSISTANCE, ProgressMetric.REPS_AT_LOAD), ProgressMetric.available(com.loggym.domain.model.TrackingType.WEIGHT_REPS, help))
        assertEquals(listOf(ProgressMetric.MAX_WEIGHT, ProgressMetric.REPS_AT_LOAD, ProgressMetric.VOLUME), ProgressMetric.available(com.loggym.domain.model.TrackingType.WEIGHT_REPS))
        assertEquals(45.0, ProgressMetric.MIN_ASSISTANCE.of(point(1, "2026-12-01", 45.0))!!, 0.0)
        val ticks = listOf(40.0, 50.0, 60.0)
        assertEquals(listOf(1.0, 0.75, 0.0), listOf(40.0, 45.0, 60.0).map { ExerciseProgress.height(it, ticks, ProgressMetric.MIN_ASSISTANCE) })
        assertEquals(listOf(0.0, 0.25, 1.0), listOf(40.0, 45.0, 60.0).map { ExerciseProgress.height(it, ticks, ProgressMetric.MAX_WEIGHT) })
    }

    private fun values(vararg values: Double) = values.mapIndexed { i, value -> ProgressValue(i + 1L, Instant.parse("2026-12-%02dT12:00:00Z".format(i + 1)), value) }

    @Test fun `compara o mais recente com o primeiro do periodo e com o anterior`() {
        val all = values(20.0, 25.0, 30.0, 27.5)
        assertEquals(ProgressComparison(7.5, -2.5), ExerciseProgress.compare(all, all))
        // O primeiro muda com o período; o anterior é sempre o treino imediatamente anterior.
        assertEquals(ProgressComparison(2.5, -2.5), ExerciseProgress.compare(all, all.drop(1)))
        assertEquals("sem alteração é zero, e não ausência", ProgressComparison(0.0, 0.0), values(10.0, 10.0).let { ExerciseProgress.compare(it, it) })
        assertEquals(ProgressComparison(0.1, 0.1), values(0.2, 0.3).let { ExerciseProgress.compare(it, it) })
    }

    @Test fun `sem outro treino nao ha comparacao`() {
        assertEquals(ProgressComparison(null, null), ExerciseProgress.compare(emptyList(), emptyList()))
        assertEquals(ProgressComparison(null, null), values(20.0).let { ExerciseProgress.compare(it, it) })
        assertEquals(ProgressComparison(null, null), ExerciseProgress.compare(values(20.0), emptyList()))
        // Um só no período ainda se compara com o anterior, que ficou fora dele.
        assertEquals(ProgressComparison(null, 5.0), values(20.0, 25.0).let { ExerciseProgress.compare(it, it.drop(1)) })
    }

    /** UX-FB-35: a carga escolhida decide a série; as marcas de repetições são inteiras. */
    @Test fun `repeticoes na mesma carga usam o mesmo periodo e marcas inteiras`() {
        assertEquals(listOf(ProgressMetric.MAX_WEIGHT, ProgressMetric.REPS_AT_LOAD, ProgressMetric.VOLUME), ProgressMetric.available(TrackingType.WEIGHT_REPS))
        val values = listOf(ProgressValue(2, Instant.parse("2026-12-10T12:00:00Z"), 10.0), ProgressValue(1, Instant.parse("2026-09-18T12:00:00Z"), 7.0))
        assertEquals(listOf(2L), ExerciseProgress.inPeriod(values, ProgressPeriod.THREE_MONTHS, today, ZoneOffset.UTC).map { it.sessionId })
        assertEquals(listOf(1L, 2L), ExerciseProgress.inPeriod(values, ProgressPeriod.ALL, today, ZoneOffset.UTC).map { it.sessionId })
        for ((min, max) in listOf(7.0 to 8.0, 10.0 to 10.0, 1.0 to 3.0, 7.0 to 30.0)) {
            val ticks = ExerciseProgress.ticks(min, max, minStep = 1.0)
            assertTrue("$ticks", ticks.all { it % 1.0 == 0.0 } && ticks.first() <= min && ticks.last() >= max && ticks.size >= 2)
        }
    }
}
