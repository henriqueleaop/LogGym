package com.loggym.ui.exercises

import com.loggym.ui.util.UiOperation
import kotlinx.coroutines.flow.*
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.loggym.domain.model.Exercise
import com.loggym.domain.model.InputRules
import com.loggym.domain.model.MuscleGroupId
import com.loggym.domain.repository.ExerciseRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import javax.inject.Inject

data class ExerciseLibraryUiState(
    val isLoading: Boolean = true,
    val query: String = "",
    val groupFilter: MuscleGroupId? = null,
    val exercises: List<Exercise> = emptyList(),
    val failed: Boolean = false,
    /** Exercício pai aberto na lista. */
    val expandedFamily: String? = null,
)

/** Diálogo aberto na tela; no máximo um por vez. */
sealed interface ExerciseDialog {
    data class Details(val exerciseId: Long) : ExerciseDialog

    data class ConfirmDelete(val exercise: Exercise, val planUsages: Int) : ExerciseDialog
}

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
@HiltViewModel
class ExerciseLibraryViewModel @Inject constructor(
    private val repository: ExerciseRepository,
    private val persistence: com.loggym.domain.backup.PersistenceCoordinator = com.loggym.domain.backup.PersistenceCoordinator(),
    private val savedState: SavedStateHandle,
    muscleGroups: com.loggym.domain.repository.MuscleGroupRepository,
) : ViewModel() {
    private val operations = UiOperation(viewModelScope, persistence)
    val busy = operations.busy
    val operationFailed = operations.failed
    fun dismissError() = operations.dismissError()


    private val query = savedState.getStateFlow("library-query", "")
    private val expandedFamily = savedState.getStateFlow<String?>("library-family", null)
    private val groupFilter = savedState.getStateFlow<String?>("library-group", null)

    private val refresh = MutableStateFlow(0)
    private val source: StateFlow<ExerciseLibraryUiState> = refresh.flatMapLatest {
        repository.observeAll().map { ExerciseLibraryUiState(isLoading = false, exercises = it) }
            .onStart { emit(ExerciseLibraryUiState()) }
            .catch { emit(ExerciseLibraryUiState(isLoading = false, failed = true)) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ExerciseLibraryUiState())

    val allExercises = source.map { it.exercises }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val uiState: StateFlow<ExerciseLibraryUiState> = combine(source, query, groupFilter, expandedFamily,
        muscleGroups.observeCustom().map { com.loggym.domain.model.MuscleHierarchy(it) }.catch { emit(com.loggym.domain.model.MuscleHierarchy.NATIVE) }) { source, query, group, family, hierarchy ->
        source.copy(expandedFamily = family, query = query, groupFilter = group?.let(MuscleGroupId::parse), 
            exercises = filterExercises(source.exercises, query, group?.let(MuscleGroupId::parse), hierarchy))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ExerciseLibraryUiState())
    fun retry() { refresh.update { it + 1 } }

    private val _dialog = MutableStateFlow<ExerciseDialog?>(null)
    val dialog: StateFlow<ExerciseDialog?> = _dialog.asStateFlow()

    fun onQueryChange(value: String) {
        savedState["library-query"] = value
    }

    fun onGroupFilterChange(group: MuscleGroupId?) {
        savedState["library-group"] = group?.key
    }

    fun toggleFamily(key: String) {
        savedState["library-family"] = key.takeIf { it != expandedFamily.value }
    }

    fun openDetails(exercise: Exercise) {
        _dialog.value = ExerciseDialog.Details(exercise.id)
    }

    /** RF-133. */
    fun saveNote(exerciseId: Long, note: String) {
        operations.launch {
            repository.updateUserNote(exerciseId, note.take(InputRules.USER_NOTE_MAX_LENGTH))
        }
    }

    fun setPrefillOverride(exerciseId: Long, override: Boolean?) {
        operations.launch { repository.updatePrefillOverride(exerciseId, override) }
    }

    /** RF-17/RF-21: consulta o uso em planos antes de pedir confirmação. */
    fun requestDelete(exercise: Exercise) {
        if (!exercise.isCustom) return
        operations.launch {
            _dialog.value = ExerciseDialog.ConfirmDelete(exercise, repository.countPlanUsages(exercise.id))
        }
    }

    fun confirmDelete() {
        val confirm = _dialog.value as? ExerciseDialog.ConfirmDelete ?: return
        operations.launch {
            repository.deleteCustom(confirm.exercise.id)
            _dialog.value = null
        }
    }

    fun dismissDialog() {
        _dialog.value = null
    }
}
