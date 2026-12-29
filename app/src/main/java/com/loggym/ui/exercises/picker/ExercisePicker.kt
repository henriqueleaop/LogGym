package com.loggym.ui.exercises.picker

import androidx.lifecycle.SavedStateHandle
import com.loggym.domain.logic.ExerciseSearch
import com.loggym.domain.logic.Execution
import com.loggym.domain.logic.ResolvedVariation
import com.loggym.domain.logic.VariationForm
import com.loggym.domain.logic.VariationOptions
import com.loggym.domain.model.*
import com.loggym.domain.repository.ExerciseRepository
import com.loggym.ui.exercises.ExerciseEditorState
import com.loggym.ui.plans.TargetForm
import com.loggym.ui.plans.TargetFormError
import com.loggym.ui.plans.TargetFormResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.text.Collator
import java.time.Instant
import java.util.Locale

/** Pais, variações gravadas e quando cada uma foi treinada pela última vez. */
data class ExerciseLibrary(val bases: List<ExerciseBase> = emptyList(), val exercises: List<Exercise> = emptyList(),
    val training: Map<Long, ExerciseTraining> = emptyMap()) {
    private val byBase by lazy { exercises.groupBy { it.baseKey } }
    fun variationsOf(baseKey: String): List<Exercise> = byBase[baseKey].orEmpty()
    fun base(key: String): ExerciseBase? = bases.firstOrNull { it.key == key }
    fun options(baseKey: String): VariationOptions? = base(baseKey)?.let { VariationOptions(it, variationsOf(baseKey)) }

    /** Observação do exercício pai e a da variação, nesta ordem. */
    fun standingNote(exerciseId: Long?): String? = exercises.firstOrNull { it.id == exerciseId }
        ?.let { listOfNotNull(base(it.baseKey)?.note, it.userNote).joinToString(" · ").ifEmpty { null } }

    fun lastTrainedIn(baseKey: String): Instant? = variationsOf(baseKey).mapNotNull { training[it.id]?.last }.maxOrNull()

    /** Vezes em que alguma variação do pai entrou em um treino concluído. */
    fun workoutsOf(baseKey: String): Int = variationsOf(baseKey).sumOf { training[it.id]?.workouts ?: 0 }

    /** Famílias de equipamento das combinações comuns e das variações gravadas. */
    fun equipmentsOf(base: ExerciseBase): Set<Equipment> =
        (base.common.map { it.equipment } + variationsOf(base.key).map { it.equipment }).mapNotNullTo(LinkedHashSet()) { it?.family }

    /** Variações em que [select] é verdadeiro, das treinadas há menos tempo às nunca treinadas; o resto segue a ordem alfabética. */
    fun byLastTrained(select: (Exercise) -> Boolean): List<Exercise> =
        exercises.filter(select).sortedWith(compareByDescending<Exercise, Instant?>(nullsFirst()) { training[it.id]?.last }.thenBy { it.name })

    /**
     * UX-FB-48: o que pode entrar no lugar de [exerciseId]: antes, o que já foi treinado para o mesmo músculo principal; depois,
     * os outros exercícios dele e, por fim, os demais. O exercício atual não entra: para ele existe "Trocar variação".
     */
    fun alternativesTo(exerciseId: Long, hierarchy: MuscleHierarchy, excluded: Set<Long> = emptySet(), type: TrackingType? = null): Alternatives? {
        val current = exercises.firstOrNull { it.id == exerciseId } ?: return null
        val exact = current.mainGroup ?: return null
        // Um peito superior também serve no lugar de outro peito: o subgrupo só decide quem vem antes.
        // UX-FB-56: a rosca martelo é de Braquial, mas serve no lugar de outra rosca, e outra rosca no lugar dela.
        val group = if (hierarchy.parentOf(exact) == null) current.browseGroup?.let(hierarchy::rootOf) ?: exact else hierarchy.rootOf(exact)
        val same = setOf(group, hierarchy.rootOf(exact))
        fun MuscleGroupId?.isSame() = this != null && hierarchy.rootOf(this) in same
        fun Exercise.isSame() = mainGroup.isSame() || mainGroup?.let(hierarchy::parentOf) == null && browseGroup.isSame()
        val trained = byLastTrained { it.id in training && it.isSame() && it.baseKey != current.baseKey && it.id !in excluded && (type == null || it.trackingType == type) }.sortedBy { it.mainGroup != exact }
        val (sameMuscle, others) = search("", null, hierarchy, type).map { it.base }.filter { it.key != current.baseKey }
            .partition { base -> base.mainGroup.isSame() || variationsOf(base.key).any { it.isSame() } }
        return Alternatives(group, trained, sameMuscle, others)
    }

    data class Alternatives(val group: MuscleGroupId, val trained: List<Exercise>, val sameMuscle: List<ExerciseBase>, val others: List<ExerciseBase>)

    /** Grupos usados para filtrar um pai: o dele, os das variações gravadas e o principal de cada variação comum do catálogo. */
    fun groupsOf(base: ExerciseBase): Set<MuscleGroupId> =
        variationsOf(base.key).flatMapTo(LinkedHashSet()) { listOfNotNull(it.browseGroup, it.mainGroup) } + listOfNotNull(base.mainGroup) + base.common.mapNotNull { it.muscles.primary }

    /** Os do usuário no meio dos nativos: sem busca, a ordem é só a alfabética. */
    private val alphabetical by lazy { Collator.getInstance(Locale.forLanguageTag("pt-BR")).let { c -> bases.sortedWith { a, b -> c.compare(a.name, b.name) } } }

    /** Pais da busca e do grupo; com [type], só os que têm alguma variação com esse tipo de registro. */
    fun search(query: String, group: MuscleGroupId?, hierarchy: MuscleHierarchy, type: TrackingType? = null): List<ExerciseSearch.BaseMatch> =
        ExerciseSearch.bases(if (query.isBlank()) alphabetical else bases, exercises, query).filter { (base) ->
            (group == null || base.mainGroup == group || (hierarchy.parentOf(group) == null && base.mainGroup?.let(hierarchy::rootOf) == group) ||
                variationsOf(base.key).any { hierarchy.matches(it, group) } ||
                // Também acha o pai pelas variações que a pessoa ainda não salvou.
                base.common.any { it.muscles.primary == group }) &&
                (type == null || base.common.any { it.trackingType == type } || variationsOf(base.key).any { it.trackingType == type })
        }
}

