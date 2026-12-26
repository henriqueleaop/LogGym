package com.loggym.ui.exercises

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.loggym.domain.logic.MuscleFactors
import com.loggym.domain.model.CustomMuscleGroup
import com.loggym.domain.model.CustomMuscleGroupId
import com.loggym.domain.model.Equipment
import com.loggym.domain.model.Exercise
import com.loggym.domain.model.MuscleGroup
import com.loggym.domain.model.MuscleGroupId
import com.loggym.domain.model.MuscleHierarchy
import com.loggym.domain.model.MuscleParticipations
import com.loggym.domain.model.TrackingType
import com.loggym.domain.repository.*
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
    val error: EditorError? = null,
    val trackingType: TrackingType = TrackingType.WEIGHT_REPS,
    val isUnilateral: Boolean = false,
    val equipment: Equipment? = null,
    val isAlternating: Boolean = false,
    val primaryGroup: MuscleGroupId? = null,
    /** Grupos cujo fator foi escolhido: trocar o principal não mexe neles. */
    val chosen: Set<MuscleGroupId> = emptySet(),
) {
    val hasInvalidFactor: Boolean get() = factors.values.any { MuscleFactors.parse(it) == null }

    /** Exige fatores válidos ([hasInvalidFactor]). */
    fun toMuscles() = MuscleParticipations(factors.mapValues { checkNotNull(MuscleFactors.parse(it.value)) }, primaryGroup)

    /** Exige fatores válidos ([hasInvalidFactor]). */
    fun toDraft() = ExerciseDraft(name, toMuscles(),
        description, trackingType, isUnilateral, equipment, isAlternating)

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
            trackingType = exercise.trackingType,
            isUnilateral = exercise.isUnilateral,
            equipment = exercise.equipment,
            isAlternating = exercise.isAlternating,
        ).withMuscles(exercise.muscles)

        /** Só a participação, para editar uma variação ainda não gravada. */
        fun withMuscles(muscles: MuscleParticipations) = ExerciseEditorState(null).withMuscles(muscles)

        private fun ExerciseEditorState.withMuscles(muscles: MuscleParticipations) = copy(
            factors = muscles.factors.mapValues { MuscleFactors.format(it.value) },
            primaryGroup = muscles.primary,
            // O que já foge do padrão foi uma escolha.
            chosen = MuscleParticipations.defaults(muscles.groups, muscles.primary).factors
                .filter { (group, factor) -> muscles.factors[group] != factor }.keys.toSet(),
        )
    }
}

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

    /** Argumento da rota tipada `ExerciseEditorRoute(exerciseId)`. */
    val editingId: Long? = savedState["exerciseId"]
    private val original = MutableStateFlow(ExerciseEditorState(editingId))
    private val state = MutableStateFlow(restored() ?: original.value)
    val editor = state.asStateFlow()
    private val _load = MutableStateFlow(if (editingId == null) EditorLoad.READY else EditorLoad.LOADING)
    val load = _load.asStateFlow()
    val hasChanges: Boolean get() = _load.value == EditorLoad.READY && state.value.comparable() != original.value.comparable()
    private fun ExerciseEditorState.comparable() = copy(error = null, chosen = emptySet())
    private val _source = MutableStateFlow<Exercise?>(null)

    /** Exercício em edição, como está gravado; nulo no cadastro. */
    val source = _source.asStateFlow()
    val savedId = savedState.getStateFlow<Long?>("savedId", null)

    init { if (editingId != null) loadExercise(editingId) }
    fun retryLoad() { if (editingId != null && _load.value == EditorLoad.FAILED) loadExercise(editingId) }

    private fun loadExercise(id: Long) {
        _load.value = EditorLoad.LOADING
        viewModelScope.launch {
            try {
                val exercise = repository.observeAll().first().firstOrNull { it.id == id }
                if (exercise == null) { _load.value = EditorLoad.NOT_FOUND; return@launch }
                _source.value = exercise
                original.value = ExerciseEditorState.from(exercise)
                state.value = restored() ?: original.value
                _load.value = EditorLoad.READY
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                _load.value = EditorLoad.FAILED
            }
        }
    }

    private fun restored(): ExerciseEditorState? = if (!savedState.contains("name")) null else ExerciseEditorState(
        editingId = editingId, name = savedState["name"] ?: "", description = savedState["description"] ?: "",
        trackingType = TrackingType.entries.firstOrNull { it.key == savedState.get<String>("type") } ?: TrackingType.WEIGHT_REPS,
        isUnilateral = savedState["unilateral"] ?: false,
        equipment = Equipment.fromKey(savedState["equipment"]), isAlternating = savedState["alternating"] ?: false,
        primaryGroup = savedState.get<String>("primaryGroup")?.let(MuscleGroupId::parse),
        factors = savedGroups("groups").zip(savedState.get<ArrayList<String>>("factors").orEmpty()).toMap(),
        chosen = savedGroups("chosen").toSet(),
    )

    private fun savedGroups(key: String) = savedState.get<ArrayList<String>>(key).orEmpty().mapNotNull(MuscleGroupId::parse)

    fun update(transform: (ExerciseEditorState) -> ExerciseEditorState) {
        if (busy.value || savedId.value != null || _load.value != EditorLoad.READY) return
        persist(transform(state.value).copy(error = null))
    }

    private fun persist(next: ExerciseEditorState) {
        state.value = next
        savedState["name"] = next.name
        savedState["description"] = next.description
        savedState["type"] = next.trackingType.key
        savedState["unilateral"] = next.isUnilateral
        savedState["equipment"] = next.equipment?.key
        savedState["alternating"] = next.isAlternating
        savedState["primaryGroup"] = next.primaryGroup?.key
        savedState["groups"] = ArrayList(next.factors.keys.map { it.key })
        savedState["factors"] = ArrayList(next.factors.values)
        savedState["chosen"] = ArrayList(next.chosen.map { it.key })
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

    fun save() {
        if (savedId.value != null || _load.value != EditorLoad.READY) return
        val form = state.value
        if (form.hasInvalidFactor) return
        operations.launch {
            finish(form, if (editingId == null) repository.createCustom(form.toDraft()) else repository.update(editingId, form.toDraft()))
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
