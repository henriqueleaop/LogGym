package com.loggym.ui.session

import com.loggym.ui.components.source
import com.loggym.ui.components.EmptyScreen
import com.loggym.ui.components.ExerciseTargetSheet
import com.loggym.ui.components.EmptyArt
import com.loggym.ui.components.EmptyAction
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.runtime.key
import com.loggym.ui.components.DialogAction
import com.loggym.ui.components.LogGymDialog
import com.loggym.ui.components.ExerciseReorderState
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.loggym.R
import com.loggym.domain.model.SetSide
import com.loggym.domain.logic.SessionMetrics
import com.loggym.domain.logic.SessionSummaryMetrics
import com.loggym.domain.model.*
import com.loggym.ui.components.ExerciseDragPlaceholder
import com.loggym.ui.components.ExerciseReorderDefaults
import com.loggym.ui.components.LogGymCardDefaults
import com.loggym.ui.exercises.picker.ExercisePickerHost
import com.loggym.ui.history.ExerciseHistorySheet
import com.loggym.ui.history.ExerciseHistoryViewModel
import com.loggym.ui.theme.LogGymSpacing
import com.loggym.ui.util.formatRest
import java.time.Duration
import java.util.Locale

/** Exercício a manter à vista; [token] distingue pedidos seguidos para o mesmo exercício. */
private data class ExerciseFocusRequest(val id: Long, val headerTop: Float, val token: Int)

