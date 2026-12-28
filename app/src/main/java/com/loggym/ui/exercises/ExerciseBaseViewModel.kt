package com.loggym.ui.exercises

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.loggym.domain.backup.PersistenceCoordinator
import com.loggym.domain.logic.ExerciseNames
import com.loggym.domain.logic.VariationOptions
import com.loggym.domain.model.CatalogVariation
import com.loggym.domain.model.Exercise
import com.loggym.domain.model.ExerciseBase
import com.loggym.domain.model.ExerciseTraining
import com.loggym.domain.model.InputRules
import com.loggym.domain.repository.ExerciseDraft
import com.loggym.domain.repository.ExerciseRepository
import com.loggym.ui.exercises.picker.observeLibrary
import com.loggym.ui.util.UiOperation
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import javax.inject.Inject

data class ExerciseBaseUiState(
    val isLoading: Boolean = true,
    val failed: Boolean = false,
    /** Nulo depois de carregar: a última variação do pai foi excluída. */
    val base: ExerciseBase? = null,
    val saved: List<Exercise> = emptyList(),
    /** Já usadas ou retiradas da biblioteca; mantêm histórico, observação e lugar nos planos. */
    val others: List<Exercise> = emptyList(),
    val training: Map<Long, ExerciseTraining> = emptyMap(),
    /** Combinações comuns do catálogo que ainda não estão entre as gravadas. */
    val common: List<CatalogVariation> = emptyList(),
) {
    fun find(id: Long): Exercise? = (saved + others).firstOrNull { it.id == id }
}

/** Diálogo aberto na tela; no máximo um por vez. */
sealed interface ExerciseDialog {
    data class Details(val exerciseId: Long) : ExerciseDialog
    data class ConfirmDelete(val exercise: Exercise, val planUsages: Int) : ExerciseDialog
    /** Observação do pai ou, com [exerciseId], de uma variação, por cima dos detalhes dela. */
    data class Note(val exerciseId: Long?, val original: String, val text: String = original) : ExerciseDialog
    data class RenameBase(val name: String, val error: Error? = null) : ExerciseDialog {
        enum class Error { BLANK, TAKEN }
    }
}

/** UX-FB-30: um exercício pai e as variações dele. */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ExerciseBaseViewModel @Inject constructor(savedState: SavedStateHandle, private val repository: ExerciseRepository,
    persistence: PersistenceCoordinator = PersistenceCoordinator()) : ViewModel() {
    /** Argumento da rota tipada `ExerciseBaseRoute(baseKey, exerciseId)`. */
    val baseKey: String = checkNotNull(savedState["baseKey"])
    private val operations = UiOperation(viewModelScope, persistence)
    val busy = operations.busy
    val operationFailed = operations.failed
    fun dismissError() = operations.dismissError()

    private val refresh = MutableStateFlow(0)
    val uiState: StateFlow<ExerciseBaseUiState> = refresh.flatMapLatest {
        repository.observeLibrary().map { library ->
            val own = library.byLastTrained { it.baseKey == baseKey }
            val (saved, others) = own.partition { it.inLibrary }
            val taken = own.mapTo(HashSet()) { it.combination }
            val base = library.base(baseKey)
            ExerciseBaseUiState(isLoading = false, base = base, saved = saved, others = others, training = library.training,
                common = base?.common.orEmpty().filter { VariationOptions.formOf(it).key(baseKey) !in taken })
        }.onStart { emit(ExerciseBaseUiState()) }.catch { emit(ExerciseBaseUiState(isLoading = false, failed = true)) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ExerciseBaseUiState())
    fun retry() { refresh.update { it + 1 } }

    /** Vinda da lista por variação, a tela já abre nos detalhes da que foi tocada, uma vez só. */
    private val _dialog = MutableStateFlow<ExerciseDialog?>(savedState.remove<Long>("exerciseId")?.let(ExerciseDialog::Details))
    val dialog: StateFlow<ExerciseDialog?> = _dialog.asStateFlow()
    /** Fechar a observação de uma variação volta aos detalhes dela. */
    fun dismissDialog() { _dialog.update { current -> (current as? ExerciseDialog.Note)?.exerciseId?.let(ExerciseDialog::Details) } }
    fun openDetails(exercise: Exercise) { _dialog.value = ExerciseDialog.Details(exercise.id) }

    fun setPrefillOverride(exerciseId: Long, override: Boolean?) {
        operations.launch { repository.updatePrefillOverride(exerciseId, override) }
    }

    /** Guarda uma combinação comum como ela é no catálogo. */
    fun saveCommon(variation: CatalogVariation) {
        operations.launch {
            repository.createCustom(ExerciseDraft(variation.name, variation.muscles, variation.description, variation.trackingType, variation.isUnilateral, variation.equipment,
                variation.isAlternating, baseKey = baseKey, type = variation.type, traits = variation.traits))
        }
    }

    /** Sair da biblioteca não apaga nada: a variação passa para "Fora da biblioteca". */
    fun setInLibrary(exerciseId: Long, inLibrary: Boolean) {
        operations.launch { repository.setInLibrary(exerciseId, inLibrary) }
    }

    /** RF-17/RF-21: consulta o uso em planos antes de pedir confirmação. */
    fun requestDelete(exercise: Exercise) {
        if (!exercise.isCustom) return
        operations.launch { _dialog.value = ExerciseDialog.ConfirmDelete(exercise, repository.countPlanUsages(exercise.id)) }
    }

    fun confirmDelete() {
        val confirm = _dialog.value as? ExerciseDialog.ConfirmDelete ?: return
        operations.launch {
            repository.deleteCustom(confirm.exercise.id)
            _dialog.value = null
        }
    }

    fun openBaseNote() { uiState.value.base?.let { _dialog.value = ExerciseDialog.Note(null, it.note.orEmpty()) } }
    /** RF-133. */
    fun openNote(exercise: Exercise) { _dialog.value = ExerciseDialog.Note(exercise.id, exercise.userNote.orEmpty()) }
    fun onNoteChange(text: String) { _dialog.update { if (it is ExerciseDialog.Note) it.copy(text = text.take(InputRules.USER_NOTE_MAX_LENGTH)) else it } }
    fun saveNote() = (_dialog.value as? ExerciseDialog.Note)?.let { write(it, it.text) } ?: Unit
    fun deleteNote() = (_dialog.value as? ExerciseDialog.Note)?.let { write(it, "") } ?: Unit
    private fun write(note: ExerciseDialog.Note, text: String) {
        operations.launch {
            if (note.exerciseId == null) repository.updateBaseNote(baseKey, text) else repository.updateUserNote(note.exerciseId, text)
            // Cancelada durante a gravação, a janela já fechou: não fecha também a folha de baixo.
            if (_dialog.value is ExerciseDialog.Note) dismissDialog()
        }
    }

    fun openRename() { uiState.value.base?.takeIf { it.isCustom }?.let { _dialog.value = ExerciseDialog.RenameBase(it.name) } }
    fun onBaseNameChange(name: String) { _dialog.update { if (it is ExerciseDialog.RenameBase) ExerciseDialog.RenameBase(name) else it } }
    fun saveBaseName() {
        val rename = _dialog.value as? ExerciseDialog.RenameBase ?: return
        if (ExerciseNames.clean(rename.name).isEmpty()) { _dialog.value = rename.copy(error = ExerciseDialog.RenameBase.Error.BLANK); return }
        operations.launch {
            _dialog.value = if (repository.renameBase(baseKey, rename.name)) null else rename.copy(error = ExerciseDialog.RenameBase.Error.TAKEN)
        }
    }
}
