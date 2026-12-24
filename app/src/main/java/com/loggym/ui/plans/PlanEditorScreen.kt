package com.loggym.ui.plans

import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.RadioButton
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.material.icons.filled.Check
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.LocalPinnableContainer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.loggym.R
import com.loggym.domain.model.Plan
import com.loggym.domain.model.Workout
import com.loggym.domain.model.WorkoutExercise
import com.loggym.domain.model.summary
import com.loggym.ui.components.ExerciseDragPlaceholder
import com.loggym.ui.components.ExerciseReorderDefaults
import com.loggym.ui.components.exerciseDragHandle
import com.loggym.ui.components.rememberAnimationsDisabled
import com.loggym.ui.components.rememberHoldProgress
import com.loggym.ui.components.rememberNeighborSlide
import com.loggym.ui.components.ExerciseTargetDialog
import com.loggym.ui.components.LoadError
import com.loggym.ui.components.OperationError
import com.loggym.ui.components.PickExerciseDialog
import com.loggym.ui.exercises.filterExercises
import com.loggym.ui.theme.LogGymSpacing
import com.loggym.ui.util.restLabel
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlanEditorScreen(
    onBack: () -> Unit,
    onCreateExercise: () -> Unit,
    onEditExercise: (Long) -> Unit = {},
    focusWorkoutId: Long? = null,
    viewModel: PlanEditorViewModel = hiltViewModel(),
) {
    val resources = LocalResources.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val operationFailed by viewModel.operationFailed.collectAsStateWithLifecycle()
    val dialog by viewModel.dialog.collectAsStateWithLifecycle()
    val libraryFailed by viewModel.libraryFailed.collectAsStateWithLifecycle()
    val library by viewModel.library.collectAsStateWithLifecycle()
    val effectiveFocusWorkoutId = focusWorkoutId ?: viewModel.focusWorkoutId

    LaunchedEffect(state) {
        if (state == PlanEditorUiState.NotFound) onBack()
    }
    val plan = (state as? PlanEditorUiState.Loaded)?.plan
    val snackbar = remember { SnackbarHostState() }
    val moveNotice by viewModel.moveNotice.collectAsStateWithLifecycle()
    LaunchedEffect(moveNotice) {
        val notice = moveNotice ?: return@LaunchedEffect
        snackbar.showSnackbar(resources.getString(if (notice.moved) R.string.move_exercise_done else R.string.move_exercise_duplicate,
            notice.exerciseName, notice.workoutName))
        viewModel.moveNoticeShown(notice.serial)
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text(plan?.name.orEmpty()) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = resources.getString(R.string.back))
                    }
                },
                actions = {
                    if (plan != null) {
                        IconButton(onClick = viewModel::openRenamePlan) {
                            Icon(Icons.Filled.Edit, contentDescription = resources.getString(R.string.ui_renomear_plano))
                        }
                    }
                },
            )
        },
    ) { padding ->
        if (plan == null) {
            Box(Modifier.padding(padding)) {
                if (state == PlanEditorUiState.Failed) LoadError(viewModel::retry)
            }
            return@Scaffold
        }
        Column(Modifier.padding(padding)) {
            if (operationFailed) OperationError(viewModel::dismissError)
            PlanContent(
                plan = plan,
                focusWorkoutId = effectiveFocusWorkoutId,
                busy = busy,
                hasOpenDialog = dialog != null,
                onEditExercise = onEditExercise,
                viewModel = viewModel,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }

    when (val current = dialog) {
        is PlanEditorDialog.RenamePlan -> NameDialog(
            title = resources.getString(R.string.ui_renomear_plano),
            label = resources.getString(R.string.ui_nome_do_plano),
            name = current.name,
            showBlankError = current.showBlankError,
            onNameChange = viewModel::onPlanNameChange,
            onConfirm = viewModel::saveRenamePlan,
            onDismiss = viewModel::dismissDialog,
        )
        is PlanEditorDialog.WorkoutName -> if (current.workoutId != null) WorkoutEditDialog(
            dialog = current,
            onNameChange = viewModel::onWorkoutNameChange,
            onColorChange = viewModel::onWorkoutColorChange,
            onConfirm = viewModel::saveWorkoutName,
            onDismiss = viewModel::dismissDialog,
        ) else NameDialog(
            title = resources.getString(R.string.ui_nova_divisao),
            label = resources.getString(R.string.ui_nome_da_divisao_ex_push_treino_a),
            name = current.name,
            showBlankError = current.showBlankError,
            onNameChange = viewModel::onWorkoutNameChange,
            onConfirm = viewModel::saveWorkoutName,
            onDismiss = viewModel::dismissDialog,
        )
        is PlanEditorDialog.ConfirmDeleteWorkout -> AlertDialog(
            onDismissRequest = viewModel::dismissDialog,
            title = { Text(resources.getString(R.string.ui_excluir_1_s, current.workout.name)) },
            text = { Text(resources.getString(R.string.ui_a_divisao_e_a_configuracao_dos_exercicios_dela_serao_removidas_o_historico_)) },
            confirmButton = { TextButton(onClick = viewModel::confirmDeleteWorkout) { Text(resources.getString(R.string.ui_excluir)) } },
            dismissButton = { TextButton(onClick = viewModel::dismissDialog) { Text(resources.getString(R.string.ui_cancelar)) } },
        )
        is PlanEditorDialog.PickExercise -> {
            val alreadyAdded = plan?.workouts?.firstOrNull { it.id == current.workoutId }
                ?.exercises?.map { it.exercise.id }?.toSet().orEmpty()
            val replaced = current.replacingId?.let { id ->
                plan?.workouts?.flatMap { it.exercises }?.firstOrNull { it.id == id }?.exercise?.name
            }
            PickExerciseDialog(
                title = replaced?.let { resources.getString(R.string.replace_exercise_title, it) }
                    ?: resources.getString(R.string.ui_adicionar_exercicio),
                query = current.query,
                exercises = filterExercises(library, current.query, group = null).filterNot { it.id in alreadyAdded },
                onQueryChange = viewModel::onPickQueryChange,
                onPick = viewModel::pickExercise,
                onDismiss = viewModel::dismissDialog,
                failed = libraryFailed,
                onRetry = viewModel::retry,
                initialIndex = viewModel.pickerIndex,
                initialOffset = viewModel.pickerOffset,
                onPosition = viewModel::rememberPickerPosition,
                onCreate = onCreateExercise,
            )
        }
        is PlanEditorDialog.Target -> ExerciseTargetDialog(
            exerciseName = current.exerciseName,
            form = current.form,
            error = current.error,
            confirmEnabled = !busy,
            onChange = viewModel::updateTargetForm,
            onSave = viewModel::saveTarget,
            onDismiss = viewModel::dismissDialog,
        )
        is PlanEditorDialog.MoveExercise -> MoveExerciseDialog(
            dialog = current,
            workouts = plan?.workouts.orEmpty().filter { it.id != current.fromWorkoutId },
            onPick = viewModel::confirmMoveExercise,
            onDismiss = viewModel::dismissDialog,
        )
        is PlanEditorDialog.ApplyToDraft -> ApplyToDraftDialog(
            dialog = current,
            enabled = !busy,
            onConfirm = viewModel::confirmApplyToDraft,
            onDismiss = viewModel::dismissDialog,
        )
        null -> Unit
    }
}

@Composable
private fun PlanContent(
    plan: Plan,
    focusWorkoutId: Long?,
    busy: Boolean,
    hasOpenDialog: Boolean,
    onEditExercise: (Long) -> Unit,
    viewModel: PlanEditorViewModel,
    modifier: Modifier,
) {
    val resources = LocalResources.current
    val listState = rememberLazyListState()
    var focusHandled by rememberSaveable(focusWorkoutId) { mutableStateOf(false) }
    var highlightedWorkoutId by rememberSaveable(focusWorkoutId) { mutableStateOf<Long?>(null) }
    var viewportBounds by remember { mutableStateOf<Pair<Float, Float>?>(null) }
    var activeDragWorkoutId by remember { mutableStateOf<Long?>(null) }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val currentPlan by rememberUpdatedState(plan)
    val transfer = remember(listState, scope, haptic, density) {
        ExerciseTransferState(
            scope = scope,
            haptic = haptic,
            hysteresis = with(density) { ExerciseReorderDefaults.SWAP_HYSTERESIS_DP.dp.toPx() },
            isVisible = { id -> listState.layoutInfo.visibleItemsInfo.any { it.key == id } },
            viewport = { viewportBounds },
            hasExercise = { workoutId, exerciseId ->
                currentPlan.workouts.any { workout -> workout.id == workoutId && workout.exercises.any { it.exercise.id == exerciseId } }
            },
        )
    }
    // O exercício só deixa a camada quando a linha gravada já está no destino; sem ela, a gravação falhou.
    val arrived = transfer.landingOn?.let { on -> plan.workouts.any { w -> w.id == on.workoutId && w.exercises.any { it.id == transfer.item?.id } } } == true
    LaunchedEffect(transfer.landed, arrived, busy) {
        if (!transfer.landed) return@LaunchedEffect
        if (!arrived) { if (busy) return@LaunchedEffect; delay(500.milliseconds) }
        transfer.clear()
    }

    LaunchedEffect(focusWorkoutId, plan.workouts) {
        if (focusWorkoutId != null && !focusHandled) {
            val workoutIndex = plan.workouts.indexOfFirst { it.id == focusWorkoutId }
            if (workoutIndex >= 0) {
                focusHandled = true
                highlightedWorkoutId = focusWorkoutId
                // Item 0 é o status do plano; as divisões começam no índice 1.
                listState.animateScrollToItem(index = workoutIndex + 1)
            }
        }
    }

    // UX-FB-26: depois de gravar a nova ordem, a divisão movida fica destacada e a lista a acompanha.
    val moved by viewModel.movedWorkout.collectAsStateWithLifecycle()
    var highlightSerial by remember { mutableIntStateOf(0) }
    var movedPosition by remember { mutableStateOf<Pair<Long, Int>?>(null) }
    LaunchedEffect(moved, plan.workouts.map { it.id }) {
        val event = moved ?: return@LaunchedEffect
        val index = plan.workouts.indexOfFirst { it.id == event.id }
        if (index != event.position - 1) return@LaunchedEffect
        highlightedWorkoutId = event.id
        movedPosition = event.id to event.position
        highlightSerial++
        // Espera o layout com a nova ordem; marcar o evento antes cancelaria este efeito no meio da rolagem.
        androidx.compose.runtime.withFrameNanos { }
        // Item 0 é o status do plano; as divisões começam no índice 1.
        val item = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == event.id }
        val info = listState.layoutInfo
        when {
            item == null -> listState.animateScrollToItem(index + 1)
            item.offset < info.viewportStartOffset -> listState.animateScrollBy((item.offset - info.viewportStartOffset).toFloat())
            item.offset + item.size > info.viewportEndOffset ->
                // Divisão maior que a tela: o topo, com as setas, fica à vista.
                listState.animateScrollBy(minOf(item.offset - info.viewportStartOffset, item.offset + item.size - info.viewportEndOffset).toFloat())
        }
        viewModel.movedWorkoutShown(event.serial)
    }

    LaunchedEffect(highlightedWorkoutId, highlightSerial) {
        if (highlightedWorkoutId != null) {
            delay(2_800.milliseconds)
            highlightedWorkoutId = null
            movedPosition = null
        }
    }

    Box(modifier) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().onGloballyPositioned { coordinates ->
                val rect = coordinates.boundsInRoot()
                viewportBounds = rect.top to rect.bottom
            },
            contentPadding = PaddingValues(LogGymSpacing.screen),
            verticalArrangement = Arrangement.spacedBy(LogGymSpacing.medium),
        ) {
            item(key = "status") {
                if (plan.isActive) {
                    Text(resources.getString(R.string.ui_plano_ativo), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                } else {
                    OutlinedButton(onClick = viewModel::activatePlan) { Text(resources.getString(R.string.ui_ativar_este_plano)) }
                }
            }
            if (plan.workouts.isEmpty()) {
                item(key = "empty") {
                    Text(
                        resources.getString(R.string.ui_este_plano_ainda_nao_tem_divisoes_adicione_a_primeira_como_push_ou_treino_a),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            items(plan.workouts, key = { it.id }) { workout ->
                WorkoutCard(
                    // O card que abre espaço já cresce animado; os de baixo só o acompanham.
                    modifier = if (transfer.movesCards) Modifier.animateItem(placementSpec = null) else Modifier.animateItem(),
                    movedPosition = movedPosition?.takeIf { it.first == workout.id }?.second,
                    workout = workout,
                    isFirst = workout.id == plan.workouts.first().id,
                    isLast = workout.id == plan.workouts.last().id,
                    highlighted = workout.id == highlightedWorkoutId,
                    listState = listState,
                    viewportBoundsProvider = { viewportBounds },
                    busy = busy,
                    hasOpenDialog = hasOpenDialog,
                    onEditExercise = onEditExercise,
                    otherDivisionDragging = activeDragWorkoutId != null && activeDragWorkoutId != workout.id,
                    onDragActiveChange = { active ->
                        if (active) {
                            activeDragWorkoutId = workout.id
                        } else if (activeDragWorkoutId == workout.id) {
                            activeDragWorkoutId = null
                        }
                    },
                    canTransfer = plan.workouts.size > 1,
                    transfer = transfer,
                    viewModel = viewModel,
                )
            }
            item(key = "add-workout") {
                OutlinedButton(onClick = viewModel::openAddWorkout, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Text(resources.getString(R.string.ui_adicionar_divisao), modifier = Modifier.padding(start = 8.dp))
                }
            }
        }
        FloatingExercise(transfer, plan) { viewportBounds?.first ?: 0f }
    }
}

/** UX-FB-32: o exercício fora da própria divisão, por cima da lista. */
@Composable
private fun FloatingExercise(transfer: ExerciseTransferState, plan: Plan, viewportTop: () -> Float) {
    val item = transfer.item ?: return
    if (!transfer.floating) return
    val resources = LocalResources.current
    val blockedName = transfer.target?.takeIf { it.blocked }?.let { target -> plan.workouts.firstOrNull { it.id == target.workoutId }?.name }
    val rest = if (transfer.landing) transfer.landingProgress.coerceIn(0f, 1f) else 0f
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = LogGymSpacing.screen + 4.dp)
            .graphicsLayer {
                translationY = transfer.floatingTop - viewportTop()
                val scale = ExerciseReorderDefaults.DRAG_SCALE + (1f - ExerciseReorderDefaults.DRAG_SCALE) * rest
                scaleX = scale
                scaleY = scale
            }
            .clearAndSetSemantics { testTag = "plan-exercise-floating" },
        shape = ExerciseReorderDefaults.DragShape,
        color = lerp(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.surface, rest),
        shadowElevation = ExerciseReorderDefaults.DragElevation * (1f - rest),
        border = when {
            transfer.landing -> null
            blockedName != null -> BorderStroke(2.dp, MaterialTheme.colorScheme.error)
            else -> ExerciseReorderDefaults.draggedBorder()
        },
    ) {
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                Icon(painterResource(R.drawable.ic_drag_handle), contentDescription = null,
                    tint = lerp(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.onSurfaceVariant, rest))
            }
            ExerciseRowText(item, Modifier.weight(1f).padding(vertical = 4.dp),
                blocked = blockedName?.let { resources.getString(R.string.move_exercise_blocked, it) })
            Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.MoreVert, contentDescription = null)
            }
        }
    }
}

