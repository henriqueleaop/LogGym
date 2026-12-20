package com.loggym.ui.session

import com.loggym.FakeDraftTimerStore
import com.loggym.FakeUserPreferences
import com.loggym.R
import com.loggym.StubSessionRepository
import com.loggym.TestViewModelStore
import com.loggym.data.rest.AppVisibilityState
import com.loggym.data.rest.RestNotificationBridge
import com.loggym.data.rest.RestTimerCoordinator
import com.loggym.domain.logic.RestTimer
import com.loggym.domain.logic.SetValues
import com.loggym.domain.model.ExerciseTarget
import com.loggym.domain.model.FinishSessionResult
import com.loggym.domain.model.MuscleGroup
import com.loggym.domain.model.Session
import com.loggym.domain.model.SessionExercise
import com.loggym.domain.model.SessionSet
import com.loggym.domain.model.SessionStatus
import com.loggym.domain.model.TrackingType
import com.loggym.domain.rest.ActiveRestTimer
import com.loggym.domain.rest.RestSoundPlayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class SessionFeedbackTest {

    private val dispatcher = StandardTestDispatcher()
    private val store = TestViewModelStore()

    private class MutableClock(var current: Instant = Instant.parse("2026-01-01T10:00:00Z")) : Clock() {
        override fun getZone(): ZoneId = ZoneOffset.UTC
        override fun withZone(zone: ZoneId): Clock = this
        override fun instant(): Instant = current
        fun advanceSeconds(seconds: Long) { current = current.plusSeconds(seconds) }
        fun advanceMillis(millis: Long) { current = current.plusMillis(millis) }
    }

    private class FakeSessionRepo(private val clock: MutableClock) : StubSessionRepository() {
        val draft = MutableStateFlow<Session?>(
            Session(
                id = 1L,
                planName = "AB",
                workoutName = "Treino A",
                status = SessionStatus.DRAFT,
                startedAt = clock.instant(),
                finishedAt = null,
                restTimer = null,
                exercises = listOf(
                    SessionExercise(
                        id = 10L,
                        exerciseId = 100L,
                        name = "Supino reto",
                        muscleGroups = setOf(MuscleGroup.CHEST),
                        position = 0,
                        target = ExerciseTarget.Repetitions(1, 8, 12, Duration.ofSeconds(30)),
                        trackingType = TrackingType.WEIGHT_REPS,
                        sets = listOf(
                            SessionSet(
                                id = 1000L,
                                position = 0,
                                weightKg = 40.0,
                                reps = 10,
                                isCompleted = false,
                            ),
                        ),
                    ),
                ),
            ),
        )

        var controller: RestTimerCoordinator? = null

        override fun observeDraft(): Flow<Session?> = draft

        override suspend fun saveSetAndSetCompleted(setId: Long, values: SetValues, completed: Boolean) {
            val current = draft.value ?: return
            val timer = if (completed) RestTimer.start(clock.instant(), Duration.ofSeconds(30)) else current.restTimer
            draft.value = current.copy(
                restTimer = timer,
                exercises = current.exercises.map { ex ->
                    ex.copy(sets = ex.sets.map { s ->
                        if (s.id == setId) s.copy(
                            weightKg = values.weightKg,
                            reps = values.reps,
                            durationSeconds = values.durationSeconds,
                            isCompleted = completed,
                        ) else s
                    })
                },
            )
            if (completed && timer != null) {
                controller?.onRestStarted(current.id, current.workoutName, "Supino reto", timer)
            }
        }

        override suspend fun skipRest(sessionId: Long) {
            draft.value = draft.value?.copy(restTimer = null)
            controller?.onRestCleared(sessionId)
        }

        override suspend fun finishSession(sessionId: Long, partial: Boolean, durationSeconds: Long?): FinishSessionResult {
            draft.value = null
            controller?.onRestCleared(sessionId)
            return FinishSessionResult.Finished
        }

        override suspend fun discardSession(sessionId: Long): Boolean {
            draft.value = null
            controller?.onRestCleared(sessionId)
            return true
        }
    }

    private class RecordingBridge : RestNotificationBridge {
        override fun startOrUpdateOngoing(rest: ActiveRestTimer) = Unit
        override fun stopOngoing() = Unit
        override fun showCompletedNotification(rest: ActiveRestTimer) = Unit
        override fun cancelCompletedNotification() = Unit
        override fun hasNotificationPermission(): Boolean = true
        override fun canPromptNotificationPermission(): Boolean = false
    }

    private class RecordingSound : RestSoundPlayer {
        var count = 0
        override fun playRestComplete() { count++ }
    }

    @Before fun setUp() { Dispatchers.setMain(dispatcher) }
    @After fun tearDown() { store.clear(); Dispatchers.resetMain() }

    @Test
    fun skipRestEmitsFeedbackOnlyWhenActiveRestAndNeverPlaysSound() = runTest(dispatcher) {
        val clock = MutableClock()
        val repo = FakeSessionRepo(clock)
        val sound = RecordingSound()
        val prefs = FakeUserPreferences()
        val coordinator = RestTimerCoordinator(
            clock = clock,
            preferences = prefs,
            soundPlayer = sound,
            bridge = RecordingBridge(),
            visibility = object : AppVisibilityState {
                override fun isAppInForeground(): Boolean = true
                override fun isScreenInteractive(): Boolean = true
            },
            scope = backgroundScope,
        )
        repo.controller = coordinator
        val vm = store.retain(
            SessionViewModel(
                repository = repo,
                clock = clock,
                preferences = prefs,
                draftTimerStore = FakeDraftTimerStore(),
                restTimerController = coordinator,
            ),
        )
        vm.setActive(true)
        runCurrent()

        // Sem descanso ativo, skipRest não deve emitir feedback falso.
        vm.skipRest()
        runCurrent()
        assertNull(vm.uiState.value.message)

        // Inicia descanso ao concluir série e pula manualmente.
        vm.toggle(1000L)
        runCurrent()
        assertEquals(30L, vm.uiState.value.remainingSeconds)

        vm.skipRest()
        runCurrent()
        assertEquals(R.string.rest_skipped_feedback, vm.uiState.value.message)
        assertNull(vm.uiState.value.remainingSeconds)
        assertEquals(0, sound.count)

        vm.messageShown()
        assertNull(vm.uiState.value.message)
        vm.setActive(false)
        runCurrent()
    }

    @Test
    fun naturalRestCompletionShowsFooterStateAndPlaysSoundOnceWithoutRedundantSnackbar() = runTest(dispatcher) {
        val clock = MutableClock()
        val repo = FakeSessionRepo(clock)
        val sound = RecordingSound()
        val prefs = FakeUserPreferences()
        val coordinator = RestTimerCoordinator(
            clock = clock,
            preferences = prefs,
            soundPlayer = sound,
            bridge = RecordingBridge(),
            visibility = object : AppVisibilityState {
                override fun isAppInForeground(): Boolean = true
                override fun isScreenInteractive(): Boolean = true
            },
            scope = backgroundScope,
        )
        repo.controller = coordinator
        val vm = store.retain(
            SessionViewModel(
                repository = repo,
                clock = clock,
                preferences = prefs,
                draftTimerStore = FakeDraftTimerStore(),
                restTimerController = coordinator,
            ),
        )
        vm.setActive(true)
        runCurrent()

        vm.toggle(1000L)
        runCurrent()
        val endsAt = repo.draft.value!!.restTimer!!.endsAt.toEpochMilli()

        clock.advanceSeconds(30)
        coordinator.onTimerDueSuspend(1L, endsAt)
        testScheduler.advanceTimeBy(1_000)
        runCurrent()

        // O rodapé (RestCard) exibe "Descanso concluído" (remainingSeconds == 0L), sem Toast/Snackbar redundante.
        assertEquals(0L, vm.uiState.value.remainingSeconds)
        assertNull(vm.uiState.value.message)
        assertEquals(1, sound.count)

        // Novo disparo duplicado não repete som nem gera Snackbar.
        coordinator.onTimerDueSuspend(1L, endsAt)
        runCurrent()
        assertNull(vm.uiState.value.message)
        assertEquals(1, sound.count)

        // Após os 5 segundos do aviso no rodapé, o banner desaparece automaticamente.
        clock.advanceSeconds(5)
        testScheduler.advanceTimeBy(1_000)
        runCurrent()
        assertNull(vm.uiState.value.remainingSeconds)
        assertNull(vm.uiState.value.message)

        vm.setActive(false)
        runCurrent()
    }

    @Test
    fun finishDiscardAndBackExposeDistinctExitOutcomes() = runTest(dispatcher) {
        val clock = MutableClock()
        val repo = FakeSessionRepo(clock)
        val vmFinish = store.retain(SessionViewModel(repo, clock, draftTimerStore = FakeDraftTimerStore()))
        runCurrent()
        vmFinish.toggle(1000L)
        runCurrent()
        vmFinish.requestFinish()
        runCurrent()
        assertEquals(SessionExitOutcome.FINISHED, vmFinish.uiState.value.exitOutcome)
        assertEquals(true, vmFinish.uiState.value.exitReady)

        store.clear()
        val repoDiscard = FakeSessionRepo(clock)
        val vmDiscard = store.retain(SessionViewModel(repoDiscard, clock, draftTimerStore = FakeDraftTimerStore()))
        runCurrent()
        vmDiscard.requestDiscard()
        vmDiscard.confirmDiscard()
        runCurrent()
        assertEquals(SessionExitOutcome.DISCARDED, vmDiscard.uiState.value.exitOutcome)
        assertEquals(true, vmDiscard.uiState.value.exitReady)

        store.clear()
        val repoBack = FakeSessionRepo(clock)
        val vmBack = store.retain(SessionViewModel(repoBack, clock, draftTimerStore = FakeDraftTimerStore()))
        runCurrent()
        vmBack.back()
        runCurrent()
        assertEquals(SessionExitOutcome.BACK, vmBack.uiState.value.exitOutcome)
        assertEquals(true, vmBack.uiState.value.exitReady)
    }

    @Test
    fun outOfPhaseRestStartSynchronizesFooterToExactSecondBoundaries() = runTest(dispatcher) {
        val clock = MutableClock()
        val repo = FakeSessionRepo(clock)
        val sound = RecordingSound()
        val prefs = FakeUserPreferences()
        val coordinator = RestTimerCoordinator(
            clock = clock,
            preferences = prefs,
            soundPlayer = sound,
            bridge = RecordingBridge(),
            visibility = object : AppVisibilityState {
                override fun isAppInForeground(): Boolean = true
                override fun isScreenInteractive(): Boolean = true
            },
            scope = backgroundScope,
        )
        repo.controller = coordinator
        val vm = store.retain(
            SessionViewModel(
                repository = repo,
                clock = clock,
                preferences = prefs,
                draftTimerStore = FakeDraftTimerStore(),
                restTimerController = coordinator,
            ),
        )
        vm.setActive(true)
        runCurrent()

        // Simula usuário concluindo série 350ms após abrir a tela (fora de fase com o ticker inicial).
        clock.advanceMillis(350)
        testScheduler.advanceTimeBy(350)
        runCurrent()

        vm.toggle(1000L)
        runCurrent()
        // S18: a única série conclui o treino e congela o tempo; "Continuar treinando" o retoma.
        vm.dismissCelebration()
        runCurrent()
        assertEquals(30L, vm.uiState.value.remainingSeconds)

        // Em t=1.000s (650ms após início do descanso), tempo decorrido vira 1s e descanso ainda está em 30s.
        clock.advanceMillis(650)
        testScheduler.advanceTimeBy(650)
        runCurrent()
        assertEquals(1L, vm.uiState.value.elapsedSeconds)
        assertEquals(30L, vm.uiState.value.remainingSeconds)

        // Em t=1.350s (exatamente 1.000ms após início do descanso), o rodapé vira para 29s na fronteira exata.
        clock.advanceMillis(350)
        testScheduler.advanceTimeBy(350)
        runCurrent()
        assertEquals(29L, vm.uiState.value.remainingSeconds)

        // Avança em passos sincronizados até 10s decorridos do descanso (20s restantes).
        repeat(9) {
            clock.advanceMillis(650)
            testScheduler.advanceTimeBy(650)
            runCurrent()
            clock.advanceMillis(350)
            testScheduler.advanceTimeBy(350)
            runCurrent()
        }
        assertEquals(20L, vm.uiState.value.remainingSeconds)

        // Avança até o segundo final (29s decorridos -> 1s restante).
        repeat(19) {
            clock.advanceMillis(650)
            testScheduler.advanceTimeBy(650)
            runCurrent()
            clock.advanceMillis(350)
            testScheduler.advanceTimeBy(350)
            runCurrent()
        }
        assertEquals(1L, vm.uiState.value.remainingSeconds)
        assertEquals(0, sound.count)

        // Em exatamente 30.000ms do descanso, o rodapé exibe concluído (0L) e dispara som uma única vez.
        clock.advanceMillis(650)
        testScheduler.advanceTimeBy(650)
        runCurrent()
        assertEquals(1L, vm.uiState.value.remainingSeconds)
        clock.advanceMillis(350)
        testScheduler.advanceTimeBy(350)
        runCurrent()
        assertEquals(0L, vm.uiState.value.remainingSeconds)
        assertEquals(1, sound.count)

        vm.setActive(false)
        runCurrent()
    }

    @Test
    fun backgroundAndReopenSessionRestoresExactSynchronizedCountdown() = runTest(dispatcher) {
        val clock = MutableClock()
        val repo = FakeSessionRepo(clock)
        val sound = RecordingSound()
        val prefs = FakeUserPreferences()
        val coordinator = RestTimerCoordinator(
            clock = clock,
            preferences = prefs,
            soundPlayer = sound,
            bridge = RecordingBridge(),
            visibility = object : AppVisibilityState {
                override fun isAppInForeground(): Boolean = true
                override fun isScreenInteractive(): Boolean = true
            },
            scope = backgroundScope,
        )
        repo.controller = coordinator
        val vm = store.retain(
            SessionViewModel(
                repository = repo,
                clock = clock,
                preferences = prefs,
                draftTimerStore = FakeDraftTimerStore(),
                restTimerController = coordinator,
            ),
        )
        vm.setActive(true)
        runCurrent()

        vm.toggle(1000L)
        runCurrent()
        assertEquals(30L, vm.uiState.value.remainingSeconds)

        // App vai para segundo plano e 12,4s passam fora da tela.
        vm.setActive(false)
        runCurrent()
        clock.advanceMillis(12_400)

        // Ao reabrir, recalcula imediatamente (17,6s -> exibe 18s) e alinha o próximo tick para 600ms.
        vm.setActive(true)
        runCurrent()
        assertEquals(18L, vm.uiState.value.remainingSeconds)

        clock.advanceMillis(600)
        testScheduler.advanceTimeBy(600)
        runCurrent()
        assertEquals(17L, vm.uiState.value.remainingSeconds)

        vm.setActive(false)
        runCurrent()
    }
}
