package com.loggym.ui.exercises

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.loggym.domain.model.Equipment
import com.loggym.domain.model.Exercise
import com.loggym.domain.model.MuscleGroup
import com.loggym.domain.model.TrackingType
import com.loggym.domain.repository.*
import com.loggym.ui.util.UiOperation
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class EditorError { BLANK_NAME, DUPLICATE_NAME, NOT_EDITABLE }

/** Campos do formulário de exercício; [editingId] nulo cadastra um novo. */
data class ExerciseEditorState(
    val editingId: Long?,
    val name: String = "",
    val muscleGroups: Set<MuscleGroup> = emptySet(),
    val description: String = "",
    val error: EditorError? = null,
    val trackingType: TrackingType = TrackingType.WEIGHT_REPS,
    val isUnilateral: Boolean = false,
    val equipment: Equipment? = null,
    val isAlternating: Boolean = false,
    val primaryGroup: MuscleGroup? = null,
) {
    fun toDraft() = ExerciseDraft(name, muscleGroups, description, trackingType, isUnilateral, equipment, isAlternating, primaryGroup)

    /** Sem escolha explícita, vale o primeiro grupo marcado. */
    fun toggleGroup(group: MuscleGroup): ExerciseEditorState {
        val groups = if (group in muscleGroups) muscleGroups - group else muscleGroups + group
        return copy(muscleGroups = groups, primaryGroup = primaryGroup?.takeIf { it in groups } ?: groups.firstOrNull())
    }

    companion object {
        fun from(exercise: Exercise) = ExerciseEditorState(
            editingId = exercise.id,
            name = exercise.name,
            muscleGroups = exercise.muscleGroups,
            description = exercise.description.orEmpty(),
            trackingType = exercise.trackingType,
            isUnilateral = exercise.isUnilateral,
            equipment = exercise.equipment,
            isAlternating = exercise.isAlternating,
            primaryGroup = exercise.mainGroup,
        )
    }
}

enum class EditorLoad { LOADING, READY, FAILED, NOT_FOUND }

/**
 * Cadastro e edição de exercício personalizado na mesma tela (UX-FB-19). O formulário fica no [SavedStateHandle];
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
    val hasChanges: Boolean get() = _load.value == EditorLoad.READY && state.value.copy(error = null) != original.value
    val savedId = savedState.getStateFlow<Long?>("savedId", null)

    init { if (editingId != null) loadExercise(editingId) }
    fun retryLoad() { if (editingId != null && _load.value == EditorLoad.FAILED) loadExercise(editingId) }

    private fun loadExercise(id: Long) {
        _load.value = EditorLoad.LOADING
        viewModelScope.launch {
            try {
                val exercise = repository.observeAll().first().firstOrNull { it.id == id && it.isCustom }
                if (exercise == null) { _load.value = EditorLoad.NOT_FOUND; return@launch }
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
        primaryGroup = savedState.get<String>("primaryGroup")?.let(MuscleGroup::fromKey),
        muscleGroups = savedState.get<ArrayList<String>>("groups").orEmpty().mapNotNull(MuscleGroup::fromKey).toSet(),
    )

    fun update(transform: (ExerciseEditorState) -> ExerciseEditorState) {
        if (busy.value || savedId.value != null || _load.value != EditorLoad.READY) return
        val next = transform(state.value).copy(error = null)
        state.value = next
        savedState["name"] = next.name
        savedState["description"] = next.description
        savedState["type"] = next.trackingType.key
        savedState["unilateral"] = next.isUnilateral
        savedState["equipment"] = next.equipment?.key
        savedState["alternating"] = next.isAlternating
        savedState["primaryGroup"] = next.primaryGroup?.key
        savedState["groups"] = ArrayList(next.muscleGroups.map { it.key })
    }
    fun save() {
        if (savedId.value != null || _load.value != EditorLoad.READY) return
        val form = state.value
        operations.launch {
            val result = if (editingId == null) repository.createCustom(form.toDraft())
                else repository.updateCustom(editingId, form.toDraft())
            when (result) {
                is SaveExerciseResult.Saved -> savedState["savedId"] = result.exerciseId
                else -> state.value = form.copy(error = result.editorError())
            }
        }
    }
}
