package com.loggym.ui.statistics

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.loggym.domain.logic.HistoryFilter
import com.loggym.domain.logic.HistoryPeriod
import com.loggym.domain.logic.MuscleDetail
import com.loggym.domain.logic.MuscleStatistics
import com.loggym.domain.logic.StatisticsWindow
import com.loggym.domain.logic.TrainingDays
import com.loggym.domain.model.MuscleGroupId
import com.loggym.domain.model.TrackingType
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

data class StatisticsMuscleUiState(
    val isLoading: Boolean = true,
    val failed: Boolean = false,
    val window: StatisticsWindow = StatisticsWindow.DAYS_30,
    val detail: MuscleDetail? = null,
    val today: LocalDate = LocalDate.ofEpochDay(0),
    /** Tipo de registro de cada exercício que contribuiu, para abrir o histórico dele. */
    val types: Map<Long, TrackingType> = emptyMap(),
)

/** UX-FB-35: detalhe de um músculo, com os exercícios e as semanas que formam o número. */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class StatisticsMuscleViewModel @Inject constructor(
    source: StatisticsSource,
    private val clock: Clock,
    private val zone: ZoneId,
    private val saved: SavedStateHandle,
) : ViewModel() {
    /** Nulo só em uma rota restaurada com chave inválida. */
    val group: MuscleGroupId? = saved.get<String>("groupKey")?.let(MuscleGroupId::parse)
    private val refresh = MutableStateFlow(0)
    private val window = saved.getStateFlow("window", StatisticsWindow.DAYS_30.name)
        .map { name -> StatisticsWindow.entries.firstOrNull { it.name == name } ?: StatisticsWindow.DAYS_30 }

    val uiState: StateFlow<StatisticsMuscleUiState> = refresh.flatMapLatest {
        combine(source.observe(), window) { data, window ->
            val today = TrainingDays.dayOf(clock.instant(), zone)
            StatisticsMuscleUiState(isLoading = false, window = window, today = today, types = data.performed.mapNotNull { row -> row.exerciseId?.let { it to row.trackingType } }.toMap(),
                detail = group?.let { MuscleStatistics(data.performed, data.plan, data.hierarchy, today, zone, data.weekStart).detail(it, window) })
        }.flowOn(Dispatchers.Default)
            .onStart { emit(StatisticsMuscleUiState()) }
            .catch { emit(StatisticsMuscleUiState(isLoading = false, failed = true)) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StatisticsMuscleUiState())

    fun retry() { refresh.update { it + 1 } }
    fun selectWindow(window: StatisticsWindow) { saved["window"] = window.name }

    /** O mesmo recorte no Histórico, com parciais, para conferir o número treino a treino. */
    fun historyFilter(): HistoryFilter {
        val range = uiState.value.window.range(TrainingDays.dayOf(clock.instant(), zone))
        return HistoryFilter(HistoryPeriod.CUSTOM, range.start, range.endInclusive, group, includePartials = true)
    }
}
