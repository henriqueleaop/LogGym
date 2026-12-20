package com.loggym.domain.model

/**
 * S16: cor da divisão gravada como índice de uma paleta fixa (a cor concreta fica no tema, que pode evoluir).
 * Nulo = automática, estável pelo id da divisão de origem (ou pelo nome, no histórico sem divisão).
 */
object WorkoutColors {
    const val COUNT = 20

    /** Cores usadas na escolha automática: fixo, para as novas cores não mudarem as divisões e os treinos existentes. */
    private const val AUTOMATIC = 16

    /** Ordem de exibição por matiz, da esquerda para a direita; o índice gravado de cada cor não muda. */
    val displayOrder = listOf(
        7, 11, 1, 6, 16, // vermelho, laranjas, ocre, oliva
        10, 2, 9, 4, 14, // verdes, verde-azulado, ciano, azul-claro
        8, 0, 13, 5, 17, // azul, índigo, violeta, roxo, fúcsia
        3, 18, 12, 15, 19, // magenta, vinho, marrom, cinza, grafite
    )

    fun resolve(color: Int?, stableKey: Long): Int = color?.takeIf { it in 0 until COUNT }
        ?: Math.floorMod(stableKey * 2_654_435_761L, AUTOMATIC.toLong()).toInt()

    fun resolve(color: Int?, name: String): Int = resolve(color, name.trim().lowercase().hashCode().toLong())

    /**
     * 0.6.1: automática pela posição da divisão no plano (1ª, 2ª, 3ª… recebem cores diferentes, sem repetir até
     * [AUTOMATIC]); o nome só é usado quando a divisão de origem não existe mais.
     */
    fun resolve(color: Int?, position: Int?, name: String): Int = color?.takeIf { it in 0 until COUNT }
        ?: position?.let { Math.floorMod(it, AUTOMATIC) } ?: resolve(null, name)
}
