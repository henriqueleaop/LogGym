package com.loggym.ui.statistics

import org.junit.Assert.*
import org.junit.Test

class ActivityGridLayoutTest {
    @Test fun everyWidthKeepsCellsInsideWithEqualGaps() {
        for (width in 300..1500) {
            val grid = ActivityGridLayout(width, gap = 8, columns = 17)
            val lefts = (0 until 17).map(grid::left)
            assertEquals("largura $width", setOf(grid.side + 8), lefts.zipWithNext { a, b -> b - a }.toSet())
            assertTrue("largura $width", lefts.first() >= 0 && lefts.last() + grid.side <= width)
            // A sobra é menor que uma célula por coluna: o mapa continua ocupando a largura.
            assertTrue("largura $width", width - (lefts.last() + grid.side - lefts.first()) < 17)
            assertEquals(grid.height, grid.top(6) + grid.side)
        }
    }

    @Test fun touchFindsTheCellAndIgnoresOutside() {
        val grid = ActivityGridLayout(1000, gap = 8, columns = 17)
        for (column in 0 until 17) for (row in 0 until 7) assertEquals(column to row,
            grid.cellAt(grid.left(column) + grid.side / 2f, grid.top(row) + grid.side / 2f))
        assertNull(grid.cellAt(-1f, 10f))
        assertNull(grid.cellAt(10f, grid.height.toFloat()))
    }
}
