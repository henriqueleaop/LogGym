package com.loggym.ui.statistics

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.loggym.domain.logic.ActivityStatistics
import com.loggym.domain.logic.ActivitySummary
import com.loggym.domain.logic.ExerciseRecords
import com.loggym.domain.logic.ExerciseSearch
import com.loggym.domain.logic.ExerciseStanding
import com.loggym.domain.logic.HistoryStatistics
import com.loggym.domain.logic.MuscleOverview
import com.loggym.domain.logic.MuscleStatistics
import com.loggym.domain.logic.PeriodAdherence
import com.loggym.domain.logic.PlanAdherence
import com.loggym.domain.logic.PlanPeriod
import com.loggym.domain.logic.PlannedCount
import com.loggym.domain.logic.StatisticsWindow
import com.loggym.domain.logic.TrainingDays
import com.loggym.domain.model.Exercise
import com.loggym.domain.model.HistoryOverview
import com.loggym.domain.model.MuscleParticipations
import com.loggym.domain.model.TrainingDurations
import com.loggym.domain.repository.ExerciseRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

enum class StatisticsTab { GENERAL, MUSCLES, EXERCISES, PLAN }

enum class ExerciseOrder { RECENT, LONGEST_WITHOUT_RECORD }

/** Números da semana atual, na aba Geral. */
data class WeekSummary(val sets: Int, val records: Int,
    /** Nulo quando nenhum treino da semana tem o planejado. */
    val adherence: PlannedCount?)

