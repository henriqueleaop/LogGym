package com.loggym.domain.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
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
}
