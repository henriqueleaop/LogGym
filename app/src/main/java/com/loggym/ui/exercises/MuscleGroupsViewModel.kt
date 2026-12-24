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
import com.loggym.domain.model.MuscleGroupId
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
    val custom: List<CustomMuscleGroup> = emptyList(), val native: List<NativeGroupRow> = emptyList()) {
    fun hasSubgroups(id: CustomMuscleGroupId): Boolean = custom.any { it.parent == id }
}

/** Grupo principal nativo e os nomes dos seus subgrupos, só para consulta. */
data class NativeGroupRow(val name: String, val subgroups: List<String>)

enum class GroupNameError { BLANK, TOO_LONG, TAKEN }

/**
 * Formulário do grupo; [id] nulo cria um. O erro do nome acompanha a digitação e é nulo antes dela. [parents] são os grupos
 * de que este pode fazer parte (UX-FB-34); vazio quando ele já tem subgrupos.
 */
data class GroupNameForm(val id: CustomMuscleGroupId?, val name: String, val error: GroupNameError?, val parent: MuscleGroupId? = null,
    val parents: List<MuscleGroupId> = emptyList()) {
    val hasInvalidParent: Boolean get() = parent != null && parent !in parents
    val canSave: Boolean get() = error == null && name.isNotBlank() && !hasInvalidParent
}

/** Confirmações; no máximo uma por vez. */
sealed interface MuscleGroupDialog {
    val group: CustomMuscleGroup

    data class Archive(override val group: CustomMuscleGroup) : MuscleGroupDialog

    /** Os [subgroups] são excluídos junto. */
    data class Delete(override val group: CustomMuscleGroup, val subgroups: List<CustomMuscleGroup> = emptyList()) : MuscleGroupDialog

    /** [used] são os que impedem a exclusão: o próprio grupo, subgrupos dele ou ambos. */
    data class InUse(override val group: CustomMuscleGroup, val used: List<CustomMuscleGroup> = listOf(group)) : MuscleGroupDialog
}

