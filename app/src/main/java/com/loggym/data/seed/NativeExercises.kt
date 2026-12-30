package com.loggym.data.seed

import com.loggym.data.local.entity.ExerciseEntity
import com.loggym.domain.model.VariationDraft
import com.loggym.domain.model.Equipment
import com.loggym.domain.model.ExerciseCatalogInfo
import com.loggym.domain.model.MuscleGroup
import com.loggym.domain.model.MuscleRule
import com.loggym.domain.model.RuleCondition
import com.loggym.domain.model.RuleConfidence
import com.loggym.domain.model.TrackingType
import com.loggym.domain.model.CatalogVariation
import com.loggym.domain.model.ExerciseBase
import com.loggym.domain.model.VariationAxis
import com.loggym.domain.model.VariationDetail
import com.loggym.domain.model.titleOf
import com.loggym.domain.model.TraitKind
import com.loggym.domain.model.VariationKey
import com.loggym.domain.model.VariationTrait
import com.loggym.domain.model.VariationTraits
import com.loggym.domain.model.VariationType
import com.loggym.domain.model.VariationTypeInfo
import com.loggym.domain.logic.VariationNames

data class NativeExercise(
    val key: String,
    val name: String,
    /** Em ordem de relevância: o primeiro é o principal da variação. */
    val muscleGroups: Set<MuscleGroup>,
    val description: String,
    val trackingType: TrackingType,
    /** S16: um lado por vez. */
    val isUnilateral: Boolean,
    /** Versão do catálogo em que o exercício entrou (1 = catálogo original). Nunca muda após publicada. */
    val catalogVersion: Int,
    val equipment: Equipment?,
    val isAlternating: Boolean,
    val catalog: ExerciseCatalogInfo,
    /** Nome e grupos com que o exercício saiu até a v4: conferem backups daquela época e reproduzem os hashes publicados. */
    val published: Published? = null,
    /** Catálogo em que saiu da escolha (UX-FB-33 e UX-FB-30); continua válido onde já houver plano, treino ou personalização. */
    val retiredSince: Int? = null,
    /** Equipamento e execução publicados até a v5, quando mudaram na v6. */
    val beforeBases: Variation? = null,
    /** Grupos publicados nas v5 e v6, antes dos subgrupos de braços, pernas, trapézio e abdômen. */
    val beforeParts: Set<MuscleGroup>? = null,
    /** Além do principal, os que também valem 1; os demais valem 0,5. */
    val fullGroups: Set<MuscleGroup> = emptySet(),
    /** Pai e tipo publicados até a v7, quando o exercício mudou de pai ou de tipo na v8. */
    val beforeRegroup: Placement? = null,
    /** UX-FB-48: pegada, pegador, pés e altura da polia que o exercício já tem. */
    val traits: VariationTraits = VariationTraits.NONE,
    /** Tipo publicado até a v8, quando ele dizia a característica ("Baixa supinada"). */
    val typeBeforeTraits: String? = null,
    /** UX-FB-50: participação publicada nas v7 a v9, antes da revisão por evidência. */
    val beforeEvidence: Classification? = null,
    /** Participação da v10, quando a segunda revisão a mudou. */
    val beforeReview: Classification? = null,
    /** UX-FB-56: participação da v11, antes de separar braquial, braquiorradial, manguito rotador e abdutores. */
    val beforeSplit: Classification? = null,
    /** UX-FB-59: características das v9 a v11, quando um exercício de um braço trazia o pegador de duas mãos do bilateral. */
    val traitsBeforeHandles: VariationTraits? = null,
    /** UX-FB-60: equipamento das v6 a v11, antes de a trap bar, a safety bar, o landmine e a suspensão terem opção própria. */
    val beforeEquipment: PublishedEquipment? = null,
    /** Catálogo em que uma variação retirada voltou à escolha. */
    val offeredAgainSince: Int? = null,
) {
    data class PublishedEquipment(val equipment: Equipment?)
    data class Classification(val muscleGroups: Set<MuscleGroup>, val fullGroups: Set<MuscleGroup>)
    data class Published(val name: String, val muscleGroups: Set<MuscleGroup>)
    data class Placement(val baseKey: String, val typeKey: String)
    data class Variation(val equipment: Equipment?, val isUnilateral: Boolean, val isAlternating: Boolean)

    val isRetired: Boolean get() = retiredSince != null && offeredAgainSince == null
    val combination: VariationKey get() = VariationKey(catalog.parentKey, catalog.type.id, equipment, isUnilateral, isAlternating, traits)

    /** Como o exercício era no catálogo [version]. */
    fun asOf(version: Int): NativeExercise {
        val earlier = when {
            version >= SPLIT_SINCE -> null
            version >= REVIEW_SINCE -> beforeSplit
            version >= EVIDENCE_SINCE -> beforeReview ?: beforeSplit
            else -> beforeEvidence ?: beforeReview ?: beforeSplit
        }
        val classified = if (earlier == null) this else copy(muscleGroups = earlier.muscleGroups, fullGroups = earlier.fullGroups)
        val equipped = if (version >= SPLIT_SINCE || beforeEquipment == null) classified else classified.copy(equipment = beforeEquipment.equipment)
        val handled = if (version >= SPLIT_SINCE || traitsBeforeHandles == null) equipped else equipped.copy(traits = traitsBeforeHandles)
        val grouped = if (version >= PARTS_SINCE || beforeParts == null) handled else handled.copy(muscleGroups = beforeParts, fullGroups = emptySet())
        val named = if (version >= RENAMED_SINCE || published == null) grouped
            else grouped.copy(name = published.name, muscleGroups = published.muscleGroups, fullGroups = emptySet())
        val varied = if (version >= BASES_SINCE || beforeBases == null) named else named.copy(equipment = beforeBases.equipment,
            isUnilateral = beforeBases.isUnilateral, isAlternating = beforeBases.isAlternating)
        val typed = if (version >= TRAITS_SINCE || typeBeforeTraits == null) varied
            else varied.copy(catalog = varied.catalog.copy(type = VariationType(typeBeforeTraits, varied.catalog.type.name)))
        val placed = if (version >= REGROUPED_SINCE || beforeRegroup == null) typed else typed.copy(
            catalog = typed.catalog.copy(parentKey = beforeRegroup.baseKey, type = VariationType(beforeRegroup.typeKey, typed.catalog.type.name)))
        val offered = if (offeredAgainSince != null && offeredAgainSince > version) placed.copy(offeredAgainSince = null) else placed
        return if (retiredSince != null && retiredSince > version) offered.copy(retiredSince = null) else offered
    }

    val primaryGroup: MuscleGroup get() = muscleGroups.first()

    /** Classificação original, com os fatores padrão. */
    val muscles: com.loggym.domain.model.MuscleParticipations
        get() = com.loggym.domain.model.MuscleParticipations.defaults(muscleGroups, primaryGroup).let { defaults ->
            if (fullGroups.isEmpty()) defaults
            else defaults.copy(factors = defaults.factors.mapValues { (group, factor) -> if (group in fullGroups) com.loggym.domain.model.MuscleParticipations.FULL else factor })
        }

    private companion object {
        const val RENAMED_SINCE = 5
        const val BASES_SINCE = 6
        const val PARTS_SINCE = 7
        const val REGROUPED_SINCE = 8
        const val TRAITS_SINCE = 9
        const val EVIDENCE_SINCE = 10
        const val REVIEW_SINCE = 11
        const val SPLIT_SINCE = 12
    }
}

