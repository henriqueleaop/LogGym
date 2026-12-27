package com.loggym.ui.exercises

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.loggym.domain.logic.ExerciseSearch
import com.loggym.domain.model.MuscleGroupId
import com.loggym.domain.model.MuscleHierarchy
import com.loggym.domain.repository.ExerciseRepository
import com.loggym.domain.repository.MuscleGroupRepository
import com.loggym.ui.exercises.picker.ExerciseLibrary
import com.loggym.ui.exercises.picker.observeLibrary
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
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
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ExerciseLibraryViewModel @Inject constructor(repository: ExerciseRepository, private val savedState: SavedStateHandle,
    muscleGroups: MuscleGroupRepository) : ViewModel() {
    private val query = savedState.getStateFlow("library-query", "")
    private val groupFilter = savedState.getStateFlow<String?>("library-group", null)
    private val refresh = MutableStateFlow(0)
    private val source = refresh.flatMapLatest {
        repository.observeLibrary().map { library -> ExerciseLibraryUiState(isLoading = false, library = library,
            usedGroups = library.bases.flatMapTo(HashSet(), library::groupsOf)) }
            .onStart { emit(ExerciseLibraryUiState()) }
            .catch { emit(ExerciseLibraryUiState(isLoading = false, failed = true)) }
    }

    val uiState: StateFlow<ExerciseLibraryUiState> = combine(source, query, groupFilter,
        muscleGroups.observeCustom().map(::MuscleHierarchy).catch { emit(MuscleHierarchy.NATIVE) }) { source, query, key, hierarchy ->
        val group = key?.let(MuscleGroupId::parse)
        source.copy(query = query, groupFilter = group, matches = source.library.search(query, group, hierarchy))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ExerciseLibraryUiState())
    fun retry() { refresh.update { it + 1 } }

    fun onQueryChange(value: String) { savedState["library-query"] = value }
    fun onGroupFilterChange(group: MuscleGroupId?) { savedState["library-group"] = group?.key }
}