fun ExerciseRepository.observeLibrary(): Flow<ExerciseLibrary> = combine(observeBases(), observeAll(), observeTraining(), ::ExerciseLibrary)

/** Participação digitada, na forma que pode ser guardada. [exerciseId] é a variação a que ela pertence; nulo, uma nova. */
@Serializable
data class EditedMuscles(val factors: Map<String, String>, val primary: String?, val chosen: List<String>, val exerciseId: Long? = null) {
    fun toEditor() = ExerciseEditorState(null, factors = factors.entries.mapNotNull { (key, text) -> MuscleGroupId.parse(key)?.let { it to text } }.toMap(),
        primaryGroup = primary?.let(MuscleGroupId::parse), chosen = chosen.mapNotNull(MuscleGroupId::parse).toSet())

    companion object {
        fun from(editor: ExerciseEditorState) = EditedMuscles(editor.factors.mapKeys { it.key.key }, editor.primaryGroup?.key, editor.chosen.map { it.key })
        fun from(muscles: MuscleParticipations) = from(ExerciseEditorState.withMuscles(muscles))
    }
}

/** Folha de um pai: combinação escolhida, participação editada, salvar ou não e a meta. */
@Serializable
data class VariationSelection(
    val baseKey: String,
    val typeKey: String? = null,
    val typeName: String? = null,
    /** Texto de "Criar outra"; nulo quando o tipo veio das opções. */
    val newType: String? = null,
    val equipment: String? = null,
    val execution: Execution = Execution.BILATERAL,
    /** Na forma gravada ([VariationTraits.encode]). */
    val traits: String = "",
    val muscles: EditedMuscles? = null,
    val save: Boolean = false,
    /** Observação de uma variação nova. */
    val note: String = "",
    val target: TargetForm = TargetForm(),
    val targetError: TargetFormError? = null,
    /** Segunda etapa, a da meta. */
    val onTarget: Boolean = false,
) {
    fun form(options: VariationOptions) = VariationForm(newType?.let(options::typeNamed) ?: VariationType(typeKey, typeName),
        Equipment.fromKey(equipment), execution, VariationTraits.decode(traits))

    fun with(form: VariationForm) = copy(typeKey = form.type.key, typeName = form.type.name, newType = null, equipment = form.equipment?.key,
        execution = form.execution, traits = form.traits.encode())

    /** A meta acompanha o tipo de registro e a execução; o que já foi escolhido fica. Sem meta ainda, começa na padrão. */
    fun aligned(options: VariationOptions): VariationSelection {
        val resolved = options.resolve(form(options))
        val unilateral = resolved.form.execution.isUnilateral
        val fresh = TargetForm.suggested(resolved.trackingType, unilateral)
        val keepsType = target.trackingType == resolved.trackingType
        val keepsSide = target.unilateral == unilateral && keepsType
        val kept = when {
            target.sets.isBlank() && target == TargetForm(trackingType = target.trackingType, unilateral = target.unilateral) -> fresh
            keepsType -> target
            // Repetições e duração são guardadas em campos separados: voltar ao tipo anterior traz o que havia.
            resolved.trackingType == TrackingType.TIME -> target.copy(durationSeconds = target.durationSeconds.ifBlank { fresh.durationSeconds })
            else -> if (target.repMax.isBlank() && target.fixedReps.isBlank()) target.copy(repMin = fresh.repMin, repMax = fresh.repMax) else target
        }
        return copy(target = kept.copy(trackingType = resolved.trackingType, unilateral = unilateral,
            sideRestSeconds = if (keepsSide) target.sideRestSeconds else fresh.sideRestSeconds), targetError = null,
            // Escolher outra variação gravada mostra a participação dela, e não a que foi digitada para a anterior.
            muscles = muscles?.takeIf { it.exerciseId == resolved.existing?.id })
    }
}