/**
 * Biblioteca nativa: uma linha por variação em `exercises.tsv`, uma por exercício pai em `bases.tsv` e uma por
 * tipo de variação ("Martelo") em `variations.tsv`. Uma linha sem tipo, fora da escolha, é o próprio tipo.
 * As chaves são estáveis e referenciadas pelos templates; uma chave publicada nunca muda (RF-148).
 * A ordem de publicação (`catalog_order`) preserva os hashes dos catálogos anteriores.
 */
object NativeExercises {

    /**
     * S16: versão vigente do catálogo; um backup de catálogo mais novo pede atualização do app.
     * 0.8.1: a v4 não tem exercícios novos, só separa "duas polias" de "polia" no equipamento.
     * UX-FB-33: a v5 retira variações da biblioteca, completa nomes e classifica por subgrupos.
     * UX-FB-30: a v6 organiza as variações por exercício pai, tipo, equipamento e execução, e fica só com musculação e cardio.
     * UX-FB-42: a v7 classifica por subgrupos também braços, pernas, trapézio e abdômen.
     * UX-FB-42: a v8 fica só com exercícios de força, reúne os abdominais em um pai e completa os principais que faltavam.
     * UX-FB-48: a v9 separa do tipo a pegada, o pegador, os pés e a altura da polia; nenhuma variação entra ou sai.
     * UX-FB-50: a v10 revê a participação muscular por evidência; nada mais muda.
     * UX-FB-50: a v11 corrige a v10 (remadas pela abertura dos cotovelos, reto femoral, terra e roscas); a v10 chegou a ser instalada.
     * UX-FB-56: a v12 separa braquial, braquiorradial, tibial e manguito rotador, e a abdução deixa de contar em dois grupos.
     * UX-FB-59: na mesma v12, ainda não publicada, dois exercícios de um braço deixam de trazer um pegador de duas mãos.
     * UX-FB-60: também na v12, toda participação segue `muscle_rules.tsv`, entram os movimentos de escápula, pegada e quadril que
     * faltavam, e trap bar, safety bar, landmine e suspensão viram equipamento.
     * UX-FB-68: ainda na v12, as regras seguem a revisão científica: 39 variações mudam de participação.
     */
    const val CATALOG_VERSION = 12

