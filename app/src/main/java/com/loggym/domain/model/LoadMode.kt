package com.loggym.domain.model

import com.loggym.domain.logic.SetVolume

/**
 * UX-FB-60: o que o número anotado como carga quer dizer. Nulo segue o equipamento e a execução, como sempre foi. Não faz parte da
 * identidade da variação, e cada treino guarda o que valia quando foi feito.
 */
enum class LoadMode(val key: String) {
    /** A soma do que foi levantado, como os dois halteres juntos. */
    TOTAL("total"),
    /** Só o que está de um lado, como as anilhas de um lado do leg press. */
    PER_SIDE("per_side"),
    /** Peso que a máquina tira do corpo: menos é mais difícil. */
    ASSISTANCE("assistance"),
    /** Placas ou níveis sem quilos. */
    NOT_KG("not_kg");

    /** Sem isto, a carga não multiplica repetições. */
    val isLiftedWeight: Boolean get() = this == TOTAL || this == PER_SIDE

    /** Níveis sem quilos não têm ordem conhecida: não viram recorde nem melhor série. */
    val isComparable: Boolean get() = this != NOT_KG

    /** UX-FB-73: com a ajuda da máquina, a mesma série com um número menor é mais difícil. */
    val lessIsHarder: Boolean get() = this == ASSISTANCE

    companion object {
        /** O quanto uma carga exige, só para comparar cargas anotadas do mesmo jeito: maior é sempre mais difícil. */
        fun effort(mode: LoadMode?, weightKg: Double): Double = if (mode?.lessIsHarder == true) -weightKg else weightKg

        fun fromKey(key: String?): LoadMode? = entries.firstOrNull { it.key == key }

        /** Nulo quando o escolhido é o que já valeria: assim o mesmo jeito de anotar não vira dois. */
        fun normalized(mode: LoadMode?, unilateral: Boolean, alternating: Boolean, equipment: Equipment?, traits: VariationTraits): LoadMode? {
            if (mode == null || VariationTrait.ASSIST_MACHINE in traits) return mode.takeUnless { it == ASSISTANCE }
            val doubled = SetVolume.doubles(unilateral, alternating, equipment)
            return mode.takeUnless { mode.isLiftedWeight && SetVolume.doubles(unilateral, alternating, equipment, mode) == doubled }
        }

        /** O que vale para um exercício: o que a pessoa escolheu ou, numa máquina que ajuda, a ajuda. */
        fun effective(mode: LoadMode?, traits: VariationTraits): LoadMode? = mode ?: ASSISTANCE.takeIf { VariationTrait.ASSIST_MACHINE in traits }
    }
}

/** UX-FB-60: com que participação as estatísticas contam os treinos já feitos. */
enum class MuscleClassification(val key: String) {
    /** A do cadastro de hoje, para todos os treinos. */
    CURRENT("current"),
    /** A que valia no dia de cada treino. */
    RECORDED("recorded");

    companion object {
        val DEFAULT = CURRENT
        fun fromKey(key: String?) = entries.firstOrNull { it.key == key } ?: DEFAULT
    }
}
