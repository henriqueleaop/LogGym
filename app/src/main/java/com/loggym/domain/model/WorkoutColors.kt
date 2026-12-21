package com.loggym.domain.model

/**
 * UX-FB-25: cor da divisão gravada como RGB (`0xRRGGBB`), sem índice nem "automática". A mesma cor vale no tema claro
 * e no escuro; as cores da paleta anterior à S20 mantêm a variante escura de antes ([LegacyWorkoutColors.darkOf]).
 */
object WorkoutColors {
    const val MAX_RGB = 0xFFFFFF

    /** Paleta da grade, por matiz (quentes, frios e neutros); tons médios com contraste ≥ 3:1 nas superfícies clara e escura. */
    val palette = listOf(
        0xF24F4D, 0xC25B03, 0xC3800A, 0x837B05, 0x6C9C2B, 0x25873E, // vermelho, laranja, âmbar, oliva, verde-limão, verde
        0x059F73, 0x01847A, 0x039DAA, 0x0781B3, 0x388CF0, 0x5468DE, // esmeralda, verde-azulado, ciano, azul-celeste, azul, índigo
        0x8E77EC, 0x9456C4, 0xC468CA, 0xC0479A, 0xE36194, 0xCC3D5C, // violeta, roxo, orquídea, magenta, rosa, carmim
        0x9B6F52, 0xA18E6E, 0x627B95, 0xA683A2, 0x898989, 0x717171, // marrom, areia, ardósia, malva, cinza, grafite
    )

    fun isValid(rgb: Int): Boolean = rgb in 0..MAX_RGB

    /** Divisão nova: a primeira cor da paleta que nenhuma outra divisão do plano usa; com todas em uso, recomeça o ciclo. */
    fun firstFree(used: Collection<Int>): Int = palette.firstOrNull { it !in used } ?: palette[used.size % palette.size]

    fun toHex(rgb: Int): String = "#%06X".format(rgb and MAX_RGB)

    /** `#RRGGBB` ou `RRGGBB`, sem diferenciar maiúsculas; nulo quando inválido. */
    fun parseHex(text: String): Int? = text.trim().removePrefix("#").takeIf { it.length == 6 && it.all { c -> c.isDigit() || c.lowercaseChar() in 'a'..'f' } }
        ?.toInt(16)
}

/**
 * S16 a S19: a cor era um índice de 0 a 19 de uma paleta fixa, e nulo significava "automática". Regra congelada para
 * converter bases (migração 9→10) e backups (v1 a v8) para RGB sem mudar a cor que cada divisão e treino exibiam.
 */
object LegacyWorkoutColors {
    const val COUNT = 20
    private const val AUTOMATIC = 16

    val light = listOf(
        0x3F51B5, 0xE65100, 0x2E7D32, 0xC2185B, 0x00838F, 0x6A1B9A, 0x8D6E00, 0xC62828,
        0x1565C0, 0x00695C, 0x558B2F, 0xD84315, 0x6D4C41, 0x4527A0, 0x0277BD, 0x455A64,
        0x827717, 0x9C27B0, 0x880E4F, 0x212121,
    )
    val dark = listOf(
        0x9FA8DA, 0xFFB74D, 0x81C784, 0xF48FB1, 0x4DD0E1, 0xCE93D8, 0xFFD54F, 0xEF9A9A,
        0x64B5F6, 0x4DB6AC, 0xAED581, 0xFF8A65, 0xBCAAA4, 0xB39DDB, 0x4FC3F7, 0xB0BEC5,
        0xDCE775, 0xEA80FC, 0xF06292, 0xECEFF1,
    )

    /** Índice exibido: o gravado, senão a posição da divisão de origem, senão o nome. */
    fun index(color: Long?, position: Int?, name: String): Int = color?.takeIf { it in 0 until COUNT }?.toInt()
        ?: position?.let { Math.floorMod(it, AUTOMATIC) }
        ?: Math.floorMod(name.trim().lowercase().hashCode().toLong() * 2_654_435_761L, AUTOMATIC.toLong()).toInt()

    fun toRgb(color: Long?, position: Int?, name: String): Int = light[index(color, position, name)]

    /** Variante escura das cores antigas; as demais cores aparecem iguais nos dois temas. */
    fun darkOf(rgb: Int): Int? = light.indexOf(rgb).takeIf { it >= 0 }?.let(dark::get)
}
