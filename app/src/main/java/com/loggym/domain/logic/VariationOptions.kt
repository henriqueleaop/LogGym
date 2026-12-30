package com.loggym.domain.logic

import com.loggym.domain.model.VariationTraits
import com.loggym.domain.model.VariationTrait
import com.loggym.domain.model.TraitKind
import com.loggym.domain.model.CatalogVariation
import com.loggym.domain.model.Equipment
import com.loggym.domain.model.Exercise
import com.loggym.domain.model.ExerciseBase
import com.loggym.domain.model.ExerciseChoice
import com.loggym.domain.model.MuscleGroup
import com.loggym.domain.model.MuscleParticipations
import com.loggym.domain.model.SuggestedMuscles
import com.loggym.domain.model.TrackingType
import com.loggym.domain.model.VariationDetail
import com.loggym.domain.model.VariationDraft
import com.loggym.domain.model.VariationKey
import com.loggym.domain.model.VariationAxis
import com.loggym.domain.model.VariationType

/** Como os lados trabalham: juntos, um por vez ou alternando a cada repetição. */
enum class Execution(val isUnilateral: Boolean, val isAlternating: Boolean) {
    BILATERAL(false, false), UNILATERAL(true, false), ALTERNATING(false, true);

    companion object {
        fun of(isUnilateral: Boolean, isAlternating: Boolean) = entries.first { it.isUnilateral == isUnilateral && it.isAlternating == isAlternating }
    }
}

/** UX-FB-30 e UX-FB-48: tipo, equipamento, execução e características de uma variação dentro do pai. */
data class VariationForm(val type: VariationType, val equipment: Equipment?, val execution: Execution, val traits: VariationTraits = VariationTraits.NONE) {
    fun key(baseKey: String) = VariationKey(baseKey, type.id, equipment, execution.isUnilateral, execution.isAlternating, traits)
}

/** Onde ou em que posição um movimento é feito: o tipo gravado e o nome mostrado. */
data class Place(val type: VariationType, val name: String?)

/**
 * Um movimento e os lugares dele ("Elevação de pernas": solo, banco, barra fixa). Sem opções, é um tipo só. Com [style], é um jeito de
 * fazer que se combina com qualquer posição ("Martelo": livre, banco Scott, banco inclinado).
 */
data class Movement(val name: String?, val places: List<Place>, val style: VariationType? = null) {
    val id: String get() = places.first().type.id
}

/** O que a combinação escolhida significa: a variação que já existe, uma do catálogo ou uma nova, com valores sugeridos. */
data class ResolvedVariation(
    val form: VariationForm,
    val existing: Exercise?,
    val catalog: CatalogVariation?,
    val trackingType: TrackingType,
    val muscles: MuscleParticipations,
    val description: String?,
    /** UX-FB-60: o que as regras sugerem para esta combinação e por quê; nulo quando o exercício não tem regras. */
    val suggestion: SuggestedMuscles? = null,
) {
    /** [edited] substitui a participação, da existente ou da sugerida para uma nova; [note] é a observação de uma nova. */
    fun choice(baseKey: String, edited: MuscleParticipations?, saveToLibrary: Boolean, note: String? = null): ExerciseChoice =
        if (existing != null) ExerciseChoice.Existing(existing.id, saveToLibrary, edited?.takeIf { it != existing.muscles })
        else ExerciseChoice.New(VariationDraft(baseKey, form.type, form.equipment, form.execution.isUnilateral, form.execution.isAlternating,
            trackingType, edited ?: muscles, description, note, form.traits), saveToLibrary)
}

/**
 * UX-FB-30: opções da escolha guiada de um pai. As combinações comuns (do catálogo e as já gravadas em [own]) vêm primeiro;
 * qualquer outra continua possível e recebe a participação e o registro da mais parecida.
 */
