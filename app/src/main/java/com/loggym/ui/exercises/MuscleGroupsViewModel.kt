package com.loggym.ui.exercises

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.loggym.domain.backup.PersistenceCoordinator
import com.loggym.domain.logic.MuscleGroupNames
import com.loggym.domain.logic.NativeMuscleGroupNames
import com.loggym.domain.model.CustomMuscleGroup
import com.loggym.domain.model.CustomMuscleGroupId
import com.loggym.domain.model.MuscleGroup
import com.loggym.domain.repository.DeleteMuscleGroupResult
import com.loggym.domain.repository.MuscleGroupRepository
import com.loggym.domain.repository.SaveMuscleGroupResult
import com.loggym.ui.util.UiOperation
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import java.text.Collator
import java.util.Locale
import javax.inject.Inject

data class MuscleGroupsUiState(val isLoading: Boolean = true, val failed: Boolean = false,
    val custom: List<CustomMuscleGroup> = emptyList(), val native: List<String> = emptyList())

enum class GroupNameError { BLANK, TOO_LONG, TAKEN }

/** Formulário de nome; [id] nulo cria um grupo. O erro acompanha a digitação e é nulo antes dela. */
data class GroupNameForm(val id: CustomMuscleGroupId?, val name: String, val error: GroupNameError?) {
    val canSave: Boolean get() = error == null && name.isNotBlank()
}

/** Confirmações; no máximo uma por vez. */
sealed interface MuscleGroupDialog {
    val group: CustomMuscleGroup

    data class Archive(override val group: CustomMuscleGroup) : MuscleGroupDialog
    data class Delete(override val group: CustomMuscleGroup) : MuscleGroupDialog
    data class InUse(override val group: CustomMuscleGroup) : MuscleGroupDialog
}

private const val KEY_ID = "groupId"
private const val KEY_NAME = "groupName"

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
@HiltViewModel
class MuscleGroupsViewModel @Inject constructor(
    private val repository: MuscleGroupRepository,
    private val nativeNames: NativeMuscleGroupNames,
    private val savedState: SavedStateHandle,
    persistence: PersistenceCoordinator,
) : ViewModel() {
    private val operations = UiOperation(viewModelScope, persistence)
    val busy = operations.busy
    val operationFailed = operations.failed
    fun dismissError() = operations.dismissError()

    private val collator = Collator.getInstance(Locale.forLanguageTag("pt-BR"))
    private val refresh = MutableStateFlow(0)
    val uiState: StateFlow<MuscleGroupsUiState> = refresh.flatMapLatest {
        repository.observeCustom().map { groups ->
            MuscleGroupsUiState(isLoading = false,
                // Arquivados por último; dentro de cada parte, ordem alfabética.
                custom = groups.sortedWith(compareBy<CustomMuscleGroup> { it.isArchived }.then { a, b -> collator.compare(a.name, b.name) }),
                native = MuscleGroup.entries.map(nativeNames::nameOf).sortedWith { a, b -> collator.compare(a, b) })
        }.onStart { emit(MuscleGroupsUiState()) }.catch { emit(MuscleGroupsUiState(isLoading = false, failed = true)) }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, MuscleGroupsUiState())
    fun retry() { refresh.update { it + 1 } }

    /** O nome digitado sobrevive à recriação; o id vazio é de um grupo novo. */
    val form: StateFlow<GroupNameForm?> = combine(savedState.getStateFlow<String?>(KEY_ID, null),
        savedState.getStateFlow(KEY_NAME, ""), uiState) { key, name, state ->
        key?.let { CustomMuscleGroupId.parse(it).let { id -> GroupNameForm(id, name, errorIn(name, id, state)) } }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _dialog = MutableStateFlow<MuscleGroupDialog?>(null)
    val dialog = _dialog.asStateFlow()

    fun openCreate() = open("", "")
    fun openRename(group: CustomMuscleGroup) = open(group.id.key, group.name)
    private fun open(key: String, name: String) { savedState[KEY_NAME] = name; savedState[KEY_ID] = key }
    fun onNameChange(name: String) { savedState[KEY_NAME] = name }
    fun closeForm() { if (!busy.value) savedState[KEY_ID] = null }

    fun save() {
        val current = form.value?.takeIf { it.canSave } ?: return
        operations.launch {
            val result = if (current.id == null) repository.create(current.name) else repository.rename(current.id, current.name)
            // Nome ocupado entre a digitação e o salvamento: a lista observada já traz o erro para o campo.
            if (result is SaveMuscleGroupResult.Saved || result == SaveMuscleGroupResult.NotFound) savedState[KEY_ID] = null
        }
    }

    fun requestArchive(group: CustomMuscleGroup) { _dialog.value = MuscleGroupDialog.Archive(group) }
    fun reactivate(group: CustomMuscleGroup) { operations.launch { repository.setArchived(group.id, false) } }
    fun requestDelete(group: CustomMuscleGroup) {
        operations.launch {
            _dialog.value = if (repository.isInUse(group.id)) MuscleGroupDialog.InUse(group) else MuscleGroupDialog.Delete(group)
        }
    }

    fun confirmArchive() {
        val group = _dialog.value?.group ?: return
        operations.launch { repository.setArchived(group.id, true); _dialog.value = null }
    }

    fun confirmDelete() {
        val group = (_dialog.value as? MuscleGroupDialog.Delete)?.group ?: return
        // Se algo passou a usar o grupo enquanto a confirmação estava aberta, nada é excluído.
        operations.launch {
            _dialog.value = if (repository.delete(group.id) == DeleteMuscleGroupResult.IN_USE) MuscleGroupDialog.InUse(group) else null
        }
    }

    fun dismissDialog() { if (!busy.value) _dialog.value = null }

    private fun errorIn(name: String, id: CustomMuscleGroupId?, state: MuscleGroupsUiState): GroupNameError? {
        val clean = MuscleGroupNames.clean(name)
        val key = MuscleGroupNames.key(name)
        return when {
            clean.isEmpty() -> GroupNameError.BLANK.takeIf { name.isNotEmpty() || id != null }
            clean.length > MuscleGroupNames.MAX_LENGTH -> GroupNameError.TOO_LONG
            state.native.any { MuscleGroupNames.key(it) == key } || state.custom.any { it.id != id && MuscleGroupNames.key(it.name) == key } -> GroupNameError.TAKEN
            else -> null
        }
    }
}
