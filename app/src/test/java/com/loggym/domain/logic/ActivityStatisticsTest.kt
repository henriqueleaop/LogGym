package com.loggym.domain.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import com.loggym.domain.model.WeekStart
import java.time.DayOfWeek
import java.time.LocalDate

class ActivityStatisticsTest {
    // Sexta-feira, 18/12/2026.
    private val today = LocalDate.of(2026, 12, 18)
    private fun d(s: String) = LocalDate.parse(s)

    @Test fun gridStartsOnMondayEndsInCurrentWeekAndMarksFuture() {
        val s = ActivityStatistics.summary(mapOf(d("2026-12-16") to TrainingDayStatus.COMPLETE), today)
        assertEquals(ActivityStatistics.GRID_WEEKS, s.weeks.size)
        assertTrue(s.weeks.all { it.size == 7 && it.first().date.dayOfWeek == DayOfWeek.MONDAY })
        val last = s.weeks.last()
        assertEquals(d("2026-12-14"), last.first().date)
        assertFalse(last.first { it.date == today }.future)
        assertTrue(last.first { it.date == d("2026-12-19") }.future)
        assertEquals(TrainingDayStatus.COMPLETE, last.first { it.date == d("2026-12-16") }.status)
        assertEquals(1, s.trainedDaysInGrid)
    }

    @Test fun streakCountsConsecutiveWeeksAndEmptyCurrentWeekDoesNotBreakIt() {
        val days = listOf("2026-12-07", "2026-12-01", "2026-11-23", "2026-11-09")
            .associate { d(it) to TrainingDayStatus.COMPLETE }
        val s = ActivityStatistics.summary(days, today)
        assertEquals(0, s.thisWeekDays)
        assertEquals(3, s.weekStreak) // semanas de 07/12, 30/11 e 23/11; 16/11 vazia interrompe
        val withToday = ActivityStatistics.summary(days + (today to TrainingDayStatus.PARTIAL), today)
        assertEquals(4, withToday.weekStreak)
        assertEquals(1, withToday.thisWeekDays)
    }

    @Test fun averageUsesFourCompleteWeeksBeforeCurrentAndIgnoresFuture() {
        val days = listOf("2026-11-16", "2026-11-18", "2026-11-23", "2026-12-01", "2026-12-07", "2026-12-08",
            "2026-11-15", "2026-12-17", "2026-12-20").associate { d(it) to TrainingDayStatus.COMPLETE }
        val s = ActivityStatistics.summary(days, today)
        assertEquals(6.0 / 4, s.averageDaysPerWeek, 1e-9) // 15/11 fica fora; 17/12 é semana atual; 20/12 futuro
        assertEquals(1, s.thisWeekDays)
        assertEquals(0, ActivityStatistics.summary(emptyMap(), today).weekStreak)
    }

    /** UX-FB-57: a legenda de parcial segue o que o mapa desenha, não o histórico inteiro. */
    @Test fun partialCountsOnlyWhenTheMapDrawsIt() {
        fun has(vararg days: Pair<String, TrainingDayStatus>) = ActivityStatistics.summary(days.associate { d(it.first) to it.second }, today).hasPartial
        val first = ActivityStatistics.gridStart(today)
        assertFalse(has())
        assertFalse(has("2026-12-16" to TrainingDayStatus.COMPLETE))
        assertTrue(has("2026-12-14" to TrainingDayStatus.COMPLETE, "2026-12-16" to TrainingDayStatus.PARTIAL))
        assertTrue(has("$first" to TrainingDayStatus.PARTIAL))
        assertFalse("Antes da primeira semana do mapa", has("${first.minusDays(1)}" to TrainingDayStatus.PARTIAL))
        assertFalse("Dia futuro da semana atual", has("2026-12-19" to TrainingDayStatus.PARTIAL))
    }

    @Test fun averageStartsAtTheWeekOfTheFirstTraining() {
        fun average(vararg days: String) =
            ActivityStatistics.summary(days.associate { d(it) to TrainingDayStatus.COMPLETE }, today).averageDaysPerWeek
        // Primeiro treino numa quinta: a semana dele (07/12) já conta, e só ela.
        assertEquals(2.0, average("2026-12-10", "2026-12-12", "2026-12-15"), 1e-9)
        // Duas semanas completas, a segunda vazia: a semana sem treino entra na conta.
        assertEquals(1.5, average("2026-11-30", "2026-12-01", "2026-12-02"), 1e-9)
        // Primeiro treino nesta semana: não há semana completa para dividir.
        assertEquals(3.0, average("2026-12-14", "2026-12-16", "2026-12-18"), 1e-9)
        assertEquals(0.0, average(), 1e-9)
    }

    /** UX-FB-31: os mesmos treinos se agrupam em outras semanas; o mapa começa no dia escolhido. */
    @Test fun chosenWeekStartRegroupsTheSameDays() {
        // Domingo 13/12 e sábado 12/12, vistos na sexta 18/12.
        val days = listOf("2026-12-13", "2026-12-12").associate { d(it) to TrainingDayStatus.COMPLETE }
        fun summary(start: WeekStart) = ActivityStatistics.summary(days, today, weekStart = start)
        WeekStart.entries.forEach { start ->
            val s = summary(start)
            assertTrue(s.weeks.all { it.size == 7 && it.first().date.dayOfWeek == start.day })
            assertEquals(ActivityStatistics.gridStart(today, weekStart = start), s.weeks.first().first().date)
            assertTrue(s.weeks.last().any { it.date == today })
            assertEquals(2, s.trainedDaysInGrid)
        }
        assertEquals(listOf(1, 0, 2), listOf(WeekStart.SUNDAY, WeekStart.MONDAY, WeekStart.SATURDAY).map { summary(it).thisWeekDays })
        assertEquals(listOf(2, 1, 1), listOf(WeekStart.SUNDAY, WeekStart.MONDAY, WeekStart.SATURDAY).map { summary(it).weekStreak })
        assertEquals(listOf(1.0, 2.0, 2.0), listOf(WeekStart.SUNDAY, WeekStart.MONDAY, WeekStart.SATURDAY).map { summary(it).averageDaysPerWeek })
        assertEquals(summary(WeekStart.MONDAY), ActivityStatistics.summary(days, today))
    }
}