class VariationOptions(val base: ExerciseBase, val own: List<Exercise>) {
    private data class Known(val form: VariationForm, val trackingType: TrackingType, val muscles: MuscleParticipations, val isOwn: Boolean = false)

    private val known: List<Known> =
        base.common.map { Known(formOf(it), it.trackingType, it.muscles) } +
            own.map { Known(formOf(it), it.trackingType, it.muscles, isOwn = true) }

    /** Na ordem do catálogo, com os tipos criados pelo usuário no fim. */
    val types: List<VariationType> = known.mapTo(HashSet()) { it.form.type.id }.let { used -> base.types.filter { it.id in used } }
        .plus(known.map { it.form.type }).distinctBy { it.id }

    fun detailOf(type: VariationType): VariationDetail? = base.details[type.id]

    /** Os tipos por movimento, na ordem deles; [selected] entra mesmo quando já saiu das opções. */
    fun movements(selected: VariationType? = null): List<Movement> {
        val all = (types + listOfNotNull(selected)).distinctBy { it.id }
        val (styles, others) = all.partition { axisOf(it) is VariationAxis.Style }
        // As posições não são movimentos: aparecem dentro de cada jeito de fazer.
        val (positions, single) = others.partition { styles.isNotEmpty() && axisOf(it) is VariationAxis.Position }
        return styles.map { style -> Movement(style.name, (listOf(style) + positions).map { Place(it, axisOf(it)?.place) }, style) } +
            single.groupBy { detailOf(it)?.movement ?: it.name }.map { (name, types) -> Movement(name, types.map { Place(it, detailOf(it)?.name) }) }
    }

    fun movementOf(form: VariationForm): Movement = movements(form.type).first { form in it }

    operator fun Movement.contains(form: VariationForm): Boolean =
        places.any { it.type.id == form.type.id } && (style == null || base.styleOf(form.type, form.traits)?.id == style.id)

    /** Para a tela, que não enxerga a extensão. */
    fun isIn(form: VariationForm, movement: Movement): Boolean = form in movement

    private fun axisOf(type: VariationType): VariationAxis? = base.typeInfo[type.key]?.axis

    /** Características que o tipo não diz e que existem neste equipamento. As já informadas aparecem sempre. */
    fun traitKinds(form: VariationForm): List<TraitKind> = TraitKind.entries.filter { kind ->
        form.traits[kind] != null || kind.fits(form.equipment) && kind !in base.typeInfo[form.type.id]?.impliedKinds.orEmpty() && when (kind) {
            TraitKind.WIDTH -> !form.execution.isUnilateral
            else -> true
        } && (base.isCustom || kind in base.traitKinds || kind in base.moreTraitKinds)
    }

    /** Parte de [traitKinds] que fica à vista; o resto é "Mais características". */
    fun mainTraitKinds(form: VariationForm): List<TraitKind> = traitKinds(form).filter { it in base.traitKinds || form.traits[it] != null }

    /**
     * Sem as opções que são outro tipo do mesmo exercício nem as que não cabem no número de mãos ou no que elas seguram: a corda dupla num
     * braço, o estribo nos dois, girar a mão numa barra.
     */
    fun traitOptions(form: VariationForm, kind: TraitKind): List<VariationTrait> =
        kind.options.filter { option ->
            option in form.traits || option !in base.typeInfo[form.type.id]?.otherTypes.orEmpty() && !(option.isTwoHanded && form.execution.isUnilateral) && fits(option, form.equipment) &&
                !(option.isOneHanded && form.execution == Execution.BILATERAL && form.equipment == Equipment.CABLE && known.none { it.form.type.id == form.type.id && option in it.form.traits })
        }