/** Tempo que a rolagem acompanha a expansão dos cards depois de soltar. */
private const val FOCUS_FOLLOW_NANOS = 700_000_000L
private const val FOCUS_HIGHLIGHT_MILLIS = 1_600L
/** O cabeçalho para na metade de cima da tela, para as séries também ficarem visíveis. */
private const val FOCUS_MAX_VIEWPORT_FRACTION = 0.4f

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SessionScreen(
    onBack: () -> Unit,
    onCreateExercise: (() -> Unit)? = null,
    onExitOutcome: (SessionExitOutcome) -> Unit = { onBack() },
    viewModel: SessionViewModel = hiltViewModel(),
    historyViewModel: ExerciseHistoryViewModel = hiltViewModel(),
) {
    val resources = LocalResources.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val pick by viewModel.picker.state.collectAsStateWithLifecycle()
    val library by viewModel.library.collectAsStateWithLifecycle()
    val libraryFailed by viewModel.libraryFailed.collectAsStateWithLifecycle()
    val history by historyViewModel.uiState.collectAsStateWithLifecycle()
    var historyId by rememberSaveable { mutableStateOf<Long?>(null) }
    var noteId by rememberSaveable { mutableStateOf<Long?>(null) }
    var detailsId by rememberSaveable { mutableStateOf<Long?>(null) }
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
    var editingSide by rememberSaveable { mutableStateOf<SetSide?>(null) }
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val selectedHistory = state.session?.exercises?.firstOrNull { it.id == historyId }
    val closeHistory = {
        historyViewModel.close(); historyId = null
    }
    LaunchedEffect(historyId, selectedHistory?.exerciseId, selectedHistory?.trackingType) {
        if (historyId != null && !state.isLoading && selectedHistory == null) { closeHistory(); return@LaunchedEffect }
        selectedHistory?.exerciseId?.let { historyViewModel.open(it, selectedHistory.trackingType) }
    }
    val snackbar = remember { SnackbarHostState() }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_START) viewModel.setActive(true)
            if (event == Lifecycle.Event.ON_STOP) viewModel.setActive(false)
        }
        owner.lifecycle.addObserver(observer)
        viewModel.setActive(owner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
        onDispose { owner.lifecycle.removeObserver(observer); viewModel.setActive(false) }
    }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { /* Permissão opcional: temporizador e som continuam operando normalmente. */ }
    LaunchedEffect(state.requestNotificationPermission) {
        if (state.requestNotificationPermission) {
            viewModel.notificationPermissionPromptHandled()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
    var exitHandled by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(state.exitReady, state.exitOutcome) {
        if (state.exitReady && !exitHandled) {
            exitHandled = true
            onExitOutcome(state.exitOutcome ?: SessionExitOutcome.BACK)
        }
    }
    LaunchedEffect(state.message) {
        val messageRes = state.message ?: return@LaunchedEffect
        try {
            snackbar.currentSnackbarData?.dismiss()
            snackbar.showSnackbar(resources.getString(messageRes))
        } finally {
            viewModel.messageShown(messageRes)
        }
    }
    BackHandler(enabled = !state.exitReady) { viewModel.back() }
    var sessionMenu by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    // S16: mesma lógica do editor de plano (contêiner único, trocas por alturas medidas). Só o cabeçalho do exercício
    // acompanha o dedo; as séries ficam no lugar de destino e a lista não muda de tamanho.
    var viewportBounds by remember { mutableStateOf<Pair<Float, Float>?>(null) }
    var exercisesTop by remember { mutableStateOf<Float?>(null) }
    val headerTops = remember { mutableMapOf<Long, Float>() }
    val reorder = remember(listState, viewModel, density) {
        ExerciseReorderState(
            onCommit = viewModel::reorderExercises,
            listState = listState,
            scope = scope,
            haptic = haptic,
            density = density,
            viewportBoundsProvider = { viewportBounds },
            containerTopProvider = { exercisesTop },
            maxAutoscrollDpPerSec = ExerciseReorderDefaults.SESSION_MAX_AUTOSCROLL_DP_PER_SEC,
        )
    }
    DisposableEffect(reorder) {
        onDispose { reorder.dispose() }
    }
    // UX-FB-18: ao mover pelo leitor de tela, a rolagem acompanha o exercício, com a borda destacada por instantes.
    var focusRequest by remember { mutableStateOf<ExerciseFocusRequest?>(null) }
    var highlightedId by remember { mutableStateOf<Long?>(null) }
    // Exercício movido e a ordem esperada; o destaque só aparece quando a ordem gravada é essa.
    var moved by remember(state.session?.id) { mutableStateOf<Pair<Long, List<Long>>?>(null) }
    LaunchedEffect(state.error, state.busy) {
        if (state.error != null && !state.busy) { reorder.clearPending(); moved = null }
    }
    LaunchedEffect(moved, state.session?.exercises?.map { it.id }) {
        val (id, order) = moved ?: return@LaunchedEffect
        if (state.session?.exercises?.map { it.id } == order) { moved = null; highlightedId = id }
    }
    /** Altura em que o exercício fica à vista com as próprias séries abaixo. */
    fun focusTop(headerTop: Float, top: Float, bottom: Float) =
        headerTop.coerceIn(top + with(density) { LogGymSpacing.medium.toPx() }, top + (bottom - top) * FOCUS_MAX_VIEWPORT_FRACTION)
    LaunchedEffect(focusRequest) {
        val request = focusRequest ?: return@LaunchedEffect
        val (top, bottom) = viewportBounds ?: return@LaunchedEffect
        val target = focusTop(request.headerTop, top, bottom)
        val start = withFrameNanos { it }
        do {
            val now = withFrameNanos { it }
            val delta = (headerTops[request.id] ?: break) - target
            if (kotlin.math.abs(delta) > 0.5f) listState.scrollBy(delta)
        } while (now - start < FOCUS_FOLLOW_NANOS)
    }
    LaunchedEffect(highlightedId) {
        if (highlightedId != null) {
            kotlinx.coroutines.delay(FOCUS_HIGHLIGHT_MILLIS)
            highlightedId = null
        }
    }
    fun focusExercise(id: Long, newOrder: List<Long>) {
        focusRequest = headerTops[id]?.let { ExerciseFocusRequest(id, it, (focusRequest?.token ?: 0) + 1) }
        highlightedId = null
        moved = id to newOrder
    }
    val displayedExercises = state.session?.let { reorder.displayed(it.exercises) { e -> e.id } }.orEmpty()
    val currentDisplayedIds by rememberUpdatedState(displayedExercises.map { it.id })
    val persistedIds by rememberUpdatedState(state.session?.exercises?.map { it.id }.orEmpty())

    var dropScroll by remember { mutableStateOf<Job?>(null) }
    /** Ao soltar, o cabeçalho desliza até as séries enquanto a lista rola o necessário para o exercício ficar à vista. */
    fun scrollToDropped(id: Long, order: List<Long>) {
        val (top, bottom) = viewportBounds ?: return
        val slotTop = (exercisesTop ?: return) + reorder.topOf(id, order) + with(density) { LogGymSpacing.medium.toPx() }
        val delta = slotTop - focusTop(slotTop, top, bottom)
        dropScroll?.cancel()
        dropScroll = scope.launch { listState.animateScrollBy(delta, ExerciseReorderDefaults.SettleSpring) }
    }
    fun dropExercise(id: Long) {
        if (reorder.draggedId != id) return
        reorder.settleOrder()
        scrollToDropped(id, reorder.currentOrder)
        if (reorder.end(persistedIds)) moved = reorder.pendingOrder?.let { id to it }
    }
    fun cancelDrag() {
        reorder.draggedId?.let { scrollToDropped(it, persistedIds) }
        reorder.cancel()
    }
    LaunchedEffect(state.busy, editingId, historyId, detailsId, state.dialog, state.targetEdit != null, pick) {
        if (state.busy || state.targetEdit != null || editingId != null || historyId != null || detailsId != null || state.dialog != null || pick != null) cancelDrag()
    }

    /** Leva os valores da folha ao ViewModel pelo mesmo caminho da digitação (debounce/protocolo S6). */
    fun applyDraft(exercise: SessionExercise, set: SessionSet, side: SetSide?, draft: SetDraft) {
        if (side != null) { viewModel.editSide(set.id, side, draft.side, draft.applyWeightToNext); return }
        if (set.isCompleted) return
        viewModel.edit(set.id) { it.copy(weight = draft.weight, reps = draft.reps, duration = draft.duration) }
        if (draft.applyWeightToNext && exercise.trackingType == TrackingType.WEIGHT_REPS) {
            exercise.sets.dropWhile { it.id != set.id }.drop(1).filter { !it.isCompleted }.forEach { next ->
                viewModel.edit(next.id) { it.copy(weight = draft.weight) }
            }
        }
    }
    fun openEditor(target: SetTarget) { editingSide = target.side; editingId = target.set.id }
    /** Lado em contagem no cronômetro de tempo, para destacar o bloco certo. */
    val counting = state.session?.let { s ->
        val timer = s.setTimer ?: return@let null
        val phase = state.setTimerPhase
        val set = s.exercises.firstNotNullOfOrNull { e -> e.sets.firstOrNull { it.id == timer.setId } } ?: return@let null
        SetTarget(set, timer.side ?: if (phase is com.loggym.domain.logic.SetTimer.Phase.Preparing ||
            (phase as? com.loggym.domain.logic.SetTimer.Phase.Counting)?.side == 0) SetSide.LEFT else SetSide.RIGHT)
    }

    Scaffold(
        topBar = {
            Column {
                TopAppBar(title = {
                    Text(
                        state.session?.workoutName ?: resources.getString(R.string.ui_treino),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }, navigationIcon = {
                    IconButton(onClick = viewModel::back, enabled = !state.busy) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = resources.getString(R.string.ui_voltar_e_salvar))
                    }
                }, actions = {
                    if (state.session != null) {
                        // Desabilitado com diálogo aberto ou sem exercícios: o botão de confirmação é o único "Finalizar" ativo.
                        TextButton(
                            onClick = viewModel::requestFinish,
                            enabled = !state.busy && state.dialog == null && state.session?.exercises?.isNotEmpty() == true,
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Text(resources.getString(R.string.ui_finalizar), style = MaterialTheme.typography.titleMedium)
                        }
                        Box {
                            IconButton(onClick = { sessionMenu = true }, enabled = !state.busy) {
                                Icon(Icons.Filled.MoreVert, resources.getString(R.string.session_options))
                            }
                            DropdownMenu(expanded = sessionMenu, onDismissRequest = { sessionMenu = false }) {
                                DropdownMenuItem(
                                    text = { Text(resources.getString(R.string.ui_adicionar_exercicio)) },
                                    leadingIcon = { Icon(Icons.Filled.Add, contentDescription = null) },
                                    onClick = {
                                        sessionMenu = false
                                        focus.clearFocus()
                                        keyboard?.hide()
                                        viewModel.openAddExercise()
                                    },
                                )
                                DropdownMenuItem(text = { Text(resources.getString(R.string.discard_session_menu)) },
                                    leadingIcon = { Icon(Icons.Filled.Delete, contentDescription = null) },
                                    onClick = { sessionMenu = false; viewModel.requestDiscard() })
                            }
                        }
                    }
                })
                state.session?.let { session ->
                    val total = session.completedSetCount + session.pendingSetCount
                    if (total > 0) {
                        val progressDescription = pluralStringResource(
                            R.plurals.session_progress_cd,
                            total,
                            session.completedSetCount,
                            total,
                        )
                        LinearProgressIndicator(
                            progress = { session.completedSetCount.toFloat() / total },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("session-progress-bar")
                                .semantics { contentDescription = progressDescription },
                            drawStopIndicator = {},
                        )
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            if (state.session != null) Column(Modifier.fillMaxWidth().navigationBarsPadding()
                .padding(horizontal = LogGymSpacing.medium, vertical = LogGymSpacing.small),
                verticalArrangement = Arrangement.spacedBy(LogGymSpacing.extraSmall)) {
                // Estado só aparece quando exige atenção; o salvamento normal é silencioso.
                when {
                    state.error != null -> TextButton(onClick = viewModel::retry, enabled = !state.busy,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) {
                        Text(resources.getString(R.string.session_save_retry))
                    }
                    state.saving -> Text(resources.getString(R.string.ui_salvando), style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                val setTimer = state.session?.setTimer
                val phase = state.setTimerPhase
                if (setTimer != null && phase != null) {
                    val name = state.session?.exercises?.firstOrNull { e -> e.sets.any { it.id == setTimer.setId } }?.name.orEmpty()
                    SetTimerCard(name, setTimer, phase, !state.busy, viewModel::stopSetTimer, viewModel::cancelSetTimer)
                }
                if (setTimer == null) state.remainingSeconds?.let { seconds ->
                    val total = state.session?.restTimer?.let { Duration.between(it.startedAt, it.endsAt).seconds } ?: 0L
                    val sides = state.session?.restBetweenSides == true
                    val next = state.session?.takeIf { sides }?.let { s ->
                        s.exercises.firstNotNullOfOrNull { e -> e.sets.firstOrNull { it.id == s.restSetId } }?.confirmedSide?.other
                    }
                    val resting = state.session?.let { s -> s.exercises.firstOrNull { e -> e.sets.any { it.id == s.restSetId } } }
                    RestCard(seconds, total, sides, next, !state.busy, resting?.let { it.name to { viewModel.openTargetEdit(it.id, startsAtRest = true) } }, viewModel::skipRest)
                }
                if (state.allDone && !state.celebrate && state.remainingSeconds == null && state.dialog == null) {
                    Button(onClick = viewModel::requestFinish, enabled = !state.busy,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag("all-done-finish-compact")) {
                        Text(stringResource(R.string.all_done_finish))
                    }
                }
            }
        },
    ) { padding ->
        if (!state.isLoading && state.session == null && state.error == null) EmptyScreen(EmptyArt.WORKOUT, stringResource(R.string.ui_nenhum_treino_em_andamento),
            stringResource(R.string.session_none_body), Modifier.padding(padding), EmptyAction(stringResource(R.string.empty_go_home), enabled = !state.busy, onClick = viewModel::back))
        else LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)
                .onGloballyPositioned { val r = it.boundsInRoot(); viewportBounds = r.top to r.bottom },
            state = listState,
            contentPadding = PaddingValues(
                start = LogGymSpacing.screen,
                end = LogGymSpacing.screen,
                top = LogGymSpacing.extraSmall,
                bottom = LogGymSpacing.section,
            ),
        ) {
            if (state.isLoading) item { CircularProgressIndicator() }
            state.error?.let { error -> item {
                Text(resources.getString(error), color = MaterialTheme.colorScheme.error)
                TextButton(onClick = viewModel::retry, enabled = !state.busy) { Text(resources.getString(R.string.retry)) }
            } }
            val session = state.session
            if (!state.isLoading && session == null) item { TextButton(onClick = viewModel::back, enabled = !state.busy) { Text(resources.getString(R.string.ui_voltar_a_home)) } }
            if (session != null) {
                if (displayedExercises.isNotEmpty()) item(key = "session-exercises") {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .testTag("session-exercises")
                            .onGloballyPositioned { exercisesTop = it.positionInRoot().y },
                    ) {
                        val displayedIds = displayedExercises.map { it.id }
                        val titles = com.loggym.ui.components.sessionTitles(displayedExercises)
                        var cumulativeSlotTop = 0
                        displayedExercises.forEachIndexed { exerciseIndex, exercise ->
                            val slotTopY = cumulativeSlotTop
                            cumulativeSlotTop += reorder.heightOf(exercise.id)
                            key(exercise.id) {
                                SessionExerciseBlock(
                                    exercise = exercise,
                                    title = titles[exerciseIndex],
                                    exerciseIndex = exerciseIndex,
                                    lastIndex = displayedExercises.lastIndex,
                                    slotTopY = slotTopY,
                                    displayedIds = displayedIds,
                                    reorder = reorder,
                                    canReorder = displayedExercises.size > 1 && !state.busy,
                                    busy = state.busy,
                                    onHeaderPositioned = { headerTops[exercise.id] = it },
                                    onDragStart = {
                                        focus.clearFocus()
                                        keyboard?.hide()
                                        focusRequest = null; highlightedId = null; moved = null
                                        dropScroll?.cancel()
                                        reorder.start(exercise.id, currentDisplayedIds)
                                    },
                                    onDragEnd = { dropExercise(exercise.id) },
                                    onDragCancel = ::cancelDrag,
                                    highlighted = highlightedId == exercise.id,
                                    onMove = { delta ->
                                        val order = persistedIds.toMutableList()
                                        val from = order.indexOf(exercise.id)
                                        if (from >= 0 && from + delta in order.indices) {
                                            order.add(from + delta, order.removeAt(from))
                                            focusExercise(exercise.id, order)
                                        }
                                        viewModel.moveExercise(exercise.id, delta)
                                    },
                                    onOpenDetails = { focus.clearFocus(); keyboard?.hide(); detailsId = exercise.id },
                                    onEditTarget = { focus.clearFocus(); keyboard?.hide(); viewModel.openTargetEdit(exercise.id) },
                                    onOpenHistory = {
                                        focus.clearFocus(); keyboard?.hide(); historyId = exercise.id
                                    },
                                    onClear = { viewModel.requestClearExercise(exercise.id) },
                                    onRemove = { viewModel.requestRemoveExercise(exercise.id) },
                                    onReplace = { focus.clearFocus(); keyboard?.hide(); viewModel.openReplaceExercise(exercise.id) },
                                    onReplaceVariation = { focus.clearFocus(); keyboard?.hide(); viewModel.openReplaceVariation(exercise.id) },
                                    onNote = { focus.clearFocus(); keyboard?.hide(); noteId = exercise.id },
                                    hasStandingNote = library.standingNote(exercise.exerciseId) != null,
                                ) {
                                    SetTilesRow(exercise, state.entries, state.busy,
                                        onPrimary = { target ->
                                            val (set, side) = target
                                            val entry = state.entries[set.id] ?: SetEntry.from(set)
                                            val done = if (side == null) set.isCompleted else set.isConfirmed(side)
                                            val type = exercise.trackingType
                                            when {
                                                // S16: série de tempo pendente: toque inicia o cronômetro; tocar de novo para.
                                                type == TrackingType.TIME && !done ->
                                                    if (state.session?.setTimer?.setId == set.id) viewModel.stopSetTimer()
                                                    else viewModel.startSetTimer(set.id, side)
                                                !done && side != null && entry.side(side).readyToConfirm(type) -> viewModel.confirmSide(set.id, side)
                                                !done && side == null && entry.readyToComplete(type) -> viewModel.toggle(set.id)
                                                else -> openEditor(target)
                                            }
                                        },
                                        onEdit = ::openEditor,
                                        onRemove = { set -> viewModel.remove(set.id) },
                                        onAdd = { viewModel.add(exercise.id) },
                                        counting = counting)
                                }
                            }
                        }
                    }
                }
                if (displayedExercises.isEmpty()) {
                    item(key = "session-empty-exercises") {
                        SessionEmptyExercisesCard(
                            enabled = !state.busy,
                            onAddExercise = {
                                focus.clearFocus()
                                keyboard?.hide()
                                viewModel.openAddExercise()
                            },
                            onDiscard = viewModel::requestDiscard,
                            modifier = Modifier.padding(top = LogGymSpacing.small),
                        )
                    }
                } else {
                    item(key = "session-add-exercise") {
                        OutlinedButton(
                            onClick = {
                                focus.clearFocus()
                                keyboard?.hide()
                                viewModel.openAddExercise()
                            },
                            enabled = !state.busy && reorder.draggedId == null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = LogGymSpacing.small)
                                .testTag("session-add-exercise"),
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Text(
                                resources.getString(R.string.ui_adicionar_exercicio),
                                modifier = Modifier.padding(start = 8.dp),
                            )
                        }
                    }
                }
                item(key = "session-summary") {
                    val summaryMetrics = remember(session) { SessionMetrics.summarize(session) }
                    SessionSummaryCard(
                        elapsedSeconds = state.elapsedSeconds,
                        metrics = summaryMetrics,
                        modifier = Modifier.padding(top = LogGymSpacing.medium),
                    )
                }
            }
        }
    }
    state.session?.let { session ->
        if (state.celebrate && state.dialog == null && !state.exitReady) {
            val metrics = remember(session) { SessionMetrics.summarize(session) }
            AllDoneDialog(state.elapsedSeconds, metrics, !state.busy, viewModel::requestFinish, viewModel::dismissCelebration)
        }
    }
    val editing = state.session?.exercises?.firstNotNullOfOrNull { exercise ->
        exercise.sets.indexOfFirst { it.id == editingId }.takeIf { it >= 0 }?.let { Triple(exercise, exercise.sets[it], it + 1) }
    }
    LaunchedEffect(editingId, editing == null, state.isLoading) {
        if (editingId != null && editing == null && !state.isLoading) editingId = null
    }
    if (editing != null) {
        val (exercise, set, index) = editing
        val side = if (exercise.isUnilateral) editingSide ?: SetSide.LEFT else null
        fun textOf(item: SessionSet) = (state.entries[item.id] ?: SetEntry.from(item)).side(side ?: SetSide.LEFT)
        val entry = textOf(set)
        val following = exercise.sets.dropWhile { it.id != set.id }.drop(1)
            .filter { if (side == null) !it.isCompleted else !it.isConfirmed(side) }
        // Propaga a carga por padrão só quando as próximas séries ainda não têm carga própria.
        val applyDefault = following.all { next -> textOf(next).weight.let { it.isBlank() || it == entry.weight } }
        key(set.id, side) {
            SetEditorSheet(exercise, set, index, entry, state.busy, applyDefault,
                mirrorDefault = side != null && viewModel.mirrorsByDefault(set.id, side),
                onDismiss = { draft -> applyDraft(exercise, set, side, draft); editingId = null },
                onSave = { draft -> applyDraft(exercise, set, side, draft); editingId = null },
                onComplete = { draft ->
                    if (side != null) viewModel.confirmSide(set.id, side, draft.side, draft.applyWeightToNext, draft.mirrorToOther)
                    else { applyDraft(exercise, set, null, draft); viewModel.toggle(set.id) }
                    editingId = null
                },
                onUncomplete = { if (side != null) viewModel.unconfirmSide(set.id, side) else viewModel.toggle(set.id) },
                onRemove = { viewModel.remove(set.id); editingId = null },
                onStartTimer = if (exercise.trackingType == TrackingType.TIME && !set.isCompleted) {
                    { draft ->
                        applyDraft(exercise, set, side, draft.copy(applyWeightToNext = false))
                        viewModel.startSetTimer(set.id, side); editingId = null
                    }
                } else null,
                side = side)
        }
    }
    // UX-FB-24: caderninho com a anotação deste treino e as dos treinos concluídos.
    val noteExercise = state.session?.exercises?.firstOrNull { it.id == noteId }
    LaunchedEffect(noteId, noteExercise?.exerciseId, state.isLoading) {
        val id = noteId
        when {
            id == null -> viewModel.notebook.close()
            noteExercise != null -> viewModel.notebook.open(id, noteExercise.exerciseId, before = null)
            !state.isLoading -> noteId = null
        }
    }
    if (noteExercise != null) {
        val previous by viewModel.notebook.uiState.collectAsStateWithLifecycle()
        com.loggym.ui.components.ExerciseNotebookSheet(noteExercise.source()?.title ?: noteExercise.name, noteExercise.note, editable = true, busy = state.busy,
            previous = previous, showPrevious = noteExercise.exerciseId != null, standingNote = library.standingNote(noteExercise.exerciseId),
            onSave = { text -> viewModel.saveNote(noteExercise.id, text); noteId = null },
            onMore = viewModel.notebook::more, onRetry = viewModel.notebook::retry, onDismiss = { noteId = null })
    }
    // UX-FB-52: o que o cabeçalho resume.
    val detailed = state.session?.exercises?.firstOrNull { it.id == detailsId }
    LaunchedEffect(detailsId, detailed == null, state.isLoading) {
        if (detailsId != null && detailed == null && !state.isLoading) detailsId = null
    }
    if (detailed != null) SessionExerciseDetailsSheet(detailed, library.standingNote(detailed.exerciseId),
        onEditTarget = { detailsId = null; viewModel.openTargetEdit(detailed.id) },
        onHistory = { detailsId = null; historyId = detailed.id }, onDismiss = { detailsId = null })
    // UX-FB-63: meta e descanso, sem sair do treino.
    state.targetEdit?.let { edit ->
        ExerciseTargetSheet(edit.exerciseName, edit.form, edit.error, viewModel::updateTargetEdit, viewModel::saveTargetEdit, viewModel::closeTargetEdit,
            confirmEnabled = !state.busy, title = R.string.session_target_edit, startsAtRest = edit.startsAtRest) {
            state.error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
            if (edit.planItemId != null) SwitchRow(stringResource(R.string.session_target_plan), edit.updatePlan, !state.busy, "target-update-plan",
                stringResource(R.string.session_target_plan_help), viewModel::setTargetEditUpdatesPlan)
        }
    }
    if (historyId != null && selectedHistory != null) {
        key(selectedHistory.id) { ExerciseHistorySheet(selectedHistory.name, history, closeHistory, historyViewModel::more, historyViewModel::retry) }
    }
    state.dialog?.let { dialog ->
        val removeTarget = state.session?.exercises?.firstOrNull { it.id == state.removeExerciseId }
        LogGymDialog(
            onDismissRequest = viewModel::dismissDialog,
            title = when (dialog) {
                SessionDialog.CLEAR_EXERCISE -> resources.getString(R.string.clear_exercise_named,
                    state.session?.exercises?.firstOrNull { it.id == state.clearExerciseId }?.name.orEmpty())
                SessionDialog.REMOVE_EXERCISE -> resources.getString(R.string.remove_exercise_named,
                    removeTarget?.name.orEmpty())
                SessionDialog.DISCARD -> resources.getString(R.string.ui_descartar_treino)
                SessionDialog.FINISH -> resources.getString(R.string.ui_finalizar_treino_2)
            },
            confirmButton = { DialogAction(resources.getString(when (dialog) {
                SessionDialog.CLEAR_EXERCISE -> R.string.clear_action
                SessionDialog.REMOVE_EXERCISE -> R.string.remove_action
                SessionDialog.DISCARD -> R.string.ui_descartar
                SessionDialog.FINISH -> R.string.ui_finalizar
            }), {
                when (dialog) {
                    SessionDialog.CLEAR_EXERCISE -> viewModel.confirmClearExercise()
                    SessionDialog.REMOVE_EXERCISE -> viewModel.confirmRemoveExercise()
                    SessionDialog.DISCARD -> viewModel.confirmDiscard()
                    SessionDialog.FINISH -> viewModel.confirmFinish()
                }
            }, enabled = !state.busy, destructive = dialog != SessionDialog.FINISH) },
            dismissButton = { DialogAction(resources.getString(R.string.ui_cancelar), viewModel::dismissDialog, enabled = !state.busy) },
        ) {
            when (dialog) {
                SessionDialog.CLEAR_EXERCISE -> Column(verticalArrangement = Arrangement.spacedBy(LogGymSpacing.small)) {
                    Text(stringResource(R.string.clear_exercise_help))
                    state.error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
                }
                SessionDialog.REMOVE_EXERCISE -> Column(verticalArrangement = Arrangement.spacedBy(LogGymSpacing.small)) {
                    Text(stringResource(R.string.remove_exercise_help))
                    val completedCount = removeTarget?.sets?.count { it.isCompleted } ?: 0
                    if (completedCount > 0) {
                        Text(
                            pluralStringResource(R.plurals.remove_exercise_completed_warning, completedCount, completedCount),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    state.error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
                }
                SessionDialog.DISCARD -> Text(
                    resources.getString(R.string.ui_o_treino_em_andamento_sera_apagado_e_nao_aparecera_no_historico),
                )
                SessionDialog.FINISH -> Column(verticalArrangement = Arrangement.spacedBy(LogGymSpacing.small)) {
                    val pending = state.session?.pendingSetCount ?: 0
                    if (pending > 0) Text(resources.getQuantityString(R.plurals.pending_sets, pending, pending))
                    val half = state.session?.halfDoneSetCount ?: 0
                    if (half > 0) Text(resources.getQuantityString(R.plurals.half_done_sets, half, half),
                        color = MaterialTheme.colorScheme.error)
                    if (state.incompleteCount > 0) Text(resources.getQuantityString(R.plurals.incomplete_sets, state.incompleteCount, state.incompleteCount))
                    // S15: registro parcial — conta presença, fica fora das métricas; pode ser alterado no histórico.
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("finish-partial")
                            .toggleable(value = state.finishAsPartial, enabled = !state.busy, role = Role.Switch,
                                onValueChange = viewModel::setFinishAsPartial),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(R.string.partial_record), style = MaterialTheme.typography.bodyLarge)
                            Text(stringResource(R.string.partial_record_hint), style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = state.finishAsPartial, onCheckedChange = null)
                    }
                }
            }
        }
    }
    pick?.let { current ->
        ExercisePickerHost(viewModel.picker, current, library, viewModel.pickerRules(current, state.session), state.busy, libraryFailed,
            viewModel::retryLibrary, onConfirm = viewModel::confirmPick, onCreate = onCreateExercise)
    }
}

/** Descanso em cartão flutuante com progresso; derivado do instante persistido (RF-87 a RF-95). */
@Composable
private fun RestCard(seconds: Long, totalSeconds: Long, betweenSides: Boolean, nextSide: SetSide?, enabled: Boolean,
    /** Exercício que originou o descanso e a ação de mudar o tempo dele. */
    edit: Pair<String, () -> Unit>?, onSkip: () -> Unit) {
    val title = stringResource(if (betweenSides) R.string.side_rest_title else R.string.rest_title)
    val description = stringResource(R.string.rest_remaining, seconds / 60, seconds % 60)
    Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface, shadowElevation = 6.dp, tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth().testTag("rest-banner")) {
        Column(Modifier.padding(start = 20.dp, end = 8.dp, top = 10.dp, bottom = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // O próximo lado já aparece em destaque nos blocos; aqui é só para o leitor de tela.
                val next = nextSide?.let { stringResource(R.string.side_rest_next, stringResource(it.label()).lowercase()) }
                Column(Modifier.weight(1f).semantics(mergeDescendants = true) {
                    liveRegion = LiveRegionMode.Polite
                    if (seconds > 0) contentDescription = listOfNotNull(title, description, next).joinToString(". ")
                }) {
                    if (seconds == 0L) Text(stringResource(if (betweenSides) R.string.side_rest_finished else R.string.rest_finished), style = MaterialTheme.typography.titleLarge)
                    else {
                        Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60),
                            style = MaterialTheme.typography.displaySmall)
                    }
                }
                if (seconds > 0) edit?.let { (name, onEdit) ->
                    IconButton(onEdit, Modifier.size(LogGymSpacing.touchTarget).testTag("rest-edit"), enabled) { Icon(Icons.Filled.Edit, stringResource(R.string.session_target_edit_of, name)) }
                }
                TextButton(onClick = onSkip, enabled = enabled, modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)) {
                    Text(stringResource(R.string.rest_skip))
                }
            }
            if (seconds > 0 && totalSeconds > 0) LinearProgressIndicator(
                progress = { (1f - seconds.toFloat() / totalSeconds).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().padding(end = 12.dp).height(6.dp).clearAndSetSemantics {},
                drawStopIndicator = {})
        }
    }
}

