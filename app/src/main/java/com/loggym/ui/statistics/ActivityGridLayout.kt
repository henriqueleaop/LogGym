package com.loggym.ui.statistics

/**
 * Geometria do mapa de frequência em pixels inteiros. Um único lado para todas as células mantém linhas e colunas
 * alinhadas em qualquer largura; a sobra da divisão vira margem lateral.
 */
internal data class ActivityGridLayout(val width: Int, val gap: Int, val columns: Int, val rows: Int = DAYS) {
    val side: Int = ((width - gap * (columns - 1)) / columns).coerceAtLeast(1)
    val height: Int = side * rows + gap * (rows - 1)
    private val margin: Int = ((width - side * columns - gap * (columns - 1)) / 2).coerceAtLeast(0)

    fun left(column: Int): Int = margin + column * (side + gap)
    fun top(row: Int): Int = row * (side + gap)

    /** Coluna e linha mais próximas do toque (o espaço entre células pertence à vizinha); nulo fora do mapa. */
    fun cellAt(x: Float, y: Float): Pair<Int, Int>? {
        if (x < 0f || y < 0f || x >= width || y >= height) return null
        val step = (side + gap).toFloat()
        val column = ((x - margin + gap / 2f) / step).toInt().coerceIn(0, columns - 1)
        val row = ((y + gap / 2f) / step).toInt().coerceIn(0, rows - 1)
        return column to row
    }

    companion object { const val DAYS = 7 }
}
