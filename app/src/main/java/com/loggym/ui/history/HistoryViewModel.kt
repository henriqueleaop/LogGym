package com.loggym.ui.history

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.loggym.ui.exercises.picker.ExerciseLibrary
import com.loggym.ui.exercises.picker.ExercisePicker
import com.loggym.ui.exercises.picker.ExercisePickerState
import com.loggym.ui.exercises.picker.PickerRules
import com.loggym.ui.exercises.picker.observeLibrary
import com.loggym.R
import com.loggym.domain.backup.PersistenceCoordinator
import com.loggym.domain.logic.HistoryExerciseTotals
import com.loggym.domain.logic.HistoryFilter
import com.loggym.domain.logic.HistoryFilterResult
import com.loggym.domain.logic.HistoryPeriod
import com.loggym.domain.logic.TrainingDayStatus
import com.loggym.domain.logic.TrainingDays
import com.loggym.domain.model.Exercise
import com.loggym.domain.model.MuscleGroupId
import com.loggym.domain.model.Session
import com.loggym.domain.model.SessionStatus
import com.loggym.domain.model.SessionSummary
import com.loggym.domain.model.performedExercises
import com.loggym.domain.model.WeekStart
import com.loggym.domain.repository.ExerciseRepository
import com.loggym.domain.repository.SessionRepository
import com.loggym.domain.repository.UserPreferencesRepository
import com.loggym.ui.util.UiOperation
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import javax.inject.Inject

/**
 * S15: histórico navegado por mês. O calendário mostra os dias treinados; a lista exibe os treinos do mês
 * visível ou, com um dia selecionado, apenas os daquele dia.
 */
data class HistoryUiState(
    val isLoading: Boolean = true,
    val sessions: List<SessionSummary> = emptyList(),
    val failed: Boolean = false,
    val today: LocalDate = LocalDate.of(1970, 1, 1),
    val weekStart: WeekStart = WeekStart.DEFAULT,
    val month: YearMonth = YearMonth.from(LocalDate.of(1970, 1, 1)),
    val monthRange: ClosedRange<YearMonth> = month..month,
    val days: Map<LocalDate, TrainingDayStatus> = emptyMap(),
    /** S16: cor (índice) da divisão principal de cada dia treinado. */
    val dayColors: Map<LocalDate, Int> = emptyMap(),
    /** UX-FB-36: cor e nome das divisões do mês visível. */
    val legend: List<Pair<Int, String>> = emptyList(),
    val selectedDate: LocalDate? = null,
    val visible: List<SessionSummary> = emptyList(),
    /** Mês do treino mais recente, oferecido quando o mês visível está vazio. */
    val latestMonth: YearMonth? = null,
    /** UX-FB-09: com filtro ativo, [filtered] substitui o calendário e a lista do mês. */
    val filter: HistoryFilter = HistoryFilter(),
    val filtered: HistoryFilterResult? = null,
    val exerciseOptions: List<Pair<Long, String>> = emptyList(),
    val workoutOptions: List<String> = emptyList(),
    /** Grupos com participação em algum treino: mantêm no filtro os arquivados que ainda têm registros. */
    val usedGroups: Set<MuscleGroupId> = emptySet(),
)

private val PtBrCollator: Comparator<String> = java.text.Collator.getInstance(java.util.Locale.forLanguageTag("pt-BR"))
    .let { collator -> Comparator { a, b -> collator.compare(a, b) } }

/** Ações secundárias sobre um treino concluído, compartilhadas por lista e detalhe. */
sealed interface HistorySessionDialog {
    data class ConfirmDelete(val session: SessionSummary) : HistorySessionDialog
}

