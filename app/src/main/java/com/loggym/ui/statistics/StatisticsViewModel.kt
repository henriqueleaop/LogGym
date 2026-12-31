package com.loggym.ui.statistics

import com.loggym.domain.logic.sortedByLabel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.loggym.domain.logic.ActivityStatistics
import com.loggym.domain.logic.ActivitySummary
import com.loggym.domain.logic.CustomPeriod
import com.loggym.domain.logic.ExerciseRecords
import com.loggym.domain.logic.ExerciseStanding
import com.loggym.domain.logic.HistoryStatistics
import com.loggym.domain.logic.MuscleOverview
import com.loggym.domain.logic.MuscleStatistics
import com.loggym.domain.logic.MuscleViewOverview
import com.loggym.domain.logic.PeriodAdherence
import com.loggym.domain.logic.PlanAdherence
import com.loggym.domain.logic.PlanPeriod
import com.loggym.domain.logic.PlanTargets
import com.loggym.domain.logic.PlanVersionSpan
import com.loggym.domain.logic.PlannedCount
import com.loggym.domain.logic.StatisticsPeriod
import com.loggym.domain.logic.PlanOption
import com.loggym.domain.logic.TrainingDays
import com.loggym.domain.logic.TrainingOrigins
import com.loggym.domain.logic.WorkoutOption
import com.loggym.domain.model.Exercise
import com.loggym.domain.model.HistoryOverview
import com.loggym.domain.model.MuscleClassification
import com.loggym.domain.model.MuscleGroupId
import com.loggym.domain.model.TrainingDurations
import com.loggym.domain.model.WeekStart
import com.loggym.domain.repository.ExerciseRepository
import com.loggym.ui.exercises.filterExercises
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

enum class StatisticsTab { GENERAL, MUSCLES, EXERCISES, PLAN }

/** Ordem da lista de músculos; a aplicação fica em [sortMuscles], porque a alfabética depende dos nomes na tela. */
enum class MuscleOrder { TOTAL, DIRECT, INDIRECT, NAME }

enum class ExerciseOrder { RECENT, LONGEST_WITHOUT_RECORD, NAME }

/** Números da semana atual, na aba Geral. */
data class WeekSummary(val sets: Int, val records: Int,
    /** Nulo quando nenhum treino da semana tem o planejado. */
    val adherence: PlannedCount?)

/** UX-FB-40: com que metas os músculos são comparados. */
data class PlanComparison(
    /** Da vigente à mais antiga. */
    val spans: List<PlanVersionSpan> = emptyList(),
    /** Nulo compara com a meta de cada época. */
    val selected: PlanVersionSpan? = null,
    /** Primeiro dia com meta, quando parte do período é anterior a ele. */
    val since: LocalDate? = null,
)