private const val KEY_ID = "groupId"
private const val KEY_NAME = "groupName"
private const val KEY_PARENT = "groupParent"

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
                native = MuscleGroup.roots.map { root ->
                    NativeGroupRow(nativeNames.nameOf(root), MuscleGroup.entries.filter { it.parent == root }.map(nativeNames::nameOf).sortedWith(collator::compare))
                }.sortedWith { a, b -> collator.compare(a.name, b.name) })
        }.onStart { emit(MuscleGroupsUiState()) }.catch { emit(MuscleGroupsUiState(isLoading = false, failed = true)) }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, MuscleGroupsUiState())
    fun retry() { refresh.update { it + 1 } }

    private val nativeNameKeys = MuscleGroup.entries.mapTo(HashSet()) { MuscleGroupNames.key(nativeNames.nameOf(it)) }

    /** O nome digitado sobrevive à recriação; o id vazio é de um grupo novo. */
    val form: StateFlow<GroupNameForm?> = combine(savedState.getStateFlow<String?>(KEY_ID, null),
        savedState.getStateFlow(KEY_NAME, ""), savedState.getStateFlow<String?>(KEY_PARENT, null), uiState) { key, name, parent, state ->
        key?.let { CustomMuscleGroupId.parse(it).let { id ->
            GroupNameForm(id, name, errorIn(name, id, state), parent?.let(MuscleGroupId::parse), parentsFor(id, state))
        } }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _dialog = MutableStateFlow<MuscleGroupDialog?>(null)
    val dialog = _dialog.asStateFlow()

    fun openCreate() = open("", "", null)
    fun openEdit(group: CustomMuscleGroup) = open(group.id.key, group.name, group.parent)
    private fun open(key: String, name: String, parent: MuscleGroupId?) { savedState[KEY_NAME] = name; savedState[KEY_PARENT] = parent?.key; savedState[KEY_ID] = key }
    fun onNameChange(name: String) { savedState[KEY_NAME] = name }
    fun onParentChange(parent: MuscleGroupId?) { savedState[KEY_PARENT] = parent?.key }
    fun closeForm() { if (!busy.value) savedState[KEY_ID] = null }

    fun save() {
        val current = form.value?.takeIf { it.canSave } ?: return
        operations.launch {
            val result = if (current.id == null) repository.create(current.name, current.parent)
                else repository.update(current.id, current.name, current.parent)
            // Nome ou principal perdido entre a digitação e o salvamento: a lista observada já traz o erro para o campo.
            if (result is SaveMuscleGroupResult.Saved || result == SaveMuscleGroupResult.NotFound) savedState[KEY_ID] = null
        }
    }

    fun requestArchive(group: CustomMuscleGroup) { _dialog.value = MuscleGroupDialog.Archive(group) }
    fun reactivate(group: CustomMuscleGroup) { operations.launch { repository.setArchived(group.id, false) } }
    fun requestDelete(group: CustomMuscleGroup) {
        operations.launch { _dialog.value = deletionOf(group) }
    }

    /** Lê o estado gravado, e não o da tela, para a lista mostrada ser a que será excluída. */
    private suspend fun deletionOf(group: CustomMuscleGroup): MuscleGroupDialog {
        val subgroups = repository.observeCustom().first().filter { it.parent == group.id }.sortedWith { a, b -> collator.compare(a.name, b.name) }
        val family = listOf(group) + subgroups
        val used = repository.inUse(family.mapTo(LinkedHashSet()) { it.id })
        return if (used.isEmpty()) MuscleGroupDialog.Delete(group, subgroups) else MuscleGroupDialog.InUse(group, family.filter { it.id in used })
    }

    fun confirmArchive() {
        val group = _dialog.value?.group ?: return
        operations.launch { repository.setArchived(group.id, true); _dialog.value = null }
    }

    fun confirmDelete() {
        val (group, subgroups) = _dialog.value as? MuscleGroupDialog.Delete ?: return
        // Se o uso ou os subgrupos mudaram com a confirmação aberta, nada é excluído e o aviso é refeito.
        operations.launch {
            _dialog.value = when (repository.delete(group.id, subgroups.mapTo(LinkedHashSet()) { it.id })) {
                DeleteMuscleGroupResult.IN_USE, DeleteMuscleGroupResult.SUBGROUPS_CHANGED -> deletionOf(group)
                DeleteMuscleGroupResult.DELETED, DeleteMuscleGroupResult.NOT_FOUND -> null
            }
        }
    }

    fun dismissDialog() { if (!busy.value) _dialog.value = null }

    /** Só grupos principais disponíveis, sem o próprio; quem tem subgrupos continua no primeiro nível. */
    private fun parentsFor(id: CustomMuscleGroupId?, state: MuscleGroupsUiState): List<MuscleGroupId> {
        if (id != null && state.hasSubgroups(id)) return emptyList()
        val current = state.custom.firstOrNull { it.id == id }?.parent
        return MuscleGroup.roots + state.custom.filter { it.parent == null && it.id != id && (!it.isArchived || it.id == current) }.map { it.id }
    }

    private fun errorIn(name: String, id: CustomMuscleGroupId?, state: MuscleGroupsUiState): GroupNameError? {
        val clean = MuscleGroupNames.clean(name)
        val key = MuscleGroupNames.key(name)
        return when {
            clean.isEmpty() -> GroupNameError.BLANK.takeIf { name.isNotEmpty() || id != null }
            clean.length > MuscleGroupNames.MAX_LENGTH -> GroupNameError.TOO_LONG
            // Nome que já era deste grupo antes de um subgrupo nativo passar a usá-lo.
            state.custom.any { it.id == id && MuscleGroupNames.key(it.name) == key } -> null
            key in nativeNameKeys || state.custom.any { it.id != id && MuscleGroupNames.key(it.name) == key } -> GroupNameError.TAKEN
            else -> null
        }
    }
}
