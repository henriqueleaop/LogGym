package com.loggym.ui.plans

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.loggym.domain.backup.PersistenceCoordinator
import com.loggym.domain.model.Exercise
import com.loggym.domain.model.ExerciseTarget
import com.loggym.domain.model.InputRules
import com.loggym.domain.model.Plan
import com.loggym.domain.model.Session
import com.loggym.domain.model.SessionStatus
import com.loggym.domain.model.Workout
import com.loggym.domain.model.WorkoutExercise
import com.loggym.domain.repository.ExerciseRepository
import com.loggym.domain.repository.PlanRepository
import com.loggym.domain.repository.SessionRepository
import com.loggym.ui.util.UiOperation
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import javax.inject.Inject

/** UX-FB-26: divisão movida, já gravada na nova [position] (1 = primeira); [serial] distingue movimentos seguidos. */
data class MovedWorkout(val id: Long, val position: Int, val serial: Long)

/** UX-FB-32: resultado de mover um exercício, mostrado e anunciado uma vez. */
data class MoveExerciseNotice(val exerciseName: String, val workoutName: String, val moved: Boolean, val serial: Long)

sealed interface PlanEditorUiState {
    data object Failed : PlanEditorUiState

    data object Loading : PlanEditorUiState

    /** O plano foi excluído enquanto o editor estava aberto. */
    data object NotFound : PlanEditorUiState

    data class Loaded(val plan: Plan) : PlanEditorUiState
}

/** Alteração salva no plano que pode ser replicada opcionalmente ao rascunho da mesma divisão (UX-FB-05). */
sealed interface DraftSyncChange {
    data class AddExercise(
        val exerciseId: Long,
        val exerciseName: String,
        val target: ExerciseTarget,
    ) : DraftSyncChange

    data class UpdateExerciseTarget(
        val exerciseId: Long,
        val exerciseName: String,
        val target: ExerciseTarget,
    ) : DraftSyncChange

    data class RemoveExercise(
        val exerciseId: Long,
        val exerciseName: String,
        val completedSetsCount: Int,
    ) : DraftSyncChange

    /** UX-FB-17: [sessionExerciseIds] são as ocorrências do exercício anterior no rascunho. */
    data class ReplaceExercise(
        val sessionExerciseIds: List<Long>,
        val previousName: String,
        val exerciseId: Long,
        val exerciseName: String,
        val target: ExerciseTarget,
        val completedSetsCount: Int,
    ) : DraftSyncChange

    data class ReorderExercises(
        val orderedExerciseIds: List<Long>,
    ) : DraftSyncChange

    data class RenameWorkout(
        val newName: String,
    ) : DraftSyncChange
}

sealed interface PlanEditorDialog {
    /** RF-25. */
    data class RenamePlan(val name: String, val showBlankError: Boolean = false) : PlanEditorDialog

    /** RF-41/RF-42: [workoutId] nulo cria uma nova divisão. Na edição, nome e cor são salvos juntos. */
    data class WorkoutName(
        val workoutId: Long?,
        val name: String = "",
        val showBlankError: Boolean = false,
        /** UX-FB-25: cor RGB escolhida e a gravada; a criação usa a primeira cor livre da paleta. */
        val color: Int = com.loggym.domain.model.WorkoutColors.palette.first(),
        val savedColor: Int = color,
        /** Cores das divisões do plano fora da paleta, oferecidas na grade. */
        val planColors: List<Int> = emptyList(),
    ) : PlanEditorDialog

    /** RF-43. */
    data class ConfirmDeleteWorkout(val workout: Workout) : PlanEditorDialog

    /** RF-46: escolha de exercício da biblioteca; [replacingId] é o item da divisão a trocar (UX-FB-17). */
    data class PickExercise(val workoutId: Long, val query: String = "", val replacingId: Long? = null) : PlanEditorDialog


    /** RF-49 a RF-57: [workoutExerciseId] nulo adiciona o exercício à divisão. */
    data class Target(
        val workoutId: Long,
        val workoutExerciseId: Long?,
        val exerciseId: Long,
        val exerciseName: String,
        val form: TargetForm = TargetForm(),
        val error: TargetFormError? = null,
        /** UX-FB-17: a troca mudou o tipo de registro, então a meta precisa ser refeita. */
        val replacing: Boolean = false,
    ) : PlanEditorDialog

    /** UX-FB-32: escolha da divisão de destino, sem arrastar. */
    data class MoveExercise(val item: WorkoutExercise, val fromWorkoutId: Long) : PlanEditorDialog

