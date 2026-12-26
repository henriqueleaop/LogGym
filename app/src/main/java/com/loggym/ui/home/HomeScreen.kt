package com.loggym.ui.home

import androidx.compose.material3.IconButton
import androidx.compose.ui.res.stringResource
import androidx.compose.material.icons.filled.Close
import android.content.res.Resources
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedIconButton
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.loggym.ui.components.DialogAction
import com.loggym.ui.components.LogGymDialog
import com.loggym.R
import com.loggym.domain.model.Session
import com.loggym.domain.model.SessionExercise
import com.loggym.domain.model.Workout
import com.loggym.domain.model.WorkoutExercise
import com.loggym.domain.model.WorkoutOrder
import com.loggym.domain.model.summary
import com.loggym.ui.components.LoadError
import com.loggym.ui.components.LoadingState
import com.loggym.ui.components.LogGymCardDefaults
import com.loggym.ui.components.LogGymHomeTitle
import com.loggym.ui.components.SortMenu
import com.loggym.ui.navigation.RootNavigationLock
import com.loggym.ui.theme.LogGymSpacing
import com.loggym.ui.theme.logGymSuccessColor
import com.loggym.ui.util.DraftStartDisplay
import com.loggym.ui.util.draftStartDisplay
import java.time.Instant

private const val WORKOUT_PREVIEW_LIMIT = 5
private const val DRAFT_PREVIEW_LIMIT = 4

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onOpenSession: () -> Unit,
    onOpenPlans: () -> Unit,
    onEditWorkout: (planId: Long, workoutId: Long?) -> Unit = { _, _ -> },
    onOpenHistoryDetail: (Long) -> Unit = {},
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val resources = LocalResources.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var draftToDiscard by rememberSaveable { mutableStateOf<Long?>(null) }
    var referenceNow by remember(viewModel, state.draft?.id, state.draft?.startedAt) {
        mutableStateOf(viewModel.currentInstant())
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_START) {
                referenceNow = viewModel.currentInstant()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(state.message) {
        val messageRes = state.message ?: return@LaunchedEffect
        try {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(resources.getString(messageRes))
        } finally {
            viewModel.onMessageShown(messageRes)
        }
    }

    // O resumo entra acima do que já estava na tela: sem rolar, ele ficaria escondido. Só na primeira vez que aparece.
    val list = androidx.compose.foundation.lazy.rememberLazyListState()
    var shownFinished by rememberSaveable { mutableStateOf<Long?>(null) }
    val finishedId = state.finished?.session?.id
    LaunchedEffect(finishedId) {
        if (finishedId != null && finishedId != shownFinished) { shownFinished = finishedId; list.scrollToItem(0) }
    }

    RootNavigationLock(state.isBusy || draftToDiscard != null)
    Scaffold(
        topBar = { TopAppBar(title = { LogGymHomeTitle() }) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .testTag("home-list"),
            state = list,
            contentPadding = PaddingValues(LogGymSpacing.screen),
            verticalArrangement = Arrangement.spacedBy(LogGymSpacing.medium),
        ) {
            if (state.isLoading) item { LoadingState() }
            if (state.failed) item { LoadError(viewModel::retry) }
            state.finished?.let { finished ->
                item(key = "finished") {
                    FinishedCard(finished, onOpen = { onOpenHistoryDetail(finished.session.id) }, onClose = viewModel::dismissFinished)
                }
            }
            state.draft?.let { draft ->
                item(key = "draft") {
                    DraftCard(
                        draft = draft,
                        activePlanName = state.activePlan?.name,
                        referenceNow = referenceNow,
                        enabled = !state.isBusy,
                        onResume = onOpenSession,
                        onDiscard = { draftToDiscard = draft.id },
                    )
                }
            }

            val plan = state.activePlan
            if (!state.isLoading && !state.failed && plan == null) {
                item(key = "no-plan") { NoActivePlanCard(onOpenPlans = onOpenPlans) }
            }
            if (plan != null) {
                item(key = "plan-header") {
                    val title: @Composable (Modifier) -> Unit = { modifier -> Column(
                        modifier = modifier,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = resources.getString(R.string.ui_plano_ativo),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = plan.name,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.semantics { heading() },
                        )
                    } }
                    val order: @Composable (Modifier) -> Unit = { modifier ->
                        // Com uma divisão só não há o que ordenar.
                        if (plan.workouts.size > 1) SortMenu(WorkoutOrder.entries.map { it to stringResource(it.label()) }, state.order, "home-order", modifier, viewModel::selectOrder)
                    }
                    BoxWithConstraints(Modifier.fillMaxWidth().padding(top = if (state.draft != null) LogGymSpacing.small else 0.dp)) {
                        if (maxWidth / LocalDensity.current.fontScale < 340.dp) Column(Modifier.fillMaxWidth()) { title(Modifier); order(Modifier.align(Alignment.End)) }
                        else Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.small)) { title(Modifier.weight(1f)); order(Modifier) }
                    }
                }
                if (plan.workouts.isEmpty()) {
                    item(key = "empty-plan") {
                        EmptyActivePlanWorkoutsCard(
                            enabled = !state.isBusy,
                            onEditPlan = { onEditWorkout(plan.id, null) },
                        )
                    }
                } else {
                    items(state.workouts, key = { it.id }) { workout ->
                        val isCurrentDraft = state.draft?.sourceWorkoutId == workout.id
                        WorkoutCard(
                            workout = workout,
                            isCurrentDraft = isCurrentDraft,
                            // Explica por que a divisão foi para o fim; nas outras ordens não muda nada.
                            isDone = state.order == WorkoutOrder.DONE_LAST && workout.id in state.doneThisWeek,
                            canStart = state.draft == null && !state.isBusy,
                            canResume = isCurrentDraft && !state.isBusy,
                            canEdit = !state.isBusy,
                            onStart = { viewModel.startWorkout(workout.id, onOpenSession) },
                            onResume = onOpenSession,
                            onEdit = { onEditWorkout(plan.id, workout.id) },
                        )
                    }
                }
            }
        }
    }

    draftToDiscard?.let { sessionId ->
        // RF-104: o descarte exige confirmação explícita.
        LogGymDialog(
            onDismissRequest = { draftToDiscard = null },
            title = resources.getString(R.string.ui_descartar_treino),
            confirmButton = { DialogAction(resources.getString(R.string.ui_descartar), {
                    viewModel.discardDraft(sessionId)
                    draftToDiscard = null
                }, enabled = !state.isBusy, destructive = true) },
            dismissButton = { DialogAction(resources.getString(R.string.ui_cancelar), { draftToDiscard = null }) },
        ) {
            Text(resources.getString(R.string.ui_o_treino_em_andamento_sera_apagado_e_nao_aparecera_no_historico))
        }
    }
}

