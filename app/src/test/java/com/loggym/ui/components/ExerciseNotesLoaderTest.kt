package com.loggym.ui.components

import com.loggym.StubSessionRepository
import com.loggym.domain.model.ExerciseNote
import com.loggym.domain.model.ExerciseNotesCursor
import com.loggym.domain.model.ExerciseNotesPage
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

/** UX-FB-24: paginação das anotações anteriores no caderninho. */
@OptIn(ExperimentalCoroutinesApi::class)
class ExerciseNotesLoaderTest {
    private val at = Instant.parse("2026-12-01T10:00:00Z")
    private fun note(id: Long) = ExerciseNote(id, id, at.minusSeconds(id), "Push", "Nota $id")

    private class Repo : StubSessionRepository() {
        val calls = mutableListOf<Pair<Long, ExerciseNotesCursor?>>()
        val replies = ArrayDeque<CompletableDeferred<ExerciseNotesPage>>()
        override suspend fun getExerciseNotesPage(exerciseId: Long, cursor: ExerciseNotesCursor?): ExerciseNotesPage {
            calls += exerciseId to cursor
            return CompletableDeferred<ExerciseNotesPage>().also(replies::addLast).await()
        }
    }

    @Test fun `abre do limite informado, pagina, falha e tenta de novo`() = runTest {
        val repo = Repo()
        val loader = ExerciseNotesLoader(TestScope(StandardTestDispatcher(testScheduler)), repo)
        val before = ExerciseNotesCursor(at, 9, 0)
        loader.open(sessionExerciseId = 5, exerciseId = 42, before = before)
        advanceUntilIdle()
        assertTrue(loader.uiState.value.loading)
        assertEquals(42L to before, repo.calls.single())
        val next = ExerciseNotesCursor(at.minusSeconds(2), 2, 2)
        repo.replies.removeFirst().complete(ExerciseNotesPage(listOf(note(1), note(2)), next))
        advanceUntilIdle()
        assertEquals(listOf(1L, 2L), loader.uiState.value.notes.map { it.sessionExerciseId })
        assertTrue(loader.uiState.value.loaded)

        loader.more()
        advanceUntilIdle()
        assertEquals(42L to next, repo.calls.last())
        repo.replies.removeFirst().completeExceptionally(IllegalStateException("falha"))
        advanceUntilIdle()
        assertTrue(loader.uiState.value.failed)
        assertEquals(2, loader.uiState.value.notes.size)

        loader.retry()
        advanceUntilIdle()
        assertEquals(42L to next, repo.calls.last())
        repo.replies.removeFirst().complete(ExerciseNotesPage(listOf(note(3)), null))
        advanceUntilIdle()
        assertEquals(listOf(1L, 2L, 3L), loader.uiState.value.notes.map { it.sessionExerciseId })
        assertFalse(loader.uiState.value.failed)
        loader.more() // sem próxima página: nada a buscar
        advanceUntilIdle()
        assertEquals(3, repo.calls.size)
    }

    @Test fun `resposta de uma abertura anterior e ignorada e exercicio sem identidade nao consulta`() = runTest {
        val repo = Repo()
        val loader = ExerciseNotesLoader(TestScope(StandardTestDispatcher(testScheduler)), repo)
        loader.open(5, 42, null)
        advanceUntilIdle()
        val late = repo.replies.removeFirst()
        loader.open(6, 43, null)
        advanceUntilIdle()
        late.complete(ExerciseNotesPage(listOf(note(1)), null))
        advanceUntilIdle()
        assertEquals(6L, loader.uiState.value.sessionExerciseId)
        assertTrue(loader.uiState.value.notes.isEmpty())
        repo.replies.removeFirst().complete(ExerciseNotesPage(listOf(note(7)), null))
        advanceUntilIdle()
        assertEquals(listOf(7L), loader.uiState.value.notes.map { it.sessionExerciseId })

        loader.close()
        loader.open(8, exerciseId = null, before = null)
        advanceUntilIdle()
        assertEquals(2, repo.calls.size)
        assertTrue(loader.uiState.value.loaded)
        assertFalse(loader.uiState.value.loading)
    }
}
