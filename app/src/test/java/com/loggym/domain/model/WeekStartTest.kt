package com.loggym.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek.*
import java.time.LocalDate

/** UX-FB-31: a mesma regra serve calendário, filtro, Estatísticas e backup. */
class WeekStartTest {
    private fun d(s: String) = LocalDate.parse(s)

    @Test fun missingOrUnknownKeyFallsBackToMonday() {
        assertEquals(WeekStart.MONDAY, WeekStart.DEFAULT)
        assertEquals(WeekStart.MONDAY, UserSettings().weekStart)
        listOf(null, "", "feriado", "MONDAY").forEach { assertEquals(WeekStart.MONDAY, WeekStart.fromKey(it)) }
        WeekStart.entries.forEach { assertEquals(it, WeekStart.fromKey(it.key)) }
        assertEquals(listOf("sunday", "monday", "tuesday", "wednesday", "thursday", "friday", "saturday"), WeekStart.entries.map { it.key })
    }

    @Test fun weekStartsOnTheChosenDayIncludingTheDayItselfAndTheYearTurn() {
        // 01/01/2027 é sexta-feira.
        assertEquals(d("2026-12-27"), WeekStart.SUNDAY.weekOf(d("2027-01-01")))
        assertEquals(d("2026-12-28"), WeekStart.MONDAY.weekOf(d("2027-01-01")))
        assertEquals(d("2026-12-26"), WeekStart.SATURDAY.weekOf(d("2027-01-01")))
        assertEquals(d("2027-01-01"), WeekStart.FRIDAY.weekOf(d("2027-01-01"))); assertEquals(d("2026-12-29"), WeekStart.TUESDAY.weekOf(d("2027-01-01")))
        WeekStart.entries.forEach { start ->
            val first = start.weekOf(d("2026-12-24"))
            assertEquals(start.day, first.dayOfWeek)
            (0L..6L).forEach { assertEquals(first, start.weekOf(first.plusDays(it))) }
            assertEquals(first.plusDays(7), start.weekOf(first.plusDays(7)))
        }
    }

    @Test fun daysAreListedFromTheChosenOne() {
        assertEquals(listOf(SUNDAY, MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY, SATURDAY), WeekStart.SUNDAY.days)
        assertEquals(java.time.DayOfWeek.entries.toList(), WeekStart.MONDAY.days)
        assertEquals(listOf(SATURDAY, SUNDAY, MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY), WeekStart.SATURDAY.days)
        assertEquals(listOf(WEDNESDAY, THURSDAY, FRIDAY, SATURDAY, SUNDAY, MONDAY, TUESDAY), WeekStart.WEDNESDAY.days)
    }
}
