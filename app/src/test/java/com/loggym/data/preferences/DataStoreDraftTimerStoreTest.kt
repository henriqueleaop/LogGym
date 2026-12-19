package com.loggym.data.preferences

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.loggym.domain.backup.PersistenceCoordinator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import java.io.File

/** Sob Robolectric o DataStore usa a troca atômica de arquivo do Android 8+; sem ele, o rename legado falha no Windows. */
@RunWith(AndroidJUnit4::class)
class DataStoreDraftTimerStoreTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun openStore(
        file: File,
        coordinator: PersistenceCoordinator = PersistenceCoordinator(),
    ): Pair<CoroutineScope, DataStoreDraftTimerStore> {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val dataStore = PreferenceDataStoreFactory.create(scope = scope) { file }
        return scope to DataStoreDraftTimerStore(dataStore, coordinator, scope)
    }

    @Test
    fun ensureActiveInitializesPreservesActiveResumesPausedAndReplacesDifferentSession() = runBlocking {
        val file = File(tempFolder.newFolder(), "draft_session_timer.preferences_pb")
        val (scope, store) = openStore(file)
        try {
            assertNull(store.read())

            // Inicialização para rascunho 1
            val started = store.ensureActive(sessionId = 1L, startedAtMillis = 1_000L, nowMillis = 10_000L)
            assertEquals(1L, started.sessionId)
            assertEquals(1_000L, started.startedAtMillis)
            assertEquals(0L, started.accumulatedMillis)
            assertEquals(10_000L, started.activeSinceMillis)

            // Chamada repetida enquanto ativo preserva activeSinceMillis intacto
            val stillActive = store.ensureActive(sessionId = 1L, startedAtMillis = 1_000L, nowMillis = 25_000L)
            assertEquals(10_000L, stillActive.activeSinceMillis)
            assertEquals(0L, stillActive.accumulatedMillis)
            assertEquals(15L, stillActive.elapsedSeconds(25_000L))

            // Pausa acumula 15s e limpa activeSinceMillis; segunda pausa é idempotente
            val paused = store.pause(sessionId = 1L, startedAtMillis = 1_000L, nowMillis = 25_000L)!!
            assertEquals(15_000L, paused.accumulatedMillis)
            assertNull(paused.activeSinceMillis)
            val pausedAgain = store.pause(sessionId = 1L, startedAtMillis = 1_000L, nowMillis = 40_000L)!!
            assertEquals(15_000L, pausedAgain.accumulatedMillis)
            assertNull(pausedAgain.activeSinceMillis)

            // Retomada preserva acumulado e exclui intervalo pausado (25s..60s)
            val resumed = store.ensureActive(sessionId = 1L, startedAtMillis = 1_000L, nowMillis = 60_000L)
            assertEquals(15_000L, resumed.accumulatedMillis)
            assertEquals(60_000L, resumed.activeSinceMillis)
            assertEquals(20L, resumed.elapsedSeconds(65_000L))

            // Nova pausa soma ao que já estava acumulado: 15s + (60s..70s); depois a sessão é retomada.
            val secondPause = store.pause(sessionId = 1L, startedAtMillis = 1_000L, nowMillis = 70_000L)!!
            assertEquals(25_000L, secondPause.accumulatedMillis)
            store.ensureActive(sessionId = 1L, startedAtMillis = 1_000L, nowMillis = 70_000L)

            // Outro session_id ou outro started_at_millis reinicia com 0
            val differentStartedAt = store.ensureActive(sessionId = 1L, startedAtMillis = 2_000L, nowMillis = 70_000L)
            assertEquals(0L, differentStartedAt.accumulatedMillis)
            assertEquals(70_000L, differentStartedAt.activeSinceMillis)
        } finally {
            scope.coroutineContext[Job]!!.cancelAndJoin()
        }
    }

    @Test
    fun processDeathWhileActiveIncludesDeadProcessIntervalOnReopen() = runBlocking {
        val file = File(tempFolder.newFolder(), "draft_session_timer_active_death.preferences_pb")
        val (scope1, store1) = openStore(file)
        store1.ensureActive(sessionId = 7L, startedAtMillis = 500L, nowMillis = 10_000L)
        store1.pause(sessionId = 7L, startedAtMillis = 500L, nowMillis = 40_000L) // 30s acumulados
        store1.ensureActive(sessionId = 7L, startedAtMillis = 500L, nowMillis = 100_000L) // ativo desde 100s
        // Simula morte do processo sem chamar pause()
        scope1.coroutineContext[Job]!!.cancelAndJoin()

        val (scope2, store2) = openStore(file)
        try {
            val persisted = store2.read()!!
            assertEquals(30_000L, persisted.accumulatedMillis)
            assertEquals(100_000L, persisted.activeSinceMillis)

            // Reabertura aos 190s mantém activeSinceMillis = 100s → total = 30s + 90s = 120s
            val restored = store2.ensureActive(sessionId = 7L, startedAtMillis = 500L, nowMillis = 190_000L)
            assertEquals(30_000L, restored.accumulatedMillis)
            assertEquals(100_000L, restored.activeSinceMillis)
            assertEquals(120L, restored.elapsedSeconds(190_000L))
        } finally {
            scope2.coroutineContext[Job]!!.cancelAndJoin()
        }
    }

    @Test
    fun processDeathWhilePausedExcludesDeadProcessIntervalOnReopen() = runBlocking {
        val file = File(tempFolder.newFolder(), "draft_session_timer_paused_death.preferences_pb")
        val (scope1, store1) = openStore(file)
        store1.ensureActive(sessionId = 8L, startedAtMillis = 500L, nowMillis = 10_000L)
        store1.pause(sessionId = 8L, startedAtMillis = 500L, nowMillis = 55_000L) // 45s acumulados e pausado
        // Simula morte do processo enquanto pausado em rascunho
        scope1.coroutineContext[Job]!!.cancelAndJoin()

        val (scope2, store2) = openStore(file)
        try {
            val persisted = store2.read()!!
            assertEquals(45_000L, persisted.accumulatedMillis)
            assertNull(persisted.activeSinceMillis)

            // Reabertura após 1 hora fora da execução continua a partir de 45s
            val resumed = store2.ensureActive(sessionId = 8L, startedAtMillis = 500L, nowMillis = 3_655_000L)
            assertEquals(45_000L, resumed.accumulatedMillis)
            assertEquals(3_655_000L, resumed.activeSinceMillis)
            assertEquals(45L, resumed.elapsedSeconds(3_655_000L))
            assertEquals(50L, resumed.elapsedSeconds(3_660_000L))
        } finally {
            scope2.coroutineContext[Job]!!.cancelAndJoin()
        }
    }

    @Test
    fun clearForSessionIsolatesOtherSessionAndClearAllRemovesUnconditionally() = runBlocking {
        val file = File(tempFolder.newFolder(), "draft_session_timer_clear.preferences_pb")
        val (scope, store) = openStore(file)
        try {
            store.ensureActive(sessionId = 10L, startedAtMillis = 1_000L, nowMillis = 5_000L)
            store.clearForSession(sessionId = 99L)
            assertEquals(10L, store.read()?.sessionId)

            store.clearForSession(sessionId = 10L)
            assertNull(store.read())

            store.ensureActive(sessionId = 11L, startedAtMillis = 2_000L, nowMillis = 6_000L)
            store.clearAll()
            assertNull(store.read())
        } finally {
            scope.coroutineContext[Job]!!.cancelAndJoin()
        }
    }
}
