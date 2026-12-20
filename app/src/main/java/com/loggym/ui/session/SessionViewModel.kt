package com.loggym.ui.session

import androidx.lifecycle.SavedStateHandle
import com.loggym.R
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.loggym.domain.logic.RestTimer
import com.loggym.domain.logic.SetValues
import com.loggym.domain.logic.SideValues
import com.loggym.domain.logic.WeightFormat
import com.loggym.domain.model.*
import com.loggym.domain.repository.DraftTimerRecord
import com.loggym.domain.repository.DraftTimerStore
import com.loggym.domain.repository.ExerciseRepository
import com.loggym.domain.repository.InMemoryDraftTimerStore
import com.loggym.domain.repository.SessionRepository
import com.loggym.domain.rest.NoOpRestTimerController
import com.loggym.domain.rest.RestTimerController
import com.loggym.ui.plans.TargetForm
import com.loggym.ui.plans.TargetFormError
import com.loggym.ui.plans.TargetFormResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Clock
import javax.inject.Inject

internal class SetInputException(val messageId: Int) : IllegalArgumentException()

/** Raw text stays local while Room emits previously committed values. */
data class SetEntry(
    val weight: String = "",
    val reps: String = "",
    val duration: String = "",
    /** S16 (unilateral): com divisão, os campos acima são a esquerda e estes a direita. */
    val sidesSplit: Boolean = false,
    val weightRight: String = "",
    val repsRight: String = "",
    val durationRight: String = "",
    val revision: Long = 0,
    val savedRevision: Long = 0,
    val error: Int? = null,
) {
    val dirty: Boolean get() = revision != savedRevision
    fun values(type: TrackingType): SetValues {
        fun integer(text: String, positive: Boolean): Int? {
            if (text.isBlank()) return null
            return requireNotNull(text.toIntOrNull()?.takeIf { if (positive) it > 0 else it >= 0 }) {
                throw SetInputException(if (positive) R.string.invalid_seconds else R.string.invalid_reps)
            }
        }
        fun kg(text: String) = if (text.isBlank()) null else requireNotNull(WeightFormat.parse(text)?.takeIf { it.isFinite() }) {
            throw SetInputException(R.string.invalid_weight)
        }
        // S16: carga opcional também em séries de tempo (referência, fora do volume).
        val base = if (type == TrackingType.TIME) SetValues(kg(weight), durationSeconds = integer(duration, true))
            else SetValues(kg(weight), integer(reps, false))
        if (!sidesSplit) return base
        return if (type == TrackingType.TIME) base.copy(sidesSplit = true, weightKgRight = kg(weightRight), durationSecondsRight = integer(durationRight, true))
            else base.copy(sidesSplit = true, weightKgRight = kg(weightRight), repsRight = integer(repsRight, false))
    }

    /** S18: texto de um lado; sem divisão, os dois lados mostram os mesmos valores. */
    fun side(side: SetSide): SideEntry = if (sidesSplit && side == SetSide.RIGHT) SideEntry(weightRight, repsRight, durationRight)
        else SideEntry(weight, reps, duration)

    fun withSide(side: SetSide, value: SideEntry): SetEntry {
        val left = if (side == SetSide.LEFT) value else side(SetSide.LEFT)
        val right = if (side == SetSide.RIGHT) value else side(SetSide.RIGHT)
        return copy(weight = left.weight, reps = left.reps, duration = left.duration, sidesSplit = true,
            weightRight = right.weight, repsRight = right.reps, durationRight = right.duration)
    }

    /** Mesma regra de `SetValues.withSideWeight`, sobre o texto ainda não salvo. */
    fun withSideWeight(side: SetSide, weight: String, confirmed: SetSide?): SetEntry = if (confirmed == side) this
        else withSide(side, side(side).copy(weight = weight)).suggestingWeight(side, confirmed)

    fun suggestingWeight(side: SetSide, confirmed: SetSide?): SetEntry {
        val other = side(side.other)
        return if (confirmed == side.other || other.weight.isNotBlank()) this
            else withSide(side.other, other.copy(weight = side(side).weight))
    }

    companion object {
        fun from(set: SessionSet) = SetEntry(
            weight = set.weightKg?.let(WeightFormat::format).orEmpty(),
            reps = set.reps?.toString().orEmpty(), duration = set.durationSeconds?.toString().orEmpty(),
            sidesSplit = set.sidesSplit,
            weightRight = set.weightKgRight?.let(WeightFormat::format).orEmpty(),
            repsRight = set.repsRight?.toString().orEmpty(), durationRight = set.durationSecondsRight?.toString().orEmpty(),
        )
    }
}

/** S18: valores digitados de um lado. */
data class SideEntry(val weight: String = "", val reps: String = "", val duration: String = "") {
    /** Lança [SetInputException] se algum campo for inválido. */
    fun values(type: TrackingType): SideValues = SetEntry(weight, reps, duration).values(type)
        .let { SideValues(it.weightKg, it.reps, it.durationSeconds) }
}

internal fun SideValues.isIncomplete(type: TrackingType): Boolean =
    if (type == TrackingType.TIME) durationSeconds == null else weightKg == null || reps == null

enum class SessionDialog { FINISH, DISCARD, CLEAR_EXERCISE, REMOVE_EXERCISE }

enum class SessionExitOutcome { BACK, FINISHED, DISCARDED }

sealed interface SessionAddExerciseDialog {
    /** UX-FB-04: seleção de exercício livre da biblioteca para o treino em andamento. */
    data class PickExercise(val query: String = "",
        /** UX-FB-17: ocorrência do treino a trocar; nulo adiciona. */
        val replacingId: Long? = null) : SessionAddExerciseDialog

    /** UX-FB-04: definição de séries, faixa/duração e descanso do exercício livre. */
    data class Target(
        val exerciseId: Long,
        val exerciseName: String,
        val form: TargetForm = TargetForm(),
        val error: TargetFormError? = null,
        val replacingId: Long? = null,
    ) : SessionAddExerciseDialog
}