/**
 * S16: cronômetro da série de tempo no rodapé (mesma área do descanso): preparação 3-2-1, contagem até a meta,
 * troca de lado no unilateral e, depois da meta, o tempo extra até Parar. Vibra a cada mudança de fase.
 */
@Composable
private fun SetTimerCard(exerciseName: String, timer: com.loggym.domain.logic.SetTimer,
    phase: com.loggym.domain.logic.SetTimer.Phase, enabled: Boolean, onStop: () -> Unit, onCancel: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    val phaseKey = when (phase) {
        is com.loggym.domain.logic.SetTimer.Phase.Preparing -> "prep"
        is com.loggym.domain.logic.SetTimer.Phase.Counting -> "count${phase.side}"
        is com.loggym.domain.logic.SetTimer.Phase.Switching -> "switch"
        is com.loggym.domain.logic.SetTimer.Phase.Overtime -> "over"
    }
    LaunchedEffect(phaseKey) {
        if (phaseKey != "prep") haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
    }
    val (big, label, progress) = when (phase) {
        is com.loggym.domain.logic.SetTimer.Phase.Preparing ->
            Triple("${phase.secondsLeft}", stringResource(R.string.set_timer_prepare), null)
        is com.loggym.domain.logic.SetTimer.Phase.Counting -> Triple(
            com.loggym.ui.util.formatSetDuration(phase.remainingSeconds.toInt()),
            if (timer.sides == 2 || timer.side != null) stringResource(if (phase.side == 0) R.string.set_timer_side_left else R.string.set_timer_side_right)
            else com.loggym.ui.util.formatSetDuration(timer.targetSeconds), phase.progress)
        is com.loggym.domain.logic.SetTimer.Phase.Switching ->
            Triple("${phase.secondsLeft}", stringResource(R.string.set_timer_switch), null)
        is com.loggym.domain.logic.SetTimer.Phase.Overtime ->
            Triple("+" + com.loggym.ui.util.formatSetDuration(phase.extraSeconds.toInt()), stringResource(R.string.set_timer_overtime), 1f)
    }
    val overtime = phase is com.loggym.domain.logic.SetTimer.Phase.Overtime
    Surface(shape = RoundedCornerShape(24.dp),
        color = if (overtime) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = if (overtime) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSurface,
        shadowElevation = 6.dp, tonalElevation = 2.dp, modifier = Modifier.fillMaxWidth().testTag("set-timer-banner")) {
        Column(Modifier.padding(start = 20.dp, end = 8.dp, top = 10.dp, bottom = 12.dp)) {
            Text(exerciseName, style = MaterialTheme.typography.labelLarge, maxLines = 1)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
                    Text(big, style = MaterialTheme.typography.displaySmall, modifier = Modifier.testTag("set-timer-value"))
                    Text(label.uppercase(), style = MaterialTheme.typography.labelMedium, letterSpacing = 1.2.sp, maxLines = 1)
                }
                TextButton(onClick = onCancel, enabled = enabled, modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    .testTag("set-timer-cancel")) { Text(stringResource(R.string.set_timer_cancel)) }
                Button(onClick = onStop, enabled = enabled && phase !is com.loggym.domain.logic.SetTimer.Phase.Preparing,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("set-timer-stop")) { Text(stringResource(R.string.set_timer_stop)) }
            }
            if (progress != null) LinearProgressIndicator(progress = { progress.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().padding(end = 12.dp, top = 4.dp).height(6.dp).clearAndSetSemantics {},
                drawStopIndicator = {})
        }
    }
}