@Composable
private fun ExerciseRowText(item: WorkoutExercise, modifier: Modifier, blocked: String? = null) {
    Column(modifier) {
        Text(item.exercise.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
        Text(
            blocked ?: "${item.target.summary(item.exercise.isPerSide)} · ${restLabel(item.target.rest.seconds)}",
            style = MaterialTheme.typography.bodyMedium,
            color = if (blocked != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun WorkoutCard(
    modifier: Modifier,
    movedPosition: Int?,
    workout: Workout,
    isFirst: Boolean,
    isLast: Boolean,
    highlighted: Boolean,
    listState: LazyListState,
    viewportBoundsProvider: () -> Pair<Float, Float>?,
    busy: Boolean,
    hasOpenDialog: Boolean,
    onEditExercise: (Long) -> Unit,
    otherDivisionDragging: Boolean,
    onDragActiveChange: (Boolean) -> Unit,
    canTransfer: Boolean,
    transfer: ExerciseTransferState,
    viewModel: PlanEditorViewModel,
) {
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    // UX-FB-32: divisão sob o exercício arrastado; a que já o tem aparece como indisponível.
    val dropTarget = transfer.target?.takeIf { it.workoutId == workout.id }
    val receiving = dropTarget != null && !dropTarget.blocked
    val targetBorder = when {
        dropTarget?.blocked == true -> MaterialTheme.colorScheme.error
        highlighted || receiving -> MaterialTheme.colorScheme.primary
        else -> Color.Transparent
    }
    val focusMillis = if (transfer.detached || dropTarget != null) 120 else 350
    val borderColor by animateColorAsState(targetBorder, tween(focusMillis), label = "workoutFocusBorder")
    val targetContainer = if (highlighted || receiving) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
        else MaterialTheme.colorScheme.surface
    val containerColor by animateColorAsState(targetContainer, tween(focusMillis), label = "workoutFocusContainer")

    var containerTop by remember { mutableStateOf<Float?>(null) }
    val currentViewportBoundsProvider by rememberUpdatedState(viewportBoundsProvider)
    val currentOnDragActiveChange by rememberUpdatedState(onDragActiveChange)
    val currentCanTransfer by rememberUpdatedState(canTransfer)

    val reorder = remember(workout.id, listState, scope, haptic, density) {
        lateinit var state: com.loggym.ui.components.ExerciseReorderState
        state = com.loggym.ui.components.ExerciseReorderState(
            onCommit = { ids ->
                if (!viewModel.reorderExercises(workout.id, ids)) {
                    state.clearPending()
                }
            },
            listState = listState,
            scope = scope,
            haptic = haptic,
            density = density,
            viewportBoundsProvider = { currentViewportBoundsProvider() },
            containerTopProvider = { containerTop },
            canLeave = { currentCanTransfer },
            onMoved = { if (currentCanTransfer) transfer.refresh() },
        )
        state
    }
    val currentIds by rememberUpdatedState(reorder.displayed(workout.exercises) { it.id }.map { it.id })
    val geometry = remember(workout.id, transfer, reorder) { DivisionGeometry(workout.id) { currentIds.map(reorder::heightOf) } }
    fun cancelDrag() {
        if (reorder.draggedId == null) return
        if (transfer.detached) { transfer.land(null); reorder.release() } else { transfer.clear(); reorder.cancel() }
    }
    fun drop(persistedIds: List<Long>) {
        val id = reorder.draggedId ?: return
        transfer.refresh()
        if (!transfer.detached) { transfer.clear(); reorder.end(persistedIds); return }
        val target = transfer.target
        // Na divisão que já tem o exercício, o ViewModel recusa e avisa.
        val accepted = target != null && viewModel.moveExerciseToWorkout(id, target.workoutId, target.index)
        transfer.land(target.takeIf { accepted })
        reorder.release()
    }
    // Fora da tela, o card de origem precisa continuar composto: é ele que recebe o gesto.
    val pinnable = LocalPinnableContainer.current
    val holdsDrag = reorder.draggedId != null || transfer.sourceId == workout.id
    DisposableEffect(pinnable, holdsDrag) {
        val pinned = if (holdsDrag) pinnable?.pin() else null
        onDispose { pinned?.release() }
    }
    val operationFailed by viewModel.operationFailed.collectAsStateWithLifecycle()
    LaunchedEffect(operationFailed) { if (operationFailed) reorder.clearPending() }
    LaunchedEffect(busy, hasOpenDialog, otherDivisionDragging) {
        if (busy || hasOpenDialog || otherDivisionDragging) cancelDrag()
    }
    LaunchedEffect(reorder.draggedId != null) {
        currentOnDragActiveChange(reorder.draggedId != null)
    }
    DisposableEffect(reorder, geometry) {
        transfer.register(geometry)
        onDispose {
            transfer.unregister(geometry)
            if (reorder.draggedId != null) transfer.clear()
            currentOnDragActiveChange(false)
            reorder.dispose()
        }
    }

    val movedDescription = movedPosition?.let { resources.getString(R.string.workout_moved_to, it) }
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("plan-editor-workout-${workout.id}")
            .onGloballyPositioned {
                geometry.top = it.positionInRoot().y
                geometry.bottom = geometry.top + it.size.height
                transfer.refresh()
            }
            // UX-FB-26: o leitor de tela anuncia a nova posição da divisão movida.
            .semantics { if (movedDescription != null) { liveRegion = LiveRegionMode.Polite; stateDescription = movedDescription } },
        colors = CardDefaults.cardColors(
            containerColor = containerColor,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        border = if (borderColor.alpha > 0f) BorderStroke(2.dp, borderColor) else null,
    ) {
        Column(
            modifier = if (highlighted) Modifier.testTag("plan-editor-workout-highlighted-${workout.id}") else Modifier,
        ) {
            // O nome divide a linha com as ações; só empilha em telas muito estreitas ou fonte ampliada.
            com.loggym.ui.components.AdaptiveActionHeader(
                workout.name, 220.dp,
                subtitle = workout.exercises.sumOf { it.target.targetSets }.let {
                    if (it == 0) resources.getString(R.string.plan_workout_no_sets) else resources.getQuantityString(R.plurals.home_sets_count, it, it)
                },
                modifier = Modifier.padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                minTitleWidth = 72.dp,
                // Identifica a divisão no mapa e no calendário e abre a mesma edição do lápis. O alvo tem 48 dp, mas
                // reserva só os 28 dp do círculo e do espaço até o nome, avançando sobre a margem do card.
                leading = {
                    Box(
                        Modifier.layout { measurable, _ ->
                            val target = 48.dp.roundToPx()
                            val placeable = measurable.measure(Constraints.fixed(target, target))
                            layout(28.dp.roundToPx(), target) { placeable.placeRelative(-16.dp.roundToPx(), 0) }
                        }
                            .clip(CircleShape)
                            .clickable(onClickLabel = resources.getString(R.string.workout_edit_title), role = Role.Button) {
                                viewModel.openRenameWorkout(workout)
                            }
                            .semantics { contentDescription = resources.getString(R.string.workout_color_of, workout.name) }
                            .testTag("plan-workout-color-edit-${workout.id}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(Modifier.size(16.dp).testTag("plan-workout-color-${workout.id}")
                            .background(com.loggym.ui.theme.WorkoutPalette.color(workout.color), CircleShape))
                    }
                },
            ) {
                IconButton(modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp), onClick = { viewModel.moveWorkout(workout, -1) }, enabled = !isFirst) {
                    Icon(Icons.Filled.KeyboardArrowUp, contentDescription = resources.getString(R.string.ui_mover_1_s_para_cima, workout.name))
                }
                IconButton(modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp), onClick = { viewModel.moveWorkout(workout, +1) }, enabled = !isLast) {
                    Icon(Icons.Filled.KeyboardArrowDown, contentDescription = resources.getString(R.string.ui_mover_1_s_para_baixo, workout.name))
                }
                IconButton(modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp), onClick = { viewModel.openRenameWorkout(workout) }) {
                    Icon(Icons.Filled.Edit, contentDescription = resources.getString(R.string.workout_edit, workout.name))
                }
                IconButton(modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp), onClick = { viewModel.requestDeleteWorkout(workout) }) {
                    Icon(Icons.Filled.Delete, contentDescription = resources.getString(R.string.ui_excluir_1_s_2, workout.name))
                }
            }
            HorizontalDivider()
            val persistedIds = workout.exercises.map { it.id }
            val displayed = reorder.displayed(workout.exercises) { it.id }
            val displayedIds = displayed.map { it.id }
            // UX-FB-32: o exercício que vem de outra divisão ocupa um lugar na lista, como se já fosse dela.
            val slot = transfer.openSlot(workout.id)?.takeIf { displayed.none { it.id == transfer.item?.id } }?.coerceAtMost(displayed.size)
            val slotHeight = if (slot != null) transfer.height else 0
            val isReordering = reorder.isActive || transfer.item != null
            val isAnyDragging = reorder.draggedId != null || (slot != null && !transfer.landing)
            // A base da lista desliza como mais um vizinho: o card cresce e encolhe junto com eles.
            val end = rememberNeighborSlide(displayed.size + if (slot != null) 1 else 0,
                displayed.sumOf { reorder.heightOf(it.id) } + slotHeight, lifted = false, reordering = isReordering)
            SideEffect { geometry.isResizing = { end.isRunning } }
            val canReorderDivision = (displayed.size > 1 || canTransfer) && !transfer.landing && !busy && !hasOpenDialog && !otherDivisionDragging
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("plan-editor-workout-exercises-${workout.id}")
                    .onGloballyPositioned { it.positionInRoot().y.let { top -> containerTop = top; geometry.rowsTop = top }; transfer.refresh() }
                    .layout { measurable, constraints ->
                        val rows = measurable.measure(constraints)
                        layout(rows.width, (rows.height + end.value.roundToInt()).coerceAtLeast(0)) { rows.place(0, 0) }
                    },
            ) {
                var cumulativeSlotTop = 0
                displayed.forEachIndexed { index, item ->
                    if (index == slot) { DropSlot(workout.id, slotHeight); cumulativeSlotTop += slotHeight }
                    val slotTopY = cumulativeSlotTop
                    cumulativeSlotTop += reorder.heightOf(item.id)
                    key(item.id) {
                        WorkoutExerciseRow(
                            item = item,
                            isFirst = index == 0,
                            isLast = index == displayed.lastIndex,
                            canReorder = canReorderDivision,
                            isDragging = reorder.draggedId == item.id,
                            isFloating = transfer.floating && transfer.item?.id == item.id,
                            isSettling = reorder.settlingId == item.id,
                            isAnyDragging = isAnyDragging,
                            isReordering = isReordering,
                            index = if (slot != null && index >= slot) index + 1 else index,
                            slotTopY = slotTopY,
                            dragOffsetY = { if (reorder.draggedId == item.id) reorder.dragOffsetIn(displayedIds) else 0f },
                            settlingOffsetY = { if (reorder.settlingId == item.id) reorder.settlingOffsetY else 0f },
                            onMeasured = { reorder.onMeasured(item.id, it) },
                            onDragStart = {
                                reorder.start(item.id, displayedIds, HapticFeedbackType.LongPress)
                                if (canTransfer && reorder.draggedId == item.id) transfer.start(item, workout.id, reorder)
                            },
                            onDrag = reorder::dragBy,
                            onDragEnd = { drop(persistedIds) },
                            onDragCancel = ::cancelDrag,
                            onEdit = { viewModel.openEditTarget(workout, item) },
                            onMoveUp = { viewModel.moveExercise(workout, item, -1) },
                            onMoveDown = { viewModel.moveExercise(workout, item, +1) },
                            onRemove = { viewModel.removeExercise(item) },
                            onReplace = { viewModel.openReplaceExercise(workout, item) },
                            onMoveToWorkout = if (canTransfer) ({ viewModel.openMoveExercise(workout, item) }) else null,
                            onEditExercise = { onEditExercise(item.exercise.id) },
                            enabled = !busy,
                        )
                    }
                }
                if (slot == displayed.size) DropSlot(workout.id, slotHeight)
            }
            TextButton(
                onClick = { viewModel.openPickExercise(workout) },
                enabled = reorder.draggedId == null && !busy,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Text(resources.getString(R.string.ui_adicionar_exercicio), modifier = Modifier.padding(start = 8.dp))
            }
        }
    }
}

