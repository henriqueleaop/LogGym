package com.loggym.domain.logic

import com.loggym.domain.model.CatalogVariation
import com.loggym.domain.model.Equipment
import com.loggym.domain.model.Exercise
import com.loggym.domain.model.ExerciseBase
import com.loggym.domain.model.ExerciseChoice
import com.loggym.domain.model.MuscleParticipations
import com.loggym.domain.model.TrackingType
import com.loggym.domain.model.VariationDetail
import com.loggym.domain.model.VariationDraft
import com.loggym.domain.model.VariationKey
import com.loggym.domain.model.VariationType

/** Como os lados trabalham: juntos, um por vez ou alternando a cada repetição. */
enum class Execution(val isUnilateral: Boolean, val isAlternating: Boolean) {
    BILATERAL(false, false), UNILATERAL(true, false), ALTERNATING(false, true);

    companion object {
        fun of(isUnilateral: Boolean, isAlternating: Boolean) = entries.first { it.isUnilateral == isUnilateral && it.isAlternating == isAlternating }
    }
}

/** UX-FB-30: tipo, equipamento e execução de uma variação dentro do pai. */
data class VariationForm(val type: VariationType, val equipment: Equipment?, val execution: Execution) {
    fun key(baseKey: String) = VariationKey(baseKey, type.id, equipment, execution.isUnilateral, execution.isAlternating)
}

/** Um movimento e as opções dele ("Baixa": triângulo, aberta, supinada). Sem opções, é um tipo só. */
data class Movement(val name: String?, val types: List<VariationType>) {
    val id: String get() = types.first().id
    operator fun contains(type: VariationType) = types.any { it.id == type.id }
}

/** O que a combinação escolhida significa: a variação que já existe, uma do catálogo ou uma nova, com valores sugeridos. */
data class ResolvedVariation(
    val form: VariationForm,
    val existing: Exercise?,
    val catalog: CatalogVariation?,
    val trackingType: TrackingType,
    val muscles: MuscleParticipations,
    val description: String?,
) {
    /** Existente: vale o cadastro dela. Nova: [edited] substitui a participação sugerida e [note] é a observação dela. */
    fun choice(baseKey: String, edited: MuscleParticipations?, saveToLibrary: Boolean, note: String? = null): ExerciseChoice =
        if (existing != null) ExerciseChoice.Existing(existing.id, saveToLibrary)
        else ExerciseChoice.New(VariationDraft(baseKey, form.type, form.equipment, form.execution.isUnilateral, form.execution.isAlternating,
            trackingType, edited ?: muscles, description, note), saveToLibrary)
}

/**
 * UX-FB-30: opções da escolha guiada de um pai. As combinações comuns (do catálogo e as já gravadas em [own]) vêm primeiro;
 * qualquer outra continua possível e recebe a participação e o registro da mais parecida.
 */
class VariationOptions(val base: ExerciseBase, val own: List<Exercise>) {
    private data class Known(val form: VariationForm, val trackingType: TrackingType, val muscles: MuscleParticipations)

    private val known: List<Known> =
        base.common.map { Known(VariationForm(it.type, it.equipment, Execution.of(it.isUnilateral, it.isAlternating)), it.trackingType, it.muscles) } +
            own.map { Known(formOf(it), it.trackingType, it.muscles) }

    /** Na ordem do catálogo, com os tipos criados pelo usuário no fim. */
    val types: List<VariationType> = known.mapTo(HashSet()) { it.form.type.id }.let { used -> base.types.filter { it.id in used } }
        .plus(known.map { it.form.type }).distinctBy { it.id }

    fun detailOf(type: VariationType): VariationDetail? = base.details[type.id]

    /** Os tipos por movimento, na ordem deles; [selected] entra mesmo quando já saiu das opções. */
    fun movements(selected: VariationType? = null): List<Movement> = (types + listOfNotNull(selected)).distinctBy { it.id }
        .groupBy { detailOf(it)?.movement ?: it.name }.map { (name, types) -> Movement(name, types) }

    fun movementOf(type: VariationType): Movement = movements(type).first { type in it }

    /** Trocar de movimento mantém a mesma pegada quando ela existe nele. */
    fun withMovement(form: VariationForm, movement: Movement): VariationForm = detailOf(form.type)?.name.let { current ->
        withType(form, movement.types.firstOrNull { current != null && detailOf(it)?.name == current } ?: movement.types.first())
    }

    /** Trocar só a pegada não mexe no equipamento nem na execução. */
    fun withDetail(form: VariationForm, type: VariationType): VariationForm = form.copy(type = type)

    /** Uma forma só: não há o que escolher. */
    val isSingle: Boolean = known.distinctBy { it.form.key(base.key) }.size == 1

    val saved: List<Exercise> = own.filter { it.inLibrary }

    /** Comuns para o movimento, seja qual for a pegada; num tipo novo, as do pai inteiro. As máquinas são uma opção só: os detalhes vêm depois. */
    fun equipments(type: VariationType): List<Equipment?> = ofMovement(type).map { it.form.equipment?.family }.distinct()

    fun executions(type: VariationType, equipment: Equipment?): List<Execution> =
        ofMovement(type).let { all -> all.filter { it.form.equipment?.family == equipment?.family }.ifEmpty { all } }.map { it.form.execution }.distinct()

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
    fun withType(form: VariationForm, type: VariationType): VariationForm = nearest(form.copy(type = type))

    fun withEquipment(form: VariationForm, equipment: Equipment?): VariationForm = form.copy(equipment = equipment).let { next ->
        val common = executions(next.type, equipment)
        if (next.execution in common || equipment?.family !in equipments(next.type)) next else next.copy(execution = common.first())
    }

    private fun nearest(form: VariationForm): VariationForm {
        val options = ofType(form.type)
        val sameFamily = options.filter { it.form.equipment?.family == form.equipment?.family }
        val best = sameFamily.firstOrNull { it.form.execution == form.execution } ?: sameFamily.firstOrNull() ?: options.firstOrNull() ?: return form
        // Os detalhes informados da máquina continuam enquanto for uma máquina.
        return form.copy(equipment = if (sameFamily.isEmpty()) best.form.equipment else form.equipment, execution = best.form.execution)
    }

    fun resolve(form: VariationForm): ResolvedVariation {
        val key = form.key(base.key)
        val existing = own.firstOrNull { it.combination == key }
        val catalog = base.common.firstOrNull { VariationForm(it.type, it.equipment, Execution.of(it.isUnilateral, it.isAlternating)).key(base.key) == key }
        val like = known.filter { it.form.type.id == form.type.id }.ifEmpty { ofMovement(form.type) }.let { all -> all.firstOrNull { it.form.equipment == form.equipment }
            ?: all.firstOrNull { it.form.equipment?.family == form.equipment?.family } ?: all.firstOrNull() }
        return ResolvedVariation(form, existing, catalog,
            trackingType = existing?.trackingType ?: catalog?.trackingType ?: like?.trackingType ?: TrackingType.WEIGHT_REPS,
            muscles = existing?.muscles ?: catalog?.muscles ?: like?.muscles ?: MuscleParticipations.NONE,
            description = existing?.description ?: catalog?.description)
    }

    private fun ofMovement(type: VariationType): List<Known> = movementOf(type).let { movement -> known.filter { it.form.type in movement } }
        .ifEmpty { known }

    private fun ofType(type: VariationType): List<Known> = known.filter { it.form.type.id == type.id }.ifEmpty { known }

    companion object {
        fun formOf(exercise: Exercise) = VariationForm(exercise.type, exercise.equipment, Execution.of(exercise.isUnilateral, exercise.isAlternating))
    }
}
