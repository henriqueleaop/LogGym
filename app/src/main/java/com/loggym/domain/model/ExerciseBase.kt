package com.loggym.domain.model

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

/** O que muda dentro de um movimento sem mudar o exercício; dá o título da escolha. */
enum class VariationDetailKind { GRIP, FEET, PULLEY, SUPPORT }

/**
 * UX-FB-43: como a escolha mostra um tipo em duas partes: o [movement] ("Baixa") e a opção dentro dele ("Supinada"). É só
 * apresentação: a identidade continua sendo o tipo inteiro, com a chave e o histórico dele.
 */
data class VariationDetail(val movement: String, val kind: VariationDetailKind, val name: String)

/** UX-FB-30: o que torna uma variação única. A mesma combinação é sempre a mesma variação, com o mesmo histórico. */
data class VariationKey(val baseKey: String, val typeId: String, val equipment: Equipment?, val isUnilateral: Boolean, val isAlternating: Boolean)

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
) {
    fun commonOf(type: VariationType): List<CatalogVariation> = common.filter { it.type.id == type.id }
}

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
) {
    init { require(!(isUnilateral && isAlternating)) { "Unilateral e alternada são exclusivas." } }

    val combination: VariationKey get() = VariationKey(baseKey, type.id, equipment, isUnilateral, isAlternating)
}

/** O exercício escolhido: uma variação que já existe ou uma a criar junto com o plano ou o treino. */
sealed interface ExerciseChoice {
    /** Verdadeiro salva a variação na biblioteca; falso não muda o que já está salvo. */
    val saveToLibrary: Boolean

    data class Existing(val exerciseId: Long, override val saveToLibrary: Boolean = false) : ExerciseChoice
    data class New(val draft: VariationDraft, override val saveToLibrary: Boolean = false) : ExerciseChoice
}
