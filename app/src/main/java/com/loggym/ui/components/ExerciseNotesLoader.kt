package com.loggym.ui.components

import com.loggym.domain.model.ExerciseNote
import com.loggym.domain.model.ExerciseNotesCursor
import com.loggym.domain.repository.SessionRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** UX-FB-24: anotações anteriores do exercício aberto no caderninho; [sessionExerciseId] é a ocorrência aberta. */
data class ExerciseNotesUiState(
    val sessionExerciseId: Long? = null,
    val notes: List<ExerciseNote> = emptyList(),
    val loading: Boolean = false,
    val failed: Boolean = false,
    val loaded: Boolean = false,
    val nextCursor: ExerciseNotesCursor? = null,
)

/**
 * UX-FB-24: paginação das anotações anteriores, compartilhada pelo treino e pelo detalhe do histórico.
 * Respostas de uma abertura anterior (ou de antes de fechar) são descartadas.
 */
class ExerciseNotesLoader(private val scope: CoroutineScope, private val repository: SessionRepository) {
    private val state = MutableStateFlow(ExerciseNotesUiState())
    val uiState: StateFlow<ExerciseNotesUiState> = state.asStateFlow()
    private var exerciseId: Long? = null
    private var start: ExerciseNotesCursor? = null
    private var job: Job? = null
    private var ticket = 0L

    /** [before] limita às anotações anteriores a um treino concluído; nulo traz todos os concluídos. */
    fun open(sessionExerciseId: Long, exerciseId: Long?, before: ExerciseNotesCursor?) {
        if (state.value.sessionExerciseId == sessionExerciseId) return
        close()
        state.value = ExerciseNotesUiState(sessionExerciseId = sessionExerciseId, loaded = exerciseId == null)
        this.exerciseId = exerciseId
        start = before
        load()
    }

    fun close() {
        ticket++
        job?.cancel()
        job = null
        exerciseId = null
        state.value = ExerciseNotesUiState()
    }

    fun retry() = load()
    fun more() { if (state.value.nextCursor != null) load() }

    private fun load() {
        val id = exerciseId ?: return
        val current = state.value
        if (current.loading || (current.loaded && current.nextCursor == null)) return
        val request = ++ticket
        state.update { it.copy(loading = true, failed = false) }
        job = scope.launch {
            try {
                val page = repository.getExerciseNotesPage(id, current.nextCursor ?: start.takeIf { !current.loaded })
                if (request == ticket) state.update {
                    it.copy(notes = current.notes + page.notes, loading = false, loaded = true, nextCursor = page.nextCursor)
                }
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                if (request == ticket) state.update { it.copy(loading = false, failed = true) }
            }
        }
    }
}