/** [contextId] é a divisão, no plano; [replacingId], o item a trocar. */
@Serializable
data class ExercisePickerState(val contextId: Long = 0, val replacingId: Long? = null, val query: String = "", val group: String? = null,
    /** Aberta por "Trocar variação": voltar fecha em vez de mostrar a lista. */
    val direct: Boolean = false, val selection: VariationSelection? = null, val suspended: Boolean = false, val createdId: Long? = null)

/** Regras do lugar em que a escolha foi aberta. */
data class PickerRules(
    val replacedName: String? = null,
    val replacedExerciseId: Long? = null,
    /** Mesmo tipo de registro na troca: a meta atual continua. */
    val keepTargetFor: TrackingType? = null,
    /** Já estão no mesmo treino. */
    val excluded: Set<Long> = emptySet(),
    /** O histórico só corrige a identidade com o mesmo tipo de registro. */
    val requiredType: TrackingType? = null,
    val withTarget: Boolean = true,
) {
    fun asksTarget(type: TrackingType) = withTarget && type != keepTargetFor
}

enum class PickProblem { BLANK_TYPE, INVALID_MUSCLES, CURRENT, ALREADY_THERE, OTHER_TRACKING }

/** Escolha confirmada; [target] nulo mantém a meta atual. */
data class PickedExercise(val choice: ExerciseChoice, val target: ExerciseTarget?)

/** Participação digitada, quando é válida e difere da que a variação tem ou receberia. */
internal fun VariationSelection.newMuscles(resolved: ResolvedVariation): MuscleParticipations? =
    muscles?.toEditor()?.takeUnless { it.hasInvalidFactor }?.toMuscles()?.takeIf { it != resolved.muscles }

internal fun VariationSelection.problem(resolved: ResolvedVariation, rules: PickerRules): PickProblem? = when {
    newType != null && newType.isBlank() -> PickProblem.BLANK_TYPE
    muscles?.toEditor()?.hasInvalidFactor == true -> PickProblem.INVALID_MUSCLES
    // Na própria atual ainda dá para mudar só a participação.
    resolved.existing != null && resolved.existing.id == rules.replacedExerciseId -> PickProblem.CURRENT.takeIf { newMuscles(resolved) == null }
    resolved.existing != null && resolved.existing.id in rules.excluded -> PickProblem.ALREADY_THERE
    rules.requiredType != null && resolved.trackingType != rules.requiredType -> PickProblem.OTHER_TRACKING
    else -> null
}

/**
 * UX-FB-30: escolha guiada, a mesma no plano, no treino e no histórico. O estado inteiro fica no [SavedStateHandle], então
 * sobrevive à rotação, à ida ao cadastro e ao processo encerrado. Nada é gravado aqui: quem confirma grava tudo junto.
 */
class ExercisePicker(private val saved: SavedStateHandle) {
    private val flow = MutableStateFlow(saved.get<String>(KEY)?.let { runCatching { Json.decodeFromString<ExercisePickerState>(it) }.getOrNull() })
    val state: StateFlow<ExercisePickerState?> = flow.asStateFlow()