/** UX-FB-32: lugar aberto para o exercício que vem de outra divisão, igual ao da reordenação dentro dela. */
@Composable
private fun DropSlot(workoutId: Long, height: Int) {
    ExerciseDragPlaceholder(
        Modifier
            .fillMaxWidth()
            .height(with(LocalDensity.current) { height.toDp() })
            .padding(horizontal = 4.dp, vertical = 2.dp)
            .testTag("plan-exercise-drop-slot-$workoutId"),
    )
}

@Composable
private fun WorkoutExerciseRow(
    item: WorkoutExercise,
    isFirst: Boolean,
    isLast: Boolean,
    canReorder: Boolean,
    isDragging: Boolean,
    /** Desenhado na camada acima da lista: a linha guarda só o lugar. */
    isFloating: Boolean,
    isSettling: Boolean,
    isAnyDragging: Boolean,
    isReordering: Boolean,
    index: Int,
    slotTopY: Int,
    dragOffsetY: () -> Float,
    settlingOffsetY: () -> Float,
    onMeasured: (Int) -> Unit,
    onDragStart: () -> Unit,
    onDrag: (Float) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
    onEdit: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit,
    onReplace: () -> Unit,
    onMoveToWorkout: (() -> Unit)?,
    onEditExercise: () -> Unit,
    enabled: Boolean,
) {
    val resources = LocalResources.current
    var menu by remember { mutableStateOf(false) }
    val name = item.exercise.name
    var held by remember { mutableStateOf(false) }
    val hold by rememberHoldProgress(held, isDragging)
    val holdGrows = !rememberAnimationsDisabled()

    val neighborSlideOffset = rememberNeighborSlide(index, slotTopY, isDragging || isSettling, isReordering)

    val elevation = ExerciseReorderDefaults.elevation(isDragging)
    val dim by animateFloatAsState(
        if (isAnyDragging && !isDragging) ExerciseReorderDefaults.INACTIVE_ITEM_ALPHA else 1f,
        label = "plan-exercise-drag-dim",
    )
    val itemScale by animateFloatAsState(
        if (isDragging) ExerciseReorderDefaults.DRAG_SCALE else 1f,
        label = "plan-exercise-drag-scale",
    )
    // Setas por exercício foram substituídas pelo arraste; o TalkBack mantém mover para cima/baixo.
    val moveUpLabel = resources.getString(R.string.ui_mover_1_s_para_cima, name)
    val moveDownLabel = resources.getString(R.string.ui_mover_1_s_para_baixo, name)
    val accessibilityActions = buildList {
        if (!isFirst) add(CustomAccessibilityAction(moveUpLabel) { onMoveUp(); true })
        if (!isLast) add(CustomAccessibilityAction(moveDownLabel) { onMoveDown(); true })
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .zIndex(when {
                isDragging -> 2f
                isSettling -> 1f
                else -> 0f
            })
            .onSizeChanged { onMeasured(it.height) },
    ) {
        if (isDragging || isFloating) {
            ExerciseDragPlaceholder(
                Modifier
                    .matchParentSize()
                    .padding(horizontal = 4.dp, vertical = 2.dp)
                    .testTag("plan-exercise-drag-placeholder-${item.id}"),
            )
        }
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp)
                .graphicsLayer {
                    translationY = when {
                        isDragging -> dragOffsetY()
                        isSettling -> settlingOffsetY()
                        else -> neighborSlideOffset.value
                    }
                    val scale = maxOf(itemScale, if (holdGrows) 1f + (ExerciseReorderDefaults.DRAG_SCALE - 1f) * hold else 1f)
                    scaleX = scale
                    scaleY = scale
                    alpha = if (isFloating) 0f else dim
                }
                .testTag("plan-exercise-${item.id}"),
            shape = ExerciseReorderDefaults.DragShape,
            // Segurando a alça, a cor do arraste entra aos poucos e chega completa quando ele é liberado.
            color = ExerciseReorderDefaults.containerColor(isDragging || isSettling).let { base ->
                if (base.alpha >= hold) base else MaterialTheme.colorScheme.primaryContainer.copy(alpha = hold)
            },
            shadowElevation = elevation,
            border = if (isDragging) ExerciseReorderDefaults.draggedBorder() else null,
        ) {
            Row(
                Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(48.dp)
                        .testTag("plan-exercise-drag-${item.id}")
                        .semantics {
                            contentDescription = resources.getString(R.string.plan_exercise_drag_handle, name)
                            if (accessibilityActions.isNotEmpty()) customActions = accessibilityActions
                        }
                        .exerciseDragHandle(item.id, canReorder, longPress = true, onDragStart, onDrag, onDragEnd, onDragCancel,
                            onHoldChange = { held = it }),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painterResource(R.drawable.ic_drag_handle),
                        contentDescription = null,
                        tint = lerp(ExerciseReorderDefaults.handleColor(canReorder, isDragging), MaterialTheme.colorScheme.primary, hold),
                    )
                }
                ExerciseRowText(
                    item,
                    Modifier
                        .weight(1f)
                        .clickable(enabled = !isAnyDragging, onClickLabel = resources.getString(R.string.plan_exercise_open_target, name), onClick = onEdit)
                        .padding(vertical = 4.dp),
                )
                Box {
                    IconButton(onClick = { menu = true }, enabled = enabled && !isAnyDragging,
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("plan-exercise-menu-${item.id}")) {
                        Icon(Icons.Filled.MoreVert, contentDescription = resources.getString(R.string.exercise_options, name))
                    }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        @Composable
                        fun option(label: Int, icon: androidx.compose.ui.graphics.vector.ImageVector, action: () -> Unit) = DropdownMenuItem(
                            text = { Text(resources.getString(label)) },
                            leadingIcon = { Icon(icon, contentDescription = null) },
                            onClick = { menu = false; action() },
                        )
                        // Cadastro global; a meta desta ocorrência abre pelo toque na linha.
                        option(R.string.ui_editar_exercicio, Icons.Filled.Edit, action = onEditExercise)
                        option(R.string.replace_exercise_menu, Icons.Filled.Refresh, action = onReplace)
                        if (onMoveToWorkout != null) option(R.string.move_exercise_menu, Icons.AutoMirrored.Filled.ArrowForward, action = onMoveToWorkout)
                        option(R.string.remove_exercise_menu, Icons.Filled.Delete, action = onRemove)
                    }
                }
            }
        }
    }
}

