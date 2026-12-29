package com.loggym.domain.model

import com.loggym.domain.logic.ExerciseSearch

/**
 * Definição reutilizável de um movimento (seção 19, conceito 1).
 * Não carrega metas de séries/repetições: isso pertence a [WorkoutExercise].
 */
data class Exercise(
    val id: Long,
    val name: String,
    val muscles: MuscleParticipations,
    val description: String?,
    /** RF-133: observação curta do usuário. */
    val userNote: String?,
    /** RF-12: distingue exercícios personalizados dos nativos. */
    val isCustom: Boolean,
    val trackingType: TrackingType = TrackingType.WEIGHT_REPS,
    /** S16: um lado por vez. */
    val isUnilateral: Boolean = false,
    val equipment: Equipment? = null,
    /** Um lado de cada vez, alternando a cada repetição; valores únicos por série. */
    val isAlternating: Boolean = false,
    /** Pré-preenchimento neste exercício: nulo segue a preferência geral. */
    val prefillOverride: Boolean? = null,
    /** Metadados da biblioteca nativa, resolvidos pela chave estável; nulo em personalizados. */
    val catalog: ExerciseCatalogInfo? = null,
    /** UX-FB-21: campos de um nativo alterados pelo usuário; sempre vazio nos personalizados. */
    val overrides: Set<NativeField> = emptySet(),
    /** UX-FB-30: exercício pai. */
    val baseKey: String = "",
    val type: VariationType = VariationType.SINGLE,
    /** Salva entre as variações do pai. */
    val inLibrary: Boolean = true,
    /** UX-FB-48: pegada, posição e afins que a pessoa ou o catálogo informou. */
    val traits: VariationTraits = VariationTraits.NONE,
    /** UX-FB-47: nome curto quando [name] é o do catálogo ou o sugerido pelo app; nulo para o que a pessoa escreveu. */
    val shortTitle: String? = null,
    /** UX-FB-60: escolha da pessoa; nulo segue equipamento e execução. */
    val loadMode: LoadMode? = null,
) {
    val effectiveLoadMode: LoadMode? get() = LoadMode.effective(loadMode, traits)

    /** Título das listas e fichas; o que falta do nome completo vai na linha de detalhes. */
    val title: String get() = shortTitle ?: name

    val muscleGroups: Set<MuscleGroupId> get() = muscles.groups
    val mainGroup: MuscleGroupId? get() = muscles.primary

    /** Grupo único usado para navegar: o da família nos nativos, até o usuário mudar os grupos; senão, o principal. */
    val browseGroup: MuscleGroupId? get() = if (catalog == null || NativeField.CLASSIFICATION in overrides) mainGroup else catalog.mainGroup

    val combination: VariationKey get() = VariationKey(baseKey, type.id, equipment, isUnilateral, isAlternating, traits)

    val isEditedNative: Boolean get() = !isCustom && overrides.isNotEmpty()

    /** Repetições prescritas para cada lado. */
    val isPerSide: Boolean get() = isUnilateral || isAlternating
}

/**
 * UX-FB-21: partes de um nativo que o usuário pode alterar. Um campo marcado deixa de acompanhar o catálogo, mesmo que o
 * valor escolhido seja vazio ou igual ao original, até "Restaurar padrão original". As chaves são gravadas.
 */
enum class NativeField(val key: String) {
    NAME("name"),
    DESCRIPTION("description"),
    EQUIPMENT("equipment"),
    EXECUTION("execution"),
    /** Grupos, principal e fatores, sempre juntos. */
    MUSCLES("muscles"),
    /** Os grupos ou o principal mudaram: a variação passa a ser filtrada pelo novo principal, não pelo da família. */
    CLASSIFICATION("classification"),
    /** UX-FB-48: pegada, posição do corpo, pegador, pés e altura da polia. */
    TRAITS("traits"),
}

/** Família (exercício pai), sinônimos e marcações de uma variação nativa. */
data class ExerciseCatalogInfo(
    val parentKey: String,
    val parentName: String,
    val mainGroup: MuscleGroup,
    val tags: Set<String>,
    val aliases: List<String>,
    /** Outros nomes da família inteira ("Puxada alta" para as puxadas verticais). */
    val familyAliases: List<String> = emptyList(),
    /** Ordem de publicação: os primeiros são os mais comuns. */
    val order: Int = 0,
    val type: VariationType = VariationType.SINGLE,
    /** Nome curto do tipo; o que o diferencia dentro dele fica na linha de detalhes. */
    val title: String = parentName,
) {
    /** Já normalizados para a busca. */
    val aliasPhrases: List<ExerciseSearch.Phrase> by lazy { aliases.map(ExerciseSearch::Phrase) }
    val familyPhrases: List<ExerciseSearch.Phrase> by lazy { (listOf(parentName) + familyAliases).map(ExerciseSearch::Phrase) }
}
