package com.loggym.domain.model

/** Quanto a evidência sustenta uma regra de participação. Nenhum nível é uma medida individual. */
enum class RuleConfidence {
    LOW, MEDIUM, HIGH;

    /** Um nível a menos: falta saber a característica que decide a participação. */
    val lowered: RuleConfidence get() = entries[(ordinal - 1).coerceAtLeast(0)]
}

/** O que precisa valer para a regra: um grupo é cumprido por qualquer uma das alternativas dele. */
sealed interface RuleCondition {
    fun matches(equipment: Equipment?, traits: VariationTraits): Boolean

    data class AnyTrait(val options: Set<VariationTrait>) : RuleCondition {
        override fun matches(equipment: Equipment?, traits: VariationTraits) = options.any { it in traits }
    }
    /** Compara a família: uma máquina de placas também é máquina. */
    data class AnyEquipment(val options: Set<Equipment>) : RuleCondition {
        override fun matches(equipment: Equipment?, traits: VariationTraits) = equipment?.family in options
    }
}

/**
 * UX-FB-60: uma regra de participação de `muscle_rules.tsv`. Um [isProfile] diz a participação inteira de um tipo; as outras mudam
 * só os músculos que citam. Sem efeito, a regra apenas explica por que a característica não muda a conta.
 */
data class MuscleRule(
    val id: String,
    val baseKey: String,
    /** Vazio vale para todos os tipos do exercício. */
    val typeKeys: Set<String>,
    val conditions: List<RuleCondition>,
    val isProfile: Boolean,
    /** Zero tira o músculo. */
    val factors: Map<MuscleGroup, Int>,
    val primary: MuscleGroup?,
    /** A maior é aplicada por último e vence. */
    val priority: Int,
    val confidence: RuleConfidence,
    val evidence: List<String>,
    val reason: String,
    /** Características que decidem a participação enquanto ninguém as informou. */
    val asks: List<TraitKind>,
    /** UX-FB-67: o que a combinação já diz de outra característica, enquanto ninguém a informou. */
    val presumes: List<VariationTrait> = emptyList(),
) {
    fun matches(typeKey: String?, equipment: Equipment?, traits: VariationTraits): Boolean =
        (typeKeys.isEmpty() || typeKey in typeKeys) && conditions.all { it.matches(equipment, traits) }
}

/** Participação sugerida, com o porquê. O que está em [presumed] foi deduzido das outras escolhas: aparece na tela, mas não é gravado. */
data class SuggestedMuscles(val muscles: MuscleParticipations, val reasons: List<String>, val confidence: RuleConfidence, val asks: List<TraitKind>,
    val presumed: Map<TraitKind, VariationTrait> = emptyMap())