/** RF-101 a RF-103: destaca a sessão em andamento com resumo, progresso e ações de retomar/descartar. */
@Composable
private fun DraftCard(
    draft: Session,
    activePlanName: String?,
    referenceNow: Instant,
    enabled: Boolean,
    onResume: () -> Unit,
    onDiscard: () -> Unit,
) {
    val resources = LocalResources.current
    val done = draft.completedSetCount
    val total = done + draft.pendingSetCount
    val sortedExercises = remember(draft.exercises) { draft.exercises.sortedBy { it.position } }
    var expanded by rememberSaveable(draft.id) { mutableStateOf(false) }
    val hiddenCount = (sortedExercises.size - DRAFT_PREVIEW_LIMIT).coerceAtLeast(0)
    val visibleExercises = if (expanded || hiddenCount == 0) sortedExercises else sortedExercises.take(DRAFT_PREVIEW_LIMIT)

    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home-draft-card"),
    ) {
        Column(
            modifier = Modifier.padding(LogGymSpacing.screen),
            verticalArrangement = Arrangement.spacedBy(LogGymSpacing.small),
        ) {
            Text(
                text = resources.getString(R.string.ui_treino_em_andamento),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = draft.workoutName,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.semantics { heading() },
                )
                if (draft.planName.isNotBlank() && draft.planName != activePlanName) {
                    Text(
                        text = draft.planName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                    )
                }
            }

            if (visibleExercises.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(LogGymSpacing.extraSmall)) {
                    visibleExercises.forEachIndexed { index, exercise ->
                        if (index > 0) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                            )
                        }
                        DraftExerciseSummaryRow(exercise = exercise)
                    }
                    if (hiddenCount > 0) {
                        TextButton(
                            onClick = { expanded = !expanded },
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            ),
                            contentPadding = PaddingValues(horizontal = LogGymSpacing.small, vertical = 0.dp),
                            modifier = Modifier
                                .heightIn(min = LogGymSpacing.touchTarget)
                                .testTag("home-draft-toggle"),
                        ) {
                            Text(
                                text = if (expanded) {
                                    resources.getString(R.string.home_show_less)
                                } else {
                                    resources.getQuantityString(R.plurals.home_more_exercises, hiddenCount, hiddenCount)
                                },
                                style = MaterialTheme.typography.labelLarge,
                            )
                            Spacer(Modifier.width(LogGymSpacing.extraSmall))
                            Icon(
                                imageVector = if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val progressText = formatDraftProgress(
                    resources = resources,
                    start = draft.startedAt.draftStartDisplay(referenceNow),
                    done = done,
                    total = total,
                )
                Text(
                    text = progressText,
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (total > 0) {
                    LinearProgressIndicator(
                        progress = { done.toFloat() / total },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape),
                        trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                        drawStopIndicator = {},
                    )
                }
            }

            val fontScale = LocalDensity.current.fontScale
            BoxWithConstraints(Modifier.fillMaxWidth().padding(top = LogGymSpacing.extraSmall)) {
                val stackActions = maxWidth < 260.dp * fontScale
                if (stackActions) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(LogGymSpacing.small),
                    ) {
                        Button(
                            onClick = onResume,
                            enabled = enabled,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = LogGymSpacing.touchTarget)
                                .testTag("home-draft-resume"),
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(resources.getString(R.string.ui_retomar))
                        }
                        TextButton(
                            onClick = onDiscard,
                            enabled = enabled,
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = LogGymSpacing.touchTarget)
                                .testTag("home-draft-discard"),
                        ) {
                            Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(resources.getString(R.string.ui_descartar))
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.small),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(
                            onClick = onDiscard,
                            enabled = enabled,
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            ),
                            modifier = Modifier
                                .heightIn(min = LogGymSpacing.touchTarget)
                                .testTag("home-draft-discard"),
                        ) {
                            Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(LogGymSpacing.extraSmall))
                            Text(resources.getString(R.string.ui_descartar), maxLines = 1)
                        }
                        Button(
                            onClick = onResume,
                            enabled = enabled,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = LogGymSpacing.touchTarget)
                                .testTag("home-draft-resume"),
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(resources.getString(R.string.ui_retomar), maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DraftExerciseSummaryRow(exercise: SessionExercise) {
    val resources = LocalResources.current
    val done = exercise.completedSetCount
    val total = exercise.sets.size
    val isCompleted = exercise.isCompleted
    val successColor = logGymSuccessColor()
    val cd = if (isCompleted) {
        resources.getQuantityString(R.plurals.home_draft_exercise_completed_cd, total, exercise.name, done, total)
    } else {
        resources.getQuantityString(R.plurals.home_draft_exercise_sets_cd, total, exercise.name, done, total)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .testTag("home-draft-exercise-${exercise.id}")
            .semantics(mergeDescendants = true) { contentDescription = cd },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.small),
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (isCompleted) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = successColor,
                    modifier = Modifier
                        .size(16.dp)
                        .testTag("home-draft-exercise-check-${exercise.id}"),
                )
            }
            Text(
                text = exercise.name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isCompleted) FontWeight.Medium else FontWeight.Normal,
                color = if (isCompleted) successColor else MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = resources.getString(R.string.home_draft_exercise_sets, done, total),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (isCompleted) FontWeight.SemiBold else FontWeight.Normal,
            color = if (isCompleted) {
                successColor
            } else {
                MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
            },
            maxLines = 1,
            softWrap = false,
        )
    }
}

