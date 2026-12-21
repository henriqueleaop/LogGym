package com.loggym.ui.session

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.compose.animation.core.tween
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import com.loggym.R
import com.loggym.domain.model.SessionExercise
import com.loggym.domain.model.summary
import com.loggym.ui.components.ExerciseDragPlaceholder
import com.loggym.ui.components.ExerciseReorderDefaults
import com.loggym.ui.components.ExerciseReorderState
import com.loggym.ui.theme.LogGymSpacing
import com.loggym.ui.util.formatRest
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * S16: exercício do treino em andamento dentro do contêiner único de reordenação.
 * Enquanto qualquer exercício é arrastado, as séries recolhem e só o cabeçalho permanece.
 */
@Composable
internal fun SessionExerciseBlock(
    exercise: SessionExercise,
    exerciseIndex: Int,
    lastIndex: Int,
    slotTopY: Int,
    reorder: ExerciseReorderState,
    canReorder: Boolean,
    busy: Boolean,
    onHeaderPositioned: (Float) -> Unit,
    onDragStart: () -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
    highlighted: Boolean,
    onMove: (Int) -> Unit,
    onOpenHistory: () -> Unit,
    onClear: () -> Unit,
    onRemove: () -> Unit,
    onReplace: () -> Unit,
    onNote: () -> Unit,
    sets: @Composable () -> Unit,
) {
    val resources = LocalResources.current
    val isDragging = reorder.draggedId == exercise.id
    val isSettling = reorder.settlingId == exercise.id
    val isAnyDragging = reorder.draggedId != null
    val currentDragStart by rememberUpdatedState(onDragStart)
    val currentDragEnd by rememberUpdatedState(onDragEnd)
    val currentDragCancel by rememberUpdatedState(onDragCancel)

    // Vizinhos deslizam suavemente quando trocam de posição durante o arraste (igual ao editor de plano).
    val slideScope = rememberCoroutineScope()
    var lastSlotTopY by remember { mutableIntStateOf(slotTopY) }
    val neighborSlide = remember { Animatable(0f) }
    SideEffect {
        if (lastSlotTopY != slotTopY) {
            val delta = (lastSlotTopY - slotTopY).toFloat()
            lastSlotTopY = slotTopY
            if (!isDragging && !isSettling && isAnyDragging && abs(delta) > 0.5f) {
                slideScope.launch(start = CoroutineStart.UNDISPATCHED) {
                    neighborSlide.snapTo(neighborSlide.value + delta)
                    neighborSlide.animateTo(0f, ExerciseReorderDefaults.SettleSpring)
                }
            } else if (neighborSlide.value != 0f) {
                slideScope.launch(start = CoroutineStart.UNDISPATCHED) { neighborSlide.snapTo(0f) }
            }
        }
    }
    val elevation by animateDpAsState(if (isDragging) ExerciseReorderDefaults.DragElevation else 0.dp, label = "drag-elevation")
    val alpha by animateFloatAsState(
        if (isAnyDragging && !isDragging) ExerciseReorderDefaults.INACTIVE_ITEM_ALPHA else 1f, label = "drag-dim")
    val scale by animateFloatAsState(if (isDragging) ExerciseReorderDefaults.DRAG_SCALE else 1f, label = "drag-scale")
    val dividerColor = MaterialTheme.colorScheme.outlineVariant
    val moveUpLabel = stringResource(R.string.ui_mover_1_s_para_cima, exercise.name)
    val moveDownLabel = stringResource(R.string.ui_mover_1_s_para_baixo, exercise.name)
    val actions = buildList {
        if (canReorder && exerciseIndex > 0) add(CustomAccessibilityAction(moveUpLabel) { onMove(-1); true })
        if (canReorder && exerciseIndex < lastIndex) add(CustomAccessibilityAction(moveDownLabel) { onMove(1); true })
    }
    val movedLabel = stringResource(R.string.exercise_moved, exercise.name, exerciseIndex + 1)
    val glow by animateFloatAsState(if (highlighted) 1f else 0f, tween(if (highlighted) 180 else 450), label = "moved-glow")
    val glowFill = MaterialTheme.colorScheme.primaryContainer
    val glowBorder = MaterialTheme.colorScheme.primary
    var menu by remember { mutableStateOf(false) }
    Box(
        Modifier
            .fillMaxWidth()
            .zIndex(when { isDragging -> 2f; isSettling -> 1f; else -> 0f })
            .onSizeChanged { reorder.onMeasured(exercise.id, it.height) }
            .drawBehind {
                // Destaque do exercício movido: moldura tonal com folga em volta do bloco, sem mudar a altura dele.
                if (glow > 0f) {
                    val outset = 10.dp.toPx()
                    val inset = 3.dp.toPx()
                    val topLeft = Offset(-outset, inset)
                    val area = Size(size.width + outset * 2, size.height - inset * 2)
                    val radius = CornerRadius(18.dp.toPx())
                    drawRoundRect(glowFill.copy(alpha = 0.32f * glow), topLeft, area, radius)
                    drawRoundRect(glowBorder.copy(alpha = 0.85f * glow), topLeft, area, radius, Stroke(2.dp.toPx()))
                }
                if (exerciseIndex > 0 && !isDragging && !isSettling) {
                    val stroke = 1.dp.toPx()
                    drawLine(dividerColor, Offset(0f, stroke / 2f), Offset(size.width, stroke / 2f), stroke)
                }
            }
            .padding(vertical = if (isAnyDragging) LogGymSpacing.extraSmall else LogGymSpacing.medium)
            .testTag("exercise-block-${exercise.id}"),
    ) {
        if (highlighted) Box(Modifier.matchParentSize().testTag("exercise-focus-${exercise.id}").semantics {
            liveRegion = LiveRegionMode.Polite
            contentDescription = movedLabel
        })
        if (isDragging) ExerciseDragPlaceholder(Modifier.matchParentSize().testTag("exercise-drag-placeholder-${exercise.id}"))
        Surface(
            Modifier.fillMaxWidth().graphicsLayer {
                translationY = when {
                    isDragging -> reorder.dragOffsetY
                    isSettling -> reorder.settlingOffsetY
                    else -> neighborSlide.value
                }
                scaleX = scale; scaleY = scale; this.alpha = alpha
            },
            shape = ExerciseReorderDefaults.DragShape,
            color = if (isDragging) MaterialTheme.colorScheme.surfaceContainerHigh else Color.Transparent,
            shadowElevation = elevation,
            border = if (isDragging) ExerciseReorderDefaults.draggedBorder() else null,
        ) {
            Column(Modifier.fillMaxWidth()) {
                Row(
                    Modifier.fillMaxWidth().testTag("exercise-header-${exercise.id}")
                        .onGloballyPositioned { onHeaderPositioned(it.positionInRoot().y) },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // UX-FB-24: os pontos da alça (que começam a 7/24 do desenho) alinham com a borda da série 1;
                    // o alvo de toque continua com 48 dp e avança 20 dp por baixo do nome, que ganha espaço.
                    Box(
                        Modifier
                            .layout { measurable, _ ->
                                val target = 48.dp.roundToPx()
                                val placeable = measurable.measure(Constraints.fixed(target, target))
                                layout(target - 20.dp.roundToPx(), target) { placeable.place(0, 0) }
                            }
                            .testTag("exercise-drag-${exercise.id}")
                            .semantics {
                                contentDescription = resources.getString(R.string.exercise_drag_handle, exercise.name)
                                if (actions.isNotEmpty()) customActions = actions
                            }
                            .pointerInput(exercise.id, canReorder) {
                                if (!canReorder) return@pointerInput
                                detectVerticalDragGestures(
                                    onDragStart = { currentDragStart() },
                                    onVerticalDrag = { change, amount -> change.consume(); reorder.dragBy(amount) },
                                    onDragEnd = { currentDragEnd() },
                                    onDragCancel = { currentDragCancel() },
                                )
                            },
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Icon(painterResource(R.drawable.ic_drag_handle), null, Modifier.offset(x = -DragDotsInset).testTag("exercise-drag-icon-${exercise.id}"),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (canReorder) 1f else 0.38f))
                    }
                    Column(Modifier.weight(1f)) {
                        Text(exercise.name, Modifier.semantics { heading() },
                            style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp, lineHeight = 24.sp),
                            fontWeight = FontWeight.Medium)
                        Text(
                            if (isAnyDragging) stringResource(R.string.session_exercise_progress,
                                exercise.completedSetCount, exercise.sets.size)
                            else resources.getString(R.string.session_prescription, exercise.target.summary(exercise.isPerSide),
                                formatRest(exercise.target.rest.seconds)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (!isAnyDragging) {
                        if (exercise.exerciseId != null) IconButton(onClick = onOpenHistory, enabled = !busy) {
                            Icon(painterResource(R.drawable.ic_history), stringResource(R.string.exercise_history_open, exercise.name))
                        }
                        com.loggym.ui.components.ExerciseNotebookButton(exercise.name, exercise.note, enabled = !busy, onClick = onNote,
                            modifier = Modifier.testTag("exercise-notebook-${exercise.id}"))
                        Box {
                            IconButton(onClick = { menu = true }, enabled = !busy) {
                                Icon(Icons.Filled.MoreVert, stringResource(R.string.exercise_options, exercise.name))
                            }
                            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.replace_exercise_menu)) },
                                    leadingIcon = { Icon(Icons.Filled.Refresh, contentDescription = null) },
                                    onClick = { menu = false; onReplace() },
                                    modifier = Modifier.testTag("exercise-replace-${exercise.id}"),
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.clear_exercise_menu)) },
                                    leadingIcon = { Icon(painterResource(R.drawable.ic_eraser), null) },
                                    onClick = { menu = false; onClear() },
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.remove_exercise_menu)) },
                                    leadingIcon = { Icon(Icons.Filled.Delete, contentDescription = null) },
                                    onClick = { menu = false; onRemove() },
                                )
                            }
                        }
                    }
                }
                // Recolhe sem animação ao iniciar (o cabeçalho é ancorado pela tela); expande suave ao soltar.
                AnimatedVisibility(!isAnyDragging, enter = expandVertically() + fadeIn(), exit = shrinkVertically(snap()) + fadeOut(snap())) {
                    Column {
                        Spacer(Modifier.height(LogGymSpacing.small))
                        Column(Modifier.testTag("exercise-footer-${exercise.id}")) { sets() }
                    }
                }
            }
        }
    }
}

private fun <T> snap() = androidx.compose.animation.core.snap<T>()

/** Margem do desenho `ic_drag_handle` até a primeira coluna de pontos. */
internal val DragDotsInset = 7.dp
