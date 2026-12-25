package com.loggym.ui.statistics

import com.loggym.MainDispatcherRule
import com.loggym.StubSessionRepository
import com.loggym.TestViewModelStore
import com.loggym.awaitFirst
import androidx.lifecycle.SavedStateHandle
import com.loggym.domain.logic.HistoryFilter
import com.loggym.domain.logic.HistoryPeriod
import com.loggym.domain.logic.PlanPeriod
import com.loggym.domain.logic.PlannedCount
import com.loggym.domain.logic.StatisticsFixtures.done
import com.loggym.domain.logic.StatisticsFixtures.muscles
import com.loggym.domain.logic.StatisticsFixtures.planned
import com.loggym.domain.logic.StatisticsFixtures.session
import com.loggym.domain.logic.StatisticsFixtures.set
import com.loggym.domain.logic.StatisticsFixtures.sets
import com.loggym.domain.logic.StatisticsWindow
import com.loggym.domain.model.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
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
    private val plan = MutableStateFlow<Plan?>(null)
    private val library = MutableStateFlow<List<Exercise>>(emptyList())

    private fun viewModel() = StatisticsViewModel(statisticsSource(repository, preferences, plan), exerciseLibrary(library), clock, ZoneOffset.UTC, saved)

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
        vm.selectTab(StatisticsTab.MUSCLES); vm.selectWindow(StatisticsWindow.DAYS_7)
        val muscles = vm.uiState.awaitFirst { it.muscles != null && it.window == StatisticsWindow.DAYS_7 }
        assertEquals(listOf(MuscleGroup.CHEST), muscles.muscles!!.map { it.group }); assertNull(muscles.activity); assertNull(muscles.week)
        vm.selectTab(StatisticsTab.PLAN); vm.selectPeriod(PlanPeriod.TWELVE_WEEKS)
        val adherence = vm.uiState.awaitFirst { it.adherence != null && it.period == PlanPeriod.TWELVE_WEEKS }.adherence!!
        assertNull(adherence.total); assertEquals(1, adherence.sessionsWithoutData)
        val restored = models.retain(viewModel()).uiState.awaitFirst { !it.isLoading }
        assertEquals(listOf(StatisticsTab.PLAN, PlanPeriod.TWELVE_WEEKS, StatisticsWindow.DAYS_7), listOf(restored.tab, restored.period, restored.window))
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

    @Test fun muscleDetailOpensTheSameWindowInTheHistory() = runTest {
        workout(1, "12-02", done(1, "12-02", 7, sets(4), muscles(MuscleGroup.CHEST to 100)))
        val vm = models.retain(StatisticsMuscleViewModel(statisticsSource(repository, preferences, plan), clock, ZoneOffset.UTC,
            SavedStateHandle(mapOf("groupKey" to "chest", "window" to "DAYS_7"))))
        val state = vm.uiState.awaitFirst { it.detail != null }
        assertEquals("4.00", state.detail!!.total.direct.toPlainString()); assertEquals(mapOf(7L to TrackingType.WEIGHT_REPS), state.types)
        assertEquals(HistoryFilter(HistoryPeriod.CUSTOM, java.time.LocalDate.parse("2026-11-30"), java.time.LocalDate.parse("2026-12-06"), MuscleGroup.CHEST,
            includePartials = true), vm.historyFilter())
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
