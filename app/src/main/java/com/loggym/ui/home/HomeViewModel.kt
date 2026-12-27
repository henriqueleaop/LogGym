package com.loggym.ui.home

import com.loggym.R
import kotlinx.coroutines.flow.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.loggym.domain.logic.TrainingDays
import com.loggym.domain.logic.WorkoutOrdering
import com.loggym.domain.model.Plan
import com.loggym.domain.model.Session
import com.loggym.domain.model.StartSessionResult
import com.loggym.domain.model.Workout
import com.loggym.domain.model.WorkoutOrder
import com.loggym.domain.repository.PlanRepository
import com.loggym.domain.repository.SessionRepository
import com.loggym.domain.repository.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject

data class HomeUiState(
    val isLoading: Boolean = true,
    val activePlan: Plan? = null,
    /** Divisões do plano ativo na ordem escolhida. */
    val workouts: List<Workout> = emptyList(),
    val order: WorkoutOrder = WorkoutOrder.DEFAULT,
    val doneThisWeek: Set<Long> = emptySet(),
    /** Último treino completo de cada divisão. */
    val lastCompleted: Map<Long, Instant> = emptyMap(),
    val draft: Session? = null,
    val message: Int? = null,
    val isBusy: Boolean = false,
    val failed: Boolean = false,
)

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
@HiltViewModel
class HomeViewModel @Inject constructor(
    planRepository: PlanRepository,
    private val sessionRepository: SessionRepository,
    private val preferences: UserPreferencesRepository,
    private val persistence: com.loggym.domain.backup.PersistenceCoordinator = com.loggym.domain.backup.PersistenceCoordinator(),
    private val clock: Clock = Clock.systemUTC(),
    private val zone: ZoneId = ZoneId.systemDefault(),
) : ViewModel() {
    private val persistenceContext = persistence.context()

    fun currentInstant(): Instant = clock.instant()


    private val busy = MutableStateFlow(false)
    private val message = MutableStateFlow<Int?>(null)

    private val refresh = MutableStateFlow(0)
    fun retry() { refresh.update { it + 1 } }

    private val planned = combine(planRepository.observeActivePlan(), sessionRepository.observeLastCompletedWorkouts(), preferences.settings) { plan, last, settings ->
        val done = WorkoutOrdering.doneThisWeek(last, TrainingDays.dayOf(clock.instant(), zone), zone, settings.weekStart)
        HomeUiState(isLoading = false, activePlan = plan, order = settings.workoutOrder, doneThisWeek = done, lastCompleted = last,
            workouts = WorkoutOrdering.sort(plan?.workouts.orEmpty(), settings.workoutOrder, done, last))
    }

    val uiState: StateFlow<HomeUiState> = refresh.flatMapLatest { combine(
        planned,
        sessionRepository.observeDraft(),
        message,
        busy,
    ) { planned, draft, message, busy ->
        planned.copy(draft = draft, message = message, isBusy = busy)
    }.onStart { emit(HomeUiState()) }.catch { emit(HomeUiState(isLoading = false, failed = true)) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    fun startWorkout(workoutId: Long, onStarted: () -> Unit) {
        if (!persistence.canEdit || busy.value) return
        busy.value = true
        persistence.command(viewModelScope, persistenceContext) {
            try {
                when (sessionRepository.startSession(workoutId)) {
                    is StartSessionResult.Started -> onStarted()
                    is StartSessionResult.DraftAlreadyExists ->
                        message.value = R.string.draft_exists_warning
                    StartSessionResult.NoActivePlan ->
                        message.value = R.string.no_active_plan_warning
                    StartSessionResult.WorkoutNotInActivePlan ->
                        message.value = R.string.wrong_workout_warning
                }
            } catch (error: Exception) {
                if (error is kotlinx.coroutines.CancellationException) throw error
                message.value = R.string.session_start_error
            } finally { busy.value = false }
        } ?: run { busy.value = false }
    }

    fun discardDraft(sessionId: Long) {
        if (!persistence.canEdit || busy.value) return
        busy.value = true
        persistence.command(viewModelScope, persistenceContext) {
            try {
                check(sessionRepository.discardSession(sessionId)) { "O treino não está mais em andamento." }
                message.value = R.string.session_discarded_feedback
            } catch (error: Exception) {
                if (error is kotlinx.coroutines.CancellationException) throw error
                message.value = R.string.session_discard_error
            } finally { busy.value = false }
        } ?: run { busy.value = false }
    }

    /** Preferência de exibição, a mesma de Configurações. */
    fun selectOrder(order: WorkoutOrder) {
        if (!persistence.canEdit) return
        persistence.command(viewModelScope, persistenceContext) {
            try { preferences.setWorkoutOrder(order) }
            catch (error: Exception) {
                if (error is kotlinx.coroutines.CancellationException) throw error
                message.value = R.string.operation_failed
            }
        }
    }

    fun showMessage(@androidx.annotation.StringRes messageRes: Int) {
        message.value = messageRes
    }

    fun onMessageShown(shownMessage: Int? = null) {
        if (shownMessage == null || message.value == shownMessage) {
            message.value = null
        }
    }
}