/** UX-FB-32: alternativa ao arraste; o exercício entra no fim da divisão escolhida. */
@Composable
private fun MoveExerciseDialog(
    dialog: PlanEditorDialog.MoveExercise,
    workouts: List<Workout>,
    onPick: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val resources = LocalResources.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(resources.getString(R.string.move_exercise_title, dialog.item.exercise.name)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                workouts.forEach { workout ->
                    val unavailable = workout.exercises.any { it.exercise.id == dialog.item.exercise.id }
                    val alpha = if (unavailable) 0.38f else 1f
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 56.dp)
                            .clip(ExerciseReorderDefaults.DragShape)
                            .clickable(enabled = !unavailable, role = Role.Button) { onPick(workout.id) }
                            .padding(horizontal = 8.dp, vertical = 8.dp)
                            .testTag("move-exercise-to-${workout.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(Modifier.size(16.dp).background(com.loggym.ui.theme.WorkoutPalette.color(workout.color).copy(alpha = alpha), CircleShape))
                        Column {
                            Text(workout.name, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface.copy(alpha = alpha))
                            if (unavailable) Text(resources.getString(R.string.move_exercise_unavailable),
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(resources.getString(R.string.ui_cancelar)) } },
    )
}

@Composable
private fun NameDialog(
    title: String,
    label: String,
    name: String,
    showBlankError: Boolean,
    onNameChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val resources = LocalResources.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = onNameChange,
                label = { Text(label) },
                singleLine = true,
                isError = showBlankError,
                supportingText = { if (showBlankError) Text(resources.getString(R.string.ui_informe_um_nome)) },
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = { TextButton(onClick = onConfirm) { Text(resources.getString(R.string.ui_salvar)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(resources.getString(R.string.ui_cancelar)) } },
    )
}

@Composable
private fun ApplyToDraftDialog(
    dialog: PlanEditorDialog.ApplyToDraft,
    enabled: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val resources = LocalResources.current
    val message = when (val change = dialog.change) {
        is DraftSyncChange.AddExercise ->
            resources.getString(R.string.plan_apply_to_draft_add, change.exerciseName, dialog.workoutName)
        is DraftSyncChange.UpdateExerciseTarget ->
            resources.getString(R.string.plan_apply_to_draft_update, change.exerciseName, dialog.workoutName)
        is DraftSyncChange.RemoveExercise -> if (change.completedSetsCount > 0) {
            resources.getQuantityString(
                R.plurals.plan_apply_to_draft_remove_completed,
                change.completedSetsCount,
                change.exerciseName,
                dialog.workoutName,
                change.completedSetsCount,
            )
        } else {
            resources.getString(R.string.plan_apply_to_draft_remove, change.exerciseName, dialog.workoutName)
        }
        is DraftSyncChange.ReplaceExercise -> if (change.completedSetsCount > 0) {
            resources.getQuantityString(R.plurals.plan_apply_to_draft_replace_completed, change.completedSetsCount,
                change.previousName, change.exerciseName, dialog.workoutName, change.completedSetsCount)
        } else {
            resources.getString(R.string.plan_apply_to_draft_replace, change.previousName, change.exerciseName, dialog.workoutName)
        }
        is DraftSyncChange.ReorderExercises ->
            resources.getString(R.string.plan_apply_to_draft_reorder, dialog.workoutName)
        is DraftSyncChange.RenameWorkout ->
            resources.getString(R.string.plan_apply_to_draft_rename, change.newName)
    }
    AlertDialog(
        onDismissRequest = { if (enabled) onDismiss() },
        title = { Text(resources.getString(R.string.plan_apply_to_draft_title)) },
        text = { Text(message) },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                enabled = enabled,
                modifier = Modifier.testTag("apply-to-draft-confirm"),
            ) {
                Text(resources.getString(R.string.plan_apply_to_draft_confirm))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = enabled,
                modifier = Modifier.testTag("apply-to-draft-dismiss"),
            ) {
                Text(resources.getString(R.string.plan_apply_to_draft_dismiss))
            }
        },
    )
}

