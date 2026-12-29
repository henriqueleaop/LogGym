package com.loggym.ui.exercises

import com.loggym.domain.model.VariationTraits
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.loggym.domain.logic.ExerciseSearch
import com.loggym.domain.logic.Execution
import com.loggym.domain.logic.MuscleFactors
import com.loggym.domain.logic.VariationForm
import com.loggym.domain.logic.VariationNames
import com.loggym.domain.logic.VariationOptions
import com.loggym.domain.model.CustomMuscleGroup
import com.loggym.domain.model.CustomMuscleGroupId
import com.loggym.domain.model.Equipment
import com.loggym.domain.model.Exercise
import com.loggym.domain.model.LoadMode
import com.loggym.domain.model.MuscleGroup
import com.loggym.domain.model.MuscleGroupId
import com.loggym.domain.model.MuscleHierarchy
import com.loggym.domain.model.MuscleParticipations
import com.loggym.domain.model.TrackingType
import com.loggym.domain.model.TraitKind
import com.loggym.domain.model.VariationDraft
import com.loggym.domain.model.VariationType
import com.loggym.domain.repository.*
import com.loggym.ui.exercises.ExerciseEditorState.Companion.withMuscles
import com.loggym.ui.exercises.picker.ExerciseLibrary
import com.loggym.ui.exercises.picker.observeLibrary
import com.loggym.ui.util.UiOperation
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class EditorError { BLANK_NAME, DUPLICATE_NAME, INVALID_GROUP, NOT_EDITABLE, ORIGINAL_NAME_TAKEN, DUPLICATE_BASE, DUPLICATE_VARIATION }

/**
 * Campos do formulário de exercício; [editingId] nulo cadastra um novo. [factors] guarda, por grupo, o texto digitado
 * (UX-FB-23), que pode ainda não ser um fator válido.
 */