    private data class Base(val name: String, val mainGroup: MuscleGroup, val aliases: List<String>, val isRetired: Boolean, val traits: Set<TraitKind>, val moreTraits: Set<TraitKind>,
        val isCompound: Boolean)

    private fun keys(text: String) = text.split(',').filter { it.isNotEmpty() }
    private fun list(text: String) = text.split(';').filter { it.isNotEmpty() }
    private fun groups(text: String) = text.split(',').map { MuscleGroup.valueOf(it.substringBefore('=')) }.toSet()
    /** "BICEPS_SHORT=100": vale 1 mesmo sem ser o principal. */
    private fun fullGroups(text: String) = text.split(',').filter { it.endsWith("=100") }.map { MuscleGroup.valueOf(it.substringBefore('=')) }.toSet()

    private fun classification(text: String) = text.takeIf { it.isNotEmpty() }?.let { NativeExercise.Classification(groups(it), fullGroups(it)) }

    private fun rows(file: String, columns: Int): List<List<String>> =
        requireNotNull(NativeExercises::class.java.getResourceAsStream("/com/loggym/data/seed/$file")) { "Catálogo ausente: $file" }
            .bufferedReader(Charsets.UTF_8).useLines { lines ->
                lines.drop(1).filter { it.isNotBlank() }
                    .map { line -> line.split('\t').also { require(it.size == columns) { "Linha inválida em $file: ${it.first()}" } } }
                    .toList()
            }

    private fun kinds(text: String) = keys(text).mapTo(LinkedHashSet()) { key -> requireNotNull(TraitKind.fromKey(key)) { "Característica desconhecida: $key" } }

    private val baseRows: Map<String, Base> = rows("bases.tsv", 8)
        .associate { it[0] to Base(it[1], MuscleGroup.valueOf(it[2]), list(it[3]), it[4].toBooleanStrict(),
            kinds(it[5]), kinds(it[6]), it[7].toBooleanStrict()) }

    /** Cada linha é uma regra: para uma remada com o cotovelo rente, o dorsal vale 1. */
    private val rulesByBase: Map<String, List<MuscleRule>> = rows("muscle_rules.tsv", 11).map(::rule).also { rules ->
        require(rules.distinctBy { it.id }.size == rules.size) { "Regra de participação repetida" }
    }.groupBy { it.baseKey }

    /** A última coluna diz o que o perfil pergunta ou, nas outras regras, o que a combinação já deixa deduzir. */
    private fun rule(row: List<String>): MuscleRule {
        val isProfile = row[5].startsWith("=")
        val effects = keys(row[5].removePrefix("="))
        return MuscleRule(id = row[0], baseKey = row[2], typeKeys = if (row[3] == "*") emptySet() else keys(row[3]).toSet(), conditions = list(row[4]).map(::condition),
            isProfile = isProfile,
            factors = effects.associateTo(LinkedHashMap()) { MuscleGroup.valueOf(it.substringBefore(':')) to it.substringAfter(':').removeSuffix("!").toInt() },
            primary = effects.singleOrNull { it.endsWith("!") }?.let { MuscleGroup.valueOf(it.substringBefore(':')) }, priority = row[6].toInt(),
            confidence = RuleConfidence.valueOf(row[7]), evidence = keys(row[8]), reason = row[9], asks = if (isProfile) kinds(row[10]).toList() else emptyList(),
            presumes = if (isProfile) emptyList() else keys(row[10]).map { requireNotNull(VariationTrait.fromCode(it)) { "Característica desconhecida: $it" } })
    }

