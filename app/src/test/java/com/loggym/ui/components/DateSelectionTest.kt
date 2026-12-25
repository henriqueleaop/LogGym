package com.loggym.ui.components

import androidx.compose.runtime.saveable.SaverScope
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

/** RF-268 e RF-270: o que cada toque e cada roda marcam, antes de virar filtro. */
class DateSelectionTest {
    private fun day(day: Int, month: Int = 12) = LocalDate.of(2026, month, day)
    private val range = DateSelection(day(8), day(16))

    @Test fun twoTapsMakeARangeAndTheEndFieldStaysActive() {
        val first = DateSelection().tap(day(8))
        assertEquals(DateSelection(day(8), target = DateField.END), first)
        assertEquals(day(8)..day(16), first.tap(day(16)).result)
        assertEquals(day(8)..day(20), first.tap(day(16)).tap(day(20)).result)
    }

    @Test fun oneTapIsASingleDay() = assertEquals(day(8)..day(8), DateSelection().tap(day(8)).result)

    @Test fun changingTheStartKeepsAnEndThatIsStillAhead() {
        assertEquals(DateSelection(day(10), day(16), target = DateField.END), range.tap(day(10)))
        assertEquals(DateSelection(day(16), day(16), target = DateField.END), range.tap(day(16)))
        assertEquals(DateSelection(day(17), target = DateField.END), range.tap(day(17)))
    }

    @Test fun anEndBeforeTheStartRestartsTheRange() {
        val end = range.select(DateField.END)
        assertEquals(DateSelection(day(5), target = DateField.END), end.tap(day(5)))
        assertEquals(day(8)..day(8), end.tap(day(8)).result)
    }

    @Test fun wheelsKeepTheOtherDateAndAnInvertedRangeCannotBeApplied() {
        val inverted = range.set(day(20))
        assertEquals(day(16), inverted.end); assertTrue(inverted.isInverted); assertNull(inverted.result)
        assertEquals(day(20, 11)..day(16), inverted.set(day(20, 11)).result)
        assertFalse(range.set(day(16)).isInverted)
    }

    @Test fun theEndNeedsAStart() {
        assertEquals(DateField.START, DateSelection().select(DateField.END).target)
        assertEquals(DateField.END, range.select(DateField.END).target)
    }

    @Test fun aSingleDateIgnoresTheRange() {
        val single = DateSelection(day(8), isRange = false).tap(day(3))
        assertEquals(DateSelection(day(3), isRange = false), single); assertEquals(day(3)..day(3), single.result)
    }

    @Test fun clearedHasNothingToApplyAndKeepsTheKind() {
        assertTrue(range.cleared().isEmpty); assertNull(range.cleared().result); assertTrue(range.cleared().isRange)
        assertFalse(DateSelection(day(8), isRange = false).cleared().isRange)
        assertEquals(DateField.START, range.select(DateField.END).cleared().target)
    }

    @Test fun survivesRecreation() {
        for (selection in listOf(range.select(DateField.END), DateSelection(), DateSelection(day(8), isRange = false))) {
            val saved = with(DateSelection.Saver) { SaverScope { true }.save(selection) }
            assertEquals(selection, DateSelection.Saver.restore(saved!!))
        }
    }
}
