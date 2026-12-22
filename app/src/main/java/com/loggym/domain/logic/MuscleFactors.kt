package com.loggym.domain.logic

/** Entrada do fator muscular: 0 a 1, com vírgula ou ponto e até duas casas; guardado em centésimos inteiros. */
object MuscleFactors {
    private val pattern = Regex("(0|1)?(?:[.,](\\d{1,2}))?")

    /** Nulo quando o texto não é um fator válido (vazio, negativo, acima de 1 ou com casas demais). */
    fun parse(text: String): Int? {
        val match = pattern.matchEntire(text.trim()) ?: return null
        val (whole, decimals) = match.destructured
        if (whole.isEmpty() && decimals.isEmpty()) return null
        return ((whole.ifEmpty { "0" }).toInt() * 100 + decimals.padEnd(2, '0').toInt()).takeIf { it <= 100 }
    }

    /** "1", "0,5" ou "0,25". */
    fun format(hundredths: Int): String =
        java.math.BigDecimal.valueOf(hundredths.toLong(), 2).stripTrailingZeros().toPlainString().replace('.', ',')
}