/** Os dias em que a versão valeu, para mostrar os treinos feitos com ela. */
internal fun PlanVersionSpan.period(today: LocalDate) = CustomPeriod(from, maxOf(from, minOf(to ?: today, today)))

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
    val musclePeriod: StatisticsPeriod = StatisticsPeriod.DEFAULT,
    val muscles: List<MuscleOverview>? = null,
    /** UX-FB-60: as mesmas séries por função, fora da soma dos grupos. */
    val muscleViews: List<MuscleViewOverview> = emptyList(),
    val classification: MuscleClassification = MuscleClassification.DEFAULT,
    val comparison: PlanComparison = PlanComparison(),
    val today: LocalDate = LocalDate.ofEpochDay(0),
    val weekStart: WeekStart = WeekStart.DEFAULT,
    val order: ExerciseOrder = ExerciseOrder.RECENT,
    val query: String = "",
    /** Grupo ou subgrupo escolhido; nulo mostra todos. */
    val group: MuscleGroupId? = null,
    /** Grupos e subgrupos com algum exercício feito, para oferecer só filtros com resultado. */
    val exerciseGroups: Set<MuscleGroupId> = emptySet(),
    /** Planos com algum treino, inclusive inativos e excluídos. */
    val planOptions: List<PlanOption> = emptyList(),
    /** Nulo mostra todos; a divisão só existe dentro do plano escolhido. */
    val planFilter: PlanOption? = null,
    val workoutFilter: WorkoutOption? = null,
    /** Já filtrados e ordenados. */
    val exercises: List<ExerciseStanding>? = null,
    val period: PlanPeriod = PlanPeriod.THIS_WEEK,
    val adherence: PeriodAdherence? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class StatisticsViewModel @Inject constructor(
    private val source: StatisticsSource,
    exercises: ExerciseRepository,
    private val clock: Clock,
    private val zone: ZoneId,
    private val saved: SavedStateHandle,
) : ViewModel() {
    private val refresh = MutableStateFlow(0)

    private data class ExerciseSelection(val order: ExerciseOrder, val query: String, val group: MuscleGroupId?,
        val plan: String?, val workout: String?)
    private data class Selection(val tab: StatisticsTab, val musclePeriod: StatisticsPeriod, val version: Long?, val exercises: ExerciseSelection, val period: PlanPeriod)

    private inline fun <reified T : Enum<T>> choice(key: String, default: T): Flow<T> =
        saved.getStateFlow<String?>(key, null).map { name -> enumValues<T>().firstOrNull { it.name == name } ?: default }

    private val exerciseSelection = combine(choice(KEY_ORDER, ExerciseOrder.RECENT), saved.getStateFlow(KEY_QUERY, ""),
        saved.getStateFlow<String?>(KEY_GROUP, null).map { it?.let(MuscleGroupId::parse) },
        saved.getStateFlow<String?>(KEY_PLAN, null), saved.getStateFlow<String?>(KEY_WORKOUT, null), ::ExerciseSelection)
    private val selection = combine(choice(KEY_TAB, StatisticsTab.GENERAL), saved.getStateFlow<String?>(KEY_WINDOW, null).map(StatisticsPeriod::parse),
        saved.getStateFlow<Long?>(KEY_VERSION, null),
        exerciseSelection, choice(KEY_PERIOD, PlanPeriod.THIS_WEEK), ::Selection)

    /** Os textos digitados não passam pela conta: o campo não pode esperar por ela. */
    val query: StateFlow<String> = saved.getStateFlow(KEY_QUERY, "")

    val muscleOrder: StateFlow<MuscleOrder> = choice(KEY_MUSCLE_ORDER, MuscleOrder.TOTAL).stateIn(viewModelScope, SharingStarted.Eagerly, MuscleOrder.TOTAL)

    val uiState: StateFlow<StatisticsUiState> = refresh.flatMapLatest {
        combine(source.observe(), selection.distinctUntilChanged(), exercises.observeAll()) { data, selection, library -> build(data, selection, library) }
            .flowOn(Dispatchers.Default)
            // Ao voltar de um detalhe, a última lista fica à vista enquanto é refeita: passar por "carregando" perderia a rolagem.
            .onStart { if (uiState.value.let { it.isLoading || it.failed }) emit(StatisticsUiState(tab = selection.first().tab)) }
            .catch { emit(StatisticsUiState(isLoading = false, failed = true, tab = selection.first().tab)) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StatisticsUiState())

    private fun build(data: StatisticsData, selection: Selection, library: List<Exercise>): StatisticsUiState {
        val now = clock.instant()
        val today = TrainingDays.dayOf(now, zone)
        val state = StatisticsUiState(isLoading = false, tab = selection.tab, musclePeriod = selection.musclePeriod, order = selection.exercises.order,
            query = selection.exercises.query, group = selection.exercises.group, period = selection.period, today = today, weekStart = data.weekStart, classification = data.classification)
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
            StatisticsTab.MUSCLES -> {
                val targets = PlanTargets(data.planVersions, zone, selection.version)
                val muscles = MuscleStatistics(data.performed, targets, data.hierarchy, today, zone, data.weekStart)
                base.copy(muscles = muscles.overview(selection.musclePeriod), muscleViews = muscles.views(selection.musclePeriod),
                    comparison = PlanComparison(targets.spans, targets.selected, muscles.targetsSince(selection.musclePeriod)))
            }
            StatisticsTab.EXERCISES -> exercises(base, data, selection.exercises, library)
            StatisticsTab.PLAN -> base.copy(adherence = adherence(selection.period))
        }
    }

    /**
     * Pesquisa e grupo são os da biblioteca; a ordem é sempre a escolhida. Plano e divisão são os do treino e só escolhem
     * quais exercícios aparecem: os números continuam os de todo o histórico. Um exercício que não existe mais entra com o nome
     * e a classificação gravados no treino.
     */
    private fun exercises(base: StatisticsUiState, data: StatisticsData, selection: ExerciseSelection, library: List<Exercise>): StatisticsUiState {
        val hierarchy = data.hierarchy
        val standings = ExerciseRecords.standings(data.performed)
        val plans = TrainingOrigins.options(data.performed, data.plans)
        // Uma escolha que não existe mais, como a de um treino excluído, deixa de restringir.
        val plan = plans.firstOrNull { it.key == selection.plan }
        val workout = plan?.workouts?.firstOrNull { it.key == selection.workout }
        val inPlan = TrainingOrigins.filter(data.performed, plan?.key, workout?.key).mapTo(HashSet()) { it.exerciseId to it.trackingType }
        val known = library.associateBy { it.id }
        val done = standings.distinctBy { it.exerciseId }.map { known[it.exerciseId] ?: Exercise(it.exerciseId, it.name, it.muscles, null, null, isCustom = true) }
        val found = filterExercises(done, selection.query, selection.group, hierarchy).mapTo(HashSet()) { it.id }
        val ordered = when (selection.order) {
            ExerciseOrder.RECENT -> standings
            ExerciseOrder.LONGEST_WITHOUT_RECORD -> standings.sortedByDescending { it.sessionsSinceRecord ?: (it.sessionCount - 1) }
            ExerciseOrder.NAME -> standings.sortedByLabel { it.name }
        }
        return base.copy(exercises = ordered.filter { it.exerciseId in found && (it.exerciseId to it.trackingType) in inPlan },
            planOptions = plans, planFilter = plan, workoutFilter = workout,
            exerciseGroups = done.flatMapTo(HashSet()) { listOfNotNull(it.browseGroup?.let(hierarchy::rootOf), it.mainGroup) })
    }

    fun retry() { refresh.update { it + 1 } }
    fun selectTab(tab: StatisticsTab) { saved[KEY_TAB] = tab.name }
    fun selectMusclePeriod(period: StatisticsPeriod) { saved[KEY_WINDOW] = period.key }
    /** Escolher uma versão mostra os dias em que ela valeu; o período ainda pode mudar depois. Nulo volta à meta de cada época. */
    fun selectVersion(span: PlanVersionSpan?) {
        val today = TrainingDays.dayOf(clock.instant(), zone)
        val state = uiState.value
        saved[KEY_VERSION] = span?.version?.id
        if (span != null) selectMusclePeriod(span.period(today))
        else if (state.musclePeriod == state.comparison.selected?.period(today)) selectMusclePeriod(StatisticsPeriod.DEFAULT)
    }
    fun selectClassification(classification: MuscleClassification) { viewModelScope.launch { source.setClassification(classification) } }
    fun selectMuscleOrder(order: MuscleOrder) { saved[KEY_MUSCLE_ORDER] = order.name }
    fun selectOrder(order: ExerciseOrder) { saved[KEY_ORDER] = order.name }
    fun selectPeriod(period: PlanPeriod) { saved[KEY_PERIOD] = period.name }
    fun selectGroup(group: MuscleGroupId?) { saved[KEY_GROUP] = group?.key }
    /** Trocar de plano desfaz a divisão, que é de outro. */
    fun selectPlan(key: String?) { saved[KEY_WORKOUT] = null; saved[KEY_PLAN] = key }
    fun selectWorkout(key: String?) { saved[KEY_WORKOUT] = key }
    fun clearExerciseFilters() { onQueryChange(""); selectGroup(null); selectPlan(null) }
    fun onQueryChange(query: String) { saved[KEY_QUERY] = query }

    private companion object {
        const val KEY_TAB = "statisticsTab"
        const val KEY_WINDOW = "statisticsWindow"
        const val KEY_VERSION = "statisticsPlanVersion"
        const val KEY_MUSCLE_ORDER = "statisticsMuscleOrder"
        const val KEY_GROUP = "statisticsGroup"
        const val KEY_PLAN = "statisticsPlanFilter"
        const val KEY_WORKOUT = "statisticsWorkoutFilter"
        const val KEY_ORDER = "statisticsOrder"
        const val KEY_PERIOD = "statisticsPeriod"
        const val KEY_QUERY = "statisticsQuery"
    }
}