data class ExerciseEditorState(
    val editingId: Long?,
    val name: String = "",
    val factors: Map<MuscleGroupId, String> = emptyMap(),
    val description: String = "",
    val note: String = "",
    val error: EditorError? = null,
    val trackingType: TrackingType = TrackingType.WEIGHT_REPS,
    val isUnilateral: Boolean = false,
    val equipment: Equipment? = null,
    val isAlternating: Boolean = false,
    val primaryGroup: MuscleGroupId? = null,
    /** Grupos cujo fator foi escolhido: trocar o principal não mexe neles. */
    val chosen: Set<MuscleGroupId> = emptySet(),
    /** UX-FB-30: pai da variação; nulo cria um pai com o nome do exercício. */
    val baseKey: String? = null,
    val type: VariationType = VariationType.SINGLE,
    /** Nome digitado em "Nova"; nulo quando o tipo veio das opções. */
    val newType: String? = null,
    /** UX-FB-48: pegada, posição e afins. */
    val traits: VariationTraits = VariationTraits.NONE,
    /** UX-FB-60: como a carga é anotada; nulo segue equipamento e execução. */
    val loadMode: LoadMode? = null,
    /** Mexidos pela pessoa: param de acompanhar a combinação escolhida. */
    val touched: Set<SuggestedField> = emptySet(),
) {
    val execution: Execution get() = Execution.of(isUnilateral, isAlternating)
    fun form(options: VariationOptions?) = VariationForm(newType?.let { text -> options?.typeNamed(text) ?: VariationType(null, text) } ?: type, equipment, execution, traits)

    /** Numa variação existente, muda só o que a pessoa tocou. */
    fun withExecution(next: Execution): ExerciseEditorState = copy(isUnilateral = next.isUnilateral, isAlternating = next.isAlternating,
        traits = if (editingId == null && next.isUnilateral && !isUnilateral) traits.forOneArm() else traits)

    /** Passa para outro pai. Uma variação nova assume a combinação sugerida; uma existente só muda de lugar. */
    fun withBase(options: VariationOptions?, suggested: VariationForm? = null): ExerciseEditorState = when {
        options == null -> copy(baseKey = null, type = VariationType.SINGLE, newType = null)
        editingId != null -> copy(baseKey = options.base.key, type = form(null).type.name?.let(options::typeNamed) ?: VariationType.SINGLE, newType = null)
        else -> (suggested ?: options.initial())?.let { copy(baseKey = options.base.key, type = it.type, newType = null, equipment = it.equipment,
            isUnilateral = it.execution.isUnilateral, isAlternating = it.execution.isAlternating, traits = it.traits) } ?: copy(baseKey = options.base.key)
    }

    /** Variação nova de um pai existente: o que não foi mexido acompanha a combinação. */
    fun withSuggestions(options: VariationOptions?): ExerciseEditorState {
        if (options == null || editingId != null) return this
        val resolved = options.resolve(form(options))
        val name = resolved.catalog?.name ?: VariationNames.suggest(options.base.name,
            VariationDraft(options.base.key, resolved.form.type, equipment, isUnilateral, isAlternating, traits = traits))
        return copy(
            name = if (SuggestedField.NAME in touched) this.name else name,
            trackingType = if (SuggestedField.TRACKING in touched) trackingType else resolved.trackingType,
            description = if (SuggestedField.DESCRIPTION in touched) description else resolved.catalog?.description.orEmpty(),
        ).let { if (SuggestedField.MUSCLES in touched) it else it.withMuscles(resolved.muscles) }
    }

    /** O nome que o app deu a uma variação existente continua descrevendo a combinação; um digitado nunca muda. */
    fun withSuggestedName(options: VariationOptions?): ExerciseEditorState = if (options == null || SuggestedField.NAME in touched) this
        else copy(name = VariationNames.suggest(options.base.name, draftIn(options)))

    fun hasSuggestedName(options: VariationOptions): Boolean = VariationNames.isSuggested(name, options.base.name, draftIn(options))

    private fun draftIn(options: VariationOptions) =
        VariationDraft(options.base.key, form(options).type, equipment, isUnilateral, isAlternating, traits = traits)

    /** Falta corrigir um fator ou dar nome ao tipo novo. */
    val isIncomplete: Boolean get() = hasInvalidFactor || newType?.isBlank() == true

    val hasInvalidFactor: Boolean get() = factors.values.any { MuscleFactors.parse(it) == null }

    /** Exige fatores válidos ([hasInvalidFactor]). */
    fun toMuscles() = MuscleParticipations(factors.mapValues { checkNotNull(MuscleFactors.parse(it.value)) }, primaryGroup)

    /** Exige fatores válidos ([hasInvalidFactor]). */
    fun toDraft() = ExerciseDraft(name, toMuscles(),
        description, trackingType, isUnilateral, equipment, isAlternating, baseKey, type = form(null).type.takeIf { baseKey != null },
        newBaseName = name.takeIf { baseKey == null }, note = note, traits = traits, loadMode = loadMode)

    /** O primeiro grupo marcado é o principal. Sair do conjunto passa o principal ao próximo, que pode ser trocado. */
    fun toggleGroup(group: MuscleGroupId, hierarchy: MuscleHierarchy = MuscleHierarchy.NATIVE): ExerciseEditorState {
        val root = hierarchy.rootOf(group)
        val subgroups = factors.keys.filter { it != root && hierarchy.rootOf(it) == root }
        return when {
            // UX-FB-34: marca-se o grupo ou os subgrupos dele, nunca os dois. O primeiro subgrupo assume o lugar do grupo
            // e desmarcar o último devolve o lugar a ele; desmarcar o grupo leva tudo.
            group == root -> if (subgroups.isEmpty()) toggled(root) else (subgroups + root).filter { it in factors }.fold(this) { state, id -> state.toggled(id) }
            group in factors -> if (subgroups.size == 1 && root !in factors) replaced(group, root) else toggled(group)
            root in factors -> replaced(root, group)
            else -> toggled(group)
        }
    }

    private fun replaced(old: MuscleGroupId, new: MuscleGroupId) = copy(
        factors = factors.entries.associate { (id, factor) -> (if (id == old) new else id) to factor },
        primaryGroup = if (primaryGroup == old) new else primaryGroup, chosen = chosen.mapTo(LinkedHashSet()) { if (it == old) new else it })

    private fun toggled(group: MuscleGroupId): ExerciseEditorState =
        if (group !in factors) copy(factors = factors + (group to suggestedFactor(factors.isEmpty())), primaryGroup = primaryGroup ?: group)
        else copy(factors = factors - group, chosen = chosen - group).let { rest ->
            if (primaryGroup != group) rest else rest.copy(primaryGroup = null).withPrimary(rest.factors.keys.firstOrNull())
        }

    /** Sugere 1 ao novo principal e 0,5 ao anterior, sem trocar um fator escolhido. */
    fun withPrimary(group: MuscleGroupId?): ExerciseEditorState = copy(primaryGroup = group, factors = factors.mapValues { (id, factor) ->
        if (id in chosen || (id != group && id != primaryGroup)) factor else suggestedFactor(id == group)
    })

    fun withFactor(group: MuscleGroupId, text: String) = copy(factors = factors + (group to text), chosen = chosen + group)

    /** Grupos excluídos com o formulário aberto: a mesma regra dos exercícios já gravados ([MuscleHierarchy.without]). */
    fun withoutGroups(removed: Map<out MuscleGroupId, MuscleGroupId?>, hierarchy: MuscleHierarchy): ExerciseEditorState {
        if (factors.keys.none { it in removed }) return this
        val before = MuscleParticipations(factors.mapValues { MuscleFactors.parse(it.value) ?: 0 }, primaryGroup)
        val after = hierarchy.without(before, removed)
        return copy(factors = after.factors.mapValues { (id, factor) -> factors[id]?.takeIf { before.factors[id] == factor } ?: MuscleFactors.format(factor) },
            primaryGroup = after.primary, error = error.takeUnless { it == EditorError.INVALID_GROUP },
            chosen = chosen - removed.keys + after.factors.filter { (id, factor) -> before.factors[id] != factor }.keys)
    }

    private fun suggestedFactor(primary: Boolean) =
        MuscleFactors.format(if (primary) MuscleParticipations.FULL else MuscleParticipations.SECONDARY)

    companion object {
        fun from(exercise: Exercise) = ExerciseEditorState(
            editingId = exercise.id,
            name = exercise.name,
            description = exercise.description.orEmpty(),
            note = exercise.userNote.orEmpty(),
            trackingType = exercise.trackingType,
            isUnilateral = exercise.isUnilateral,
            equipment = exercise.equipment,
            isAlternating = exercise.isAlternating,
            baseKey = exercise.baseKey,
            type = exercise.type,
            traits = exercise.traits,
            loadMode = exercise.loadMode,
        ).withMuscles(exercise.muscles)

        /** Só a participação, para editar uma variação ainda não gravada. */
        fun withMuscles(muscles: MuscleParticipations) = ExerciseEditorState(null).withMuscles(muscles)

        internal fun ExerciseEditorState.withMuscles(muscles: MuscleParticipations) = copy(
            factors = muscles.factors.mapValues { MuscleFactors.format(it.value) },
            primaryGroup = muscles.primary,
            // O que já foge do padrão foi uma escolha.
            chosen = MuscleParticipations.defaults(muscles.groups, muscles.primary).factors
                .filter { (group, factor) -> muscles.factors[group] != factor }.keys.toSet(),
        )
    }
}