/** RF-07/RF-34: sem plano ativo, direciona para seleção ou criação. */
@Composable
private fun NoActivePlanCard(onOpenPlans: () -> Unit) {
    val resources = LocalResources.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = LogGymCardDefaults.colors(),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(LogGymSpacing.screen), verticalArrangement = Arrangement.spacedBy(LogGymSpacing.small)) {
            Text(resources.getString(R.string.ui_nenhum_plano_ativo), style = MaterialTheme.typography.titleMedium)
            Text(resources.getString(R.string.ui_selecione_ou_crie_um_plano_para_comecar_a_treinar))
            Button(onClick = onOpenPlans) { Text(resources.getString(R.string.ui_ir_para_planos)) }
        }
    }
}

@Composable
private fun EmptyActivePlanWorkoutsCard(enabled: Boolean, onEditPlan: () -> Unit) {
    val resources = LocalResources.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = LogGymCardDefaults.colors(),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(LogGymSpacing.screen), verticalArrangement = Arrangement.spacedBy(LogGymSpacing.small)) {
            Text(
                text = resources.getString(R.string.ui_este_plano_ainda_nao_tem_divisoes_adicione_a_primeira_como_push_ou_treino_a),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(onClick = onEditPlan, enabled = enabled) {
                Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(LogGymSpacing.small))
                Text(resources.getString(R.string.home_edit_plan))
            }
        }
    }
}

