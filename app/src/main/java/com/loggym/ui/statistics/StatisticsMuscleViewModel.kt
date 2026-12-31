package com.loggym.ui.statistics

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.loggym.domain.logic.MuscleDetail
import com.loggym.domain.logic.MuscleStatistics
import com.loggym.domain.logic.PlanTargets
import com.loggym.domain.logic.PlanVersionSpan
import com.loggym.domain.logic.StatisticsPeriod
import com.loggym.domain.logic.TrainingDays
import com.loggym.domain.model.MuscleClassification
import com.loggym.domain.model.MuscleGroupId
import com.loggym.domain.model.TrackingType
import com.loggym.domain.model.WeekStart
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
    val period: StatisticsPeriod = StatisticsPeriod.DEFAULT,
    val detail: MuscleDetail? = null,
    val comparison: PlanComparison = PlanComparison(),
    val today: LocalDate = LocalDate.ofEpochDay(0),
    val weekStart: WeekStart = WeekStart.DEFAULT,
    /** Tipo de registro de cada exercício que contribuiu, para abrir o histórico dele. */
    val types: Map<Long, TrackingType> = emptyMap(),
    val classification: MuscleClassification = MuscleClassification.DEFAULT,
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
    private val period = saved.getStateFlow<String?>("period", null).map(StatisticsPeriod::parse)

    private val version = saved.getStateFlow<Long?>("version", null)

    val uiState: StateFlow<StatisticsMuscleUiState> = refresh.flatMapLatest {
        combine(source.observe(), period, version) { data, period, version ->
            val today = TrainingDays.dayOf(clock.instant(), zone)
            val targets = PlanTargets(data.planVersions, zone, version)
            val muscles = MuscleStatistics(data.performed, targets, data.hierarchy, today, zone, data.weekStart)
            StatisticsMuscleUiState(isLoading = false, period = period, today = today, weekStart = data.weekStart, classification = data.classification,
                types = data.performed.mapNotNull { row -> row.exerciseId?.let { it to row.trackingType } }.toMap(),
                detail = group?.let { muscles.detail(it, period) },
                comparison = PlanComparison(targets.spans, targets.selected, muscles.targetsSince(period)))
        }.flowOn(Dispatchers.Default)
            // Como na lista: voltar do Histórico ou de um exercício não passa por "carregando", que perderia a rolagem.
            .onStart { if (uiState.value.let { it.isLoading || it.failed }) emit(StatisticsMuscleUiState()) }
            .catch { emit(StatisticsMuscleUiState(isLoading = false, failed = true)) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StatisticsMuscleUiState())

    fun retry() { refresh.update { it + 1 } }
    fun selectPeriod(period: StatisticsPeriod) { saved["period"] = period.key }

    /** Como na lista: a versão leva o período aos dias dela. */
    fun selectVersion(span: PlanVersionSpan?) {
        val today = TrainingDays.dayOf(clock.instant(), zone)
        val state = uiState.value
        saved["version"] = span?.version?.id
        if (span != null) selectPeriod(span.period(today))
        else if (state.period == state.comparison.selected?.period(today)) selectPeriod(StatisticsPeriod.DEFAULT)
    }

    /** Dias do período escolhido, para abrir o Histórico no mesmo recorte. */
    fun historyRange(): ClosedRange<LocalDate> = uiState.value.period.range(TrainingDays.dayOf(clock.instant(), zone))
}