/** UX-FB-60: [sessions] treinos feitos com a variação que está sendo mudada. */
data class HistoryChange(val sessions: Int, val canCreate: Boolean, val canRecalculate: Boolean)
enum class HistoryDecision { CREATE, FORWARD, RECALCULATE }

/** O que o cadastro preenche sozinho a partir da combinação. */
enum class SuggestedField { NAME, TRACKING, MUSCLES, DESCRIPTION }

enum class EditorLoad { LOADING, READY, FAILED, NOT_FOUND }

/**
 * Cadastro e edição de exercício, nativo ou personalizado, na mesma tela (UX-FB-19 e UX-FB-21). O formulário fica no [SavedStateHandle];
 * na edição, os valores gravados são relidos para saber se há alterações não salvas.
 */
@HiltViewModel
class ExerciseEditorViewModel @Inject constructor(
    private val savedState: SavedStateHandle, private val repository: ExerciseRepository,
    private val persistence: com.loggym.domain.backup.PersistenceCoordinator = com.loggym.domain.backup.PersistenceCoordinator(),
) : ViewModel() {
    private val operations = UiOperation(viewModelScope, persistence)
    val busy = operations.busy
    val failed = operations.failed
    fun dismissError() = operations.dismissError()

    /** Argumentos da rota tipada `ExerciseEditorRoute(exerciseId, baseKey)`. */
    val editingId: Long? = savedState["exerciseId"]
    private val newVariationOf: String? = savedState["baseKey"]
    private val original = MutableStateFlow(ExerciseEditorState(editingId))
    private val state = MutableStateFlow(restored() ?: original.value)
    val editor = state.asStateFlow()
    private val _load = MutableStateFlow(if (editingId == null && newVariationOf == null) EditorLoad.READY else EditorLoad.LOADING)
    val load = _load.asStateFlow()
    val hasChanges: Boolean get() = _load.value == EditorLoad.READY && state.value.comparable() != original.value.comparable()
    private fun ExerciseEditorState.comparable() = copy(error = null, chosen = emptySet(), touched = emptySet())
    private val _source = MutableStateFlow<Exercise?>(null)

    /** Exercício em edição, como está gravado; nulo no cadastro. */
    val source = _source.asStateFlow()
    val savedId = savedState.getStateFlow<Long?>("savedId", null)

    val library: StateFlow<ExerciseLibrary> = repository.observeLibrary().catch { emit(ExerciseLibrary()) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, ExerciseLibrary())

    init { if (_load.value == EditorLoad.LOADING) load() }
    fun retryLoad() { if (_load.value == EditorLoad.FAILED) load() }

    private fun load() {
        _load.value = EditorLoad.LOADING
        viewModelScope.launch {
            try {
                original.value = if (editingId != null) {
                    val exercise = repository.observeAll().first().firstOrNull { it.id == editingId }
                    if (exercise == null) { _load.value = EditorLoad.NOT_FOUND; return@launch }
                    _source.value = exercise
                    ExerciseEditorState.from(exercise)
                } else {
                    val options = repository.observeLibrary().first().options(checkNotNull(newVariationOf))
                    if (options == null) { _load.value = EditorLoad.NOT_FOUND; return@launch }
                    ExerciseEditorState(null).withBase(options, options.firstUnused()).withSuggestions(options)
                }
                state.value = restored() ?: original.value
                _load.value = EditorLoad.READY
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                _load.value = EditorLoad.FAILED
            }
        }
    }

    /** Outra variação do mesmo pai com esta combinação: seria o mesmo exercício, com o mesmo histórico. */
    val conflict: StateFlow<Exercise?> = combine(state, library) { form, library ->
        form.baseKey?.let(library::options)?.let { options -> options.resolve(form.form(options)).existing?.takeIf { it.id != editingId } }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun setBase(match: ExerciseSearch.BaseMatch?) {
        val options = match?.let { library.value.options(it.base.key) }
        update { it.withBase(options, match?.variation?.let { key -> options?.find(key) } ?: options?.firstUnused()) }
    }

    private fun restored(): ExerciseEditorState? = if (!savedState.contains("name")) null else ExerciseEditorState(
        editingId = editingId, name = savedState["name"] ?: "", description = savedState["description"] ?: "", note = savedState["note"] ?: "",
        trackingType = TrackingType.entries.firstOrNull { it.key == savedState.get<String>("type") } ?: TrackingType.WEIGHT_REPS,
        isUnilateral = savedState["unilateral"] ?: false,
        equipment = Equipment.fromKey(savedState["equipment"]), isAlternating = savedState["alternating"] ?: false,
        primaryGroup = savedState.get<String>("primaryGroup")?.let(MuscleGroupId::parse),
        factors = savedGroups("groups").zip(savedState.get<ArrayList<String>>("factors").orEmpty()).toMap(),
        chosen = savedGroups("chosen").toSet(),
        baseKey = savedState["variationBase"], type = VariationType(savedState["variationType"], savedState["variationTypeName"]),
        newType = savedState["variationNewType"],
        traits = VariationTraits.decode(savedState["variationTraits"] ?: ""),
        loadMode = LoadMode.fromKey(savedState["loadMode"]),
        touched = savedState.get<ArrayList<String>>("touched").orEmpty().map(SuggestedField::valueOf).toSet(),
    )

    private fun savedGroups(key: String) = savedState.get<ArrayList<String>>(key).orEmpty().mapNotNull(MuscleGroupId::parse)

    fun update(transform: (ExerciseEditorState) -> ExerciseEditorState) {
        if (busy.value || savedId.value != null || _load.value != EditorLoad.READY) return
        val before = state.value
        val next = transform(before).copy(error = null)
        val touched = buildSet {
            if (next.name != before.name) add(SuggestedField.NAME)
            if (next.trackingType != before.trackingType) add(SuggestedField.TRACKING)
            if (next.description != before.description) add(SuggestedField.DESCRIPTION)
            if (next.factors != before.factors || next.primaryGroup != before.primaryGroup) add(SuggestedField.MUSCLES)
        }
        val options = next.baseKey?.let(library.value::options)
        // UX-FB-60: quem ainda está com a participação sugerida acompanha a combinação, também numa variação que já existe.
        val follows = next.combination != before.combination && SuggestedField.MUSCLES !in touched && !before.hasInvalidFactor &&
            before.suggestedMuscles()?.let { it == before.toMuscles() } == true
        val marked = (if (follows) next.suggestedMuscles()?.let { next.withMuscles(it) } ?: next else next)
            .copy(touched = (before.touched + touched).let { if (follows) it - SuggestedField.MUSCLES else it })
        persist(if (editingId != null && next.combination != before.combination && isNamedByApp()) marked.withSuggestedName(options) else marked.withSuggestions(options))
    }

    private fun ExerciseEditorState.suggestedMuscles(): MuscleParticipations? =
        baseKey?.let(library.value::options)?.let { it.resolve(form(it)).suggestion?.muscles }

    private val ExerciseEditorState.combination get() = listOf(baseKey, type.id, newType, equipment, execution, traits)

    /** Vale para o nome gravado: numa variação criada na escolha guiada, foi o app que escreveu. */
    private fun isNamedByApp(): Boolean = _source.value?.isCustom == true &&
        original.value.let { form -> form.baseKey?.let(library.value::options)?.let(form::hasSuggestedName) } == true

    private fun persist(next: ExerciseEditorState) {
        state.value = next
        savedState["name"] = next.name
        savedState["description"] = next.description
        savedState["note"] = next.note
        savedState["type"] = next.trackingType.key
        savedState["unilateral"] = next.isUnilateral
        savedState["equipment"] = next.equipment?.key
        savedState["alternating"] = next.isAlternating
        savedState["primaryGroup"] = next.primaryGroup?.key
        savedState["groups"] = ArrayList(next.factors.keys.map { it.key })
        savedState["factors"] = ArrayList(next.factors.values)
        savedState["chosen"] = ArrayList(next.chosen.map { it.key })
        savedState["variationBase"] = next.baseKey
        savedState["variationType"] = next.type.key
        savedState["variationTypeName"] = next.type.name
        savedState["variationNewType"] = next.newType
        savedState["variationTraits"] = next.traits.encode()
        savedState["loadMode"] = next.loadMode?.key
        savedState["touched"] = ArrayList(next.touched.map { it.name })
    }

    /**
     * Acompanha os grupos cadastrados: "Gerenciar grupos" abre por cima do formulário e pode excluir um que está marcado
     * nele. O principal de cada um é lembrado porque, depois da exclusão, não há mais onde consultar.
     */
    fun onGroupsChanged(custom: List<CustomMuscleGroup>) {
        if (_load.value != EditorLoad.READY || savedId.value != null) return
        val known = savedState.get<ArrayList<String>>("groupParents").orEmpty().associate { it.substringBefore('|') to it.substringAfter('|') }
        val ids = custom.mapTo(HashSet<MuscleGroupId>()) { it.id }
        val removed = (state.value.factors.keys + original.value.factors.keys).filter { it is CustomMuscleGroupId && it !in ids }
            .associateWith { id -> known[id.key]?.let(MuscleGroupId::parse)?.takeIf { it is MuscleGroup || it in ids } }
        if (removed.isNotEmpty()) {
            val hierarchy = MuscleHierarchy(custom)
            original.value = original.value.withoutGroups(removed, hierarchy)
            persist(state.value.withoutGroups(removed, hierarchy))
        }
        savedState["groupParents"] = ArrayList(custom.mapNotNull { group -> group.parent?.let { "${group.id.key}|${it.key}" } })
    }

    private val _historyChange = MutableStateFlow<HistoryChange?>(null)

    /** A mudança também vale para os treinos feitos? Enquanto a pessoa não responde, nada foi gravado. */
    val historyChange = _historyChange.asStateFlow()
    fun dismissHistoryChange() { _historyChange.value = null }

    /** O que a edição de [form] pode mudar nos treinos; nulo se ela só completa ou renomeia o cadastro. */
    private fun historyChangeOf(form: ExerciseEditorState, sessions: Int): HistoryChange? {
        val before = original.value
        val recalculates = form.equipment != before.equipment || form.execution != before.execution ||
            LoadMode.effective(form.loadMode, form.traits) != LoadMode.effective(before.loadMode, before.traits)
        // Informar o que faltava descreve melhor o mesmo exercício; trocar o que estava informado pode ser outro.
        val restates = form.baseKey == before.baseKey && form.type.id != before.type.id || TraitKind.entries.any { before.traits[it] != null && form.traits[it] != before.traits[it] }
        if (sessions == 0 || !recalculates && !restates) return null
        return HistoryChange(sessions, canCreate = form.baseKey != null && form.combination != before.combination, recalculates)
    }

    /** Outra variação com o que está no formulário. O nome e a descrição da original não a descrevem. */
    private fun ExerciseEditorState.asNew(options: VariationOptions): ExerciseDraft {
        val source = _source.value
        return copy(name = if (name == source?.name) VariationNames.suggest(options.base.name,
            VariationDraft(options.base.key, type, equipment, isUnilateral, isAlternating, traits = traits)) else name,
            description = description.takeIf { it != source?.description }.orEmpty()).toDraft()
    }

    /** Com treinos feitos e uma mudança que os alcança, a primeira chamada só pergunta ([historyChange]); a segunda traz a [decision]. */
    fun save(decision: HistoryDecision? = null) {
        if (savedId.value != null || _load.value != EditorLoad.READY) return
        val form = state.value.let { state -> state.copy(type = state.form(state.baseKey?.let(library.value::options)).type, newType = null) }
        if (state.value.isIncomplete || conflict.value != null) return
        operations.launch {
            if (editingId == null) return@launch finish(form, repository.createCustom(form.toDraft()))
            if (decision == null) historyChangeOf(form, repository.countCompletedSessions(editingId))?.let { _historyChange.value = it; return@launch }
            _historyChange.value = null
            finish(form, if (decision == HistoryDecision.CREATE) repository.createCustom(form.asNew(checkNotNull(library.value.options(checkNotNull(form.baseKey)))))
                else repository.update(editingId, form.toDraft(), recalculateHistory = decision == HistoryDecision.RECALCULATE))
        }
    }

    /** UX-FB-21: só para nativo alterado. Descarta também o que foi digitado e não salvo. */
    fun restoreOriginal() {
        if (editingId == null || savedId.value != null || _source.value?.isEditedNative != true) return
        val form = state.value
        operations.launch {
            val result = repository.restoreNative(editingId)
            if (result == SaveExerciseResult.DuplicateName) state.value = form.copy(error = EditorError.ORIGINAL_NAME_TAKEN)
            else finish(form, result)
        }
    }

    private fun finish(form: ExerciseEditorState, result: SaveExerciseResult) {
        if (result is SaveExerciseResult.Saved) savedState["savedId"] = result.exerciseId
        else state.value = form.copy(error = result.editorError())
    }
}
