package com.loggym.ui.exercises

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.loggym.domain.logic.ExerciseSearch
import com.loggym.domain.model.Equipment
import com.loggym.domain.model.MuscleGroupId
import com.loggym.domain.model.MuscleHierarchy
import com.loggym.domain.repository.ExerciseRepository
import com.loggym.domain.repository.MuscleGroupRepository
import com.loggym.ui.exercises.picker.ExerciseLibrary
import com.loggym.ui.exercises.picker.observeLibrary
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.serialization.json.Json
import javax.inject.Inject

data class ExerciseLibraryUiState(
    val isLoading: Boolean = true,
    val failed: Boolean = false,
    val query: String = "",
    val groupFilter: MuscleGroupId? = null,
    val library: ExerciseLibrary = ExerciseLibrary(),
    /** Pais encontrados, na ordem do catálogo ou da busca. */
    val matches: List<ExerciseSearch.BaseMatch> = emptyList(),
    val usedGroups: Set<MuscleGroupId> = emptySet(),
    val filter: LibraryFilter = LibraryFilter(),
    /** Famílias de equipamento com algum exercício. */
    val usedEquipments: Set<Equipment> = emptySet(),
    /** Preenchido só na visão por variação. */
    val groups: List<VariationGroup> = emptyList(),
) {
    val isFiltered: Boolean get() = query.isNotBlank() || groupFilter != null || filter.isActive
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ExerciseLibraryViewModel @Inject constructor(repository: ExerciseRepository, private val savedState: SavedStateHandle,
    muscleGroups: MuscleGroupRepository) : ViewModel() {
    private val query = savedState.getStateFlow("library-query", "")
    private val groupFilter = savedState.getStateFlow<String?>("library-group", null)
    private val filter = savedState.getStateFlow<String?>(FILTER, null)
        .map { text -> text?.let { runCatching { Json.decodeFromString<LibraryFilter>(it) }.getOrNull() } ?: LibraryFilter() }
    private val refresh = MutableStateFlow(0)
    private val source = refresh.flatMapLatest {
        repository.observeLibrary().map { library -> ExerciseLibraryUiState(isLoading = false, library = library,
            usedGroups = library.bases.flatMapTo(HashSet(), library::groupsOf),
            usedEquipments = library.bases.flatMapTo(HashSet(), library::equipmentsOf)) }
            .onStart { emit(ExerciseLibraryUiState()) }
            .catch { emit(ExerciseLibraryUiState(isLoading = false, failed = true)) }
    }

    val uiState: StateFlow<ExerciseLibraryUiState> = combine(source, query, groupFilter,
        muscleGroups.observeCustom().map(::MuscleHierarchy).catch { emit(MuscleHierarchy.NATIVE) }, filter) { source, query, key, hierarchy, filter ->
        val group = key?.let(MuscleGroupId::parse)
        val matches = filter.apply(source.library, query, group, hierarchy)
        source.copy(query = query, groupFilter = group, filter = filter, matches = matches,
            groups = if (filter.byVariation) filter.groups(source.library, matches, query, group, hierarchy) else emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ExerciseLibraryUiState())
    fun retry() { refresh.update { it + 1 } }

    fun onQueryChange(value: String) { savedState["library-query"] = value }
    fun onGroupFilterChange(group: MuscleGroupId?) { savedState["library-group"] = group?.key }
    fun onFilterChange(filter: LibraryFilter) { savedState[FILTER] = Json.encodeToString(filter) }

    /** Tira busca e filtros; a ordem e o jeito de ver continuam. */
    fun clearFilters() { onQueryChange(""); onGroupFilterChange(null); onFilterChange(uiState.value.filter.copy(uses = emptySet(), equipment = null)) }

    private companion object { const val FILTER = "library-filter" }
}
