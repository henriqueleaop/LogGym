package com.loggym.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.loggym.domain.logic.ExerciseProgressPoint
import com.loggym.domain.model.*
import com.loggym.domain.repository.SessionRepository
import com.loggym.domain.repository.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

data class ExerciseHistoryUiState(val exerciseId: Long? = null, val type: TrackingType? = null,
    val entries: List<ExerciseHistoryEntry> = emptyList(), val loading: Boolean = false,
    val failed: Boolean = false, val nextCursor: ExerciseHistoryCursor? = null,
    /** RF-170: carregado com a primeira página; nulo até lá. */
    val stats: ExerciseHistoryStats? = null,
    /** UX-FB-08: pontos da evolução, carregados com a primeira página. */
    val progress: List<ExerciseProgressPoint> = emptyList(),
    /** UX-FB-35: séries de todos os treinos do exercício, para recordes e repetições na mesma carga. */
    val performed: List<com.loggym.domain.model.PerformedExercise> = emptyList(),
    val today: LocalDate = LocalDate.of(1970, 1, 1), val weekStart: WeekStart = WeekStart.DEFAULT)

@HiltViewModel
class ExerciseHistoryViewModel @Inject constructor(private val repository: SessionRepository,
    private val clock: Clock, private val zone: ZoneId, preferences: UserPreferencesRepository) : ViewModel() {
    private val state = MutableStateFlow(ExerciseHistoryUiState())
    val uiState = state.asStateFlow()
    private var loading: Job? = null
    private var request = 0L

    init {
        // Só para o seletor de datas: se a leitura falhar, vale o padrão.
        preferences.settings.map { it.weekStart }.distinctUntilChanged().catch { emit(WeekStart.DEFAULT) }
            .onEach { weekStart -> state.update { it.copy(weekStart = weekStart) } }.launchIn(viewModelScope)
    }

    fun open(id: Long, type: TrackingType) {
        if (state.value.exerciseId == id && state.value.type == type) return
        close()
        state.value = ExerciseHistoryUiState(exerciseId = id, type = type, today = LocalDate.now(clock.withZone(zone)),
            weekStart = state.value.weekStart)
        load()
    }
    fun close() { request++; loading?.cancel(); loading = null; state.value = ExerciseHistoryUiState(weekStart = state.value.weekStart) }
    fun retry() = load()
    fun more() { if (state.value.nextCursor != null) load() }
    private fun load() {
        val current = state.value
        val id = current.exerciseId ?: return
        val type = current.type ?: return
        if (current.loading || (current.entries.isNotEmpty() && current.nextCursor == null)) return
        val ticket = ++request
        state.update { it.copy(loading = true, failed = false) }
        loading = viewModelScope.launch {
            try {
                val page = repository.getExerciseHistoryPage(id, type, current.nextCursor)
                val stats = current.stats ?: repository.getExerciseHistoryStats(id, type)
                val progress = if (current.stats != null) current.progress else repository.getExerciseProgress(id, type)
                val performed = if (current.stats != null) current.performed else repository.getPerformedExercise(id, type)
                if (ticket == request) state.update { it.copy(entries = current.entries + page.entries,
                    loading = false, nextCursor = page.nextCursor, stats = stats, progress = progress, performed = performed) }
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                if (ticket == request) state.update { it.copy(loading = false, failed = true) }
            }
        }
    }
}
