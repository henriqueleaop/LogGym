package com.loggym.domain.model

import com.loggym.domain.logic.VariationNames

import com.loggym.domain.logic.ExerciseNames
import java.util.UUID

/** Tipo de uma variação ("Martelo"): do catálogo, pela [key], ou criado pelo usuário, só com [name]. */
data class VariationType(val key: String?, val name: String?) {
    /** Identidade dentro do pai: um tipo livre é comparado como os nomes, sem maiúsculas nem acentos. */
    val id: String get() = key ?: name?.let { "nome:" + ExerciseNames.searchKey(it) }.orEmpty()

    companion object {
        /** A forma única de um pai criado pelo usuário. */
        val SINGLE = VariationType(null, null)
        const val MAX_LENGTH = 40
    }
}

/**
 * UX-FB-43: como a escolha mostra um tipo em duas partes: o [movement] ("Elevação de pernas") e o apoio dentro dele ("Barra
 * fixa"). É só apresentação: a identidade continua sendo o tipo inteiro. Pegada, pés e polia são [VariationTraits].
 */
data class VariationDetail(val movement: String, val name: String)

/** UX-FB-48: o que a tela mostra de um tipo além do nome dele. */
data class VariationTypeInfo(
    /** Nome curto do exercício completo ("Pulldown com braços estendidos"). */
    val title: String,
    /** Nome do exercício pai. */
    val baseTitle: String = "",
    /** Já ditas pelo tipo: "Em pé" não pergunta a posição do corpo. */
    val impliedKinds: Set<TraitKind> = emptySet(),
    /** Opções que são outro tipo: uma rosca direta com pegada neutra é a martelo. */
    val otherTypes: Set<VariationTrait> = emptySet(),
    /** UX-FB-65: num exercício de dois eixos, se este tipo é o jeito de fazer (Martelo) ou a posição (Scott), que se combinam. */
    val axis: VariationAxis? = null,
)

/**
 * UX-FB-65: a Rosca tem um jeito de segurar (Direta, Martelo, Inversa) e uma posição (Scott, Inclinada…), e um não exclui o outro.
 * "Martelo no Scott" é gravada como a posição mais a característica do jeito, que é uma identidade só, venha a escolha de onde vier.
 */
sealed interface VariationAxis {
    /** Nome em "Onde". */
    val place: String

    /** [trait] é o que o jeito significa numa posição; nulo no comum, que não exige nada. */
    data class Style(val trait: VariationTrait?, override val place: String) : VariationAxis
    data class Position(override val place: String) : VariationAxis
}

/** UX-FB-30: o que torna uma variação única. A mesma combinação é sempre a mesma variação, com o mesmo histórico. */
data class VariationKey(val baseKey: String, val typeId: String, val equipment: Equipment?, val isUnilateral: Boolean, val isAlternating: Boolean,
    val traits: VariationTraits)

/** Combinação comum do catálogo, que só é gravada quando alguém a usa ou salva. */
data class CatalogVariation(
    val nativeKey: String,
    val name: String,
    val type: VariationType,
    val equipment: Equipment?,
    val isUnilateral: Boolean,
    val isAlternating: Boolean,
    val muscles: MuscleParticipations,
    val trackingType: TrackingType,
    val description: String,
    val info: ExerciseCatalogInfo,
    val traits: VariationTraits = VariationTraits.NONE,
)