    private fun fits(option: VariationTrait, equipment: Equipment?): Boolean = when (option) {
        // Uma mão para cada lado só se usa para a barra não rolar.
        VariationTrait.MIXED -> base.isCustom || base.key in mixedGrip
        VariationTrait.ROTATING -> equipment !in fixedBars
        // Faz parte da máquina: numa polia, o pegador é sempre trocável.
        VariationTrait.FIXED_HANDLE, VariationTrait.PAD -> equipment?.isMachine == true
        VariationTrait.ANKLE_STRAP -> base.isCustom || base.key in legBases
        // Na perna, só o que prende no pé ou no tornozelo.
        else -> option.kind != TraitKind.HANDLE || base.key !in legBases || option in onFoot
    }

    /** Trocar de movimento mantém o mesmo apoio ou a mesma posição quando existe nele. */
    fun withMovement(form: VariationForm, movement: Movement): VariationForm = placeIn(movement, form).let { place ->
        if (movement.style != null) withPlace(form, movement, place) else withType(form, place.type)
    }

    /** O lugar de [form] dentro de outro movimento; sem equivalente, o primeiro. */
    fun placeIn(movement: Movement, form: VariationForm): Place = detailOf(form.type)?.name.let { current ->
        movement.places.firstOrNull { it.type.id == form.type.id || current != null && it.name == current } ?: movement.places.first()
    }

    fun withExecution(form: VariationForm, execution: Execution): VariationForm =
        form.copy(execution = execution, traits = if (execution.isUnilateral && !form.execution.isUnilateral) form.traits.forOneArm() else form.traits)

    /**
     * Trocar só o apoio não mexe no equipamento nem na execução. Uma posição que não existe com o equipamento atual, como a polia alta
     * com halteres, assume o que é comum nela.
     */
    fun withPlace(form: VariationForm, movement: Movement, place: Place): VariationForm {
        if (movement.style == null) return form.copy(type = place.type)
        val target = restyled(form, movement, place)
        val pool = commonOf(target)
        val best = pool.filter { it.form.equipment?.family == form.equipment?.family }.ifEmpty { pool }.let { same -> same.firstOrNull { it.form.execution == form.execution } ?: same.first() }
        val equipment = if (best.form.equipment?.family == form.equipment?.family) form.equipment else best.form.equipment
        val traits = traitsAmong(form, pool.filter { it.form.equipment?.family == equipment?.family && it.form.execution == best.form.execution }, equipment)
        return restyled(target.copy(equipment = equipment, execution = best.form.execution, traits = traits), movement, place)
    }

    /** Só o tipo e a característica do jeito de fazer; o resto do que foi informado fica. */
    fun restyled(form: VariationForm, movement: Movement, place: Place): VariationForm {
        val style = movement.style ?: return form.copy(type = place.type)
        val said = base.types.mapNotNullTo(HashSet(), base::traitOf)
        val kind = said.first().kind
        val trait = if (axisOf(place.type) is VariationAxis.Style) null else base.traitOf(style)
        // O jeito anterior sai: a mão neutra do Martelo não acompanha a Direta.
        return form.copy(type = place.type, traits = form.traits.with(kind, trait ?: form.traits[kind]?.takeIf { it !in said && kind !in base.typeInfo[place.type.key]?.impliedKinds.orEmpty() }))
    }

    /** Uma forma só: não há o que escolher. */
    val isSingle: Boolean = known.distinctBy { it.form.key(base.key) }.size == 1

    val saved: List<Exercise> = own.filter { it.inLibrary }

    /** Comuns para o movimento, seja qual for o apoio; num tipo novo, as do pai inteiro. As máquinas são uma opção só: os detalhes vêm depois. */
    fun equipments(form: VariationForm): List<Equipment?> = commonOf(form).map { it.form.equipment?.family }.distinct()

    fun executions(form: VariationForm, equipment: Equipment?): List<Execution> =
        commonOf(form).let { all -> all.filter { it.form.equipment?.family == equipment?.family }.ifEmpty { all } }.map { it.form.execution }.distinct()