    /** UX-FB-05: pergunta se a alteração na mesma divisão do rascunho deve valer também para o treino atual. */
    data class ApplyToDraft(
        val sessionId: Long,
        val workoutName: String,
        val change: DraftSyncChange,
    ) : PlanEditorDialog
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class PlanEditorViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val planRepository: PlanRepository,
    private val exerciseRepository: ExerciseRepository,
    persistence: PersistenceCoordinator = PersistenceCoordinator(),
    private val sessionRepository: SessionRepository? = null,
) : ViewModel() {
    private val operations = UiOperation(viewModelScope, persistence)
    val busy = operations.busy
    val operationFailed = operations.failed
    fun dismissError() = operations.dismissError()

    /** Argumentos da rota tipada `PlanEditorRoute(planId, focusWorkoutId)`. */
    private val planId: Long = checkNotNull(savedStateHandle["planId"])
    val focusWorkoutId: Long? = savedStateHandle["focusWorkoutId"]

    private val refresh = MutableStateFlow(0)
    private val libraryFailure = MutableStateFlow(false)
    val libraryFailed = libraryFailure.asStateFlow()
    val uiState: StateFlow<PlanEditorUiState> = refresh.flatMapLatest {
        planRepository.observePlan(planId)
            .map { plan -> plan?.let(PlanEditorUiState::Loaded) ?: PlanEditorUiState.NotFound as PlanEditorUiState }
            .onStart { emit(PlanEditorUiState.Loading) }
            .catch { emit(PlanEditorUiState.Failed) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PlanEditorUiState.Loading)

    val library: StateFlow<List<Exercise>> = refresh.flatMapLatest {
        exerciseRepository.observeAll().onEach(::resolveCreated).onStart { libraryFailure.value = false }
            .catch { libraryFailure.value = true; emit(emptyList()) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    fun retry() { refresh.update { it + 1 } }

    private val _dialog = MutableStateFlow<PlanEditorDialog?>(
        savedStateHandle.get<Long>("pickerWorkout")?.takeIf { savedStateHandle.get<Boolean>("pickerSuspended") != true }
            ?.let { PlanEditorDialog.PickExercise(it, savedStateHandle["pickerQuery"] ?: "", savedStateHandle["pickerReplacing"]) },
    )
    val dialog: StateFlow<PlanEditorDialog?> = _dialog.asStateFlow()

    private val plan: Plan? get() = (uiState.value as? PlanEditorUiState.Loaded)?.plan

    fun dismissDialog() {
        savedStateHandle.remove<Long>("pickerWorkout")
        savedStateHandle.remove<Long>("pickerReplacing")
        savedStateHandle.remove<Long>("pickerCreated")
        _dialog.value = null
    }

    // Plano

    fun openRenamePlan() {
        plan?.let { _dialog.value = PlanEditorDialog.RenamePlan(it.name) }
    }

    fun onPlanNameChange(name: String) {
        _dialog.update { if (it is PlanEditorDialog.RenamePlan) it.copy(name = name, showBlankError = false) else it }
    }

    fun saveRenamePlan() {
        val rename = _dialog.value as? PlanEditorDialog.RenamePlan ?: return
        if (rename.name.isBlank()) {
            _dialog.value = rename.copy(showBlankError = true)
            return
        }
        launchAndClose { planRepository.renamePlan(planId, rename.name) }
    }

    /** RF-31. */
    fun activatePlan() {
        operations.launch { planRepository.setActivePlan(planId) }
    }

    // Divisões

    fun openAddWorkout() {
        _dialog.value = PlanEditorDialog.WorkoutName(workoutId = null)
    }

    fun openRenameWorkout(workout: Workout) {
        _dialog.value = PlanEditorDialog.WorkoutName(workoutId = workout.id, name = workout.name,
            color = workout.color, savedColor = workout.color,
            planColors = plan?.workouts.orEmpty().map { it.color }.distinct())
    }

    fun onWorkoutColorChange(color: Int) {
        if (!com.loggym.domain.model.WorkoutColors.isValid(color)) return
        _dialog.update { if (it is PlanEditorDialog.WorkoutName) it.copy(color = color) else it }
    }

    fun onWorkoutNameChange(name: String) {
        _dialog.update { if (it is PlanEditorDialog.WorkoutName) it.copy(name = name, showBlankError = false) else it }
    }

    fun saveWorkoutName() {
        val dialog = _dialog.value as? PlanEditorDialog.WorkoutName ?: return
        if (dialog.name.isBlank()) {
            _dialog.value = dialog.copy(showBlankError = true)
            return
        }
        val trimmed = dialog.name.trim()
        operations.launch {
            if (dialog.workoutId == null) {
                planRepository.addWorkout(planId, dialog.name)
                _dialog.value = null
            } else {
                if (dialog.color != dialog.savedColor) planRepository.setWorkoutColor(dialog.workoutId, dialog.color)
                planRepository.renameWorkout(dialog.workoutId, dialog.name)
                val draft = activeDraftForWorkout(dialog.workoutId)
                _dialog.value = if (draft != null && draft.workoutName != trimmed) {
                    PlanEditorDialog.ApplyToDraft(
                        sessionId = draft.id,
                        workoutName = trimmed,
                        change = DraftSyncChange.RenameWorkout(trimmed),
                    )
                } else {
                    null
                }
            }
        }
    }

    fun requestDeleteWorkout(workout: Workout) {
        _dialog.value = PlanEditorDialog.ConfirmDeleteWorkout(workout)
    }

    fun confirmDeleteWorkout() {
        val confirm = _dialog.value as? PlanEditorDialog.ConfirmDeleteWorkout ?: return
        launchAndClose { planRepository.deleteWorkout(confirm.workout.id) }
    }

    private val moved = MutableStateFlow<MovedWorkout?>(null)
    val movedWorkout: StateFlow<MovedWorkout?> = moved.asStateFlow()
    private var moveSerial = 0L

    /** RF-44. UX-FB-26: só depois de gravar a nova ordem a tela destaca e acompanha a divisão. */
    fun moveWorkout(workout: Workout, offset: Int) {
        val workouts = plan?.workouts ?: return
        val reordered = workouts.moved(workouts.indexOfFirst { it.id == workout.id }, offset) ?: return
        val position = reordered.indexOfFirst { it.id == workout.id } + 1
        operations.launch {
            planRepository.reorderWorkouts(reordered.map { it.id })
            moved.value = MovedWorkout(workout.id, position, ++moveSerial)
        }
    }

    fun movedWorkoutShown(serial: Long) { moved.update { if (it?.serial == serial) null else it } }

    // Exercícios da divisão

    fun openPickExercise(workout: Workout) = openPicker(workout.id, replacingId = null)

    /** UX-FB-17. */
    fun openReplaceExercise(workout: Workout, item: WorkoutExercise) = openPicker(workout.id, item.id)

    private fun openPicker(workoutId: Long, replacingId: Long?) {
        savedStateHandle["pickerWorkout"] = workoutId
        savedStateHandle["pickerReplacing"] = replacingId
        savedStateHandle["pickerQuery"] = ""
        rememberPickerPosition(0, 0)
        _dialog.value = PlanEditorDialog.PickExercise(workoutId, replacingId = replacingId)
    }

    fun onPickQueryChange(query: String) {
        savedStateHandle["pickerQuery"] = query
        rememberPickerPosition(0, 0)
        _dialog.update { if (it is PlanEditorDialog.PickExercise) it.copy(query = query) else it }
    }

    val pickerIndex: Int get() = savedStateHandle["pickerIndex"] ?: 0
    val pickerOffset: Int get() = savedStateHandle["pickerOffset"] ?: 0
    fun rememberPickerPosition(index: Int, offset: Int) {
        savedStateHandle["pickerIndex"] = index
        savedStateHandle["pickerOffset"] = offset
    }
    fun suspendPicker() {
        savedStateHandle["pickerSuspended"] = true
        _dialog.value = null
    }
    fun resumePicker(createdId: Long?) {
        if (savedStateHandle.get<Boolean>("pickerSuspended") != true) return
        val workout = savedStateHandle.get<Long>("pickerWorkout") ?: return
        savedStateHandle["pickerSuspended"] = false
        _dialog.value = PlanEditorDialog.PickExercise(workout, savedStateHandle["pickerQuery"] ?: "", savedStateHandle["pickerReplacing"])
        if (createdId != null) {
            savedStateHandle["pickerCreated"] = createdId
            resolveCreated(library.value)
        }
    }
    private fun resolveCreated(exercises: List<Exercise>) {
        val id = savedStateHandle.get<Long>("pickerCreated") ?: return
        val exercise = exercises.firstOrNull { it.id == id } ?: return
        val workout = savedStateHandle.get<Long>("pickerWorkout") ?: return
        savedStateHandle["pickerQuery"] = exercise.name
        rememberPickerPosition(0, 0)
        _dialog.value = PlanEditorDialog.PickExercise(workout, exercise.name, savedStateHandle["pickerReplacing"])
        savedStateHandle.remove<Long>("pickerCreated")
    }

    fun pickExercise(exercise: Exercise) {
        val pick = _dialog.value as? PlanEditorDialog.PickExercise ?: return
        if (busy.value) return
        savedStateHandle.remove<Long>("pickerWorkout")
        savedStateHandle.remove<Long>("pickerReplacing")
        val replaced = pick.replacingId?.let { id -> plan?.workouts?.flatMap { it.exercises }?.firstOrNull { it.id == id } }
        if (pick.replacingId != null && replaced == null) { _dialog.value = null; return }
        if (replaced != null && replaced.exercise.trackingType == exercise.trackingType) {
            operations.launch { replaceExercise(pick.workoutId, replaced, exercise.id, exercise.name, replaced.target) }
            return
        }
        _dialog.value = PlanEditorDialog.Target(
            workoutId = pick.workoutId,
            workoutExerciseId = replaced?.id,
            replacing = replaced != null,
            exerciseId = exercise.id,
            exerciseName = exercise.name,
            form = TargetForm(trackingType = exercise.trackingType, unilateral = exercise.isUnilateral),
        )
    }

    private suspend fun replaceExercise(workoutId: Long, item: WorkoutExercise, exerciseId: Long, exerciseName: String,
        target: ExerciseTarget) {
        planRepository.replaceExercise(item.id, exerciseId, target)
        val draft = activeDraftForWorkout(workoutId)
        val matching = draft?.exercises?.filter { it.exerciseId == item.exercise.id }.orEmpty()
        _dialog.value = if (draft == null || matching.isEmpty()) null else PlanEditorDialog.ApplyToDraft(
            sessionId = draft.id,
            workoutName = plan?.workouts?.firstOrNull { it.id == workoutId }?.name ?: draft.workoutName,
            change = DraftSyncChange.ReplaceExercise(matching.map { it.id }, item.exercise.name, exerciseId, exerciseName,
                target, matching.sumOf { it.completedSetCount }),
        )
    }

    fun openEditTarget(workout: Workout, item: WorkoutExercise) {
        _dialog.value = PlanEditorDialog.Target(
            workoutId = workout.id,
            workoutExerciseId = item.id,
            exerciseId = item.exercise.id,
            exerciseName = item.exercise.name,
            form = TargetForm.from(item.target, item.exercise.isUnilateral),
        )
    }

    fun updateTargetForm(transform: (TargetForm) -> TargetForm) {
        _dialog.update { if (it is PlanEditorDialog.Target) it.copy(form = transform(it.form), error = null) else it }
    }

    fun saveTarget() {
        val dialog = _dialog.value as? PlanEditorDialog.Target ?: return
        when (val result = dialog.form.validate()) {
            is TargetFormResult.Invalid -> _dialog.value = dialog.copy(error = result.error)
            is TargetFormResult.Valid -> {
                val workout = plan?.workouts?.firstOrNull { it.id == dialog.workoutId }
                if (dialog.replacing) {
                    val item = workout?.exercises?.firstOrNull { it.id == dialog.workoutExerciseId } ?: return dismissDialog()
                    operations.launch { replaceExercise(dialog.workoutId, item, dialog.exerciseId, dialog.exerciseName, result.target) }
                    return
                }
                val previousTarget = dialog.workoutExerciseId?.let { id ->
                    workout?.exercises?.firstOrNull { it.id == id }?.target
                }
                operations.launch {
                    if (dialog.workoutExerciseId == null) {
                        planRepository.addExerciseToWorkout(dialog.workoutId, dialog.exerciseId, result.target)
                        val draft = activeDraftForWorkout(dialog.workoutId)
                        _dialog.value = draft?.let {
                            additionPrompt(it, workout?.name ?: it.workoutName, dialog.exerciseId, dialog.exerciseName, result.target)
                        }
                    } else {
                        planRepository.updateWorkoutExercise(dialog.workoutExerciseId, result.target)
                        val draft = if (previousTarget != result.target) {
                            activeDraftForWorkout(dialog.workoutId)
                        } else {
                            null
                        }
                        val hasDifferentTargetInDraft = draft?.exercises?.any {
                            it.exerciseId == dialog.exerciseId &&
                                it.trackingType == result.target.trackingType &&
                                it.target != result.target
                        } == true
                        _dialog.value = if (draft != null && hasDifferentTargetInDraft) {
                            PlanEditorDialog.ApplyToDraft(
                                sessionId = draft.id,
                                workoutName = workout?.name ?: draft.workoutName,
                                change = DraftSyncChange.UpdateExerciseTarget(
                                    exerciseId = dialog.exerciseId,
                                    exerciseName = dialog.exerciseName,
                                    target = result.target,
                                ),
                            )
                        } else {
                            null
                        }
                    }
                }
            }
        }
    }

    /** RF-47. */
    fun removeExercise(item: WorkoutExercise) {
        val owningWorkout = plan?.workouts?.firstOrNull { workout ->
            workout.exercises.any { it.id == item.id }
        }
        operations.launch {
            planRepository.removeExerciseFromWorkout(item.id)
            if (owningWorkout != null) {
                activeDraftForWorkout(owningWorkout.id)?.let { removalPrompt(it, owningWorkout.name, item) }?.let { _dialog.value = it }
            }
        }
    }

    /** O exercício entrou na divisão do treino em andamento: oferece incluí-lo ou, se já está lá, atualizar a meta. */
    private fun additionPrompt(draft: Session, workoutName: String, exerciseId: Long, exerciseName: String, target: ExerciseTarget): PlanEditorDialog.ApplyToDraft? {
        val matching = draft.exercises.filter { it.exerciseId == exerciseId && it.trackingType == target.trackingType }
        val change = when {
            matching.isEmpty() -> DraftSyncChange.AddExercise(exerciseId, exerciseName, target)
            matching.any { it.target != target } -> DraftSyncChange.UpdateExerciseTarget(exerciseId, exerciseName, target)
            else -> return null
        }
        return PlanEditorDialog.ApplyToDraft(draft.id, workoutName, change)
    }

    /** O exercício saiu da divisão do treino em andamento: oferece tirá-lo também de lá, informando as séries concluídas. */
    private fun removalPrompt(draft: Session, workoutName: String, item: WorkoutExercise): PlanEditorDialog.ApplyToDraft? {
        val matching = draft.exercises.filter { it.exerciseId == item.exercise.id }.ifEmpty { return null }
        return PlanEditorDialog.ApplyToDraft(draft.id, workoutName,
            DraftSyncChange.RemoveExercise(item.exercise.id, item.exercise.name, matching.sumOf { it.completedSetCount }))
    }

    private val moveResult = MutableStateFlow<MoveExerciseNotice?>(null)
    val moveNotice: StateFlow<MoveExerciseNotice?> = moveResult.asStateFlow()
    fun moveNoticeShown(serial: Long) { moveResult.update { if (it?.serial == serial) null else it } }
    private fun notifyMove(item: WorkoutExercise, workout: Workout, moved: Boolean) {
        moveResult.value = MoveExerciseNotice(item.exercise.name, workout.name, moved, ++moveSerial)
    }

    fun openMoveExercise(workout: Workout, item: WorkoutExercise) { _dialog.value = PlanEditorDialog.MoveExercise(item, workout.id) }

    /** Escolha pelo menu: entra no fim da divisão. */
    fun confirmMoveExercise(workoutId: Long) {
        val dialog = _dialog.value as? PlanEditorDialog.MoveExercise ?: return
        _dialog.value = null
        moveExerciseToWorkout(dialog.item.id, workoutId, Int.MAX_VALUE, announce = true)
    }

    /**
     * UX-FB-32: retorna false, sem gravar, se a divisão já tem o exercício (com aviso) ou se o plano mudou. Se uma das
     * divisões é a do treino em andamento, pergunta se a mudança vale também para ele.
     */
    fun moveExerciseToWorkout(itemId: Long, workoutId: Long, position: Int, announce: Boolean = false): Boolean {
        val workouts = plan?.workouts ?: return false
        val source = workouts.firstOrNull { workout -> workout.exercises.any { it.id == itemId } } ?: return false
        val destination = workouts.firstOrNull { it.id == workoutId && it.id != source.id } ?: return false
        val item = source.exercises.first { it.id == itemId }
        if (destination.exercises.any { it.exercise.id == item.exercise.id }) {
            notifyMove(item, destination, moved = false)
            return false
        }
        return operations.launch {
            planRepository.moveExerciseToWorkout(itemId, workoutId, position)
            if (announce) notifyMove(item, destination, moved = true)
            val prompt = activeDraftForWorkout(source.id)?.let { removalPrompt(it, source.name, item) }
                ?: activeDraftForWorkout(destination.id)?.let { additionPrompt(it, destination.name, item.exercise.id, item.exercise.name, item.target) }
            if (prompt != null) _dialog.value = prompt
        }
    }

    /** RF-48. */
    fun moveExercise(workout: Workout, item: WorkoutExercise, offset: Int) {
        val reordered = workout.exercises.moved(workout.exercises.indexOfFirst { it.id == item.id }, offset) ?: return
        val orderedIds = reordered.map { it.id }
        val orderedExerciseIds = reordered.map { it.exercise.id }
        operations.launch {
            planRepository.reorderWorkoutExercises(orderedIds)
            promptDraftReorderIfNeeded(workout.id, workout.name, orderedExerciseIds)
        }
    }

    /** Ordem final do arraste; ignora listas que não correspondam aos exercícios atuais da divisão. */
    fun reorderExercises(workoutId: Long, orderedIds: List<Long>): Boolean {
        val workout = plan?.workouts?.firstOrNull { it.id == workoutId } ?: return false
        val current = workout.exercises.map { it.id }
        if (orderedIds == current || orderedIds.size != current.size || orderedIds.toSet() != current.toSet()) return false
        val byId = workout.exercises.associateBy { it.id }
        val orderedExerciseIds = orderedIds.map { byId.getValue(it).exercise.id }
        return operations.launch {
            planRepository.reorderWorkoutExercises(orderedIds)
            promptDraftReorderIfNeeded(workoutId, workout.name, orderedExerciseIds)
        }
    }

    /** UX-FB-05: aplica ao rascunho atual a mudança já salva no plano. */
    fun confirmApplyToDraft() {
        val prompt = _dialog.value as? PlanEditorDialog.ApplyToDraft ?: return
        val repo = sessionRepository ?: run {
            _dialog.value = null
            return
        }
        launchAndClose {
            when (val change = prompt.change) {
                is DraftSyncChange.AddExercise ->
                    repo.addExerciseToSession(prompt.sessionId, change.exerciseId, change.target)
                is DraftSyncChange.UpdateExerciseTarget ->
                    repo.updateExerciseTargetInDraft(prompt.sessionId, change.exerciseId, change.target)
                is DraftSyncChange.RemoveExercise ->
                    repo.removeExerciseFromDraft(prompt.sessionId, change.exerciseId)
                is DraftSyncChange.ReplaceExercise -> change.sessionExerciseIds.forEach { id ->
                    repo.replaceSessionExercise(prompt.sessionId, id, change.exerciseId, change.target)
                }
                is DraftSyncChange.ReorderExercises ->
                    repo.reorderDraftExercisesByExerciseIds(prompt.sessionId, change.orderedExerciseIds)
                is DraftSyncChange.RenameWorkout ->
                    repo.renameDraftWorkout(prompt.sessionId, change.newName)
            }
        }
    }

    private suspend fun activeDraftForWorkout(workoutId: Long): Session? = runCatching {
        sessionRepository?.observeDraft()?.first()?.takeIf {
            it.status == SessionStatus.DRAFT && it.sourceWorkoutId == workoutId
        }
    }.getOrElse { error ->
        if (error is CancellationException) throw error
        null
    }

    private suspend fun promptDraftReorderIfNeeded(
        workoutId: Long,
        workoutName: String,
        orderedExerciseIds: List<Long>,
    ) {
        val draft = activeDraftForWorkout(workoutId) ?: return
        if (draft.exercises.size < 2) return
        val remaining = draft.exercises.toMutableList()
        val reordered = buildList {
            orderedExerciseIds.forEach { exerciseId ->
                val matches = remaining.filter { it.exerciseId == exerciseId }
                addAll(matches)
                remaining.removeAll(matches)
            }
            addAll(remaining)
        }
        if (reordered.map { it.id } != draft.exercises.map { it.id }) {
            _dialog.value = PlanEditorDialog.ApplyToDraft(
                sessionId = draft.id,
                workoutName = workoutName,
                change = DraftSyncChange.ReorderExercises(orderedExerciseIds),
            )
        }
    }

    private fun launchAndClose(action: suspend () -> Unit) {
        operations.launch {
            action()
            _dialog.value = null
        }
    }
}

/** Move o item em [index] por [offset] posições; nulo se sair dos limites. */
internal fun <T> List<T>.moved(index: Int, offset: Int): List<T>? {
    val target = index + offset
    if (index !in indices || target !in indices) return null
    return toMutableList().apply { add(target, removeAt(index)) }
}
