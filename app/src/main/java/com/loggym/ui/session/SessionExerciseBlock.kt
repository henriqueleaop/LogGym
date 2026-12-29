package com.loggym.ui.session

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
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
import com.loggym.ui.components.ExerciseNameText
import com.loggym.ui.components.SessionTitle
import com.loggym.ui.components.exerciseDragHandle
import com.loggym.ui.components.rememberNeighborSlide
import com.loggym.ui.theme.LogGymSpacing
import com.loggym.ui.util.formatRest

/**
 * S16: exercício do treino em andamento dentro do contêiner único de reordenação.
 *
 * Arrastar leva só o cabeçalho, como uma faixa sob o dedo. As séries ficam esmaecidas no lugar de destino, então a lista
 * mantém o tamanho: nada recolhe, não sobra vazio e o exercício não sai debaixo do dedo.
 */
@Composable
internal fun SessionExerciseBlock(
    exercise: SessionExercise,
    title: SessionTitle,
    exerciseIndex: Int,
    lastIndex: Int,
    slotTopY: Int,
    displayedIds: List<Long>,
    reorder: ExerciseReorderState,
    canReorder: Boolean,
    busy: Boolean,
    onHeaderPositioned: (Float) -> Unit,
    onDragStart: () -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
    highlighted: Boolean,
    onMove: (Int) -> Unit,
    onOpenDetails: () -> Unit,
    onOpenHistory: () -> Unit,
    onClear: () -> Unit,
    onRemove: () -> Unit,
    onReplace: () -> Unit,
    onReplaceVariation: () -> Unit,
    onNote: () -> Unit,
    /** Observações do exercício e da variação: valem para todo treino, ao contrário da anotação do dia. */
    standingNote: String? = null,
    sets: @Composable () -> Unit,
) {
    val resources = LocalResources.current
    val isDragging = reorder.draggedId == exercise.id
    val isSettling = reorder.settlingId == exercise.id
    val isAnyDragging = reorder.draggedId != null
    val neighborSlide = rememberNeighborSlide(exerciseIndex, slotTopY, isDragging || isSettling, reorder.isActive)
    val elevation = ExerciseReorderDefaults.elevation(isDragging)
    val alpha by animateFloatAsState(
        if (isAnyDragging && !isDragging) ExerciseReorderDefaults.INACTIVE_ITEM_ALPHA else 1f, label = "drag-dim")
    val setsAlpha by animateFloatAsState(when {
        isDragging -> LANDING_SETS_ALPHA
        isAnyDragging -> ExerciseReorderDefaults.INACTIVE_ITEM_ALPHA
        else -> 1f
    }, label = "drag-sets")
    // A cada troca, o destino surge já no lugar novo enquanto o vizinho desliza; os dois não se cruzam.
    val landing = remember(exerciseIndex) { Animatable(if (isDragging) 0f else 1f) }
    LaunchedEffect(landing) { landing.animateTo(1f, tween(LANDING_MILLIS, delayMillis = LANDING_MILLIS / 2)) }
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
    val slotPadding = with(LocalDensity.current) { LogGymSpacing.medium.roundToPx() } * 2
    Box(
        Modifier
            .fillMaxWidth()
            .zIndex(when { isDragging -> 2f; isSettling -> 1f; else -> 0f })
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
            .onSizeChanged { reorder.onMeasured(exercise.id, it.height) }
            .padding(vertical = LogGymSpacing.medium)
            .testTag("exercise-block-${exercise.id}"),
    ) {
        if (highlighted) Box(Modifier.matchParentSize().testTag("exercise-focus-${exercise.id}").semantics {
            liveRegion = LiveRegionMode.Polite
            contentDescription = movedLabel
        })
        if (isDragging) ExerciseDragPlaceholder(Modifier.matchParentSize().bleed()
            .graphicsLayer { this.alpha = landing.value }
            .testTag("exercise-drag-placeholder-${exercise.id}"))
        Column {
            Surface(
                Modifier.fillMaxWidth().zIndex(1f).bleed().graphicsLayer {
                    translationY = when {
                        isDragging -> reorder.dragOffsetIn(displayedIds)
                        isSettling -> reorder.settlingOffsetY
                        else -> neighborSlide.value
                    }
                    scaleX = scale; scaleY = scale; this.alpha = alpha
                },
                shape = ExerciseReorderDefaults.DragShape,
                color = ExerciseReorderDefaults.containerColor(isDragging || isSettling),
                shadowElevation = elevation,
                border = if (isDragging) ExerciseReorderDefaults.draggedBorder() else null,
            ) {
                Row(
                    Modifier.padding(horizontal = DragBleedX, vertical = DragBleedY).fillMaxWidth()
                        .onSizeChanged { reorder.onDraggedPartMeasured(exercise.id, it.height + slotPadding) }
                        .testTag("exercise-header-${exercise.id}")
                        .onGloballyPositioned { onHeaderPositioned(it.positionInRoot().y) },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // UX-FB-24: os pontos da alça (que começam a 7/24 do desenho) alinham com a borda da série 1;
                    // o alvo de toque continua com 48 dp e avança 20 dp por baixo do nome, que ganha espaço.
                    // UX-FB-52: ela fica por cima do nome, que agora também recebe toques.
                    Box(
                        Modifier
                            .zIndex(1f)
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
                            .exerciseDragHandle(exercise.id, canReorder, longPress = false, onDragStart, reorder::dragBy, onDragEnd, onDragCancel),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Icon(painterResource(R.drawable.ic_drag_handle), null, Modifier.offset(x = -DragDotsInset).testTag("exercise-drag-icon-${exercise.id}"),
                            tint = ExerciseReorderDefaults.handleColor(canReorder, isDragging))
                    }
                    Column(Modifier.weight(1f)) {
                        // UX-FB-52: a meta fica fora do toque para não disputar a área do ícone da observação.
                        Column(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small)
                            .clickable(enabled = !busy, onClickLabel = stringResource(R.string.session_details_menu), role = Role.Button, onClick = onOpenDetails)
                            .testTag("exercise-title-${exercise.id}")
                            // O resumo é só visual: o leitor de tela ouve os detalhes completos.
                            .semantics { contentDescription = listOf(title.title, title.allDetails).filter { it.isNotEmpty() }.joinToString(". ") }) {
                            ExerciseNameText(title.title, Modifier.semantics { heading() },
                                MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.Medium))
                            if (title.details.isNotEmpty()) Text(title.details, Modifier.testTag("exercise-short-details-${exercise.id}"),
                                maxLines = when {
                                    title.showsAll -> Int.MAX_VALUE
                                    LocalDensity.current.fontScale > LARGE_FONT -> 2
                                    else -> 1
                                },
                                overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                resources.getString(R.string.session_prescription, exercise.target.summary(exercise.isPerSide),
                                    formatRest(exercise.target.rest.seconds)),
                                Modifier.weight(1f, fill = false),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            // A observação do exercício só aparece quando pedida: o texto inteiro aqui disputava espaço com as séries.
                            if (standingNote != null) com.loggym.ui.components.InfoTip(stringResource(R.string.ui_minha_observacao), standingNote,
                                Modifier.testTag("exercise-standing-note-${exercise.id}"), emphasized = true,
                                openLabel = stringResource(R.string.session_standing_note, exercise.name))
                        }
                    }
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
                                text = { Text(stringResource(R.string.session_details_menu)) },
                                leadingIcon = { Icon(Icons.Outlined.Info, contentDescription = null) },
                                onClick = { menu = false; onOpenDetails() },
                                modifier = Modifier.testTag("exercise-details-open-${exercise.id}"),
                            )
                            if (exercise.exerciseId != null) DropdownMenuItem(
                                text = { Text(stringResource(R.string.replace_variation_menu)) },
                                leadingIcon = { Icon(painterResource(R.drawable.ic_swap), contentDescription = null) },
                                onClick = { menu = false; onReplaceVariation() },
                                modifier = Modifier.testTag("exercise-replace-variation-${exercise.id}"),
                            )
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
            Spacer(Modifier.height(LogGymSpacing.small))
            Column(Modifier.graphicsLayer { translationY = neighborSlide.value; this.alpha = setsAlpha * landing.value }
                .testTag("exercise-footer-${exercise.id}")) { sets() }
        }
    }
}

/** Séries do exercício na mão: mostram onde ele vai entrar, sem competir com a faixa sob o dedo. */
private const val LANDING_SETS_ALPHA = 0.4f
private const val LANDING_MILLIS = 160

/** Acima disso, uma linha mal mostraria a pegada. */
private const val LARGE_FONT = 1.3f

/** Folga do destaque em volta do conteúdo durante o arraste. O conteúdo não sai do lugar. */
private val DragBleedX = 8.dp
private val DragBleedY = 6.dp

private fun Modifier.bleed() = layout { measurable, constraints ->
    val x = DragBleedX.roundToPx()
    val y = DragBleedY.roundToPx()
    val placeable = measurable.measure(constraints.offset(x * 2, y * 2))
    layout(placeable.width - x * 2, placeable.height - y * 2) { placeable.place(-x, -y) }
}

/** Margem do desenho `ic_drag_handle` até a primeira coluna de pontos. */
internal val DragDotsInset = 7.dp