    /** O tipo que já tem este nome, para não criar outro igual. */
    fun typeNamed(name: String): VariationType = ExerciseNames.clean(name).let { clean ->
        (types + base.types).firstOrNull { it.name != null && ExerciseNames.searchKey(it.name) == ExerciseNames.searchKey(clean) } ?: VariationType(null, clean)
    }

    fun find(key: VariationKey): VariationForm? = known.firstOrNull { it.form.key(base.key) == key }?.form

    /** Começa pelo que a pessoa já salvou; senão, pela combinação mais comum. [excluded] já está no mesmo treino. */
    fun initial(excluded: Set<Long> = emptySet()): VariationForm? {
        val taken = own.filter { it.id in excluded }.mapTo(HashSet()) { it.combination }
        return saved.firstOrNull { it.id !in excluded }?.let(::formOf)
            ?: (known.firstOrNull { it.form.key(base.key) !in taken } ?: known.firstOrNull())?.form
    }

    /** Para criar: a primeira combinação comum que ainda não foi gravada. */
    fun firstUnused(): VariationForm? = known.firstOrNull { (form) -> own.none { it.combination == form.key(base.key) } }?.form ?: initial()

    /** Trocar de tipo mantém equipamento e execução quando são comuns nele; senão, assume a primeira combinação comum. */
    fun withType(form: VariationForm, type: VariationType): VariationForm = nearest(form, type)

    fun withEquipment(form: VariationForm, equipment: Equipment?): VariationForm = form.copy(equipment = equipment).let { next ->
        val common = executions(next, equipment)
        val kept = if (next.execution in common || equipment?.family !in equipments(next)) next else next.copy(execution = common.first())
        val options = ofType(form.type).filter { it.form.type.id == form.type.id && it.form.equipment?.family == equipment?.family }
        val changed = if (equipment?.family == form.equipment?.family) kept.copy(traits = form.traits.fitting(equipment)) else kept.copy(traits = traitsAmong(form, options.filter { it.form.execution == kept.execution }.ifEmpty { options }, equipment))
        // Martelo no Scott continua martelo, mesmo num equipamento em que o comum é a palma para cima.
        val trait = base.styleOf(form.type, form.traits)?.takeIf { it.id != form.type.id }?.let(base::traitOf) ?: return changed
        return changed.copy(traits = changed.traits.with(trait.kind, trait))
    }

    /**
     * Uma combinação conhecida leva às características da mais parecida no destino, como a Francesa na polia, que é com corda.
     * O que a pessoa montou por conta própria continua, menos o que não existe no equipamento novo.
     */
    private fun traitsAmong(from: VariationForm, options: List<Known>, equipment: Equipment?): VariationTraits {
        val isKnown = from.traits.isEmpty || known.any { it.form.key(base.key) == from.key(base.key) }
        val best = if (isKnown) options.maxByOrNull { it.form.traits.likeness(from.traits) } else null
        return best?.form?.traits ?: from.traits.fitting(equipment)
    }

    private fun nearest(from: VariationForm, type: VariationType): VariationForm {
        val form = from.copy(type = type)
        val options = ofType(form.type)
        val sameFamily = options.filter { it.form.equipment?.family == form.equipment?.family }
        val pool = sameFamily.ifEmpty { options.filter { it.form.equipment?.family == options.firstOrNull()?.form?.equipment?.family } }
        val best = pool.firstOrNull { it.form.execution == form.execution } ?: pool.firstOrNull() ?: return form
        val equipment = if (sameFamily.isEmpty()) best.form.equipment else form.equipment
        val isOffered = options.any { it.form.type.id == type.id }
        val traits = if (isOffered) traitsAmong(from, pool.filter { it.form.execution == best.form.execution }, equipment) else from.traits.fitting(equipment)
        // Os detalhes informados da máquina continuam enquanto for uma máquina.
        return form.copy(equipment = equipment, execution = best.form.execution, traits = traits)
    }

