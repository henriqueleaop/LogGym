package com.loggym.ui.util

import org.junit.Assert.*
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class HistoryFormatTest {
    @Test fun dateUsesSpecifiedLocalZoneAcrossMidnight() {
        assertEquals("23/10/2026 23:30", Instant.parse("2026-10-24T02:30:00Z").formatSessionDate(ZoneId.of("America/Sao_Paulo")))
    }
    @Test fun durationPreservesZeroAndTreatsMissingOrInvalidEndAsUnavailable() {
        assertEquals(0L, sessionDurationSeconds(Instant.EPOCH, Instant.EPOCH))
        assertEquals(125L, sessionDurationSeconds(Instant.EPOCH, Instant.EPOCH.plusSeconds(125)))
        assertNull(sessionDurationSeconds(Instant.EPOCH, null))
        assertNull(sessionDurationSeconds(Instant.EPOCH, Instant.EPOCH.minusSeconds(1)))
    }

    /** S15: valores compactos das séries; ausente vira "—", nunca zero. */
    @Test fun setValueKeepsZeroDistinctFromMissing() {
        val weight = com.loggym.domain.model.TrackingType.WEIGHT_REPS
        val time = com.loggym.domain.model.TrackingType.TIME
        assertEquals("0 kg × 0", historySetValue(0.0, 0, null, weight))
        assertEquals("— × 8", historySetValue(null, 8, null, weight))
        assertEquals("22,5 kg × —", historySetValue(22.5, null, null, weight))
        assertEquals("0:45", historySetValue(null, null, 45, time))
        assertEquals("1:30 · 20 kg", historySetValue(20.0, null, 90, time))
        assertEquals("—", historySetValue(null, null, null, time))
    }

    @Test fun sessionWhenShowsWeekdayDateAndTimeRangeInLocalZone() {
        val zone = java.time.ZoneId.of("America/Sao_Paulo")
        val start = Instant.parse("2026-12-15T21:02:00Z")
        assertEquals("Ter, 15 dez 2026 · 18:02–18:54", sessionWhen(start, start.plusSeconds(52 * 60), zone))
        assertEquals("Ter, 15 dez 2026 · 18:02", sessionWhen(start, null, zone))
    }

    /** S16: lados no histórico; cada lado ausente vira "—" sem contaminar o outro. */
    @Test fun setValueShowsSidesForUnilateralExercises() {
        val weight = com.loggym.domain.model.TrackingType.WEIGHT_REPS
        val time = com.loggym.domain.model.TrackingType.TIME
        val set = com.loggym.domain.model.SessionSet(1, 0, 20.0, 10, true)
        assertEquals("20 kg × 10", historySetValue(set, weight, unilateral = false))
        assertEquals("20 kg × 10/lado", historySetValue(set, weight, unilateral = true))
        val split = set.copy(sidesSplit = true, weightKgRight = 17.5, repsRight = 8)
        assertEquals("E 20 kg × 10 · D 17,5 kg × 8", historySetValue(split, weight, unilateral = true))
        assertEquals("E 20 kg × 10 · D — × 0", historySetValue(split.copy(weightKgRight = null, repsRight = 0), weight, unilateral = true))
        val timed = com.loggym.domain.model.SessionSet(2, 0, null, null, true, durationSeconds = 90)
        assertEquals("1:30", historySetValue(timed, time, unilateral = false))
        assertEquals("1:30/lado · 10 kg", historySetValue(timed.copy(weightKg = 10.0), time, unilateral = true))
        val timedSplit = timed.copy(sidesSplit = true, durationSecondsRight = 25)
        assertEquals("E 1:30 · D 0:25", historySetValue(timedSplit, time, unilateral = true))
        assertEquals("E 1:30 · D — · 10 kg", historySetValue(timedSplit.copy(durationSecondsRight = null, weightKg = 10.0), time, unilateral = true))
    }

    @Test fun durationTextFormatsOnlyValidSeconds() {
        assertEquals("1:05", formatSetDurationText("65"))
        assertEquals("0:00", formatSetDurationText("0"))
        listOf("", "-5", "abc", "1:05").forEach { assertEquals(it, formatSetDurationText(it)) }
    }
}