data class SessionUiState(
    val isLoading: Boolean = true,
    val session: Session? = null,
    val entries: Map<Long, SetEntry> = emptyMap(),
    val busy: Boolean = false,
    val saving: Boolean = false,
    val error: Int? = null,
    val message: Int? = null,
    val dialog: SessionDialog? = null,
    val clearExerciseId: Long? = null,
    val removeExerciseId: Long? = null,
    val remainingSeconds: Long? = null,
    val elapsedSeconds: Long = 0L,
    val exitReady: Boolean = false,
    val exitOutcome: SessionExitOutcome? = null,
    val requestNotificationPermission: Boolean = false,
    val autoCompleteEnabled: Boolean = false,
    val preferenceError: Int? = null,
    val autoCompleting: Set<Long> = emptySet(),
    /** S15: escolha do diálogo de finalização; vale somente para esta finalização. */
    val finishAsPartial: Boolean = false,
    /** S16: a última série acabou de ser concluída — comemoração (confete + som) e pergunta se deseja finalizar. */
    val celebrate: Boolean = false,
    /** S16: fase do cronômetro da série de tempo em andamento (recalculada a cada tick a partir dos instantes). */
    val setTimerPhase: com.loggym.domain.logic.SetTimer.Phase? = null,
    /** S16: id do treino finalizado, para o resumo na Home. */
    val finishedSessionId: Long? = null,
) {
    /** S16: todas as séries concluídas e completas — o próximo passo natural é finalizar. */
    val allDone: Boolean get() = session?.let { s ->
        s.completedSetCount > 0 && s.pendingSetCount == 0 && incompleteCount == 0
    } == true
    val dirty: Boolean get() = entries.values.any { it.dirty }
    val incompleteCount: Int get() = session?.exercises?.sumOf { exercise ->
        exercise.sets.count { set -> set.isCompleted &&
            SetValues(set.weightKg, set.reps, set.durationSeconds, set.sidesSplit, set.weightKgRight, set.repsRight,
                set.durationSecondsRight).isIncomplete(exercise.trackingType) }
    } ?: 0
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class SessionViewModel @Inject constructor(
    private val repository: SessionRepository,
    private val clock: Clock,
    private val persistence: com.loggym.domain.backup.PersistenceCoordinator = com.loggym.domain.backup.PersistenceCoordinator(),
    private val preferences: com.loggym.domain.repository.UserPreferencesRepository? = null,
    private val draftTimerStore: DraftTimerStore = InMemoryDraftTimerStore(),
    private val exerciseRepository: ExerciseRepository? = null,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
    private val restTimerController: RestTimerController = NoOpRestTimerController,
    private val soundPlayer: com.loggym.domain.rest.RestSoundPlayer = com.loggym.domain.rest.NoOpRestSoundPlayer,
) : ViewModel() {
    private val persistenceContext = persistence.context()

    private val state = MutableStateFlow(SessionUiState())

    init {
        // S16: comemora só na transição "faltava algo" → "tudo concluído" dentro do mesmo treino, venha ela da
        // atualização otimista ou do repositório; reabrir um treino já completo não comemora.
        viewModelScope.launch {
            var previous: Pair<Long?, Boolean>? = null
            state.map { it.session?.id to it.allDone }.distinctUntilChanged().collect { current ->
                val (id, done) = current
                val before = previous
                previous = current
                if (id != null && done && before != null && before.first == id && !before.second && !state.value.exitReady) {
                    state.update { it.copy(celebrate = true) }
                    freezeTimer()
                    soundPlayer.playWorkoutComplete()
                } else if (!done && state.value.celebrate) {
                    state.update { it.copy(celebrate = false) }
                    resumeTimer()
                }
            }
        }
    }
    val uiState: StateFlow<SessionUiState> = state.asStateFlow()
    private val mutex = Mutex()
    private val timerMutex = Mutex()
    private val debounces = mutableMapOf<Long, Job>()
    private var ticker: Job? = null
    private var screenActive = false
    private var observing: Job? = null
    private var observationFailed = false
    private var preferenceObservation: Job? = null
    private var historyOpen = false
    /** Revisão digitada por série e, no unilateral, por lado: só o lado editado pode ser confirmado sozinho. */
    private val eligible = mutableMapOf<Pair<Long, SetSide?>, Long>()
    private val pendingAutomatic = mutableMapOf<Long, Long>()
    @Volatile private var timerRecord: DraftTimerRecord? = null
    @Volatile private var timerTerminated = false
    @Volatile private var timerPausedForExit = false

    private val libraryRefresh = MutableStateFlow(0)
    private val libraryFailure = MutableStateFlow(false)
    val libraryFailed: StateFlow<Boolean> = libraryFailure.asStateFlow()
    val library: StateFlow<List<Exercise>> = libraryRefresh.flatMapLatest {
        exerciseRepository?.observeAll()
            ?.onEach(::resolveCreatedExercise)
            ?.onStart { libraryFailure.value = false }
            ?.catch { libraryFailure.value = true; emit(emptyList()) }
            ?: flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _addExerciseDialog = MutableStateFlow<SessionAddExerciseDialog?>(
        if (savedStateHandle.get<Boolean>(KEY_PICKER_OPEN) == true &&
            savedStateHandle.get<Boolean>(KEY_PICKER_SUSPENDED) != true
        ) {
            SessionAddExerciseDialog.PickExercise(savedStateHandle[KEY_PICKER_QUERY] ?: "", savedStateHandle[KEY_PICKER_REPLACING])
        } else {
            null
        },
    )
    val addExerciseDialog: StateFlow<SessionAddExerciseDialog?> = _addExerciseDialog.asStateFlow()

    val pickerIndex: Int get() = savedStateHandle[KEY_PICKER_INDEX] ?: 0
    val pickerOffset: Int get() = savedStateHandle[KEY_PICKER_OFFSET] ?: 0

    fun rememberPickerPosition(index: Int, offset: Int) {
        savedStateHandle[KEY_PICKER_INDEX] = index
        savedStateHandle[KEY_PICKER_OFFSET] = offset
    }

    fun retryLibrary() {
        libraryRefresh.update { it + 1 }
    }

    fun openAddExercise() = openPicker(replacingId = null)

    /** UX-FB-17: troca só neste treino; o plano não muda. */
    fun openReplaceExercise(sessionExerciseId: Long) {
        if (state.value.session?.exercises?.any { it.id == sessionExerciseId } == true) openPicker(sessionExerciseId)
    }

    private fun openPicker(replacingId: Long?) {
        if (!persistence.canEdit || state.value.busy || state.value.exitReady || state.value.session == null) return
        savedStateHandle[KEY_PICKER_OPEN] = true
        savedStateHandle[KEY_PICKER_REPLACING] = replacingId
        savedStateHandle[KEY_PICKER_QUERY] = ""
        savedStateHandle[KEY_PICKER_SUSPENDED] = false
        rememberPickerPosition(0, 0)
        _addExerciseDialog.value = SessionAddExerciseDialog.PickExercise(replacingId = replacingId)
    }

    fun onAddExerciseQueryChange(query: String) {
        savedStateHandle[KEY_PICKER_QUERY] = query
        rememberPickerPosition(0, 0)
        _addExerciseDialog.update {
            if (it is SessionAddExerciseDialog.PickExercise) it.copy(query = query) else it
        }
    }

    fun suspendPicker() {
        savedStateHandle[KEY_PICKER_SUSPENDED] = true
        _addExerciseDialog.value = null
    }

    fun resumePicker(createdId: Long?) {
        if (savedStateHandle.get<Boolean>(KEY_PICKER_SUSPENDED) != true) return
        savedStateHandle[KEY_PICKER_SUSPENDED] = false
        if (savedStateHandle.get<Boolean>(KEY_PICKER_OPEN) != true) return
        _addExerciseDialog.value = SessionAddExerciseDialog.PickExercise(savedStateHandle[KEY_PICKER_QUERY] ?: "", savedStateHandle[KEY_PICKER_REPLACING])
        if (createdId != null) {
            savedStateHandle[KEY_PICKER_CREATED] = createdId
            resolveCreatedExercise(library.value)
        }
    }

    private fun resolveCreatedExercise(exercises: List<Exercise>) {
        val id = savedStateHandle.get<Long>(KEY_PICKER_CREATED) ?: return
        val exercise = exercises.firstOrNull { it.id == id } ?: return
        if (savedStateHandle.get<Boolean>(KEY_PICKER_OPEN) != true) return
        savedStateHandle[KEY_PICKER_QUERY] = exercise.name
        rememberPickerPosition(0, 0)
        _addExerciseDialog.value = SessionAddExerciseDialog.PickExercise(exercise.name, savedStateHandle[KEY_PICKER_REPLACING])
        savedStateHandle.remove<Long>(KEY_PICKER_CREATED)
    }

    fun pickExerciseToAdd(exercise: Exercise) {
        val pick = _addExerciseDialog.value as? SessionAddExerciseDialog.PickExercise ?: return
        if (state.value.busy) return
        val replaced = pick.replacingId?.let { id -> state.value.session?.exercises?.firstOrNull { it.id == id } }
        if (pick.replacingId != null && replaced == null) { dismissAddExerciseDialog(); return }
        if (replaced != null && replaced.trackingType == exercise.trackingType) {
            replaceExercise(replaced.id, exercise.id, replaced.target)
            return
        }
        savedStateHandle.remove<Boolean>(KEY_PICKER_OPEN)
        savedStateHandle.remove<Long>(KEY_PICKER_CREATED)
        _addExerciseDialog.value = SessionAddExerciseDialog.Target(
            exerciseId = exercise.id,
            exerciseName = exercise.name,
            form = TargetForm(trackingType = exercise.trackingType, unilateral = exercise.isUnilateral),
            replacingId = replaced?.id,
        )
    }

    fun updateAddExerciseForm(transform: (TargetForm) -> TargetForm) {
        _addExerciseDialog.update {
            if (it is SessionAddExerciseDialog.Target) it.copy(form = transform(it.form), error = null) else it
        }
    }

    fun saveAddedExercise() {
        val dialog = _addExerciseDialog.value as? SessionAddExerciseDialog.Target ?: return
        when (val result = dialog.form.validate()) {
            is TargetFormResult.Invalid -> _addExerciseDialog.value = dialog.copy(error = result.error)
            is TargetFormResult.Valid -> if (dialog.replacingId != null) {
                replaceExercise(dialog.replacingId, dialog.exerciseId, result.target)
            } else operation {
                cancelDebounces()
                if (!flush()) return@operation
                val sessionId = state.value.session?.id ?: return@operation
                val addedId = repository.addExerciseToSession(sessionId, dialog.exerciseId, result.target)
                if (addedId != null) {
                    savedStateHandle.remove<Boolean>(KEY_PICKER_OPEN)
                    savedStateHandle.remove<Long>(KEY_PICKER_CREATED)
                    _addExerciseDialog.value = null
                    state.update { it.copy(message = R.string.session_exercise_added) }
                }
            }
        }
    }

    private fun replaceExercise(sessionExerciseId: Long, exerciseId: Long, target: ExerciseTarget) = operation {
        cancelDebounces()
        if (!flush()) return@operation
        val session = state.value.session ?: return@operation
        val previous = session.exercises.firstOrNull { it.id == sessionExerciseId } ?: return@operation
        invalidateAutomatic(previous.sets.map { it.id })
        if (repository.replaceSessionExercise(session.id, sessionExerciseId, exerciseId, target) == null) return@operation
        closePicker()
        state.update { it.copy(message = if (previous.completedSetCount > 0) R.string.session_exercise_replaced_kept
            else R.string.session_exercise_replaced) }
    }

    fun dismissAddExerciseDialog() {
        if (state.value.busy) return
        closePicker()
    }

    private fun closePicker() {
        savedStateHandle.remove<Boolean>(KEY_PICKER_OPEN)
        savedStateHandle.remove<Boolean>(KEY_PICKER_SUSPENDED)
        savedStateHandle.remove<Long>(KEY_PICKER_REPLACING)
        savedStateHandle.remove<Long>(KEY_PICKER_CREATED)
        _addExerciseDialog.value = null
    }

    fun retryPreference() {
        preferenceObservation?.cancel()
        preferenceObservation = viewModelScope.launch(persistenceContext) {
            preferences?.settings?.catch { error ->
                if (error is CancellationException) throw error
                eligible.clear(); pendingAutomatic.clear()
                state.update { it.copy(autoCompleteEnabled = false, preferenceError = R.string.auto_complete_read_error) }
            }?.collect { settings ->
                if (settings.autoCompleteEnabled != state.value.autoCompleteEnabled) {
                    eligible.clear(); pendingAutomatic.clear()
                }
                state.update { it.copy(autoCompleteEnabled = settings.autoCompleteEnabled, preferenceError = null) }
            }
        }
    }
    fun setHistoryOpen(open: Boolean) { historyOpen = open }
    /** Disparado ao salvar a folha de edição da série ou de um lado; descarte/fechamento isolado não conclui. */
    fun finishEditing(id: Long, side: SetSide? = null) = persistence.edit {
        if (historyOpen || state.value.busy || state.value.exitReady || !state.value.autoCompleteEnabled || id in pendingAutomatic) return@edit
        val revision = eligible[id to side] ?: return@edit
        val entry = state.value.entries[id] ?: return@edit
        val (exercise, set) = find(id) ?: return@edit
        val type = exercise.trackingType
        if (entry.revision != revision || set.isCompleted || (side != null && set.isConfirmed(side))) return@edit
        val values = if (side == null) parse(id, entry, type) ?: return@edit else null
        val sideValues = if (side != null) parseSide(id, entry.side(side), type) ?: return@edit else null
        if (values?.isIncomplete(type) == true || sideValues?.isIncomplete(type) == true) return@edit
        eligible.remove(id to side)
        pendingAutomatic[id] = revision
        state.update { it.copy(autoCompleting = it.autoCompleting + id) }
        val job = persistence.command(viewModelScope, persistenceContext) {
            try {
                mutex.withLock {
                    if (pendingAutomatic[id] != revision || !state.value.autoCompleteEnabled ||
                        state.value.entries[id]?.revision != revision || find(id)?.second?.isCompleted != false) return@withLock
                    if (side != null && sideValues != null) {
                        commitSide(exercise, id, side, entry.side(side), sideValues, propagateWeight = false)
                        return@withLock
                    }
                    if (values == null) return@withLock
                    repository.saveSetAndSetCompleted(id, values, true)
                    acknowledge(id, revision)
                    showSaved(id, values, completed = true)
                }
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                fail(error)
            } finally {
                if (pendingAutomatic[id] == revision) pendingAutomatic.remove(id)
                state.update { it.copy(autoCompleting = it.autoCompleting - id) }
            }
        }
        if (job == null) { pendingAutomatic.remove(id); state.update { it.copy(autoCompleting = it.autoCompleting - id) } }
    }

    /** Reflete o commit de imediato; a emissão do Room pode chegar depois. */
    private fun showSaved(id: Long, values: SetValues, completed: Boolean, message: Int? = state.value.message) {
        state.update { current -> current.copy(session = current.session?.copy(exercises = current.session.exercises.map { ex ->
            ex.copy(sets = ex.sets.map { item -> if (item.id != id) item else item.copy(
                weightKg = values.weightKg, reps = values.reps, durationSeconds = values.durationSeconds,
                sidesSplit = values.sidesSplit, weightKgRight = values.weightKgRight, repsRight = values.repsRight,
                durationSecondsRight = values.durationSecondsRight, isCompleted = completed, confirmedSide = null) })
        }), message = message) }
    }

    private fun invalidateAutomatic(ids: Collection<Long>) {
        ids.forEach { pendingAutomatic.remove(it) }
        eligible.keys.removeAll { it.first in ids }
    }

    private val backupRegistration = persistence.register(com.loggym.domain.backup.PendingWrites { prepareSnapshot() })
    override fun onCleared() {
        restTimerController.onSessionScreenVisibilityChanged(false)
        backupRegistration.close()
        if (!timerTerminated && !timerPausedForExit && !state.value.exitReady) {
            val record = timerRecord
            if (record != null && record.activeSinceMillis != null) {
                draftTimerStore.pauseAsync(record.sessionId, record.startedAtMillis, clock.instant().toEpochMilli())
            }
        }
    }
    private suspend fun prepareSnapshot(): com.loggym.domain.backup.PreparedWrites = withContext(Dispatchers.Main.immediate + persistenceContext) {
        cancelDebounces()
        val lease = Any()
        mutex.lock(lease)
        state.update { it.copy(busy = true) }
        try {
            if (!flush()) throw com.loggym.domain.backup.PreparationException(
                if (state.value.entries.values.any { it.error != null }) com.loggym.domain.backup.PreparationFailure.INVALID_INPUT
                else com.loggym.domain.backup.PreparationFailure.STORAGE)
            com.loggym.domain.backup.PreparedWrites {
                state.update { it.copy(busy = false) }
                mutex.unlock(lease)
            }
        } catch (error: Throwable) {
            state.update { it.copy(busy = false) }; mutex.unlock(lease); throw error
        }
    }
    init {
        observe()
        retryPreference()
    }

    fun notificationPermissionPromptHandled() {
        state.update { it.copy(requestNotificationPermission = false) }
    }

    private fun observe() {
        observationFailed = false
        observing?.cancel()
        observing = viewModelScope.launch(persistenceContext) {
            repository.observeDraft().catch { error ->
                observationFailed = true
                state.update { it.copy(isLoading = false, error = R.string.session_open_error) }
            }.collect { session ->
                val previousRestTimer = state.value.session?.restTimer
                val previousSetTimer = state.value.session?.setTimer
                state.update { current ->
                    val entries = session?.exercises?.flatMap { it.sets }?.associate { set ->
                        set.id to (current.entries[set.id] ?: SetEntry.from(set))
                    }.orEmpty()
                    current.copy(isLoading = false, session = session, entries = entries)
                }
                syncDraftTimer(session)
                if (screenActive && (previousRestTimer != session?.restTimer || previousSetTimer != session?.setTimer)) {
                    restartTicker()
                } else {
                    tick()
                }
            }
        }
    }

    private suspend fun syncDraftTimer(session: Session?) {
        if (session == null) {
            timerMutex.withLock { timerRecord = null }
            return
        }
        if (timerTerminated || timerPausedForExit || state.value.exitReady || state.value.celebrate) return
        val startedAtMillis = session.startedAt.toEpochMilli()
        val current = timerRecord
        if (current != null && current.matches(session.id, startedAtMillis) && current.activeSinceMillis != null) {
            return
        }
        timerMutex.withLock {
            if (timerTerminated || timerPausedForExit || state.value.exitReady || state.value.celebrate) return@withLock
            val existing = timerRecord
            if (existing != null && existing.matches(session.id, startedAtMillis) && existing.activeSinceMillis != null) {
                return@withLock
            }
            val nowMillis = clock.instant().toEpochMilli()
            timerRecord = try {
                draftTimerStore.ensureActive(session.id, startedAtMillis, nowMillis)
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                DraftTimerRecord(
                    sessionId = session.id,
                    startedAtMillis = startedAtMillis,
                    accumulatedMillis = existing?.takeIf { it.matches(session.id, startedAtMillis) }?.accumulatedMillis ?: 0L,
                    activeSinceMillis = nowMillis,
                )
            }
        }
    }

    /** O treino acabou na última série: o tempo para enquanto a pergunta de finalizar está aberta. */
    private suspend fun freezeTimer() {
        try {
            pauseDraftTimer()
        } catch (error: Exception) {
            if (error is CancellationException) throw error
            // Sem gravar a pausa, ao menos o tempo exibido e o salvo ficam parados.
            timerMutex.withLock {
                val nowMillis = clock.millis()
                timerRecord = timerRecord?.let { it.copy(accumulatedMillis = it.elapsedMillis(nowMillis), activeSinceMillis = null) }
            }
            tick()
        }
    }

    private suspend fun resumeTimer() {
        syncDraftTimer(state.value.session)
        if (screenActive) restartTicker() else tick()
    }

    private suspend fun pauseDraftTimer() {
        val session = state.value.session ?: return
        val startedAtMillis = session.startedAt.toEpochMilli()
        timerMutex.withLock {
            val nowMillis = clock.instant().toEpochMilli()
            val paused = draftTimerStore.pause(session.id, startedAtMillis, nowMillis)
            if (paused != null && paused.matches(session.id, startedAtMillis)) {
                timerRecord = paused
            } else {
                val current = timerRecord?.takeIf { it.matches(session.id, startedAtMillis) }
                if (current != null && current.activeSinceMillis != null) {
                    timerRecord = current.copy(
                        accumulatedMillis = current.elapsedMillis(nowMillis),
                        activeSinceMillis = null,
                    )
                }
            }
        }
        tick()
    }

    private suspend fun clearDraftTimer(sessionId: Long) {
        timerTerminated = true
        timerMutex.withLock {
            timerRecord = null
            try {
                draftTimerStore.clearForSession(sessionId)
            } catch (error: Exception) {
                if (error is CancellationException) throw error
            }
        }
    }

    fun setActive(active: Boolean) {
        screenActive = active
        restTimerController.onSessionScreenVisibilityChanged(active)
        ticker?.cancel()
        if (active) {
            restartTicker()
        } else {
            // Segundo plano (ON_STOP), bloqueio de tela ou troca de app não pausa o cronômetro:
            // apenas suspende o ticker visual e persiste alterações pendentes.
            ticker = null
            cancelDebounces()
            viewModelScope.launch(persistenceContext) { mutex.withLock { flush() } }
        }
    }

    private fun restartTicker() {
        ticker?.cancel()
        val initialDelay = tick()
        ticker = viewModelScope.launch(persistenceContext) {
            var nextDelay = initialDelay
            while (isActive) {
                delay(nextDelay)
                nextDelay = tick()
            }
        }
    }

    private fun tick(): Long {
        val nowMillis = clock.millis()
        val session = state.value.session
        var promptNotifications = false
        if (session != null) {
            val setTimer = session.setTimer
            if (setTimer != null) {
                // S16: o cronômetro de série usa o mesmo pipeline (alarme/serviço/som) com término na meta.
                restTimerController.onRestObserved(session.id, session.workoutName,
                    RestTimer(setTimer.startedAt, setTimer.targetReachedAt), com.loggym.domain.rest.TimerKind.SET,
                    session.exercises.firstOrNull { e -> e.sets.any { it.id == setTimer.setId } }?.name)
            } else {
                restTimerController.onRestObserved(session.id, session.workoutName, session.restTimer,
                    if (session.restBetweenSides) com.loggym.domain.rest.TimerKind.SIDES else com.loggym.domain.rest.TimerKind.REST)
            }
            val hasActiveRest = session.restTimer?.let {
                RestTimer.remainingMillis(it.endsAt.toEpochMilli(), nowMillis) > 0L
            } == true
            if (hasActiveRest && restTimerController.shouldRequestNotificationPermission()) {
                restTimerController.onNotificationPermissionRequested()
                promptNotifications = true
            }
        }
        // Derivado do instante persistido: recomposição/retomada não reexibe aviso antigo.
        val restTimer = session?.restTimer
        val endsAtMillis = restTimer?.endsAt?.toEpochMilli()
        val visibleTimerEndsAt = endsAtMillis?.takeIf {
            nowMillis < it + RestTimer.FINISHED_BANNER_DURATION_MILLIS
        }
        val seconds = visibleTimerEndsAt?.let {
            RestTimer.displayRemainingSeconds(endsAtMillis = it, nowMillis = nowMillis)
        }
        val activeTimerRecord = session?.let { activeSession ->
            timerRecord?.takeIf {
                it.matches(activeSession.id, activeSession.startedAt.toEpochMilli())
            }
        }
        val elapsed = activeTimerRecord?.elapsedSeconds(nowMillis) ?: 0L
        state.update {
            it.copy(
                remainingSeconds = seconds,
                setTimerPhase = session?.setTimer?.phase(java.time.Instant.ofEpochMilli(nowMillis)),
                elapsedSeconds = elapsed,
                requestNotificationPermission = it.requestNotificationPermission || promptNotifications,
            )
        }
        val setTimerDelay = session?.setTimer?.nextTickDelayMillis(java.time.Instant.ofEpochMilli(nowMillis))
        return listOfNotNull(computeNextTickDelayMillis(
            restEndsAtMillis = visibleTimerEndsAt,
            activeTimerRecord = activeTimerRecord,
            nowMillis = nowMillis,
        ), setTimerDelay).min().coerceAtLeast(MIN_TICK_DELAY_MILLIS)
    }

    private fun computeNextTickDelayMillis(
        restEndsAtMillis: Long?,
        activeTimerRecord: DraftTimerRecord?,
        nowMillis: Long,
    ): Long {
        val restDelay = restEndsAtMillis?.let {
            RestTimer.nextDisplayTickDelayMillis(
                endsAtMillis = it,
                nowMillis = nowMillis,
                finishedBannerMillis = RestTimer.FINISHED_BANNER_DURATION_MILLIS,
            )
        }
        val elapsedDelay = activeTimerRecord
            ?.takeIf { it.activeSinceMillis != null }
            ?.let { record ->
                val mod = record.elapsedMillis(nowMillis) % DEFAULT_TICK_DELAY_MILLIS
                DEFAULT_TICK_DELAY_MILLIS - mod
            }
        val candidate = listOfNotNull(restDelay, elapsedDelay).minOrNull() ?: DEFAULT_TICK_DELAY_MILLIS
        return candidate.coerceIn(MIN_TICK_DELAY_MILLIS, DEFAULT_TICK_DELAY_MILLIS)
    }

    fun edit(setId: Long, transform: (SetEntry) -> SetEntry) {
        persistence.edit { editNow(setId, null to true, transform) }
    }

    /**
     * S18: digitação em um lado. Nada é confirmado. Com [propagateWeight], a carga vai para o mesmo lado das próximas
     * séries pendentes; um lado oposto ainda sem carga recebe a sugestão.
     */
    fun editSide(setId: Long, side: SetSide, value: SideEntry, propagateWeight: Boolean = false) {
        persistence.edit {
            val (exercise, set) = find(setId) ?: return@edit
            if (!exercise.isUnilateral || set.isConfirmed(side)) return@edit
            val weighted = exercise.trackingType == TrackingType.WEIGHT_REPS
            editNow(setId, side to true) { entry ->
                if (entry.side(side) == value) entry
                else entry.withSide(side, value).let { if (weighted) it.suggestingWeight(side, set.confirmedSide) else it }
            }
            if (propagateWeight && weighted) exercise.sets.filter { it.position > set.position && !it.isConfirmed(side) }.forEach { next ->
                editNow(next.id, side to false) { entry ->
                    if (entry.side(side).weight == value.weight) entry else entry.withSideWeight(side, value.weight, next.confirmedSide)
                }
            }
        }
    }

    /** [origin]: lado editado (nulo na série inteira) e se a edição pode levar à conclusão automática. */
    private fun editNow(setId: Long, origin: Pair<SetSide?, Boolean>, transform: (SetEntry) -> SetEntry) {
        if (!persistence.canEdit || state.value.busy || setId in state.value.autoCompleting || find(setId)?.second?.isCompleted != false) return
        val before = state.value.entries[setId] ?: return
        val edited = transform(before)
        if (edited.copy(revision = before.revision, savedRevision = before.savedRevision, error = before.error) == before) return
        val next = edited.copy(revision = before.revision + 1, error = null)
        if (listOf(next.weight.substringBefore(',').substringBefore('.'), next.reps, next.duration,
                next.weightRight.substringBefore(',').substringBefore('.'), next.repsRight, next.durationRight)
                .any { text -> text.count(Char::isDigit) > 6 }) return
        state.update { it.copy(entries = it.entries + (setId to next)) }
        val (side, mayComplete) = origin
        if (state.value.autoCompleteEnabled && mayComplete) eligible[setId to side] = next.revision else eligible.remove(setId to side)
        debounces.remove(setId)?.cancel()
        debounces[setId] = viewModelScope.launch(persistenceContext) {
            delay(500)
            // Do not cancel an in-flight database transaction when another character is typed.
            debounces.remove(setId)
            mutex.withLock { save(setId) }
        }
    }

    private fun find(id: Long): Pair<SessionExercise, SessionSet>? = state.value.session?.exercises
        ?.firstNotNullOfOrNull { exercise -> exercise.sets.firstOrNull { it.id == id }?.let { exercise to it } }

    private suspend fun save(id: Long): Boolean {
        val (exercise, set) = find(id) ?: return true
        val entry = state.value.entries[id] ?: return true
        if (!entry.dirty || set.isCompleted) return true
        val values = parse(id, entry, exercise.trackingType) ?: return false
        state.update { it.copy(saving = true) }
        return try {
            repository.updateSetValues(id, values)
            acknowledge(id, entry.revision)
            state.update { current -> if (!current.dirty) current.copy(error = null) else current }
            true
        } catch (error: Exception) {
            if (error is CancellationException) throw error
            fail(error)
            false
        } finally { state.update { it.copy(saving = false) } }
    }

    private fun parse(id: Long, entry: SetEntry, type: TrackingType): SetValues? = try {
        entry.values(type)
    } catch (error: IllegalArgumentException) {
        state.update { current -> current.copy(entries = current.entries + (id to entry.copy(error = (error as? SetInputException)?.messageId ?: R.string.invalid_weight))) }
        null
    }

    private fun parseSide(id: Long, entry: SideEntry, type: TrackingType): SideValues? = try {
        entry.values(type)
    } catch (error: IllegalArgumentException) {
        state.update { current -> current.copy(entries = current.entries + (id to (current.entries[id] ?: SetEntry())
            .copy(error = (error as? SetInputException)?.messageId ?: R.string.invalid_weight))) }
        null
    }

    private fun acknowledge(id: Long, revision: Long) {
        state.update { current ->
            val entry = current.entries[id]
            if (entry == null) current else current.copy(entries = current.entries +
                (id to entry.copy(savedRevision = revision)))
        }
    }

    private suspend fun flush(): Boolean {
        var ok = true
        for (id in state.value.entries.keys.toList()) if (!save(id)) ok = false
        return ok
    }

    private fun cancelDebounces() { debounces.values.forEach { it.cancel() }; debounces.clear() }

    private fun operation(block: suspend () -> Unit) {
        if (!persistence.canEdit || state.value.busy || state.value.exitReady) return
        state.update { it.copy(busy = true, error = null) }
        persistence.command(viewModelScope, persistenceContext) {
            try { mutex.withLock { block() } }
            catch (error: Exception) {
                if (error is CancellationException) throw error
                fail(error)
            } finally { state.update { it.copy(busy = false) } }
        } ?: state.update { it.copy(busy = false) }
    }

    private fun fail(error: Exception) { state.update { it.copy(error = R.string.session_save_error) } }

    fun toggle(id: Long) {
        if (id in state.value.autoCompleting) return
        invalidateAutomatic(listOf(id))
        operation {
        debounces.remove(id)?.cancel()
        val (exercise, set) = find(id) ?: return@operation
        val entry = state.value.entries[id] ?: return@operation
        val values = parse(id, entry, exercise.trackingType) ?: return@operation
        repository.saveSetAndSetCompleted(id, values, !set.isCompleted)
        acknowledge(id, entry.revision)
        showSaved(id, values, completed = !set.isCompleted,
            message = if (!set.isCompleted && values.isIncomplete(exercise.trackingType)) R.string.incomplete_set_warning else null)
        }
    }

    /**
     * S18: confirma um lado, com [value] (folha de edição) ou com o que já está no bloco (toque rápido). O repositório
     * grava confirmação, carga das próximas séries e descanso em uma só operação; repetir o toque não tem efeito.
     */
    fun confirmSide(id: Long, side: SetSide, value: SideEntry? = null, propagateWeight: Boolean = false) {
        if (id in state.value.autoCompleting) return
        invalidateAutomatic(listOf(id))
        operation {
            val (exercise, set) = find(id) ?: return@operation
            if (!exercise.isUnilateral || set.isConfirmed(side)) return@operation
            val text = value ?: state.value.entries[id]?.side(side) ?: return@operation
            val values = parseSide(id, text, exercise.trackingType) ?: return@operation
            commitSide(exercise, id, side, text, values, propagateWeight)
        }
    }

    private suspend fun commitSide(exercise: SessionExercise, id: Long, side: SetSide, text: SideEntry, values: SideValues,
        propagateWeight: Boolean) {
        state.update { current ->
            val entry = current.entries[id] ?: return@update current
            if (entry.side(side) == text) current else current.copy(entries = current.entries +
                (id to entry.withSide(side, text).copy(revision = entry.revision + 1, error = null)))
        }
        // Grava antes o que estiver digitado no outro lado e nas demais séries; texto inválido ali não impede este lado.
        exercise.sets.forEach { debounces.remove(it.id)?.cancel(); save(it.id) }
        repository.confirmSide(id, side, values, propagateWeight)
        showCommitted()
        state.update { it.copy(message = if (values.isIncomplete(exercise.trackingType)) R.string.incomplete_set_warning else null) }
    }

    /** S18: corrige um lado já confirmado; o outro lado e os valores continuam. */
    fun unconfirmSide(id: Long, side: SetSide) {
        if (id in state.value.autoCompleting) return
        invalidateAutomatic(listOf(id))
        operation {
            repository.unconfirmSide(id, side)
            showCommitted()
        }
    }

    /** Lê o treino após o commit: carga propagada e descanso aparecem já; texto ainda inválido não se perde. */
    private suspend fun showCommitted() {
        val session = repository.observeDraft().first() ?: return
        state.update { current ->
            current.copy(session = session, entries = session.exercises.flatMap { it.sets }.associate { set ->
                val entry = current.entries[set.id]
                set.id to when {
                    entry == null -> SetEntry.from(set)
                    entry.dirty -> entry
                    else -> SetEntry.from(set).copy(revision = entry.revision, savedRevision = entry.savedRevision)
                }
            })
        }
        if (screenActive) restartTicker() else tick()
    }

    fun add(exerciseId: Long) = operation {
        cancelDebounces()
        if (flush()) repository.addSet(exerciseId)
    }

    fun remove(id: Long) {
        if (id in state.value.autoCompleting) return
        operation {
        invalidateAutomatic(listOf(id))
        debounces.remove(id)?.cancel()
        if (repository.removeSet(id)) state.update { it.copy(entries = it.entries - id) }
        }
    }

    fun reorderExercises(orderedIds: List<Long>) {
        val current = state.value.session ?: return
        val existingIds = current.exercises.map { it.id }
        if (orderedIds == existingIds || orderedIds.size != existingIds.size || orderedIds.toSet() != existingIds.toSet()) return
        operation {
            val session = state.value.session ?: return@operation
            // Recusa do repositório também é falha: a tela volta à ordem gravada e avisa.
            check(repository.reorderExercises(session.id, orderedIds)) { "Ordem recusada." }
            val byId = session.exercises.associateBy { it.id }
            val reordered = orderedIds.mapIndexedNotNull { index, id -> byId[id]?.copy(position = index) }
            if (reordered.size == session.exercises.size) {
                state.update { it.copy(session = it.session?.copy(exercises = reordered)) }
            }
        }
    }

    fun moveExercise(exerciseId: Long, delta: Int) {
        val exercises = state.value.session?.exercises ?: return
        val from = exercises.indexOfFirst { it.id == exerciseId }
        val to = from + delta
        if (from < 0 || to !in exercises.indices) return
        val ids = exercises.map { it.id }.toMutableList()
        ids.add(to, ids.removeAt(from))
        reorderExercises(ids)
    }

    fun skipRest() = operation {
        val session = state.value.session ?: return@operation
        val nowMillis = clock.millis()
        val hadActiveRest = session.restTimer?.let {
            RestTimer.remainingMillis(it.endsAt.toEpochMilli(), nowMillis) > 0L
        } == true || (state.value.remainingSeconds ?: 0L) > 0L
        repository.skipRest(session.id)
        state.update {
            it.copy(
                session = it.session?.copy(restTimer = null),
                remainingSeconds = null,
                message = if (hadActiveRest) R.string.rest_skipped_feedback else it.message,
            )
        }
    }

    /** 0.6.1: anotação do exercício neste treino; texto em branco apaga. */
    fun saveNote(id: Long, note: String) = operation {
        check(repository.setExerciseNote(id, note.trim().ifEmpty { null })) { "Exercício não encontrado." }
    }

    fun requestClearExercise(id: Long) {
        if (persistence.canEdit && !state.value.busy && state.value.session?.exercises?.any { it.id == id } == true) {
            invalidateAutomatic(state.value.session!!.exercises.first { it.id == id }.sets.map { it.id })
            state.update { it.copy(dialog = SessionDialog.CLEAR_EXERCISE, clearExerciseId = id, error = null) }
        }
    }
    fun confirmClearExercise() = operation {
        val id = state.value.clearExerciseId ?: return@operation
        val exercise = state.value.session?.exercises?.firstOrNull { it.id == id } ?: return@operation
        val setIds = exercise.sets.map { it.id }.toSet()
        invalidateAutomatic(setIds)
        setIds.forEach { debounces.remove(it)?.cancel() }
        // Nenhuma emissão anterior ao commit poderá repor checks ou valores apagados.
        observing?.cancelAndJoin()
        observing = null
        try {
            check(repository.clearExerciseSets(id)) { "O exercício não pertence a um rascunho." }
            state.update { current ->
                current.copy(
                    session = current.session?.copy(exercises = current.session.exercises.map { ex ->
                        if (ex.id != id) ex else ex.copy(sets = ex.sets.map { it.copy(
                            weightKg = null, reps = null, durationSeconds = null, isCompleted = false, sidesSplit = false,
                            weightKgRight = null, repsRight = null, durationSecondsRight = null, confirmedSide = null) })
                    }),
                    entries = current.entries.mapValues { (setId, entry) ->
                        if (setId !in setIds) entry else SetEntry(revision = entry.revision + 1, savedRevision = entry.revision + 1)
                    },
                    dialog = null, clearExerciseId = null, error = null, message = R.string.exercise_cleared,
                )
            }
        } finally { observe() }
    }

    fun requestRemoveExercise(id: Long) {
        if (persistence.canEdit && !state.value.busy && state.value.session?.exercises?.any { it.id == id } == true) {
            invalidateAutomatic(state.value.session!!.exercises.first { it.id == id }.sets.map { it.id })
            state.update {
                it.copy(
                    dialog = SessionDialog.REMOVE_EXERCISE,
                    clearExerciseId = null,
                    removeExerciseId = id,
                    error = null,
                )
            }
        }
    }

    fun confirmRemoveExercise() = operation {
        val session = state.value.session ?: return@operation
        val id = state.value.removeExerciseId ?: return@operation
        val exercise = session.exercises.firstOrNull { it.id == id } ?: return@operation
        val setIds = exercise.sets.map { it.id }.toSet()
        invalidateAutomatic(setIds)
        setIds.forEach { debounces.remove(it)?.cancel() }
        // Nenhuma emissão anterior ao commit poderá restaurar o exercício removido.
        observing?.cancelAndJoin()
        observing = null
        try {
            check(repository.removeSessionExercise(session.id, id)) { "O exercício não pertence a um rascunho." }
            state.update { current ->
                val remaining = current.session?.exercises
                    ?.filterNot { it.id == id }
                    ?.mapIndexed { index, item -> item.copy(position = index) }
                    .orEmpty()
                val updatedSession = current.session?.copy(
                    exercises = remaining,
                    restTimer = if (remaining.isEmpty()) null else current.session.restTimer,
                )
                current.copy(
                    session = updatedSession,
                    entries = current.entries - setIds,
                    remainingSeconds = if (remaining.isEmpty()) null else current.remainingSeconds,
                    dialog = null,
                    removeExerciseId = null,
                    error = null,
                    message = R.string.session_exercise_removed,
                )
            }
        } finally { observe() }
    }
    fun back() = operation {
        cancelDebounces()
        if (flush()) {
            timerPausedForExit = true
            try {
                pauseDraftTimer()
                state.update { it.copy(exitReady = true, exitOutcome = SessionExitOutcome.BACK) }
            } catch (error: Throwable) {
                timerPausedForExit = false
                throw error
            }
        }
    }
    fun retry() {
        if (state.value.session == null || observationFailed) { state.update { it.copy(isLoading = true, error = null) }; observe() }
        else operation { cancelDebounces(); flush() }
    }
    fun requestFinish() = operation {
        cancelDebounces()
        if (!flush()) return@operation
        val session = state.value.session ?: return@operation
        if (session.completedSetCount == 0) {
            state.update { it.copy(message = R.string.session_empty_warning) }
        } else if (session.pendingSetCount > 0 || state.value.incompleteCount > 0) {
            state.update { it.copy(dialog = SessionDialog.FINISH, finishAsPartial = false) }
        } else finish()
    }
    private suspend fun finish() {
        val id = state.value.session?.id ?: return
        if (!flush()) return
        // Treino completo é salvo com o tempo do cronômetro, o mesmo mostrado na tela.
        val session = state.value.session
        val recorded = if (state.value.allDone && session != null) {
            timerRecord?.takeIf { it.matches(id, session.startedAt.toEpochMilli()) }?.elapsedSeconds(clock.millis())
        } else null
        when (repository.finishSession(id, partial = state.value.finishAsPartial, durationSeconds = recorded)) {
            FinishSessionResult.Finished -> {
                clearDraftTimer(id)
                state.update { it.copy(exitReady = true, exitOutcome = SessionExitOutcome.FINISHED, dialog = null, finishedSessionId = id, celebrate = false) }
            }
            FinishSessionResult.NoCompletedSets -> state.update { it.copy(message = R.string.session_mark_one, dialog = null) }
            FinishSessionResult.NotADraft -> error("O treino não está mais em andamento.")
        }
    }
    fun confirmFinish() = operation { cancelDebounces(); finish() }
    /** S16: toque numa série de tempo pendente inicia o cronômetro (salva antes o que estiver digitado). */
    fun startSetTimer(setId: Long, side: SetSide? = null) = operation {
        cancelDebounces()
        if (!flush()) return@operation
        repository.startSetTimer(setId, side)
    }
    fun stopSetTimer() = operation {
        val session = state.value.session ?: return@operation
        repository.stopSetTimer(session.id)
        // O tempo registrado não vem de digitação: atualiza o texto dos blocos.
        showCommitted()
    }
    fun cancelSetTimer() = operation {
        val session = state.value.session ?: return@operation
        repository.cancelSetTimer(session.id)
    }
    /** "Continuar treinando": o tempo volta a contar de onde parou. */
    fun dismissCelebration() {
        if (!state.value.celebrate) return
        state.update { it.copy(celebrate = false) }
        viewModelScope.launch(persistenceContext) { resumeTimer() }
    }
    fun setFinishAsPartial(partial: Boolean) { if (!state.value.busy) state.update { it.copy(finishAsPartial = partial) } }
    fun requestDiscard() { if (!state.value.busy) state.update { it.copy(dialog = SessionDialog.DISCARD) } }
    fun dismissDialog() {
        if (!state.value.busy) state.update { it.copy(dialog = null, clearExerciseId = null, removeExerciseId = null) }
    }
    fun confirmDiscard() = operation {
        cancelDebounces()
        val id = state.value.session?.id ?: return@operation
        check(repository.discardSession(id)) { "O treino não está mais em andamento." }
        clearDraftTimer(id)
        state.update { it.copy(entries = emptyMap(), dialog = null, exitReady = true, exitOutcome = SessionExitOutcome.DISCARDED) }
    }
    fun messageShown(shownMessage: Int? = null) {
        state.update { current ->
            if (shownMessage == null || current.message == shownMessage) current.copy(message = null) else current
        }
    }

    companion object {
        private const val MIN_TICK_DELAY_MILLIS = 16L
        private const val DEFAULT_TICK_DELAY_MILLIS = 1_000L
        private const val KEY_PICKER_OPEN = "sessionPickerOpen"
        private const val KEY_PICKER_QUERY = "sessionPickerQuery"
        private const val KEY_PICKER_REPLACING = "sessionPickerReplacing"
        private const val KEY_PICKER_SUSPENDED = "sessionPickerSuspended"
        private const val KEY_PICKER_CREATED = "sessionPickerCreated"
        private const val KEY_PICKER_INDEX = "sessionPickerIndex"
        private const val KEY_PICKER_OFFSET = "sessionPickerOffset"
    }
}