/** Só a aba aberta é calculada; os campos das outras ficam nulos. */
data class StatisticsUiState(
    val isLoading: Boolean = true,
    /** RF-169: resumo geral somente leitura; nulo sem sessões finalizadas. */
    val overview: HistoryOverview? = null,
    /** Frequência por dia local: mapa das últimas semanas, sequência e média semanal. */
    val activity: ActivitySummary? = null,
    val failed: Boolean = false,
    val tab: StatisticsTab = StatisticsTab.GENERAL,
    val week: WeekSummary? = null,
    val durations: TrainingDurations? = null,
    val window: StatisticsWindow = StatisticsWindow.DAYS_30,
    val muscles: List<MuscleOverview>? = null,
    val today: LocalDate = LocalDate.ofEpochDay(0),
    val order: ExerciseOrder = ExerciseOrder.RECENT,
    val query: String = "",
    /** Já filtrados e ordenados. */
    val exercises: List<ExerciseStanding>? = null,
    val period: PlanPeriod = PlanPeriod.THIS_WEEK,
    val adherence: PeriodAdherence? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class StatisticsViewModel @Inject constructor(
    source: StatisticsSource,
    exercises: ExerciseRepository,
    private val clock: Clock,
    private val zone: ZoneId,
    private val saved: SavedStateHandle,
) : ViewModel() {
    private val refresh = MutableStateFlow(0)

    private data class Selection(val tab: StatisticsTab, val window: StatisticsWindow, val order: ExerciseOrder, val query: String, val period: PlanPeriod)

    private inline fun <reified T : Enum<T>> choice(key: String, default: T): Flow<T> =
        saved.getStateFlow<String?>(key, null).map { name -> enumValues<T>().firstOrNull { it.name == name } ?: default }

    private val selection = combine(choice(KEY_TAB, StatisticsTab.GENERAL), choice(KEY_WINDOW, StatisticsWindow.DAYS_30),
        choice(KEY_ORDER, ExerciseOrder.RECENT), saved.getStateFlow(KEY_QUERY, ""), choice(KEY_PERIOD, PlanPeriod.THIS_WEEK), ::Selection)

    /** Os textos digitados não passam pela conta: o campo não pode esperar por ela. */
    val query: StateFlow<String> = saved.getStateFlow(KEY_QUERY, "")

    val uiState: StateFlow<StatisticsUiState> = refresh.flatMapLatest {
        combine(source.observe(), selection.distinctUntilChanged(), exercises.observeAll()) { data, selection, library -> build(data, selection, library) }
            .flowOn(Dispatchers.Default)
            .onStart { emit(StatisticsUiState(tab = selection.first().tab)) }
            .catch { emit(StatisticsUiState(isLoading = false, failed = true, tab = selection.first().tab)) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StatisticsUiState())

    private fun build(data: StatisticsData, selection: Selection, library: List<Exercise>): StatisticsUiState {
        val now = clock.instant()
        val today = TrainingDays.dayOf(now, zone)
        val state = StatisticsUiState(isLoading = false, tab = selection.tab, window = selection.window, order = selection.order,
            query = selection.query, period = selection.period, today = today)
        if (data.sessions.isEmpty()) return state
        val base = state.copy(overview = HistoryStatistics.overview(data.sessions, now))
        fun adherence(period: PlanPeriod) =
            PlanAdherence.ofPeriod(period, data.sessions, data.planned, data.performed, data.hierarchy, today, zone, data.weekStart)
        return when (selection.tab) {
            StatisticsTab.GENERAL -> {
                val start = ActivityStatistics.gridStart(today, weekStart = data.weekStart)
                val inGrid = data.sessions.filter { !TrainingDays.dayOf(it.startedAt, zone).isBefore(start) }
                val week = data.weekStart.weekOf(today)..today
                base.copy(
                    activity = ActivityStatistics.summary(TrainingDays.statuses(data.sessions, zone), today,
                        details = TrainingDays.details(inGrid, zone), weekStart = data.weekStart),
                    week = WeekSummary(data.sessions.filter { TrainingDays.dayOf(it.startedAt, zone) in week }.sumOf { it.completedSetCount },
                        ExerciseRecords.all(data.performed).count { TrainingDays.dayOf(it.startedAt, zone) in week }, adherence(PlanPeriod.THIS_WEEK).total),
                    durations = HistoryStatistics.durations(data.sessions, now),
                )
            }
            StatisticsTab.MUSCLES -> base.copy(muscles =
                MuscleStatistics(data.performed, data.plan, data.hierarchy, today, zone, data.weekStart).overview(selection.window))
            StatisticsTab.EXERCISES -> base.copy(exercises = exercises(ExerciseRecords.standings(data.performed), selection, library))
            StatisticsTab.PLAN -> base.copy(adherence = adherence(selection.period))
        }
    }

    /** A pesquisa é a mesma da biblioteca; um exercício que não existe mais é achado pelo nome gravado no treino. */
    private fun exercises(standings: List<ExerciseStanding>, selection: Selection, library: List<Exercise>): List<ExerciseStanding> {
        val ordered = when (selection.order) {
            ExerciseOrder.RECENT -> standings
            ExerciseOrder.LONGEST_WITHOUT_RECORD -> standings.sortedByDescending { it.sessionsSinceRecord ?: (it.sessionCount - 1) }
        }
        if (selection.query.isBlank()) return ordered
        val known = library.associateBy { it.id }
        val found = ExerciseSearch.search(ordered.map { it.exerciseId }.distinct().map { id ->
            known[id] ?: Exercise(id, ordered.first { it.exerciseId == id }.name, MuscleParticipations.NONE, null, null, isCustom = true)
        }, selection.query)
        val byId = ordered.groupBy { it.exerciseId }
        return found.flatMap { byId.getValue(it.id) }
    }

    fun retry() { refresh.update { it + 1 } }
    fun selectTab(tab: StatisticsTab) { saved[KEY_TAB] = tab.name }
    fun selectWindow(window: StatisticsWindow) { saved[KEY_WINDOW] = window.name }
    fun selectOrder(order: ExerciseOrder) { saved[KEY_ORDER] = order.name }
    fun selectPeriod(period: PlanPeriod) { saved[KEY_PERIOD] = period.name }
    fun onQueryChange(query: String) { saved[KEY_QUERY] = query }

    private companion object {
        const val KEY_TAB = "statisticsTab"
        const val KEY_WINDOW = "statisticsWindow"
        const val KEY_ORDER = "statisticsOrder"
        const val KEY_PERIOD = "statisticsPeriod"
        const val KEY_QUERY = "statisticsQuery"
    }
}
