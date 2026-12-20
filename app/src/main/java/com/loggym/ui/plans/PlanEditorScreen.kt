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
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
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

    Scaffold(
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

    LazyColumn(
        state = listState,
        modifier = modifier.onGloballyPositioned { coordinates ->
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
                modifier = Modifier.animateItem(),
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
    viewModel: PlanEditorViewModel,
) {
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val targetBorder = if (highlighted) MaterialTheme.colorScheme.primary else Color.Transparent
    val borderColor by animateColorAsState(targetBorder, tween(350), label = "workoutFocusBorder")
    val targetContainer = if (highlighted) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
        else MaterialTheme.colorScheme.surface
    val containerColor by animateColorAsState(targetContainer, tween(350), label = "workoutFocusContainer")

    var containerTop by remember { mutableStateOf<Float?>(null) }
    val currentViewportBoundsProvider by rememberUpdatedState(viewportBoundsProvider)
    val currentOnDragActiveChange by rememberUpdatedState(onDragActiveChange)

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
        )
        state
    }
    val operationFailed by viewModel.operationFailed.collectAsStateWithLifecycle()
    LaunchedEffect(operationFailed) { if (operationFailed) reorder.clearPending() }
    LaunchedEffect(busy, hasOpenDialog, otherDivisionDragging) {
        if ((busy || hasOpenDialog || otherDivisionDragging) && reorder.draggedId != null) {
            reorder.cancel()
        }
    }
    LaunchedEffect(reorder.draggedId != null) {
        currentOnDragActiveChange(reorder.draggedId != null)
    }
    DisposableEffect(reorder) {
        onDispose {
            currentOnDragActiveChange(false)
            reorder.dispose()
        }
    }

    val movedDescription = movedPosition?.let { resources.getString(R.string.workout_moved_to, it) }
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("plan-editor-workout-${workout.id}")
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
                Modifier.padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                minTitleWidth = 72.dp,
                // Só identifica a divisão no mapa e no calendário; a edição é pelo lápis.
                leading = {
                    val color = com.loggym.domain.model.WorkoutColors.resolve(workout.color, workout.position, workout.name)
                    Box(Modifier.padding(end = 12.dp).size(16.dp).testTag("plan-workout-color-${workout.id}")
                        .background(com.loggym.ui.theme.WorkoutPalette.color(color), CircleShape))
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
            val canReorderDivision = displayed.size > 1 && !busy && !hasOpenDialog && !otherDivisionDragging
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("plan-editor-workout-exercises-${workout.id}")
                    .onGloballyPositioned { containerTop = it.boundsInRoot().top },
            ) {
                var cumulativeSlotTop = 0
                displayed.forEachIndexed { index, item ->
                    val slotTopY = cumulativeSlotTop
                    cumulativeSlotTop += reorder.heightOf(item.id)
                    key(item.id) {
                        WorkoutExerciseRow(
                            item = item,
                            isFirst = index == 0,
                            isLast = index == displayed.lastIndex,
                            canReorder = canReorderDivision,
                            isDragging = reorder.draggedId == item.id,
                            isSettling = reorder.settlingId == item.id,
                            isAnyDragging = reorder.draggedId != null,
                            slotTopY = slotTopY,
                            dragOffsetY = { if (reorder.draggedId == item.id) reorder.dragOffsetY else 0f },
                            settlingOffsetY = { if (reorder.settlingId == item.id) reorder.settlingOffsetY else 0f },
                            onMeasured = { reorder.onMeasured(item.id, it) },
                            onDragStart = { reorder.start(item.id, displayedIds) },
                            onDrag = reorder::dragBy,
                            onDragEnd = { reorder.end(persistedIds) },
                            onDragCancel = reorder::cancel,
                            onEdit = { viewModel.openEditTarget(workout, item) },
                            onMoveUp = { viewModel.moveExercise(workout, item, -1) },
                            onMoveDown = { viewModel.moveExercise(workout, item, +1) },
                            onRemove = { viewModel.removeExercise(item) },
                            onReplace = { viewModel.openReplaceExercise(workout, item) },
                            onEditExercise = { onEditExercise(item.exercise.id) },
                            enabled = !busy,
                        )
                    }
                }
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

@Composable
private fun WorkoutExerciseRow(
    item: WorkoutExercise,
    isFirst: Boolean,
    isLast: Boolean,
    canReorder: Boolean,
    isDragging: Boolean,
    isSettling: Boolean,
    isAnyDragging: Boolean,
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
    onEditExercise: () -> Unit,
    enabled: Boolean,
) {
    val resources = LocalResources.current
    var menu by remember { mutableStateOf(false) }
    val slideScope = rememberCoroutineScope()
    val target = item.target
    val name = item.exercise.name
    // pointerInput sobrevive a recomposições: lê sempre os callbacks mais recentes (ordem persistida atual).
    val currentDragStart by rememberUpdatedState(onDragStart)
    val currentDrag by rememberUpdatedState(onDrag)
    val currentDragEnd by rememberUpdatedState(onDragEnd)
    val currentDragCancel by rememberUpdatedState(onDragCancel)

    // Animação suave de deslocamento dos vizinhos quando trocam de posição durante o arraste.
    var lastSlotTopY by remember { mutableIntStateOf(slotTopY) }
    val neighborSlideOffset = remember { Animatable(0f) }
    SideEffect {
        if (lastSlotTopY != slotTopY) {
            val delta = (lastSlotTopY - slotTopY).toFloat()
            lastSlotTopY = slotTopY
            if (!isDragging && !isSettling && isAnyDragging && abs(delta) > 0.5f) {
                slideScope.launch(start = CoroutineStart.UNDISPATCHED) {
                    neighborSlideOffset.snapTo(neighborSlideOffset.value + delta)
                    neighborSlideOffset.animateTo(0f, ExerciseReorderDefaults.SettleSpring)
                }
            } else if (neighborSlideOffset.value != 0f) {
                slideScope.launch(start = CoroutineStart.UNDISPATCHED) {
                    neighborSlideOffset.snapTo(0f)
                }
            }
        }
    }

    val elevation by animateDpAsState(
        if (isDragging) ExerciseReorderDefaults.DragElevation else 0.dp,
        label = "plan-exercise-drag-elevation",
    )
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
        if (isDragging) {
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
                    scaleX = itemScale
                    scaleY = itemScale
                    alpha = dim
                }
                .testTag("plan-exercise-${item.id}"),
            shape = ExerciseReorderDefaults.DragShape,
            color = if (isDragging) MaterialTheme.colorScheme.surfaceContainerHigh else Color.Transparent,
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
                            contentDescription = resources.getString(R.string.exercise_drag_handle, name)
                            if (accessibilityActions.isNotEmpty()) customActions = accessibilityActions
                        }
                        .pointerInput(item.id, canReorder) {
                            if (!canReorder) return@pointerInput
                            detectVerticalDragGestures(
                                onDragStart = { currentDragStart() },
                                onVerticalDrag = { change, amount -> change.consume(); currentDrag(amount) },
                                onDragEnd = { currentDragEnd() },
                                onDragCancel = { currentDragCancel() },
                            )
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painterResource(R.drawable.ic_drag_handle),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (canReorder) 1f else 0.38f),
                    )
                }
                Column(
                    Modifier
                        .weight(1f)
                        .clickable(enabled = !isAnyDragging, onClickLabel = resources.getString(R.string.plan_exercise_open_target, name), onClick = onEdit)
                        .padding(vertical = 4.dp),
                ) {
                    Text(name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
                    Text(
                        "${target.summary(item.exercise.isPerSide)} · ${restLabel(target.rest.seconds)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Box {
                    IconButton(onClick = { menu = true }, enabled = enabled && !isAnyDragging,
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("plan-exercise-menu-${item.id}")) {
                        Icon(Icons.Filled.MoreVert, contentDescription = resources.getString(R.string.exercise_options, name))
                    }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        @Composable
                        fun option(label: Int, icon: androidx.compose.ui.graphics.vector.ImageVector, enabled: Boolean = true,
                            note: Int? = null, action: () -> Unit) = DropdownMenuItem(
                            text = {
                                Column {
                                    Text(resources.getString(label))
                                    note?.let { Text(resources.getString(it), style = MaterialTheme.typography.bodySmall) }
                                }
                            },
                            leadingIcon = { Icon(icon, contentDescription = null) },
                            enabled = enabled,
                            onClick = { menu = false; action() },
                        )
                        // Cadastro global; a meta desta ocorrência abre pelo toque na linha. Nativos são somente leitura (RF-18).
                        option(R.string.ui_editar_exercicio, Icons.Filled.Edit, enabled = item.exercise.isCustom,
                            note = R.string.plan_exercise_native_locked.takeUnless { item.exercise.isCustom }, action = onEditExercise)
                        option(R.string.replace_exercise_menu, Icons.Filled.Refresh, action = onReplace)
                        option(R.string.remove_exercise_menu, Icons.Filled.Delete, action = onRemove)
                    }
                }
            }
        }
    }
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
    onColorChange: (Int?) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val nameLabel = stringResource(R.string.workout_name_placeholder)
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
                WorkoutColorPicker(dialog.color, dialog.automaticColor, onColorChange)
            }
        },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(R.string.ui_salvar)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.ui_cancelar)) } },
    )
}