    private fun condition(text: String): RuleCondition = if (text.startsWith(EQUIPMENT)) RuleCondition.AnyEquipment(text.removePrefix(EQUIPMENT).split('|').mapTo(HashSet(), Equipment::valueOf))
        else text.substringBefore('=').let { kind -> RuleCondition.AnyTrait(text.split('|').mapTo(HashSet()) { option ->
            // "bench=75|90": sem o tipo, a alternativa é do mesmo tipo da primeira.
            val code = if ('=' in option) option else "$kind=$option"
            requireNotNull(VariationTrait.fromCode(code)) { "Característica desconhecida: $code" }
        }) }
    private val variationRows = rows("variations.tsv", 10)
    private val typeRows: List<Pair<String, VariationType>> = variationRows.map { it[0] to VariationType(it[1], it[2]) }
    /** Apoio das elevações de pernas, por pai e tipo. */
    private val details: Map<String, Map<String, VariationDetail>> = variationRows.filter { it[3].isNotEmpty() }.groupBy { it[0] }
        .mapValues { (_, types) -> types.associate { it[1] to VariationDetail(it[3], it[5]) } }
    private val typeNames = typeRows.associate { (base, type) -> (base to type.key!!) to type.name!! }

    private val typeInfo: Map<String, Map<String, VariationTypeInfo>> = variationRows.groupBy { it[0] }.mapValues { (base, types) ->
        types.associate { row ->
            val (options, kinds) = keys(row[7]).partition { '=' in it }
            val baseName = baseRows.getValue(base).name
            row[1] to VariationTypeInfo(row[6].ifEmpty { VariationNames.title(baseName, row[2]) }, baseName,
                kinds.mapTo(HashSet()) { requireNotNull(TraitKind.fromKey(it)) }, options.mapTo(HashSet()) { requireNotNull(VariationTrait.fromCode(it)) }, axis(row[8], row[9]))
        }
    }

    private fun axis(style: String, place: String): VariationAxis? = when {
        place.isEmpty() -> null
        style.isEmpty() -> VariationAxis.Position(place)
        else -> VariationAxis.Style(style.takeIf { it != "*" }?.let { requireNotNull(VariationTrait.fromCode(it)) }, place)
    }

    /** Inclui os retirados: as chaves publicadas continuam válidas. */
    val all: List<NativeExercise> = run {
        rows("exercises.tsv", 30).sortedBy { it[13].toInt() }.map { row ->
            val base = baseRows.getValue(row[1])
            val type = if (row[2].isEmpty()) VariationType(row[0], row[3]) else VariationType(row[2], typeNames.getValue(row[1] to row[2]))
            val equipment = row[8].takeIf { it.isNotEmpty() }?.let(Equipment::valueOf)
            val unilateral = row[6].toBooleanStrict()
            val alternating = row[7].toBooleanStrict()
            val beforeEquipment = row[28].takeIf { it.isNotEmpty() }?.let { NativeExercise.PublishedEquipment(if (it == "NONE") null else Equipment.valueOf(it)) }
            NativeExercise(
                key = row[0],
                name = row[3],
                muscleGroups = groups(row[4]),
                description = row[11],
                trackingType = TrackingType.valueOf(row[5]),
                isUnilateral = unilateral,
                catalogVersion = row[12].toInt(),
                equipment = equipment,
                isAlternating = alternating,
                catalog = ExerciseCatalogInfo(row[1], base.name, base.mainGroup, row[9].split(',').toSet(), list(row[10]), base.aliases, row[13].toInt(), type,
                    title = typeInfo[row[1]]?.titleOf(row[2], VariationTraits.decode(row[22])) ?: row[3]),
                published = row[15].takeIf { it.isNotEmpty() }?.let { NativeExercise.Published(it, groups(row[16])) },
                retiredSince = row[14].takeIf { it.isNotEmpty() }?.toInt(),
                beforeBases = if (row[17].isEmpty() && row[18].isEmpty()) null else NativeExercise.Variation(
                    when (row[17]) { "" -> if (beforeEquipment == null) equipment else beforeEquipment.equipment; "NONE" -> null; else -> Equipment.valueOf(row[17]) },
                    if (row[18].isEmpty()) unilateral else row[18] == "UNILATERAL", if (row[18].isEmpty()) alternating else row[18] == "ALTERNATING"),
                beforeParts = row[19].takeIf { it.isNotEmpty() }?.let(::groups),
                fullGroups = fullGroups(row[4]),
                beforeRegroup = row[20].takeIf { it.isNotEmpty() }?.let { NativeExercise.Placement(it, row[21]) },
                traits = VariationTraits.decode(row[22]),
                typeBeforeTraits = row[23].ifEmpty { null },
                beforeEvidence = classification(row[24]),
                beforeReview = classification(row[25]),
                beforeSplit = classification(row[26]),
                traitsBeforeHandles = row[27].takeIf { it.isNotEmpty() }?.let(VariationTraits::decode),
                beforeEquipment = beforeEquipment,
                offeredAgainSince = row[29].takeIf { it.isNotEmpty() }?.toInt(),
            )
        }
    }