    fun resolve(form: VariationForm): ResolvedVariation {
        val key = form.key(base.key)
        val existing = own.firstOrNull { it.combination == key }
        val catalog = base.common.firstOrNull { formOf(it).key(base.key) == key }
        val like = known.filter { it.form.type.id == form.type.id }.ifEmpty { commonOf(form) }.let { all -> all.filter { it.form.equipment == form.equipment }
            .ifEmpty { all.filter { it.form.equipment?.family == form.equipment?.family } }.ifEmpty { all }.maxByOrNull { it.form.traits.likeness(form.traits) } }
        val suggestion = MuscleRules.suggest(base.muscleRules, form.type.key, form.equipment, form.traits, like?.muscles)
        return ResolvedVariation(form, existing, catalog,
            trackingType = existing?.trackingType ?: catalog?.trackingType ?: like?.trackingType ?: TrackingType.WEIGHT_REPS,
            muscles = existing?.muscles ?: catalog?.muscles ?: like?.takeIf { it.isAdjustedLike(suggestion) }?.muscles ?: suggestion?.muscles ?: like?.muscles ?: MuscleParticipations.NONE,
            description = existing?.description ?: catalog?.description, suggestion = suggestion)
    }

    /**
     * O ajuste da pessoa numa variação parecida vale para esta quando nada do que as separa muda a participação. Um ajuste em músculos
     * que o app já dividiu não passa adiante.
     */
    private fun Known.isAdjustedLike(suggestion: SuggestedMuscles?): Boolean = isOwn && suggestion != null && muscles.groups.isNotEmpty() &&
        muscles.groups.none { it in MuscleGroup.legacy } && MuscleRules.suggest(base.muscleRules, form.type.key, form.equipment, form.traits, null)?.muscles == suggestion.muscles

    /** As combinações conhecidas do mesmo movimento, seja qual for o apoio. Com dois eixos, as desta posição que cabem neste jeito de fazer. */
    private fun commonOf(form: VariationForm): List<Known> {
        val movement = movementOf(form)
        val style = movement.style ?: return known.filter { it.form in movement }.ifEmpty { known }
        val here = known.filter { it.form.type.id == form.type.id }
        val (exact, others) = here.partition { it.form in movement }
        // A polia do Martelo não leva a corda ao banco Scott, que não tem polia; o halter, sim.
        val held = known.filter { it.form.type.id == style.id }.mapTo(HashSet()) { it.form.equipment?.oneOrTwo }
        return (exact + others.filter { it.form.equipment?.oneOrTwo in held }).ifEmpty { here }.ifEmpty { known }
    }

    private val Equipment.oneOrTwo: Equipment get() = when (this) { Equipment.DUMBBELL -> Equipment.DUMBBELLS; Equipment.CABLE -> Equipment.CABLES; else -> family }

    private fun ofType(type: VariationType): List<Known> = known.filter { it.form.type.id == type.id }.ifEmpty { known }

    companion object {
        private val mixedGrip = setOf("levantamento_terra", "encolhimento", "barra_fixa")
        private val legBases = setOf("extensao_de_joelhos", "flexao_de_joelhos", "extensao_de_quadril", "abducao_de_quadril", "aducao_de_quadril", "flexao_de_quadril", "dorsiflexao_de_tornozelo")
        private val onFoot = setOf(VariationTrait.SINGLE_HANDLE, VariationTrait.STRAP_HANDLE)
        private val fixedBars = setOf(Equipment.BARBELL, Equipment.EZ_BAR, Equipment.SMITH, Equipment.TRAP_BAR, Equipment.MULTI_GRIP_BAR, Equipment.SAFETY_BAR)

        fun formOf(exercise: Exercise) = VariationForm(exercise.type, exercise.equipment, Execution.of(exercise.isUnilateral, exercise.isAlternating), exercise.traits)
        fun formOf(variation: CatalogVariation) = VariationForm(variation.type, variation.equipment, Execution.of(variation.isUnilateral, variation.isAlternating), variation.traits)
    }
}