/**
 * S16: ao registrar a última série — confete, vibração (o som vem do ViewModel) e a pergunta "Finalizar agora?".
 * "Continuar treinando" fecha; o botão "Finalizar treino" fica fixo no rodapé.
 */
@Composable
private fun AllDoneDialog(elapsedSeconds: Long, metrics: SessionSummaryMetrics, enabled: Boolean,
    onFinish: () -> Unit, onContinue: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(Unit) { haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.Confirm) }
    val parts = buildList {
        add(SessionMetrics.formatElapsedDuration(elapsedSeconds))
        add(pluralStringResource(R.plurals.history_sets, metrics.completedSets, metrics.completedSets))
        metrics.totalVolumeKg?.let { add(SessionMetrics.formatVolumeKg(it)) }
    }
    androidx.compose.ui.window.Dialog(onDismissRequest = onContinue,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            com.loggym.ui.components.ConfettiBurst(Modifier.fillMaxSize())
            Surface(shape = AlertDialogDefaults.shape, color = AlertDialogDefaults.containerColor,
                tonalElevation = AlertDialogDefaults.TonalElevation, modifier = Modifier.padding(horizontal = 32.dp).fillMaxWidth().testTag("all-done-dialog")) {
                Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(LogGymSpacing.medium),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("🎉", style = MaterialTheme.typography.displayMedium, modifier = Modifier.clearAndSetSemantics {})
                    Column(Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(stringResource(R.string.all_done_title), style = MaterialTheme.typography.headlineSmall)
                        Text(parts.joinToString(" · "), style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(LogGymSpacing.small))
                        Text(stringResource(R.string.all_done_question), style = MaterialTheme.typography.bodyLarge)
                    }
                    Button(onClick = onFinish, enabled = enabled, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
                        .testTag("all-done-finish")) { Text(stringResource(R.string.all_done_finish)) }
                    TextButton(onClick = onContinue, enabled = enabled, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        .testTag("all-done-continue")) { Text(stringResource(R.string.all_done_continue)) }
                }
            }
        }
    }
}