    /** Combinações comuns, oferecidas na escolha guiada. */
    val available: List<NativeExercise> = all.filterNot { it.isRetired }

    val byKey: Map<String, NativeExercise> = all.associateBy { it.key }

    /** Combinação oferecida ou já publicada; as retiradas têm tipo próprio e não se misturam às demais. */
    val byCombination: Map<VariationKey, NativeExercise> = all.associateBy { it.combination }

    /** Exercícios pai na ordem da biblioteca; os retirados só aparecem para quem ainda tem variações deles. */
    val bases: List<ExerciseBase> = run {
        val variations = available.groupBy { it.catalog.parentKey }
        baseRows.map { (key, base) ->
            ExerciseBase(key, base.name, base.mainGroup, base.aliases, isCustom = false, isRetired = base.isRetired,
                types = offeredTypes(key, variations[key].orEmpty()), common = variations[key].orEmpty().map { it.toCatalogVariation() },
                details = details[key].orEmpty(), traitKinds = base.traits, moreTraitKinds = base.moreTraits, isCompound = base.isCompound, muscleRules = rulesByBase[key].orEmpty(), typeInfo = typeInfo[key].orEmpty())
        }
    }

    val basesByKey: Map<String, ExerciseBase> = bases.associateBy { it.key }

    /** Na ordem de `variations.tsv`; um tipo só com variações retiradas continua válido, mas não é oferecido. */
    private fun offeredTypes(baseKey: String, variations: List<NativeExercise>): List<VariationType> =
        variations.mapTo(HashSet()) { it.catalog.type.key }.let { used -> typeRows.filter { it.first == baseKey && it.second.key in used }.map { it.second } }

    /** Para onde foi cada tipo que mudou de pai ou de chave na v8 (Prancha › Lateral virou Abdominal › Prancha lateral). */
    val regrouped: Map<NativeExercise.Placement, NativeExercise.Placement> = all.filter { it.beforeRegroup != null }
        .associate { it.beforeRegroup!! to NativeExercise.Placement(it.catalog.parentKey, it.catalog.type.key!!) }

    /** O que cada tipo da v8 que dizia a característica virou na v9 (Remada › Baixa supinada virou Remada › Baixa, com pegada supinada). */
    val traitsOfOldTypes: Map<NativeExercise.Placement, Pair<String, VariationTraits>> = all.filter { it.typeBeforeTraits != null }
        .associate { NativeExercise.Placement(it.catalog.parentKey, it.typeBeforeTraits!!) to (it.catalog.type.key!! to (it.traitsBeforeHandles ?: it.traits)) }

    /**
     * UX-FB-47: nome curto de um nativo que mantém o nome do catálogo ou de uma variação de pai do catálogo com o nome que o app
     * sugeriu. O que a pessoa escreveu, inclusive o nome de um pai próprio, aparece como está.
     */
    fun shortTitle(row: ExerciseEntity): String? {
        val native = row.nativeKey?.let(byKey::get)
        if (native != null) return native.catalog.title.takeIf { row.name == native.name }
        val base = basesByKey[row.baseKey] ?: return null
        val typeName = row.variationName ?: row.variationKey?.let { typeName(row.baseKey, it) }
        val draft = VariationDraft(row.baseKey, VariationType(row.variationKey, typeName), row.equipment, row.isUnilateral, row.isAlternating, traits = row.traits)
        return if (row.name != base.suggestName(draft) && row.name != VariationNames.suggest(base.name, draft)) null else base.titleOf(draft.type, draft.traits)
    }

    /** Nome do tipo gravado pela chave, inclusive no pai em que ele estava até a v7; nulo quando não existe neste pai. */
    fun typeName(baseKey: String, typeKey: String): String? = typeNames[baseKey to typeKey]
        ?: byKey[typeKey]?.takeIf { (it.beforeRegroup?.baseKey == baseKey || it.catalog.parentKey == baseKey) && (it.catalog.type.key == typeKey || it.beforeRegroup?.typeKey == typeKey) }?.name

    private const val EQUIPMENT = "equipment:"

    private fun NativeExercise.toCatalogVariation() = CatalogVariation(key, name, catalog.type, equipment, isUnilateral, isAlternating,
        muscles, trackingType, description, catalog, traits)
}