/** Paleta fixa em 5 colunas × 4 linhas, por matiz, ou "Automática" (pela posição da divisão). */
@Composable
private fun WorkoutColorPicker(current: Int?, automatic: Int, onPick: (Int?) -> Unit) {
    com.loggym.domain.model.WorkoutColors.displayOrder.chunked(5).forEachIndexed { row, colors ->
        Row(Modifier.fillMaxWidth()) {
            colors.forEachIndexed { column, index ->
                val selected = current == index
                val label = stringResource(R.string.workout_color_option, row * 5 + column + 1)
                Box(Modifier.weight(1f).height(48.dp).clip(CircleShape)
                    .clickable(role = androidx.compose.ui.semantics.Role.RadioButton, onClickLabel = label) { onPick(index) }
                    .testTag("workout-color-$index")
                    .semantics { contentDescription = label; this.selected = selected },
                    contentAlignment = Alignment.Center) {
                    Box(Modifier.size(40.dp).background(com.loggym.ui.theme.WorkoutPalette.color(index), CircleShape)
                        .then(if (selected) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape) else Modifier),
                        contentAlignment = Alignment.Center) {
                        if (selected) Icon(Icons.Filled.Check, null, tint = MaterialTheme.colorScheme.surface)
                    }
                }
            }
        }
    }
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { onPick(null) }.testTag("workout-color-auto"),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        RadioButton(selected = current == null, onClick = { onPick(null) })
        Box(Modifier.size(16.dp).background(com.loggym.ui.theme.WorkoutPalette.color(automatic), CircleShape))
        Text(stringResource(R.string.workout_color_auto))
    }
}