/** S18: nome e cor da divisão no mesmo lugar, salvos juntos. */
@Composable
private fun WorkoutEditDialog(
    dialog: PlanEditorDialog.WorkoutName,
    onNameChange: (String) -> Unit,
    onColorChange: (Int) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val nameLabel = stringResource(R.string.workout_name_placeholder)
    var customColor by rememberSaveable { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.safeDrawingPadding().testTag("workout-edit-dialog"),
        properties = androidx.compose.ui.window.DialogProperties(decorFitsSystemWindows = false),
        title = { Text(stringResource(R.string.workout_edit_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = dialog.name,
                    onValueChange = onNameChange,
                    placeholder = { Text(nameLabel) },
                    singleLine = true,
                    isError = dialog.showBlankError,
                    supportingText = if (dialog.showBlankError) ({ Text(stringResource(R.string.ui_informe_um_nome)) }) else null,
                    modifier = Modifier.fillMaxWidth().semantics { contentDescription = nameLabel },
                )
                Text(stringResource(R.string.workout_color), style = MaterialTheme.typography.labelLarge, modifier = Modifier.semantics { heading() })
                WorkoutColorGrid(dialog.color, dialog.planColors, onColorChange, onCustom = { customColor = true })
            }
        },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(R.string.ui_salvar)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.ui_cancelar)) } },
    )
    // Depois de "Editar divisão", para ficar por cima também quando as janelas são recriadas (rotação).
    if (customColor) CustomColorDialog(dialog.color, onSave = { onColorChange(it); customColor = false }, onDismiss = { customColor = false })
}