/** Exercício pai ("Rosca"): o que a lista mostra. Nunca é executado sozinho; quem tem histórico é a variação. */
data class ExerciseBase(
    val key: String,
    val name: String,
    val mainGroup: MuscleGroupId?,
    val aliases: List<String> = emptyList(),
    val isCustom: Boolean = false,
    /** Fora da biblioteca; aparece só para quem ainda tem variações dele. */
    val isRetired: Boolean = false,
    val types: List<VariationType> = emptyList(),
    val common: List<CatalogVariation> = emptyList(),
    /** Observação do usuário, válida para todas as variações. */
    val note: String? = null,
    /** Pelo id do tipo; quem não está aqui é um movimento sem opções. */
    val details: Map<String, VariationDetail> = emptyMap(),
    /** Características que mais mudam este exercício, à vista na escolha. */
    val traitKinds: Set<TraitKind> = emptySet(),
    /** UX-FB-60: as demais que fazem sentido nele, em "Mais características". As que não estão em nenhuma das duas não aparecem. */
    val moreTraitKinds: Set<TraitKind> = emptySet(),
    /** UX-FB-60: como a combinação muda a participação; vazio num exercício criado pela pessoa. */
    val muscleRules: List<MuscleRule> = emptyList(),
    /** UX-FB-60: move mais de uma articulação; nulo num exercício criado pela pessoa. */
    val isCompound: Boolean? = null,
    /** Pelo id do tipo; só os do catálogo. */
    val typeInfo: Map<String, VariationTypeInfo> = emptyMap(),
) {
    /** O jeito de fazer de uma combinação, quando o exercício tem dois eixos. */
    fun styleOf(type: VariationType, traits: VariationTraits): VariationType? = when (val axis = typeInfo[type.key]?.axis) {
        null -> null
        is VariationAxis.Style -> type
        is VariationAxis.Position -> types.filter { typeInfo[it.key]?.axis is VariationAxis.Style }
            .let { styles -> styles.firstOrNull { traitOf(it)?.let(traits::contains) == true } ?: styles.firstOrNull { traitOf(it) == null } }
    }

    fun traitOf(style: VariationType): VariationTrait? = (typeInfo[style.key]?.axis as? VariationAxis.Style)?.trait

    /** Nome curto de uma variação: "Rosca Scott" ou, com a mão neutra, "Rosca martelo Scott". */
    fun titleOf(type: VariationType, traits: VariationTraits = VariationTraits.NONE): String =
        typeInfo.titleOf(type.key, traits) ?: VariationNames.title(name, type.name)

    /** O tipo como aparece dentro do exercício: "Scott" ou "Martelo Scott". */
    fun typeLabel(type: VariationType, traits: VariationTraits): String? = typeInfo.styleTitle(type.key, traits)?.second ?: type.name

    /** Nome sugerido para uma combinação que o catálogo não descreve. */
    fun suggestName(draft: VariationDraft): String {
        val styled = typeInfo.styleTitle(draft.type.key, draft.traits) ?: return VariationNames.suggest(name, draft)
        return VariationNames.suggest(name, draft.copy(traits = draft.traits.with(styled.third.kind, null)), styled.first)
    }

    /** Verdadeiro para um nome dado pelo app, inclusive o que ele dava antes dos dois eixos. */
    fun isSuggestedName(suggested: String, draft: VariationDraft): Boolean =
        VariationNames.isUnique(suggested, suggestName(draft)) || VariationNames.isSuggested(suggested, name, draft)

    fun commonOf(type: VariationType): List<CatalogVariation> = common.filter { it.type.id == type.id }
}

/** Título, nome dentro do exercício e a característica que eles já dizem, numa posição feita de um jeito que não é o comum. */
private fun Map<String, VariationTypeInfo>.styleTitle(typeKey: String?, traits: VariationTraits): Triple<String, String, VariationTrait>? {
    val position = this[typeKey]?.takeIf { it.axis is VariationAxis.Position } ?: return null
    val (style, trait) = values.firstNotNullOfOrNull { info -> (info.axis as? VariationAxis.Style)?.trait?.takeIf { it in traits }?.let { info to it } } ?: return null
    val (first, styleWords) = style.title.split(' ', limit = 2)
    val place = position.title.removePrefix(position.baseTitle).removePrefix(first).trim()
    val words = "$styleWords $place"
    return Triple("$first $words", words.replaceFirstChar { it.uppercase() }, trait)
}

/** Título curto de um tipo do catálogo, com o jeito de fazer; nulo num tipo da pessoa. */
fun Map<String, VariationTypeInfo>.titleOf(typeKey: String?, traits: VariationTraits): String? = styleTitle(typeKey, traits)?.first ?: this[typeKey]?.title

/** Chave de um pai criado pelo usuário: `base:<uuid>`, opaca, para que renomear nunca mude a identidade. */
object CustomExerciseBaseKey {
    private const val PREFIX = "base:"

    fun new(): String = PREFIX + UUID.randomUUID()

    /** Sempre a mesma para o mesmo exercício: migrar e importar o mesmo arquivo dão o mesmo resultado. */
    fun ofExercise(id: Long): String = PREFIX + UUID.nameUUIDFromBytes("loggym-exercise-$id".toByteArray())

    fun isValid(key: String): Boolean = key.startsWith(PREFIX) &&
        key.removePrefix(PREFIX).let { id -> runCatching { UUID.fromString(id).toString() == id }.getOrDefault(false) }
}

/** Variação ainda não gravada, montada na escolha guiada ou no cadastro. */
data class VariationDraft(
    val baseKey: String,
    val type: VariationType,
    val equipment: Equipment?,
    val isUnilateral: Boolean = false,
    val isAlternating: Boolean = false,
    val trackingType: TrackingType = TrackingType.WEIGHT_REPS,
    val muscles: MuscleParticipations = MuscleParticipations.NONE,
    val description: String? = null,
    /** Observação do usuário para a variação. */
    val note: String? = null,
    val traits: VariationTraits = VariationTraits.NONE,
) {
    init { require(!(isUnilateral && isAlternating)) { "Unilateral e alternada são exclusivas." } }

    val combination: VariationKey get() = VariationKey(baseKey, type.id, equipment, isUnilateral, isAlternating, traits)
}

/** O exercício escolhido: uma variação que já existe ou uma a criar junto com o plano ou o treino. */
sealed interface ExerciseChoice {
    /** Verdadeiro salva a variação na biblioteca; falso não muda o que já está salvo. */
    val saveToLibrary: Boolean

    /** Com [muscles], a participação da variação muda junto, em todos os treinos dela. */
    data class Existing(val exerciseId: Long, override val saveToLibrary: Boolean = false, val muscles: MuscleParticipations? = null) : ExerciseChoice
    data class New(val draft: VariationDraft, override val saveToLibrary: Boolean = false) : ExerciseChoice
}