@Composable
private fun WorkoutCard(
    workout: Workout,
    isCurrentDraft: Boolean,
    isDone: Boolean,
    canStart: Boolean,
    canResume: Boolean,
    canEdit: Boolean,
    onStart: () -> Unit,
    onResume: () -> Unit,
    onEdit: () -> Unit,
) {
    val resources = LocalResources.current
    val sortedExercises = remember(workout.exercises) { workout.exercises.sortedBy { it.position } }
    val totalSets = remember(sortedExercises) { sortedExercises.sumOf { it.target.targetSets } }
    var expanded by rememberSaveable(workout.id) { mutableStateOf(false) }
    val hiddenCount = (sortedExercises.size - WORKOUT_PREVIEW_LIMIT).coerceAtLeast(0)
    val visibleExercises = if (expanded || hiddenCount == 0) sortedExercises else sortedExercises.take(WORKOUT_PREVIEW_LIMIT)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home-workout-${workout.id}"),
        colors = LogGymCardDefaults.colors(),
        border = BorderStroke(
            width = 1.dp,
            color = if (isCurrentDraft) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(LogGymSpacing.screen),
            verticalArrangement = Arrangement.spacedBy(LogGymSpacing.medium),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.small),
                verticalAlignment = Alignment.Top,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = workout.name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.semantics { heading() },
                    )
                    if (sortedExercises.isNotEmpty()) {
                        val exercisesLabel = resources.getQuantityString(
                            R.plurals.exercise_count,
                            sortedExercises.size,
                            sortedExercises.size,
                        )
                        val setsLabel = resources.getQuantityString(
                            R.plurals.home_sets_count,
                            totalSets,
                            totalSets,
                        )
                        Text(
                            text = resources.getString(R.string.home_workout_summary, exercisesLabel, setsLabel),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (isDone) Row(Modifier.testTag("home-workout-done-${workout.id}"), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.extraSmall)) {
                        Icon(Icons.Filled.Check, contentDescription = null, Modifier.size(16.dp), tint = logGymSuccessColor())
                        Text(stringResource(R.string.workout_done_this_week), style = MaterialTheme.typography.bodySmall, color = logGymSuccessColor())
                    }
                }
                if (isCurrentDraft) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        shape = CircleShape,
                    ) {
                        Text(
                            text = resources.getString(R.string.home_in_progress_badge),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            if (sortedExercises.isEmpty()) {
                Text(
                    text = resources.getQuantityString(R.plurals.exercise_count, 0, 0),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Column {
                    visibleExercises.forEachIndexed { index, item ->
                        if (index > 0) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                            )
                        }
                        WorkoutExercisePreviewRow(item = item)
                    }
                    if (hiddenCount > 0) {
                        TextButton(
                            onClick = { expanded = !expanded },
                            contentPadding = PaddingValues(horizontal = LogGymSpacing.small, vertical = 0.dp),
                            modifier = Modifier
                                .heightIn(min = LogGymSpacing.touchTarget)
                                .testTag("home-workout-toggle-${workout.id}"),
                        ) {
                            Text(
                                text = if (expanded) {
                                    resources.getString(R.string.home_show_less)
                                } else {
                                    resources.getQuantityString(R.plurals.home_more_exercises, hiddenCount, hiddenCount)
                                },
                                style = MaterialTheme.typography.labelLarge,
                            )
                            Spacer(Modifier.width(LogGymSpacing.extraSmall))
                            Icon(
                                imageVector = if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.small, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedIconButton(
                    onClick = onEdit,
                    enabled = canEdit,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .sizeIn(minWidth = LogGymSpacing.touchTarget, minHeight = LogGymSpacing.touchTarget)
                        .testTag("home-workout-edit-${workout.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = resources.getString(R.string.home_edit_workout, workout.name),
                    )
                }
                Button(
                    onClick = if (isCurrentDraft) onResume else onStart,
                    enabled = if (isCurrentDraft) canResume else (canStart && sortedExercises.isNotEmpty()),
                    modifier = Modifier
                        .heightIn(min = LogGymSpacing.touchTarget)
                        .testTag("home-workout-action-${workout.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = resources.getString(if (isCurrentDraft) R.string.ui_retomar else R.string.ui_iniciar),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun WorkoutExercisePreviewRow(item: WorkoutExercise) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.small),
    ) {
        Text(
            text = item.exercise.name,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            shape = RoundedCornerShape(8.dp),
        ) {
            Text(
                text = item.target.summary(item.exercise.isPerSide),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
    }
}

internal fun formatDraftProgress(
    resources: Resources,
    start: DraftStartDisplay,
    done: Int,
    total: Int,
): String {
    // Em pt-BR o CLDR mapeia 0 para `one`; normalizamos para que apenas `total == 1` use singular.
    val quantity = if (total == 1) 1 else 2
    return when (start) {
        is DraftStartDisplay.Today ->
            resources.getQuantityString(R.plurals.home_draft_progress, quantity, start.time, done, total)
        is DraftStartDisplay.Yesterday ->
            resources.getQuantityString(R.plurals.home_draft_progress_yesterday, quantity, start.time, done, total)
        is DraftStartDisplay.OnDate ->
            resources.getQuantityString(R.plurals.home_draft_progress_date, quantity, start.date, start.time, done, total)
    }
}

private const val MAX_FINISHED_RECORDS = 3

/** S16: resumo curto do treino recém-finalizado, com comparação de volume quando há base. */
@Composable
private fun FinishedCard(finished: com.loggym.domain.logic.FinishedSummary, onOpen: () -> Unit, onClose: () -> Unit) {
    val session = finished.session
    val parts = buildList {
        com.loggym.ui.util.sessionDurationSeconds(session.startedAt, session.finishedAt)?.let {
            add(com.loggym.domain.logic.SessionMetrics.formatElapsedDuration(it))
        }
        add(androidx.compose.ui.res.pluralStringResource(R.plurals.history_sets, session.completedSetCount, session.completedSetCount))
        session.volumeKg?.let { add(com.loggym.domain.logic.SessionMetrics.formatVolumeKg(it)) }
    }
    Card(Modifier.fillMaxWidth().testTag("home-finished-card"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer)) {
        Column(Modifier.padding(start = LogGymSpacing.screen, end = LogGymSpacing.small, top = LogGymSpacing.small,
            bottom = LogGymSpacing.small)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.home_finished_title, session.workoutName.trim()), Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium)
                IconButton(onClick = onClose, modifier = Modifier.testTag("home-finished-close")) {
                    Icon(Icons.Filled.Close, stringResource(R.string.home_finished_close))
                }
            }
            Text(parts.joinToString(" · "), style = MaterialTheme.typography.bodyMedium)
            finished.volumeDeltaPercent?.let { delta ->
                Text(stringResource(R.string.home_finished_delta, (if (delta > 0) "+" else "") + delta),
                    Modifier.padding(top = LogGymSpacing.extraSmall).testTag("home-finished-delta"),
                    style = MaterialTheme.typography.bodyMedium)
            }
            if (finished.records.isNotEmpty()) Column(Modifier.padding(top = LogGymSpacing.small).testTag("home-finished-records")) {
                Text(androidx.compose.ui.res.pluralStringResource(R.plurals.records_count, finished.records.size, finished.records.size),
                    style = MaterialTheme.typography.titleSmall)
                finished.records.take(MAX_FINISHED_RECORDS).forEach { record ->
                    Text(stringResource(R.string.record_line, record.name, com.loggym.ui.util.recordValue(record.mark, record.durationSeconds)),
                        style = MaterialTheme.typography.bodyMedium)
                }
                val more = finished.records.size - MAX_FINISHED_RECORDS
                if (more > 0) Text(androidx.compose.ui.res.pluralStringResource(R.plurals.records_more, more, more), style = MaterialTheme.typography.bodyMedium)
            }
            TextButton(onClick = onOpen, modifier = Modifier.testTag("home-finished-open")) {
                Text(stringResource(R.string.home_finished_open))
            }
        }
    }
}
