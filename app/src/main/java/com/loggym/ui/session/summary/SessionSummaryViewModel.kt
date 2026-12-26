package com.loggym.ui.session.summary

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.loggym.domain.logic.FinishedSummaries
import com.loggym.domain.logic.FinishedSummary
import com.loggym.domain.logic.SessionMetrics
import com.loggym.domain.repository.SessionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import javax.inject.Inject

sealed interface SessionSummaryUiState {
    data object Loading : SessionSummaryUiState
    data object Failed : SessionSummaryUiState

    /** O treino não existe mais. */
    data object Missing : SessionSummaryUiState
    data class Ready(val summary: FinishedSummary, val sets: Int) : SessionSummaryUiState
}

/** UX-FB-42: resumo de um treino que acabou de ser concluído. Só leitura. */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class SessionSummaryViewModel @Inject constructor(savedState: SavedStateHandle, repository: SessionRepository) : ViewModel() {
    /** Argumento da rota tipada `SessionSummaryRoute(sessionId)`. */
    val sessionId: Long = checkNotNull(savedState["sessionId"])
    private val refresh = MutableStateFlow(0)
    fun retry() { refresh.update { it + 1 } }

    val uiState: StateFlow<SessionSummaryUiState> = refresh.flatMapLatest {
        combine(repository.observeHistory(), repository.observePerformedExercises(), repository.observeSession(sessionId)) { history, performed, session ->
            val summary = FinishedSummaries.of(history, sessionId, performed)
            if (summary == null || session == null) SessionSummaryUiState.Missing
            // Concluir descarta as séries não feitas, então só há o total das feitas para mostrar.
            else SessionSummaryUiState.Ready(summary, SessionMetrics.summarize(session).completedSets)
        }.flowOn(Dispatchers.Default).onStart { emit(SessionSummaryUiState.Loading) }.catch { emit(SessionSummaryUiState.Failed) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SessionSummaryUiState.Loading)
}