    /** Fora do estado observado: a rolagem não deve redesenhar a lista. */
    val index: Int get() = saved["$KEY.index"] ?: 0
    val offset: Int get() = saved["$KEY.offset"] ?: 0
    fun rememberPosition(index: Int, offset: Int) { saved["$KEY.index"] = index; saved["$KEY.offset"] = offset }

    fun open(contextId: Long = 0, replacingId: Long? = null) {
        rememberPosition(0, 0)
        set(ExercisePickerState(contextId, replacingId))
    }

    /** "Trocar variação": abre no pai e na combinação atuais. */
    fun openVariation(exercise: Exercise, library: ExerciseLibrary, contextId: Long = 0, replacingId: Long? = null) {
        val options = library.options(exercise.baseKey) ?: return open(contextId, replacingId)
        set(ExercisePickerState(contextId, replacingId, direct = true,
            selection = VariationSelection(exercise.baseKey).with(VariationOptions.formOf(exercise)).aligned(options)))
    }

    fun close() = set(null)

    fun onQuery(query: String) { rememberPosition(0, 0); update { it.copy(query = query) } }
    fun onGroup(group: MuscleGroupId?) { rememberPosition(0, 0); update { it.copy(group = group?.key) } }

    fun pick(match: ExerciseSearch.BaseMatch, library: ExerciseLibrary, excluded: Set<Long> = emptySet()) {
        val options = library.options(match.base.key) ?: return
        val form = match.variation?.let(options::find) ?: options.initial(excluded) ?: VariationForm(VariationType.SINGLE, null, Execution.BILATERAL)
        update { it.copy(selection = VariationSelection(match.base.key).with(form).aligned(options)) }
    }

    /** Da variação para a meta. */
    fun toTarget() = change { it.copy(onTarget = true) }

    /** Da meta para a variação, sem perder o que foi digitado; dela, sai da folha. */
    fun back() { if (flow.value?.selection?.onTarget == true) change { it.copy(onTarget = false) } else leave() }

    /** Sai da folha em qualquer etapa: volta à lista ou, em "Trocar variação", fecha. */
    fun leave() { if (flow.value?.direct == true) close() else update { it.copy(selection = null) } }

    fun change(transform: (VariationSelection) -> VariationSelection) = update { it.copy(selection = it.selection?.let(transform)) }

    /** O cadastro abre por cima; a volta traz [resume]. */
    fun suspend() = update { it.copy(suspended = true, group = null) }

    fun resume(createdId: Long?, library: ExerciseLibrary) {
        if (flow.value?.suspended != true) return
        update { it.copy(suspended = false, createdId = createdId) }
        resolveCreated(library)
    }

    /** O exercício recém-cadastrado já abre escolhido, assim que a biblioteca o trouxer. */
    fun resolveCreated(library: ExerciseLibrary) {
        val id = flow.value?.createdId ?: return
        val exercise = library.exercises.firstOrNull { it.id == id } ?: return
        val options = library.options(exercise.baseKey) ?: return
        update { it.copy(createdId = null, selection = VariationSelection(exercise.baseKey).with(VariationOptions.formOf(exercise)).aligned(options)) }
    }

    /** Valida e devolve a escolha; com problema na meta, mostra o erro na folha e devolve nulo. */
    fun confirm(library: ExerciseLibrary, rules: PickerRules): PickedExercise? {
        val selection = flow.value?.selection ?: return null
        val options = library.options(selection.baseKey) ?: return null
        val resolved = options.resolve(selection.form(options))
        if (selection.problem(resolved, rules) != null) return null
        val target = if (!rules.asksTarget(resolved.trackingType)) null else when (val result = selection.target.validate()) {
            is TargetFormResult.Invalid -> { change { it.copy(targetError = result.error) }; return null }
            is TargetFormResult.Valid -> result.target
        }
        return PickedExercise(resolved.choice(selection.baseKey, selection.newMuscles(resolved), selection.save, selection.note), target)
    }

    private fun update(transform: (ExercisePickerState) -> ExercisePickerState) { flow.value?.let { set(transform(it)) } }
    private fun set(state: ExercisePickerState?) { flow.value = state; saved[KEY] = state?.let { Json.encodeToString(it) } }

    private companion object { const val KEY = "exercisePicker" }
}
