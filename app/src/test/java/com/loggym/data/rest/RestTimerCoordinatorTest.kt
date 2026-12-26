package com.loggym.data.rest

import com.loggym.FakeUserPreferences
import com.loggym.domain.logic.RestTimer
import com.loggym.domain.rest.ActiveRestTimer
import com.loggym.domain.rest.RestSoundPlayer
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class RestTimerCoordinatorTest {

    private class MutableClock(var current: Instant = Instant.parse("2026-01-01T10:00:00Z")) : Clock() {
        override fun getZone(): ZoneId = ZoneOffset.UTC
        override fun withZone(zone: ZoneId): Clock = this
        override fun instant(): Instant = current
        fun advanceSeconds(seconds: Long) { current = current.plusSeconds(seconds) }
        fun advanceMillis(millis: Long) { current = current.plusMillis(millis) }
    }

    private class FakeBridge(
        private val events: MutableList<String>? = null,
    ) : RestNotificationBridge {
        val started = mutableListOf<ActiveRestTimer>()
        val completed = mutableListOf<ActiveRestTimer>()
        var stopCount = 0
        var cancelCompletedCount = 0
        var permissionGranted = true

        override fun startOrUpdateOngoing(rest: ActiveRestTimer) {
            started.add(rest)
            events?.add("startOngoing")
        }

        override fun stopOngoing() {
            stopCount++
            events?.add("stopOngoing")
        }

        override fun showCompletedNotification(rest: ActiveRestTimer) {
            completed.add(rest)
            events?.add("showCompleted")
        }

        override fun cancelCompletedNotification() {
            cancelCompletedCount++
            events?.add("cancelCompleted")
        }

        override fun hasNotificationPermission(): Boolean = permissionGranted
        override fun canPromptNotificationPermission(): Boolean = !permissionGranted
    }

    private class FakeSoundPlayer(
        private val events: MutableList<String>? = null,
    ) : RestSoundPlayer {
        var playCount = 0
        override fun playRestComplete() {
            playCount++
            events?.add("playSound")
        }
    }

    private class FakeVisibility(
        var foreground: Boolean = true,
        var interactive: Boolean = true,
    ) : AppVisibilityState {
        override fun isAppInForeground(): Boolean = foreground
        override fun isScreenInteractive(): Boolean = interactive
    }

    private fun createHarness(
        testScope: TestScope,
        clock: MutableClock = MutableClock(),
        preferences: FakeUserPreferences = FakeUserPreferences(),
        bridge: FakeBridge = FakeBridge(),
        sound: FakeSoundPlayer = FakeSoundPlayer(),
        visibility: FakeVisibility = FakeVisibility(),
    ): RestTimerCoordinator = RestTimerCoordinator(
        clock = clock,
        preferences = preferences,
        soundPlayer = sound,
        bridge = bridge,
        visibility = visibility,
        scope = testScope.backgroundScope,
    )

    @Test
    fun foregroundSessionCompletionPlaysSoundOnceAndStopsOngoingWithoutSystemNotification() = runTest {
        val clock = MutableClock()
        val bridge = FakeBridge()
        val sound = FakeSoundPlayer()
        val visibility = FakeVisibility(foreground = true, interactive = true)
        val coordinator = createHarness(this, clock = clock, bridge = bridge, sound = sound, visibility = visibility)
        coordinator.onSessionScreenVisibilityChanged(true)
        advanceUntilIdle()

        val timer = RestTimer.start(clock.instant(), Duration.ofSeconds(60))!!
        coordinator.onRestStarted(1L, "Treino A", "Supino reto", timer)
        assertEquals(1, bridge.started.size)
        assertEquals("Supino reto", bridge.started.single().exerciseName)

        clock.advanceSeconds(60)
        // Dispara múltiplos gatilhos (serviço + alarme + ticker) para o mesmo descanso.
        coordinator.onTimerDueSuspend(1L, timer.endsAt.toEpochMilli())
        coordinator.onTimerDueSuspend(1L, timer.endsAt.toEpochMilli())
        coordinator.onRestObserved(1L, "Treino A", timer)
        advanceUntilIdle()

        assertEquals(1, sound.playCount)
        assertTrue(bridge.completed.isEmpty())
        assertEquals(1, bridge.stopCount)
        assertNull(coordinator.activeRest.value)
    }

    @Test
    fun backgroundCompletionPlaysSoundBeforeStoppingFgsThenPostsCompletedNotification() = runTest {
        val clock = MutableClock()
        val events = mutableListOf<String>()
        val bridge = FakeBridge(events)
        val sound = FakeSoundPlayer(events)
        val visibility = FakeVisibility(foreground = false, interactive = true)
        val coordinator = createHarness(this, clock = clock, bridge = bridge, sound = sound, visibility = visibility)
        coordinator.onSessionScreenVisibilityChanged(false)
        advanceUntilIdle()

        val timer = RestTimer.start(clock.instant(), Duration.ofSeconds(45))!!
        coordinator.onRestStarted(2L, "Treino B", "Agachamento livre", timer)
        events.clear()

        clock.advanceSeconds(45)
        coordinator.onTimerDueSuspend(2L, timer.endsAt.toEpochMilli())
        coordinator.onTimerDueSuspend(2L, timer.endsAt.toEpochMilli())
        advanceUntilIdle()

        assertEquals(listOf("playSound", "stopOngoing", "showCompleted"), events)
        assertEquals(1, sound.playCount)
        assertEquals(1, bridge.completed.size)
        assertEquals("Agachamento livre", bridge.completed.single().exerciseName)

        // Retornar à tela de sessão limpa a notificação de conclusão e não dispara novamente.
        visibility.foreground = true
        coordinator.onSessionScreenVisibilityChanged(true)
        coordinator.onRestObserved(2L, "Treino B", timer)
        advanceUntilIdle()

        assertEquals(1, sound.playCount)
        assertEquals(1, bridge.completed.size)
        assertTrue(bridge.cancelCompletedCount >= 2)
    }

    @Test
    fun earlyDispatchBeforeExactEndsAtReschedulesWithoutPrematureCompletion() = runTest {
        val clock = MutableClock()
        val bridge = FakeBridge()
        val sound = FakeSoundPlayer()
        val visibility = FakeVisibility(foreground = false, interactive = true)
        val coordinator = createHarness(this, clock = clock, bridge = bridge, sound = sound, visibility = visibility)
        advanceUntilIdle()

        val timer = RestTimer.start(clock.instant(), Duration.ofSeconds(30))!!
        coordinator.onRestStarted(10L, "Treino A", "Supino inclinado", timer)
        assertEquals(1, bridge.started.size)

        // Acordou 2 segundos antes: não conclui e reagenda.
        clock.advanceSeconds(28)
        coordinator.onTimerDueSuspend(10L, timer.endsAt.toEpochMilli())
        advanceUntilIdle()
        assertEquals(0, sound.playCount)
        assertTrue(bridge.completed.isEmpty())
        assertEquals(2, bridge.started.size)
        assertNotNull(coordinator.activeRest.value)

        // Acordou 200ms antes do término: não antecipa conclusão (evita 29s em vez de 30s).
        clock.advanceMillis(1_800)
        coordinator.onTimerDueSuspend(10L, timer.endsAt.toEpochMilli())
        advanceUntilIdle()
        assertEquals(0, sound.playCount)
        assertEquals(0, bridge.stopCount)
        assertTrue(bridge.completed.isEmpty())
        assertEquals(3, bridge.started.size)
        assertNotNull(coordinator.activeRest.value)

        // Acordou 1ms antes do término: ainda não conclui.
        clock.advanceMillis(199)
        coordinator.onTimerDueSuspend(10L, timer.endsAt.toEpochMilli())
        advanceUntilIdle()
        assertEquals(0, sound.playCount)
        assertTrue(bridge.completed.isEmpty())
        assertNotNull(coordinator.activeRest.value)

        // Exatamente em endsAt (30.000ms): conclui exatamente uma vez.
        clock.advanceMillis(1)
        coordinator.onTimerDueSuspend(10L, timer.endsAt.toEpochMilli())
        advanceUntilIdle()
        assertEquals(1, sound.playCount)
        assertEquals(1, bridge.stopCount)
        assertEquals(1, bridge.completed.size)
        assertNull(coordinator.activeRest.value)

        // Disparos duplicados após endsAt não repetem nenhum evento.
        clock.advanceMillis(500)
        coordinator.onTimerDueSuspend(10L, timer.endsAt.toEpochMilli())
        advanceUntilIdle()
        assertEquals(1, sound.playCount)
        assertEquals(1, bridge.stopCount)
        assertEquals(1, bridge.completed.size)
    }

    @Test
    fun exactDurationCompletionAcross5_10_30_60_180SecondsInBackgroundAndLockedScreen() = runTest {
        val durations = listOf(5L, 10L, 30L, 60L, 180L)
        for ((index, durationSeconds) in durations.withIndex()) {
            val clock = MutableClock()
            val bridge = FakeBridge()
            val sound = FakeSoundPlayer()
            val locked = index % 2 == 1
            val visibility = FakeVisibility(foreground = locked, interactive = !locked)
            val coordinator = createHarness(this, clock = clock, bridge = bridge, sound = sound, visibility = visibility)
            coordinator.onSessionScreenVisibilityChanged(locked)
            advanceUntilIdle()

            val sessionId = 100L + index
            val timer = RestTimer.start(clock.instant(), Duration.ofSeconds(durationSeconds))!!
            coordinator.onRestStarted(sessionId, "Treino $index", "Exercício $durationSeconds", timer)

            // 1ms antes do fim não conclui.
            clock.advanceMillis(durationSeconds * 1_000L - 1L)
            coordinator.onTimerDueSuspend(sessionId, timer.endsAt.toEpochMilli())
            advanceUntilIdle()
            assertEquals("duration=${durationSeconds}s early sound", 0, sound.playCount)
            assertTrue("duration=${durationSeconds}s early notif", bridge.completed.isEmpty())

            // No milissegundo exato conclui uma vez (sem antecipação nem atraso artificial).
            clock.advanceMillis(1L)
            coordinator.onTimerDueSuspend(sessionId, timer.endsAt.toEpochMilli())
            coordinator.onTimerDueSuspend(sessionId, timer.endsAt.toEpochMilli())
            advanceUntilIdle()
            assertEquals("duration=${durationSeconds}s sound", 1, sound.playCount)
            assertEquals("duration=${durationSeconds}s stop", 1, bridge.stopCount)
            assertEquals("duration=${durationSeconds}s notif", 1, bridge.completed.size)
            assertNull(coordinator.activeRest.value)
        }
    }

    @Test
    fun lockedScreenCompletionPostsNotificationAndPlaysSoundOnce() = runTest {
        val clock = MutableClock()
        val bridge = FakeBridge()
        val sound = FakeSoundPlayer()
        val visibility = FakeVisibility(foreground = true, interactive = false)
        val coordinator = createHarness(this, clock = clock, bridge = bridge, sound = sound, visibility = visibility)
        coordinator.onSessionScreenVisibilityChanged(true)
        advanceUntilIdle()

        val timer = RestTimer.start(clock.instant(), Duration.ofSeconds(30))!!
        coordinator.onRestStarted(3L, "Treino C", "Remada curvada", timer)

        clock.advanceSeconds(30)
        coordinator.onTimerDueSuspend(3L, timer.endsAt.toEpochMilli())
        advanceUntilIdle()

        assertEquals(1, sound.playCount)
        assertEquals(1, bridge.completed.size)
        assertEquals("Remada curvada", bridge.completed.single().exerciseName)
    }

    /** A tela confere a cada segundo e pode ainda não ter recebido o descanso que a gravação da série iniciou. */
    @Test
    fun screenWithOlderStateDoesNotEndARestItHasNotSeen() = runTest {
        val clock = MutableClock()
        val bridge = FakeBridge()
        val coordinator = createHarness(this, clock = clock, bridge = bridge)
        val first = RestTimer.start(clock.instant(), Duration.ofSeconds(60))!!
        coordinator.onRestStarted(4L, "Treino A", "Supino", first)
        coordinator.onRestObserved(4L, "Treino A", null)
        assertEquals(first.endsAt.toEpochMilli(), coordinator.activeRest.value?.endsAtMillis)
        assertEquals(0, bridge.stopCount)

        // Depois de visto, deixar de existir encerra.
        coordinator.onRestObserved(4L, "Treino A", first)
        coordinator.onRestObserved(4L, "Treino A", null)
        assertNull(coordinator.activeRest.value)
        assertEquals(1, bridge.stopCount)
    }

    @Test
    fun manualSkipStopsOngoingAndNeverPlaysSoundOrPostsCompletion() = runTest {
        val clock = MutableClock()
        val bridge = FakeBridge()
        val sound = FakeSoundPlayer()
        val visibility = FakeVisibility(foreground = false, interactive = true)
        val coordinator = createHarness(this, clock = clock, bridge = bridge, sound = sound, visibility = visibility)
        advanceUntilIdle()

        val timer = RestTimer.start(clock.instant(), Duration.ofSeconds(60))!!
        coordinator.onRestStarted(4L, "Treino A", "Supino", timer)

        clock.advanceSeconds(15)
        coordinator.onRestCleared(4L)
        assertNull(coordinator.activeRest.value)
        assertEquals(1, bridge.stopCount)

        // Mesmo que um alarme atrasado chegue no horário antigo, nada dispara.
        clock.advanceSeconds(45)
        coordinator.onTimerDueSuspend(4L, timer.endsAt.toEpochMilli())
        advanceUntilIdle()

        assertEquals(0, sound.playCount)
        assertTrue(bridge.completed.isEmpty())
    }

    @Test
    fun swipeAwayFromRecentsCancelsTrackingAndDoesNotFireLater() = runTest {
        val clock = MutableClock()
        val bridge = FakeBridge()
        val sound = FakeSoundPlayer()
        val visibility = FakeVisibility(foreground = false, interactive = true)
        val coordinator = createHarness(this, clock = clock, bridge = bridge, sound = sound, visibility = visibility)
        advanceUntilIdle()

        val timer = RestTimer.start(clock.instant(), Duration.ofSeconds(60))!!
        coordinator.onRestStarted(5L, "Treino A", "Supino", timer)
        coordinator.onTaskRemoved()

        clock.advanceSeconds(120)
        coordinator.onTimerDueSuspend(5L, timer.endsAt.toEpochMilli())
        coordinator.onRestObserved(5L, "Treino A", timer)
        advanceUntilIdle()

        assertEquals(0, sound.playCount)
        assertTrue(bridge.completed.isEmpty())
    }

    @Test
    fun restSoundPreferenceControlsPlaybackInForegroundAndBackground() = runTest {
        val clock = MutableClock()
        val preferences = FakeUserPreferences()
        val bridge = FakeBridge()
        val sound = FakeSoundPlayer()
        val visibility = FakeVisibility(foreground = false, interactive = true)
        val coordinator = createHarness(this, clock = clock, preferences = preferences, bridge = bridge, sound = sound, visibility = visibility)
        advanceUntilIdle()

        // Desabilita som nas configurações.
        preferences.setRestSoundEnabled(false)
        advanceUntilIdle()

        val firstTimer = RestTimer.start(clock.instant(), Duration.ofSeconds(30))!!
        coordinator.onRestStarted(6L, "Treino A", "Rosca direta", firstTimer)
        clock.advanceSeconds(30)
        coordinator.onTimerDueSuspend(6L, firstTimer.endsAt.toEpochMilli())
        advanceUntilIdle()

        assertEquals(0, sound.playCount)
        assertEquals(1, bridge.completed.size)

        // Reabilita som e conclui novo descanso em primeiro plano.
        preferences.setRestSoundEnabled(true)
        visibility.foreground = true
        coordinator.onSessionScreenVisibilityChanged(true)
        advanceUntilIdle()

        val secondTimer = RestTimer.start(clock.instant(), Duration.ofSeconds(30))!!
        coordinator.onRestStarted(6L, "Treino A", "Tríceps corda", secondTimer)
        clock.advanceSeconds(30)
        coordinator.onTimerDueSuspend(6L, secondTimer.endsAt.toEpochMilli())
        advanceUntilIdle()

        assertEquals(1, sound.playCount)
        assertEquals(1, bridge.completed.size)
    }

    @Test
    fun returningToSessionBeforeCompletionTransitionsCleanlyToForegroundWithoutNotification() = runTest {
        val clock = MutableClock()
        val bridge = FakeBridge()
        val sound = FakeSoundPlayer()
        val visibility = FakeVisibility(foreground = false, interactive = true)
        val coordinator = createHarness(this, clock = clock, bridge = bridge, sound = sound, visibility = visibility)
        advanceUntilIdle()

        val timer = RestTimer.start(clock.instant(), Duration.ofSeconds(60))!!
        coordinator.onRestStarted(7L, "Treino A", "Leg press", timer)

        // Usuário retorna ao app faltando 20s.
        clock.advanceSeconds(40)
        visibility.foreground = true
        coordinator.onSessionScreenVisibilityChanged(true)
        coordinator.onRestObserved(7L, "Treino A", timer)
        advanceUntilIdle()
        assertEquals(0, sound.playCount)
        assertTrue(bridge.completed.isEmpty())

        // Descanso termina com a tela aberta.
        clock.advanceSeconds(20)
        coordinator.onTimerDueSuspend(7L, timer.endsAt.toEpochMilli())
        advanceUntilIdle()

        assertEquals(1, sound.playCount)
        assertTrue(bridge.completed.isEmpty())
        assertEquals(1, bridge.stopCount)
    }

    @Test
    fun replacingRestIgnoresPreviousTimerKey() = runTest {
        val clock = MutableClock()
        val bridge = FakeBridge()
        val sound = FakeSoundPlayer()
        val visibility = FakeVisibility(foreground = false, interactive = true)
        val coordinator = createHarness(this, clock = clock, bridge = bridge, sound = sound, visibility = visibility)
        advanceUntilIdle()

        val first = RestTimer.start(clock.instant(), Duration.ofSeconds(30))!!
        coordinator.onRestStarted(8L, "Treino A", "Supino", first)

        clock.advanceSeconds(10)
        val second = RestTimer.start(clock.instant(), Duration.ofSeconds(60))!!
        coordinator.onRestStarted(8L, "Treino A", "Crucifixo", second)

        // Chega o horário do primeiro descanso: deve ser ignorado.
        clock.advanceSeconds(20)
        coordinator.onTimerDueSuspend(8L, first.endsAt.toEpochMilli())
        advanceUntilIdle()
        assertEquals(0, sound.playCount)
        assertTrue(bridge.completed.isEmpty())

        // Chega o horário do segundo descanso: conclui normalmente uma única vez.
        clock.advanceSeconds(40)
        coordinator.onTimerDueSuspend(8L, second.endsAt.toEpochMilli())
        advanceUntilIdle()
        assertEquals(1, sound.playCount)
        assertEquals(1, bridge.completed.size)
        assertEquals("Crucifixo", bridge.completed.single().exerciseName)
    }
}
