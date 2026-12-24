package com.loggym.ui.statistics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.loggym.domain.logic.ActivityStatistics
import com.loggym.domain.logic.ActivitySummary
import com.loggym.domain.logic.HistoryStatistics
import com.loggym.domain.logic.TrainingDays
import com.loggym.domain.model.HistoryOverview
import com.loggym.domain.repository.SessionRepository
import com.loggym.domain.repository.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import java.time.Clock
import java.time.ZoneId
import javax.inject.Inject

/** RF-169: resumo geral somente leitura na aba Estatísticas; nulo sem sessões finalizadas. */
data class StatisticsUiState(
    val isLoading: Boolean = true,
    val overview: HistoryOverview? = null,
    /** Frequência por dia local: mapa das últimas semanas, sequência e média semanal. */
    val activity: ActivitySummary? = null,
    val failed: Boolean = false,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class StatisticsViewModel @Inject constructor(
    private val repository: SessionRepository,
    private val clock: Clock,
    private val zone: ZoneId,
    private val preferences: UserPreferencesRepository,
) : ViewModel() {
    private val refresh = MutableStateFlow(0)

    val uiState: StateFlow<StatisticsUiState> = refresh.flatMapLatest {
        combine(repository.observeHistory(), preferences.settings.map { it.weekStart }.distinctUntilChanged()) { sessions, weekStart ->
            StatisticsUiState(
                isLoading = false,
                overview = sessions.takeIf { it.isNotEmpty() }?.let { HistoryStatistics.overview(it, clock.instant()) },
                activity = sessions.takeIf { it.isNotEmpty() }?.let {
                    val today = TrainingDays.dayOf(clock.instant(), zone)
                    val start = ActivityStatistics.gridStart(today, weekStart = weekStart)
                    val inGrid = it.filter { session -> !TrainingDays.dayOf(session.startedAt, zone).isBefore(start) }
                    ActivityStatistics.summary(TrainingDays.statuses(it, zone), today, details = TrainingDays.details(inGrid, zone), weekStart = weekStart)
                },
            )
        }
            .onStart { emit(StatisticsUiState()) }
            .catch { emit(StatisticsUiState(isLoading = false, failed = true)) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StatisticsUiState())

    fun retry() {
        refresh.update { it + 1 }
    }
}