/** Resumo compacto ao final da sessão: tempo ativo decorrido, séries concluídas e Volume Load (Etapa C). */
@Composable
private fun SessionSummaryCard(
    elapsedSeconds: Long,
    metrics: SessionSummaryMetrics,
    modifier: Modifier = Modifier,
) {
    val elapsedText = SessionMetrics.formatElapsedDuration(elapsedSeconds)
    val setsText = stringResource(R.string.session_summary_sets_value, metrics.completedSets, metrics.totalSets)
    val volumeText = SessionMetrics.formatVolumeKg(metrics.totalVolumeKg)
    val elapsedLabel = stringResource(R.string.session_summary_elapsed_label)
    val setsLabel = stringResource(R.string.session_summary_sets_label)
    val volumeLabel = stringResource(R.string.session_summary_volume_label)
    val setsDescription = pluralStringResource(
        R.plurals.session_summary_sets_cd,
        metrics.totalSets,
        metrics.completedSets,
        metrics.totalSets,
    )
    val volumeDescription = if (metrics.totalVolumeKg == null) {
        stringResource(R.string.session_summary_volume_unavailable_cd)
    } else null
    val fontScale = LocalDensity.current.fontScale

    OutlinedCard(
        modifier = modifier.fillMaxWidth().testTag("session-summary-card"),
        colors = LogGymCardDefaults.colors(),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(LogGymSpacing.screen),
            verticalArrangement = Arrangement.spacedBy(LogGymSpacing.medium),
        ) {
            Text(
                text = stringResource(R.string.session_summary_title),
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                when {
                    maxWidth >= 280.dp && fontScale <= 1.25f -> Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.medium),
                    ) {
                        SessionMetricItem(
                            value = elapsedText,
                            label = elapsedLabel,
                            tag = "session-summary-elapsed",
                            modifier = Modifier.weight(1f),
                        )
                        SessionMetricItem(
                            value = setsText,
                            label = setsLabel,
                            tag = "session-summary-sets",
                            description = setsDescription,
                            modifier = Modifier.weight(1f),
                        )
                        SessionMetricItem(
                            value = volumeText,
                            label = volumeLabel,
                            tag = "session-summary-volume",
                            description = volumeDescription,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    maxWidth >= 240.dp && fontScale <= 1.5f -> Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(LogGymSpacing.medium),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.medium),
                        ) {
                            SessionMetricItem(
                                value = elapsedText,
                                label = elapsedLabel,
                                tag = "session-summary-elapsed",
                                modifier = Modifier.weight(1f),
                            )
                            SessionMetricItem(
                                value = setsText,
                                label = setsLabel,
                                tag = "session-summary-sets",
                                description = setsDescription,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        SessionMetricItem(
                            value = volumeText,
                            label = volumeLabel,
                            tag = "session-summary-volume",
                            description = volumeDescription,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    else -> Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(LogGymSpacing.small),
                    ) {
                        SessionMetricItem(
                            value = elapsedText,
                            label = elapsedLabel,
                            tag = "session-summary-elapsed",
                            modifier = Modifier.fillMaxWidth(),
                        )
                        SessionMetricItem(
                            value = setsText,
                            label = setsLabel,
                            tag = "session-summary-sets",
                            description = setsDescription,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        SessionMetricItem(
                            value = volumeText,
                            label = volumeLabel,
                            tag = "session-summary-volume",
                            description = volumeDescription,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SessionMetricItem(
    value: String,
    label: String,
    tag: String,
    modifier: Modifier = Modifier,
    description: String? = null,
) {
    Column(
        modifier = modifier
            .testTag(tag)
            .semantics(mergeDescendants = true) {
                if (description != null) contentDescription = description
            },
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(
                fontSize = 18.sp,
                lineHeight = 24.sp,
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum",
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Estado informativo exibido quando todos os exercícios do treino em andamento foram removidos. */
@Composable
private fun SessionEmptyExercisesCard(
    enabled: Boolean,
    onAddExercise: () -> Unit,
    onDiscard: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("session-empty-exercises-card"),
        colors = LogGymCardDefaults.colors(),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(LogGymSpacing.screen),
            verticalArrangement = Arrangement.spacedBy(LogGymSpacing.medium),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.small),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp),
                )
                Text(
                    text = stringResource(R.string.session_empty_exercises_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.semantics { heading() },
                )
            }
            Text(
                text = stringResource(R.string.session_empty_exercises_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(LogGymSpacing.small),
            ) {
                Button(
                    onClick = onAddExercise,
                    enabled = enabled,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("session-empty-add-exercise"),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Text(
                        text = stringResource(R.string.ui_adicionar_exercicio),
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
                OutlinedButton(
                    onClick = onDiscard,
                    enabled = enabled,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("session-empty-discard"),
                ) {
                    Icon(Icons.Filled.Delete, contentDescription = null)
                    Text(
                        text = stringResource(R.string.discard_session_menu),
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }
        }
    }
}