private const val KEY_MONTH = "historyMonth"
private const val KEY_DAY = "historyDay"
private const val KEY_FILTER = "historyFilter"

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val repository: SessionRepository,
    private val savedState: SavedStateHandle,
    private val clock: Clock,
    private val zone: ZoneId,
    persistence: PersistenceCoordinator,
    preferences: UserPreferencesRepository,
    muscleGroups: com.loggym.domain.repository.MuscleGroupRepository,
) : ViewModel() {
    private val operations = UiOperation(viewModelScope, persistence)
    val busy = operations.busy
    val operationFailed = operations.failed
    fun dismissError() = operations.dismissError()

    init {
        // Aberto por um músculo das Estatísticas: começa no mesmo grupo e período. Quem limpar os filtros não os vê voltar.
        val group = savedState.get<String>("groupKey")?.let(MuscleGroupId::parse)
        if (group != null && KEY_FILTER !in savedState) setFilter(HistoryFilter(HistoryPeriod.CUSTOM, LocalDate.parse(savedState["from"]),
            LocalDate.parse(savedState["to"]), group, includePartials = true))
    }

    private val refresh = MutableStateFlow(0)
    private val month = savedState.getStateFlow<String?>(KEY_MONTH, null)
    private val day = savedState.getStateFlow<String?>(KEY_DAY, null)

    private val _dialog = MutableStateFlow<HistorySessionDialog?>(null)
    val dialog: StateFlow<HistorySessionDialog?> = _dialog.asStateFlow()
    private val _message = MutableStateFlow<Int?>(null)
    val message: StateFlow<Int?> = _message.asStateFlow()

    private val filter: StateFlow<HistoryFilter> = savedState.getStateFlow<ArrayList<String?>?>(KEY_FILTER, null)
        .map(::decodeFilter).stateIn(viewModelScope, SharingStarted.Eagerly, decodeFilter(savedState[KEY_FILTER]))

    private class Loaded(val sessions: List<SessionSummary>, val exercises: List<HistoryExerciseTotals>, val weekStart: WeekStart,
        val hierarchy: com.loggym.domain.model.MuscleHierarchy)

    private val history: Flow<Result<Loaded>?> = refresh.flatMapLatest {
        combine(repository.observeHistory(), repository.observeHistoryExercises(),
            preferences.settings.map { it.weekStart }.distinctUntilChanged(),
            muscleGroups.observeCustom().map { com.loggym.domain.model.MuscleHierarchy(it) }, ::Loaded)
            .map<Loaded, Result<Loaded>?> { Result.success(it) }
            // Ao voltar de um treino, a última lista fica à vista enquanto é refeita: passar por "carregando" perderia a rolagem.
            .onStart { if (uiState.value.let { it.isLoading || it.failed }) emit(null) }
            .catch { emit(Result.failure(it)) }
    }

    val uiState: StateFlow<HistoryUiState> = combine(history, month, day, filter) { result, monthKey, dayKey, filter ->
        val today = LocalDate.now(clock.withZone(zone))
        when {
            result == null -> HistoryUiState(today = today, month = YearMonth.from(today))
            result.isFailure -> HistoryUiState(isLoading = false, failed = true, today = today, month = YearMonth.from(today))
            else -> build(result.getOrThrow(), today, monthKey, dayKey, filter)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HistoryUiState())

    private fun build(loaded: Loaded, today: LocalDate, monthKey: String?, dayKey: String?, filter: HistoryFilter): HistoryUiState {
        val sessions = loaded.sessions
        val range = TrainingDays.monthRange(sessions, today, zone)
        val requested = monthKey?.let { runCatching { YearMonth.parse(it) }.getOrNull() } ?: YearMonth.from(today)
        val visibleMonth = requested.coerceIn(range.start, range.endInclusive)
        val days = TrainingDays.statuses(sessions, zone)
        val details = TrainingDays.details(sessions, zone)
        // Um dia excluído (ou fora do mês) deixa de filtrar a lista.
        val selected = dayKey?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            ?.takeIf { it in days && YearMonth.from(it) == visibleMonth }
        val visible = if (selected != null) TrainingDays.onDay(sessions, selected, zone)
            else TrainingDays.inMonth(sessions, visibleMonth, zone)
        return HistoryUiState(
            isLoading = false,
            sessions = sessions,
            today = today,
            weekStart = loaded.weekStart,
            month = visibleMonth,
            monthRange = range,
            days = days,
            dayColors = details.mapValues { it.value.color },
            legend = TrainingDays.legend(details.filterKeys { YearMonth.from(it) == visibleMonth }.values),
            selectedDate = selected,
            visible = visible,
            latestMonth = sessions.firstOrNull()?.let { YearMonth.from(TrainingDays.dayOf(it.startedAt, zone)) },
            filter = filter,
            filtered = if (filter.isActive) filter.apply(sessions, loaded.exercises, today, zone, loaded.weekStart, loaded.hierarchy) else null,
            // Do mais recente ao mais antigo: vale o último nome usado.
            exerciseOptions = loaded.exercises.filter { it.exerciseId != null && it.completedSets > 0 }.distinctBy { it.exerciseId }
                .map { it.exerciseId!! to it.exerciseName }.sortedWith(compareBy(PtBrCollator) { it.second }),
            workoutOptions = sessions.map { it.workoutName }.distinct().sortedWith(PtBrCollator),
            usedGroups = loaded.exercises.flatMapTo(HashSet()) { loaded.hierarchy.contributing(it.muscles) },
        )
    }

    fun retry() { refresh.update { it + 1 } }

    fun showMonth(target: YearMonth) {
        val range = uiState.value.monthRange
        savedState[KEY_MONTH] = target.coerceIn(range.start, range.endInclusive).toString()
        savedState[KEY_DAY] = null
    }

    fun goToToday() = showMonth(YearMonth.from(uiState.value.today))

    /** Tocar no dia selecionado limpa o filtro; dias sem treino não filtram. */
    fun selectDate(date: LocalDate) {
        val state = uiState.value
        if (date !in state.days) return
        savedState[KEY_MONTH] = YearMonth.from(date).toString()
        savedState[KEY_DAY] = if (state.selectedDate == date) null else date.toString()
    }

    /** Vindo do mapa de frequência; [build] ignora o dia se ele não tiver treino. */
    fun openDate(date: LocalDate) {
        clearFilter()
        savedState[KEY_MONTH] = YearMonth.from(date).toString()
        savedState[KEY_DAY] = date.toString()
    }

    fun setFilter(filter: HistoryFilter) { savedState[KEY_FILTER] = encodeFilter(filter) }
    fun clearFilter() { savedState[KEY_FILTER] = null }

    private fun decodeFilter(saved: ArrayList<String?>?): HistoryFilter = saved?.takeIf { it.size == 7 }?.let {
        runCatching {
            HistoryFilter(it[0]?.let(HistoryPeriod::valueOf), it[1]?.let(LocalDate::parse), it[2]?.let(LocalDate::parse),
                it[3]?.let(MuscleGroupId::parse), it[4]?.toLong(), it[5], it[6].toBoolean())
        }.getOrNull()
    } ?: HistoryFilter()

    fun clearDate() { savedState[KEY_DAY] = null }

    fun togglePartial(session: SessionSummary) {
        operations.launch {
            check(repository.setSessionPartial(session.id, !session.isPartial))
            repository.forgetDeletedSession()
            showMessage(if (session.isPartial) R.string.history_marked_complete else R.string.history_marked_partial)
        }
    }

    fun requestDelete(session: SessionSummary) { if (!busy.value) _dialog.value = HistorySessionDialog.ConfirmDelete(session) }
    fun dismissDialog() { if (!busy.value) _dialog.value = null }

    fun confirmDelete() {
        val target = (_dialog.value as? HistorySessionDialog.ConfirmDelete)?.session ?: return
        operations.launch {
            check(repository.deleteCompletedSession(target.id))
            _dialog.value = null
            showMessage(R.string.history_deleted)
        }
    }

    private val _messageCount = MutableStateFlow(0)
    /** Muda a cada aviso, inclusive repetido: uma segunda exclusão reinicia o prazo para desfazer. */
    val messageCount: StateFlow<Int> = _messageCount.asStateFlow()

    fun showMessage(messageRes: Int) { _message.value = messageRes; _messageCount.update { it + 1 } }

    /** Chamado quando o aviso some: a partir daí a exclusão é definitiva. */
    fun messageShown() { _message.value = null; repository.forgetDeletedSession() }

    fun undoDelete() {
        _message.value = null
        operations.launch { showMessage(if (repository.undoDeleteCompletedSession()) R.string.history_restored else R.string.history_restore_failed) }
    }
}

/** Lista de textos: cabe no estado salvo sem depender da serialização da classe. Nulo quando nada é filtrado. */
private fun encodeFilter(filter: HistoryFilter): ArrayList<String?>? = if (!filter.isActive) null else arrayListOf(
    filter.period?.name, filter.from?.toString(), filter.to?.toString(), filter.group?.key,
    filter.exerciseId?.toString(), filter.workoutName, filter.includePartials.toString())

data class HistoryDetailUiState(
    val isLoading: Boolean = true,
    val session: Session? = null,
    val failed: Boolean = false,
    /** UX-FB-35: séries previstas e feitas; nulo quando o treino não tem o planejado. */
    val adherence: com.loggym.domain.logic.SessionAdherence? = null,
    /** S15: verdadeiro após excluir; a tela volta à lista. */
    val deleted: Boolean = false,
)

/** S15: diálogos e folhas do modo de edição do treino concluído. */
sealed interface HistoryEditDialog {
    data object Times : HistoryEditDialog
    data class EditSet(val setId: Long, val error: Int? = null) : HistoryEditDialog
    /** 0.6.1: anotação do exercício. */
    data class Note(val sessionExerciseId: Long) : HistoryEditDialog
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HistoryDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: SessionRepository,
    exercises: ExerciseRepository,
    persistence: PersistenceCoordinator,
    preferences: UserPreferencesRepository,
    private val clock: Clock,
    private val zone: ZoneId,
) : ViewModel() {
    /** Para o seletor de datas. */
    val weekStart: StateFlow<WeekStart> = preferences.settings.map { it.weekStart }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WeekStart.DEFAULT)
    val today: LocalDate get() = LocalDate.now(clock.withZone(zone))
    private val sessionId: Long = checkNotNull(savedStateHandle["sessionId"])
    private val operations = UiOperation(viewModelScope, persistence)
    val busy = operations.busy
    val operationFailed = operations.failed
    fun dismissError() = operations.dismissError()

    private val refresh = MutableStateFlow(0)
    private val deleted = MutableStateFlow(false)
    private val _confirmDelete = MutableStateFlow(false)
    val confirmDelete: StateFlow<Boolean> = _confirmDelete.asStateFlow()

    /** S15: modo de edição (horários e séries); cada alteração é gravada imediatamente. */
    val editing: StateFlow<Boolean> = savedStateHandle.getStateFlow("historyEditing", false)
    private val handle = savedStateHandle
    private val _editDialog = MutableStateFlow<HistoryEditDialog?>(null)
    val editDialog: StateFlow<HistoryEditDialog?> = _editDialog.asStateFlow()
    private val _message = MutableStateFlow<Int?>(null)
    val message: StateFlow<Int?> = _message.asStateFlow()
    fun messageShown() { _message.value = null }

    val uiState: StateFlow<HistoryDetailUiState> = combine(refresh.flatMapLatest {
        repository.observeSession(sessionId).map { session ->
            // Uma rota restaurada não pode expor um rascunho como histórico (RF-117).
            val completed = session?.takeIf { it.status == SessionStatus.COMPLETED }
            HistoryDetailUiState(isLoading = false, session = completed, adherence = completed?.let {
                com.loggym.domain.logic.PlanAdherence.ofSession(sessionId, repository.getPlannedExercises(sessionId), it.performedExercises())
            })
        }.onStart { emit(HistoryDetailUiState()) }
            .catch { emit(HistoryDetailUiState(isLoading = false, failed = true)) }
    }, deleted) { state, isDeleted -> state.copy(deleted = isDeleted) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HistoryDetailUiState())

    fun retry() { refresh.update { it + 1 } }

    fun togglePartial() {
        val session = uiState.value.session ?: return
        operations.launch { check(repository.setSessionPartial(session.id, !session.isPartial)) }
    }

    fun requestDelete() { if (!busy.value && uiState.value.session != null) _confirmDelete.value = true }
    fun dismissDelete() { if (!busy.value) _confirmDelete.value = false }

    fun confirmDelete() {
        operations.launch {
            check(repository.deleteCompletedSession(sessionId))
            _confirmDelete.value = false
            deleted.value = true
        }
    }

    private val libraryRefresh = MutableStateFlow(0)
    private val _libraryFailed = MutableStateFlow(false)
    val libraryFailed: StateFlow<Boolean> = _libraryFailed.asStateFlow()
    /** UX-FB-30: a mesma escolha do plano, sem a meta. */
    val picker = ExercisePicker(savedStateHandle)
    val library: StateFlow<ExerciseLibrary> = libraryRefresh.flatMapLatest {
        exercises.observeLibrary().onStart { _libraryFailed.value = false }.catch { _libraryFailed.value = true; emit(ExerciseLibrary()) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ExerciseLibrary())
    fun retryLibrary() { libraryRefresh.update { it + 1 } }

    /** Adiciona ao treino ou, com [replacingId], corrige qual exercício foi feito. */
    fun openPicker(replacingId: Long? = null) { if (!busy.value && editing.value) picker.open(replacingId = replacingId) }
    fun openVariationPicker(replacingId: Long) {
        val exerciseId = uiState.value.session?.exercises?.firstOrNull { it.id == replacingId }?.exerciseId
        val exercise = library.value.exercises.firstOrNull { it.id == exerciseId } ?: return openPicker(replacingId)
        if (!busy.value && editing.value) picker.openVariation(exercise, library.value, replacingId = replacingId)
    }

    /** Trocar corrige a identidade e mantém as séries: só faz sentido com o mesmo tipo de registro. */
    fun pickerRules(pick: ExercisePickerState, session: Session?): PickerRules {
        val replaced = pick.replacingId?.let { id -> session?.exercises?.firstOrNull { it.id == id } }
        return PickerRules(replaced?.name, replaced?.exerciseId, requiredType = replaced?.trackingType, withTarget = false)
    }

    fun confirmPick() {
        val pick = picker.state.value ?: return
        if (busy.value) return
        val picked = picker.confirm(library.value, pickerRules(pick, uiState.value.session)) ?: return
        operations.launch {
            if (pick.replacingId != null) check(repository.replaceCompletedExercise(pick.replacingId, picked.choice))
            // Abre a série vazia para preencher em seguida.
            else _editDialog.value = HistoryEditDialog.EditSet(checkNotNull(repository.addCompletedExercise(sessionId, picked.choice)))
            picker.close()
        }
    }

    fun move(sessionExerciseId: Long, offset: Int) {
        if (!editing.value) return
        val ids = uiState.value.session?.exercises?.map { it.id }?.toMutableList() ?: return
        val from = ids.indexOf(sessionExerciseId)
        if (from < 0 || from + offset !in ids.indices) return
        ids.add(from + offset, ids.removeAt(from))
        operations.launch { check(repository.reorderCompletedExercises(sessionId, ids)) }
    }

    fun startEditing() { if (uiState.value.session != null) handle["historyEditing"] = true }
    fun stopEditing() { if (!busy.value) { handle["historyEditing"] = false; _editDialog.value = null; notebook.close() } }

    fun openTimes() { if (!busy.value && editing.value) _editDialog.value = HistoryEditDialog.Times }
    fun openSet(setId: Long) { if (!busy.value && editing.value) _editDialog.value = HistoryEditDialog.EditSet(setId) }
    /** UX-FB-24: o caderninho abre também fora do modo de edição, só para leitura. */
    fun openNote(sessionExerciseId: Long) { if (!busy.value) _editDialog.value = HistoryEditDialog.Note(sessionExerciseId) }
    val notebook = com.loggym.ui.components.ExerciseNotesLoader(viewModelScope, repository)
    fun saveNote(sessionExerciseId: Long, note: String) {
        if (!editing.value) return
        operations.launch {
            check(repository.setExerciseNote(sessionExerciseId, note.trim().ifEmpty { null }))
            _editDialog.value = null
            notebook.close()
        }
    }
    fun dismissEditDialog() { if (!busy.value) { _editDialog.value = null; notebook.close() } }

    /** O término anterior ao início é rejeitado na UI (que ajusta para o dia seguinte) e no repositório. */
    fun saveTimes(startedAt: java.time.Instant, finishedAt: java.time.Instant) {
        if (finishedAt.isBefore(startedAt)) { _message.value = R.string.history_edit_times_invalid; return }
        operations.launch {
            check(repository.updateCompletedSessionTimes(sessionId, startedAt, finishedAt))
            _editDialog.value = null
        }
    }

    fun saveSet(setId: Long, weight: String, reps: String, duration: String) =
        saveSet(setId, com.loggym.ui.session.SetEntry(weight, reps, duration))

    /** S16: inclui carga opcional em tempo e valores por lado no unilateral. */
    fun saveSet(setId: Long, entry: com.loggym.ui.session.SetEntry) {
        val exercise = uiState.value.session?.exercises?.firstOrNull { e -> e.sets.any { it.id == setId } } ?: return
        val values = try {
            entry.copy(sidesSplit = entry.sidesSplit && exercise.isUnilateral).values(exercise.trackingType)
        } catch (error: IllegalArgumentException) {
            _editDialog.value = HistoryEditDialog.EditSet(setId,
                (error as? com.loggym.ui.session.SetInputException)?.messageId ?: R.string.invalid_weight)
            return
        }
        operations.launch {
            check(repository.updateCompletedSet(setId, values))
            _editDialog.value = null
        }
    }

    fun addSet(sessionExerciseId: Long) {
        if (!editing.value) return
        operations.launch { checkNotNull(repository.addCompletedSet(sessionExerciseId)) }
    }

    fun removeSet(setId: Long) {
        operations.launch {
            if (repository.removeCompletedSet(setId)) _editDialog.value = null
            else _message.value = R.string.history_edit_last_set
        }
    }
}
