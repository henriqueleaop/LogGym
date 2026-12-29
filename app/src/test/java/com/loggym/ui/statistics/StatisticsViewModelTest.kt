package com.loggym.ui.statistics

import com.loggym.MainDispatcherRule
import com.loggym.StubSessionRepository
import com.loggym.TestViewModelStore
import com.loggym.awaitFirst
import androidx.lifecycle.SavedStateHandle
import com.loggym.domain.logic.CustomPeriod
import com.loggym.domain.logic.PlanPeriod
import com.loggym.domain.logic.PlannedCount
import com.loggym.domain.logic.StatisticsFixtures.done
import com.loggym.domain.logic.StatisticsFixtures.muscles
import com.loggym.domain.logic.StatisticsFixtures.planned
import com.loggym.domain.logic.StatisticsFixtures.session
import com.loggym.domain.logic.StatisticsFixtures.set
import com.loggym.domain.logic.StatisticsFixtures.sets
import com.loggym.domain.logic.StatisticsFixtures.version
import com.loggym.domain.logic.StatisticsWindow
import com.loggym.domain.model.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.IOException
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset

class StatisticsViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private val models = TestViewModelStore()
    private val repository = FakeRepository()
    private val preferences = com.loggym.FakeUserPreferences()
    private val now = Instant.parse("2026-12-06T12:00:00Z")
    private val clock = Clock.fixed(now, ZoneOffset.UTC)

    private val saved = SavedStateHandle()
    private val versions = MutableStateFlow<List<PlanVersion>>(emptyList())
    private val plans = MutableStateFlow<List<PlanSummary>>(emptyList())
    private val library = MutableStateFlow<List<Exercise>>(emptyList())

    private fun viewModel() = StatisticsViewModel(statisticsSource(repository, preferences, versions, plans), exerciseLibrary(library), clock, ZoneOffset.UTC, saved)

    @After fun close() { models.clearAndJoin() }

    @Test fun overviewIsAbsentWithoutSessionsAndFollowsHistoryChanges() = runTest {
        val vm = models.retain(viewModel())
        assertNull(vm.uiState.awaitFirst { !it.isLoading }.overview)
        val recent = SessionSummary(1, "Plano", "A", now.minusSeconds(3_600), now.minusSeconds(1_800))
        val old = SessionSummary(2, "Plano", "B", now.minus(Duration.ofDays(20)), null)
        repository.history.value = listOf(recent, old)
        val overview = vm.uiState.awaitFirst { it.overview != null }.overview!!
        assertEquals(2, overview.completedCount)
        assertEquals(1, overview.lastSevenDays)
        assertEquals(2, overview.lastThirtyDays)
        assertEquals(1_800L, overview.averageDurationSeconds)
        assertEquals(recent, overview.lastSession)
        repository.history.value = emptyList()
        assertNull(vm.uiState.awaitFirst { !it.isLoading && it.overview == null }.overview)
    }

    @Test fun retryRecoversFromLoadFailure() = runTest {
        repository.fail = true
        val vm = models.retain(viewModel())
        val failed = vm.uiState.awaitFirst { it.failed }
        assertNull(failed.overview)
        repository.fail = false
        val session = SessionSummary(1, "Plano", "A", now.minusSeconds(1_200), now)
        repository.history.value = listOf(session)
        vm.retry()
        val recovered = vm.uiState.awaitFirst { !it.isLoading && !it.failed && it.overview != null }
        val overview = requireNotNull(recovered.overview)
        assertEquals(1, overview.completedCount)
        assertEquals(1_200L, overview.averageDurationSeconds)
    }

    /** UX-FB-31. */
    @Test fun activityFollowsTheChosenWeekStart() = runTest {
        // Hoje é domingo, 06/12/2026; o treino foi no sábado.
        repository.history.value = listOf(SessionSummary(1, "Plano", "A", now.minus(Duration.ofDays(1)), now))
        val vm = models.retain(viewModel())
        assertEquals(1, vm.uiState.awaitFirst { it.activity != null }.activity!!.thisWeekDays)
        preferences.setWeekStart(com.loggym.domain.model.WeekStart.SUNDAY)
        val activity = vm.uiState.awaitFirst { it.activity?.thisWeekDays == 0 }.activity!!
        assertEquals(java.time.DayOfWeek.SUNDAY, activity.weeks.first().first().date.dayOfWeek)
    }

    private fun workout(id: Long, day: String, vararg exercises: PerformedExercise) {
        repository.history.value += session(id, day).copy(completedSetCount = exercises.sumOf { it.sets.size })
        repository.performed.value += exercises
    }

    /** Hoje é domingo, 06/12; a semana começou em 30/11. */
    @Test fun generalSummarizesTheWeekAndDurations() = runTest {
        workout(1, "11-29", done(1, "11-29", 7, sets(3)))
        workout(2, "12-02", done(2, "12-02", 7, listOf(set(60.0, 8)), planned = 5))
        repository.planned.value = listOf(SessionPlannedExercise(2, planned(5, 7, 3)))
        val state = models.retain(viewModel()).uiState.awaitFirst { it.week != null }
        assertEquals(WeekSummary(1, 1, PlannedCount(3, 1)), state.week)
        assertEquals(7_200L, state.durations!!.totalSeconds)
        assertNull(state.muscles); assertNull(state.exercises); assertNull(state.adherence)
    }

    @Test fun eachTabIsCalculatedOnlyWhenOpenAndSurvivesRecreation() = runTest {
        workout(1, "12-02", done(1, "12-02", 7, sets(4), muscles(MuscleGroup.CHEST to 100)))
        val vm = models.retain(viewModel())
        vm.selectTab(StatisticsTab.MUSCLES); vm.selectMusclePeriod(StatisticsWindow.DAYS_7); vm.selectMuscleOrder(MuscleOrder.INDIRECT)
        val muscles = vm.uiState.awaitFirst { it.muscles != null && it.musclePeriod == StatisticsWindow.DAYS_7 }
        assertEquals(listOf(MuscleGroup.CHEST), muscles.muscles!!.map { it.group }); assertNull(muscles.activity); assertNull(muscles.week)
        vm.selectTab(StatisticsTab.PLAN); vm.selectPeriod(PlanPeriod.TWELVE_WEEKS)
        val adherence = vm.uiState.awaitFirst { it.adherence != null && it.period == PlanPeriod.TWELVE_WEEKS }.adherence!!
        assertNull(adherence.total); assertEquals(1, adherence.sessionsWithoutData)
        val again = models.retain(viewModel()); val restored = again.uiState.awaitFirst { !it.isLoading }
        assertEquals(listOf(StatisticsTab.PLAN, PlanPeriod.TWELVE_WEEKS, StatisticsWindow.DAYS_7), listOf(restored.tab, restored.period, restored.musclePeriod))
        assertEquals(MuscleOrder.INDIRECT, again.muscleOrder.awaitFirst { it != MuscleOrder.TOTAL })
    }

    /** A pesquisa é a da biblioteca, com sinônimos; exercício excluído é achado pelo nome gravado. */
    @Test fun exercisesAreSearchedAndOrdered() = runTest {
        library.value = listOf(Exercise(1, "Supino reto", MuscleParticipations.NONE, null, null, false), Exercise(2, "Rosca direta", MuscleParticipations.NONE, null, null, false))
        workout(1, "12-01", done(1, "12-01", 1, listOf(set(50.0, 8)), name = "Supino reto"), done(1, "12-01", 2, listOf(set(10.0, 8)), name = "Rosca direta"))
        workout(2, "12-02", done(2, "12-02", 1, listOf(set(55.0, 8)), name = "Supino reto"), done(2, "12-02", 2, listOf(set(10.0, 8)), name = "Rosca direta"))
        workout(3, "12-03", done(3, "12-03", 9, listOf(set(5.0, 8)), name = "Exercício apagado"))
        val vm = models.retain(viewModel()); vm.selectTab(StatisticsTab.EXERCISES)
        assertEquals(listOf(9L, 2L, 1L), vm.uiState.awaitFirst { it.exercises != null }.exercises!!.map { it.exerciseId })
        vm.selectOrder(ExerciseOrder.LONGEST_WITHOUT_RECORD)
        assertEquals(2L, vm.uiState.awaitFirst { it.order == ExerciseOrder.LONGEST_WITHOUT_RECORD }.exercises!!.first().exerciseId)
        vm.onQueryChange("apagado"); assertEquals("apagado", vm.query.value)
        assertEquals(listOf(9L), vm.uiState.awaitFirst { it.query == "apagado" }.exercises!!.map { it.exerciseId })
        vm.onQueryChange("inexistente")
        assertTrue(vm.uiState.awaitFirst { it.query == "inexistente" }.exercises!!.isEmpty())
    }

    /** Grupo e subgrupo como na biblioteca, junto com busca e ordem. Quem saiu do cadastro usa a classificação do treino. */
    @Test fun exercisesAreFilteredByGroupAndSubgroup() = runTest {
        fun exercise(id: Long, name: String, vararg groups: Pair<MuscleGroupId, Int>) = Exercise(id, name, muscles(*groups), null, null, true)
        library.value = listOf(exercise(1, "Remada", MuscleGroup.UPPER_BACK to 100, MuscleGroup.BICEPS to 50), exercise(2, "Puxada", MuscleGroup.LATS to 100),
            exercise(3, "Rosca", MuscleGroup.BICEPS to 100), exercise(4, "Nunca feito", MuscleGroup.CHEST to 100))
        workout(1, "12-01", done(1, "12-01", 1, listOf(set(50.0, 8)), name = "Remada"), done(1, "12-01", 2, listOf(set(40.0, 8)), name = "Puxada"), done(1, "12-01", 3, listOf(set(10.0, 8)), name = "Rosca"))
        workout(2, "12-02", done(2, "12-02", 1, listOf(set(55.0, 8)), name = "Remada"), done(2, "12-02", 2, listOf(set(40.0, 8)), name = "Puxada"))
        workout(3, "12-03", done(3, "12-03", 9, listOf(set(5.0, 8)), muscles(MuscleGroup.LATS to 100), name = "Puxada apagada"))
        val vm = models.retain(viewModel()); vm.selectTab(StatisticsTab.EXERCISES)
        suspend fun ids(group: MuscleGroupId?, order: ExerciseOrder = ExerciseOrder.RECENT, query: String = "") =
            vm.uiState.awaitFirst { it.exercises != null && it.group == group && it.order == order && it.query == query }.exercises!!.map { it.exerciseId }
        assertEquals(setOf(MuscleGroup.BACK, MuscleGroup.UPPER_BACK, MuscleGroup.LATS, MuscleGroup.BICEPS), vm.uiState.awaitFirst { it.exercises != null }.exerciseGroups)
        vm.selectGroup(MuscleGroup.BACK); assertEquals(listOf(9L, 2L, 1L), ids(MuscleGroup.BACK))
        // Só o principal conta: a remada não aparece em bíceps.
        vm.selectGroup(MuscleGroup.BICEPS); assertEquals(listOf(3L), ids(MuscleGroup.BICEPS))
        vm.selectGroup(MuscleGroup.LATS); assertEquals(listOf(9L, 2L), ids(MuscleGroup.LATS))
        // A ordem escolhida continua valendo com busca e grupo.
        vm.selectOrder(ExerciseOrder.LONGEST_WITHOUT_RECORD); vm.onQueryChange("puxada")
        assertEquals(listOf(2L, 9L), ids(MuscleGroup.LATS, ExerciseOrder.LONGEST_WITHOUT_RECORD, "puxada"))
        vm.onQueryChange("rosca"); assertTrue(ids(MuscleGroup.LATS, ExerciseOrder.LONGEST_WITHOUT_RECORD, "rosca").isEmpty())
        assertEquals(MuscleGroup.LATS, models.retain(viewModel()).uiState.awaitFirst { it.exercises != null }.group)
        vm.clearExerciseFilters(); assertEquals(4, ids(null, ExerciseOrder.LONGEST_WITHOUT_RECORD).size)
    }

    /** Plano e divisão são os do treino, combinam com grupo, busca e ordem e não mudam os números. */
    @Test fun exercisesAreFilteredByPlanAndWorkoutInEveryOrder() = runTest {
        plans.value = listOf(PlanSummary(1, "Antigo", false), PlanSummary(2, "Atual", true))
        fun origin(plan: Long, workout: Long, name: String) = WorkoutOrigin(plan, if (plan == 1L) "Antigo" else "Atual", workout, name)
        val chest = muscles(MuscleGroup.CHEST to 100); val biceps = muscles(MuscleGroup.BICEPS to 100)
        workout(1, "12-01", done(1, "12-01", 1, listOf(set(60.0, 8)), chest, name = "Supino", origin = origin(1, 10, "Push")),
            done(1, "12-01", 2, listOf(set(10.0, 8)), chest, name = "Ápice", origin = origin(1, 10, "Push")))
        workout(2, "12-02", done(2, "12-02", 3, listOf(set(10.0, 8)), biceps, name = "Bíceps", origin = origin(1, 11, "Pull")))
        workout(3, "12-03", done(3, "12-03", 1, listOf(set(50.0, 8)), chest, name = "Supino", origin = origin(2, 20, "Push")),
            done(3, "12-03", 4, listOf(set(5.0, 8)), biceps, partial = true, name = "Corda", origin = origin(2, 20, "Push")))
        val vm = models.retain(viewModel()); vm.selectTab(StatisticsTab.EXERCISES)
        suspend fun rows(plan: String?, workout: String? = null, more: (StatisticsUiState) -> Boolean = { true }) = vm.uiState.awaitFirst {
            it.exercises != null && it.planFilter?.key == plan && it.workoutFilter?.key == workout && more(it) }.exercises!!
        assertEquals("todos, de qualquer plano, inclusive o feito só em parcial", setOf(1L, 2L, 3L, 4L), rows(null).map { it.exerciseId }.toSet())
        assertEquals(listOf("Atual", "Antigo"), vm.uiState.awaitFirst { it.exercises != null }.planOptions.map { it.name })
        vm.selectPlan("id:1"); assertEquals(setOf(1L, 2L, 3L), rows("id:1").map { it.exerciseId }.toSet())
        vm.selectWorkout("id:10"); vm.selectOrder(ExerciseOrder.NAME)
        val named = rows("id:1", "id:10") { it.order == ExerciseOrder.NAME }
        assertEquals("acento não desloca o nome", listOf("Ápice", "Supino"), named.map { it.name })
        // Trocar de plano tira a divisão do anterior, e a marca continua a de todo o histórico.
        vm.selectPlan("id:2"); assertEquals(listOf(4L, 1L), rows("id:2").map { it.exerciseId })
        assertEquals(60.0, rows("id:2").single { it.exerciseId == 1L }.bestMark!!.weightKg, 0.0)
        vm.selectGroup(MuscleGroup.BICEPS); assertEquals(listOf(4L), rows("id:2") { it.group == MuscleGroup.BICEPS }.map { it.exerciseId })
        assertEquals("id:2", models.retain(viewModel()).uiState.awaitFirst { it.exercises != null }.planFilter?.key)
        vm.selectWorkout("id:10"); assertEquals("divisão de outro plano não filtra", 1, rows("id:2") { it.group == MuscleGroup.BICEPS }.size)
        vm.clearExerciseFilters(); assertEquals(4, rows(null) { it.group == null }.size)
        // Um plano sem nenhum treino restante deixa de filtrar.
        vm.selectPlan("id:1"); rows("id:1"); repository.performed.value = repository.performed.value.filter { it.origin.planId == 2L }
        assertEquals(setOf(1L, 4L), rows(null).map { it.exerciseId }.toSet())
    }

    @Test fun customPeriodFiltersTheMusclesAndSurvivesRecreation() = runTest {
        workout(1, "11-10", done(1, "11-10", 1, sets(4), muscles(MuscleGroup.CHEST to 100)))
        workout(2, "12-02", done(2, "12-02", 2, sets(3), muscles(MuscleGroup.BICEPS to 100)))
        val period = CustomPeriod(java.time.LocalDate.parse("2026-11-09"), java.time.LocalDate.parse("2026-11-15"))
        val vm = models.retain(viewModel()); vm.selectTab(StatisticsTab.MUSCLES); vm.selectMusclePeriod(period)
        assertEquals(listOf(MuscleGroup.CHEST), vm.uiState.awaitFirst { it.muscles != null && it.musclePeriod == period }.muscles!!.map { it.group })
        assertEquals(period, models.retain(viewModel()).uiState.awaitFirst { it.muscles != null }.musclePeriod)
    }

    /** UX-FB-40: escolher a versão mostra os dias dela; trocar o período mantém a escolha e limpar volta ao padrão. */
    @Test fun chosenPlanVersionMovesThePeriodAndIsRestored() = runTest {
        val back = muscles(MuscleGroup.BACK to 100)
        workout(1, "11-10", done(1, "11-10", 1, sets(4), back)); workout(2, "12-02", done(2, "12-02", 1, sets(3), back))
        versions.value = listOf(version(1, "11-09", "12-01", back to 10), version(2, "12-01", null, back to 15))
        fun d(text: String) = java.time.LocalDate.parse("2026-$text")
        val vm = models.retain(viewModel()); vm.selectTab(StatisticsTab.MUSCLES)
        val start = vm.uiState.awaitFirst { it.muscles != null }
        assertNull(start.comparison.selected); assertEquals(listOf(2L, 1L), start.comparison.spans.map { it.version.id })
        vm.selectVersion(start.comparison.spans[1])
        val old = vm.uiState.awaitFirst { it.comparison.selected?.version?.id == 1L && it.musclePeriod is CustomPeriod }
        assertEquals(CustomPeriod(d("11-09"), d("11-30")), old.musclePeriod); assertEquals(0, java.math.BigDecimal.TEN.compareTo(old.muscles!!.single().planned))
        vm.selectMusclePeriod(StatisticsWindow.DAYS_7)
        val kept = vm.uiState.awaitFirst { it.musclePeriod == StatisticsWindow.DAYS_7 }
        assertEquals(1L, kept.comparison.selected?.version?.id); assertEquals(0, java.math.BigDecimal.TEN.compareTo(kept.muscles!!.single().planned))
        assertEquals(1L, models.retain(viewModel()).uiState.awaitFirst { it.muscles != null }.comparison.selected?.version?.id)
        vm.selectVersion(null)
        val cleared = vm.uiState.awaitFirst { it.comparison.selected == null }
        assertEquals("o período escolhido à parte fica", StatisticsWindow.DAYS_7, cleared.musclePeriod)
        // A vigente vai até hoje, e limpar sem ter mexido no período desfaz também o período.
        vm.selectVersion(cleared.comparison.spans[0])
        assertEquals(CustomPeriod(d("12-01"), d("12-06")), vm.uiState.awaitFirst { it.comparison.selected?.version?.id == 2L && it.musclePeriod is CustomPeriod }.musclePeriod)
        vm.selectVersion(null); vm.uiState.awaitFirst { it.comparison.selected == null && it.musclePeriod == StatisticsWindow.DAYS_30 }
    }

    @Test fun muscleDetailInheritsTheVersionAndIgnoresAMissingOne() = runTest {
        val back = muscles(MuscleGroup.BACK to 100)
        workout(1, "12-02", done(1, "12-02", 7, sets(4), back))
        versions.value = listOf(version(1, "11-09", "12-01", back to 10), version(2, "12-01", null, back to 15))
        suspend fun planned(version: Long?) = models.retain(StatisticsMuscleViewModel(statisticsSource(repository, preferences, versions, plans), clock, ZoneOffset.UTC,
            SavedStateHandle(mapOf("groupKey" to "back", "period" to "DAYS_7", "version" to version)))).uiState.awaitFirst { it.detail != null }
            .let { it.comparison.selected?.version?.id to it.detail!!.overview.planned!!.stripTrailingZeros().toPlainString() }
        assertEquals(1L to "10", planned(1)); assertEquals(null to "15", planned(99)); assertEquals(null to "15", planned(null))
    }

    /** Voltar de um detalhe depois de mais de cinco segundos refaz a conta sem trocar a lista por "carregando". */
    @Test fun returningToTheScreenKeepsTheListWhileItIsRebuilt() = runTest {
        workout(1, "12-02", done(1, "12-02", 7, sets(4)))
        val vm = models.retain(viewModel()); vm.uiState.awaitFirst { !it.isLoading }
        kotlinx.coroutines.delay(6_000)
        val seen = mutableListOf<Boolean>()
        repository.history.value += session(2, "12-03")
        vm.uiState.onEach { seen += it.isLoading }.awaitFirst { it.overview?.completedCount == 2 }
        assertFalse("$seen", seen.any { it })
    }

    @Test fun musclesAreSortedInEveryOrder() {
        fun row(group: MuscleGroupId, direct: Int, indirect: Int) = com.loggym.domain.logic.MuscleOverview(group,
            com.loggym.domain.logic.MuscleSets(direct.toBigDecimal(), indirect.toBigDecimal()), null, null)
        val rows = listOf(row(MuscleGroup.TRICEPS, 1, 9), row(MuscleGroup.CHEST, 6, 0), row(MuscleGroup.ABS, 3, 0))
        val names = mapOf(MuscleGroup.TRICEPS to "Tríceps", MuscleGroup.CHEST to "Peito", MuscleGroup.ABS to "Ábdômen")
        fun sorted(order: MuscleOrder) = sortMuscles(rows, order) { names.getValue(it as MuscleGroup) }.map { it.group }
        assertEquals(rows.map { it.group }, sorted(MuscleOrder.TOTAL))
        assertEquals(listOf(MuscleGroup.CHEST, MuscleGroup.ABS, MuscleGroup.TRICEPS), sorted(MuscleOrder.DIRECT))
        assertEquals(listOf(MuscleGroup.TRICEPS, MuscleGroup.CHEST, MuscleGroup.ABS), sorted(MuscleOrder.INDIRECT))
        assertEquals(listOf(MuscleGroup.ABS, MuscleGroup.CHEST, MuscleGroup.TRICEPS), sorted(MuscleOrder.NAME))
        // Mesmo volume: vale o nome mostrado, e não a posição do grupo no app, em que o peito é o primeiro.
        val tied = listOf(row(MuscleGroup.CHEST, 4, 0), row(MuscleGroup.TRICEPS, 4, 0), row(MuscleGroup.ABS, 4, 0))
        MuscleOrder.entries.forEach { order -> assertEquals(order.name, listOf(MuscleGroup.ABS, MuscleGroup.CHEST, MuscleGroup.TRICEPS),
            sortMuscles(tied, order) { names.getValue(it as MuscleGroup) }.map { it.group }) }
    }

    @Test fun muscleDetailOpensTheSamePeriodInTheHistory() = runTest {
        workout(1, "12-02", done(1, "12-02", 7, sets(4), muscles(MuscleGroup.CHEST to 100)))
        val vm = models.retain(StatisticsMuscleViewModel(statisticsSource(repository, preferences, versions, plans), clock, ZoneOffset.UTC,
            SavedStateHandle(mapOf("groupKey" to "chest", "period" to "DAYS_7"))))
        val state = vm.uiState.awaitFirst { it.detail != null }
        assertEquals("4.00", state.detail!!.total.direct.toPlainString()); assertEquals(mapOf(7L to TrackingType.WEIGHT_REPS), state.types)
        assertEquals(java.time.LocalDate.parse("2026-11-30")..java.time.LocalDate.parse("2026-12-06"), vm.historyRange())
        val period = CustomPeriod(java.time.LocalDate.parse("2026-11-01"), java.time.LocalDate.parse("2026-11-30"))
        vm.selectPeriod(period)
        assertEquals("0", vm.uiState.awaitFirst { it.period == period }.detail!!.total.total.toPlainString())
        assertEquals(period.from..period.to, vm.historyRange())
    }

    private class FakeRepository : StubSessionRepository() {
        var fail = false
        val performed = MutableStateFlow<List<PerformedExercise>>(emptyList())
        val planned = MutableStateFlow<List<SessionPlannedExercise>>(emptyList())
        override fun observePerformedExercises() = performed
        override fun observePlannedExercises() = planned
        val history = MutableStateFlow<List<SessionSummary>>(emptyList())
        override fun observeHistory() = flow { if (fail) throw IOException(); emitAll(history) }
    }
}
