package com.loggym.ui.session

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.loggym.R
import com.loggym.domain.model.ExerciseTarget
import com.loggym.domain.model.SetSide
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.loggym.domain.logic.SetValues
import com.loggym.domain.model.*
import com.loggym.ui.theme.LogGymSpacing

internal val TileWidth = 76.dp
private val TileShape = RoundedCornerShape(14.dp)
private val ColumnGap = 6.dp

/** Meta curta exibida após a barra: "8", "8–12" ou (S16) "0:30". */
internal fun ExerciseTarget.tileGoal(): String = when (this) {
    is ExerciseTarget.Repetitions -> if (repMin == repMax) "$repMax" else "$repMin–$repMax"
    is ExerciseTarget.Timed -> com.loggym.ui.util.formatSetDuration(durationSeconds)
}

/** S18: série e, no unilateral, lado sobre o qual o toque age. */
internal data class SetTarget(val set: SessionSet, val side: SetSide? = null)

/**
 * S11: séries como blocos tocáveis. A parte superior conclui a série em um toque quando os valores
 * estão completos (senão abre a folha de edição), e pressionar e segurar sempre abre a folha sem
 * concluir assim que o limite de long press é atingido; a inferior sempre abre a folha.
 * S18: no unilateral cada série é uma coluna com dois blocos, esquerdo em cima e direito embaixo, cada um
 * com ação, carga e confirmação próprias. Conclusão e escrita continuam no ViewModel.
 */
@Composable
internal fun SetTilesRow(exercise: SessionExercise, entries: Map<Long, SetEntry>, busy: Boolean,
    onPrimary: (SetTarget) -> Unit, onEdit: (SetTarget) -> Unit,
    onRemove: (SessionSet) -> Unit, onAdd: () -> Unit, counting: SetTarget? = null) {
    val nextId = exercise.sets.firstOrNull { !it.isCompleted }?.id
    val addLabel = stringResource(R.string.ui_adicionar_serie)
    TilesFlow(if (exercise.isUnilateral) LogGymSpacing.medium else LogGymSpacing.small, tiles = {
        exercise.sets.forEachIndexed { position, set ->
            val entry = entries[set.id] ?: SetEntry.from(set)
            val locked = busy
            if (exercise.isUnilateral) SetColumn(exercise, set, position + 1, entry, set.id == nextId, locked,
                counting?.takeIf { it.set.id == set.id }?.side, onPrimary, onEdit) { onRemove(set) }
            else SetTile(exercise, set, position + 1, entry, set.id == nextId, locked,
                { onPrimary(SetTarget(set)) }, { onEdit(SetTarget(set)) }, { onRemove(set) })
        }
    }, label = {
        // Mesma linha do rótulo "Série N", para o botão começar junto dos blocos.
        if (exercise.isUnilateral) Text("", style = MaterialTheme.typography.labelMedium)
    }, block = {
        Box(Modifier.width(IntrinsicSize.Max).widthIn(min = TileWidth).clearAndSetSemantics {}) {
            TileBody(top = tileText("0", exercise.target.tileGoal()), bottom = stringResource(R.string.set_tile_weight, "0"),
                completed = false, current = false, busy = true, primaryLabel = "", editLabel = "", description = "", state = null,
                badge = if (exercise.isUnilateral) "" else null, tag = "add-size", onPrimary = {}, onEdit = {})
        }
    }, add = {
        OutlinedCard(onClick = onAdd, enabled = !busy, shape = TileShape,
            modifier = Modifier.testTag("exercise-add-${exercise.id}").semantics { contentDescription = addLabel }) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Add, null, tint = MaterialTheme.colorScheme.primary)
            }
        }
    })
    // Avisos continuam textuais, fora dos blocos, para não depender só de cor.
    exercise.sets.forEachIndexed { position, set ->
        val entry = entries[set.id] ?: SetEntry.from(set)
        val recorded = SetValues(set.weightKg, set.reps, set.durationSeconds, set.sidesSplit, set.weightKgRight, set.repsRight,
            set.durationSecondsRight)
        val half = set.confirmedSide.takeIf { exercise.isUnilateral }
        val incomplete = if (half != null) recorded.side(half).isIncomplete(exercise.trackingType)
            else set.isCompleted && recorded.isIncomplete(exercise.trackingType)
        val warning = entry.error ?: if (incomplete) R.string.incomplete_set_warning else null
        if (warning != null) Text(stringResource(R.string.set_warning, position + 1, stringResource(warning)),
            color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(top = LogGymSpacing.extraSmall))
    }
}

/**
 * Séries lado a lado, quebrando a linha quando não cabem. [label] e [block] só são medidos: dão ao botão [add] a posição e o tamanho
 * de um bloco em qualquer fonte. UX-FB-52: sem espaço ao lado da última série, ele vira uma faixa baixa na largura toda, em vez de
 * um bloco inteiro sozinho na linha.
 */
@Composable
private fun TilesFlow(rowGap: Dp, tiles: @Composable () -> Unit, label: @Composable () -> Unit, block: @Composable () -> Unit, add: @Composable () -> Unit) =
    Layout(listOf(tiles, label, block, add), Modifier.fillMaxWidth()) { (tileItems, labelItems, blockItems, addItems), constraints ->
        val width = constraints.maxWidth
        val loose = Constraints(maxWidth = width)
        val gap = LogGymSpacing.small.roundToPx()
        val lineGap = rowGap.roundToPx()
        var x = 0; var y = 0; var lineHeight = 0
        val placed = tileItems.map { item ->
            val tile = item.measure(loose)
            if (x > 0 && x + tile.width > width) { y += lineHeight + lineGap; x = 0; lineHeight = 0 }
            Triple(tile, x, y).also { x += tile.width + gap; lineHeight = maxOf(lineHeight, tile.height) }
        }
        val size = blockItems.single().measure(loose)
        val top = labelItems.firstOrNull()?.measure(loose)?.let { it.height + ColumnGap.roundToPx() } ?: 0
        val fits = placed.isEmpty() || x + size.width <= width
        if (!fits) { y += lineHeight + lineGap; x = 0; lineHeight = 0 }
        val button = addItems.single().measure(if (fits) Constraints.fixed(size.width, size.height) else Constraints.fixed(width, LogGymSpacing.touchTarget.roundToPx()))
        val buttonY = if (fits) y + top else y
        layout(width, maxOf(y + lineHeight, buttonY + button.height)) {
            placed.forEach { (tile, tileX, tileY) -> tile.placeRelative(tileX, tileY) }
            button.placeRelative(x, buttonY)
        }
    }

/** S18: uma série unilateral. O par continua sendo uma única série, também para o leitor de tela. */
@Composable
private fun SetColumn(exercise: SessionExercise, set: SessionSet, index: Int, entry: SetEntry, next: Boolean, busy: Boolean,
    counting: SetSide?, onPrimary: (SetTarget) -> Unit, onEdit: (SetTarget) -> Unit, onRemove: () -> Unit) {
    val timed = exercise.trackingType == TrackingType.TIME
    val removeLabel = stringResource(R.string.remove_whole_set, index)
    val expected = counting ?: if (next) set.confirmedSide?.other ?: SetSide.LEFT else null
    Column(Modifier.width(IntrinsicSize.Max).widthIn(min = TileWidth).testTag("set-row-${set.id}").semantics {
        isTraversalGroup = true
        if (!set.isCompleted && !busy) customActions = listOf(CustomAccessibilityAction(removeLabel) { onRemove(); true })
    }, verticalArrangement = Arrangement.spacedBy(ColumnGap)) {
        Text(stringResource(R.string.set_number, index), style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 4.dp).clearAndSetSemantics {})
        SetSide.entries.forEach { side ->
            val value = entry.side(side)
            val confirmed = set.isConfirmed(side)
            val sideName = stringResource(side.label()).lowercase()
            val state = stringResource(if (confirmed) R.string.set_side_confirmed else R.string.set_pending).lowercase()
            val amount = (if (timed) value.duration else value.reps).ifBlank { stringResource(R.string.set_side_blank) }
            val summary = stringResource(if (timed) R.string.set_side_summary_time else R.string.set_side_summary, index, sideName,
                amount, exercise.target.spokenGoal()) +
                (if (value.weight.isBlank()) "" else stringResource(R.string.set_side_summary_weight, value.weight)) + ", " + state
            TileBody(
                top = tileText(if (timed) com.loggym.ui.util.formatSetDurationText(value.duration) else value.reps,
                    exercise.target.tileGoal()),
                bottom = if (timed && value.weight.isBlank()) stringResource(R.string.set_tile_edit_short)
                    else stringResource(R.string.set_tile_weight, value.weight.ifBlank { "–" }),
                completed = confirmed,
                current = side == expected,
                busy = busy,
                primaryLabel = stringResource(when {
                    confirmed -> R.string.set_side_edit
                    timed -> R.string.set_side_start_timer
                    else -> R.string.set_side_confirm
                }, sideName),
                editLabel = stringResource(R.string.set_side_edit_of, index, sideName),
                description = summary,
                state = null,
                badge = stringResource(if (side == SetSide.LEFT) R.string.side_left_letter else R.string.side_right_letter),
                tag = "set-${set.id}-" + side.name.lowercase(),
                onPrimary = { onPrimary(SetTarget(set, side)) },
                onEdit = { onEdit(SetTarget(set, side)) },
            )
        }
    }
}

internal fun SetSide.label(): Int = if (this == SetSide.LEFT) R.string.side_left else R.string.side_right

@Composable
private fun ExerciseTarget.spokenGoal(): String = when (this) {
    is ExerciseTarget.Repetitions -> if (repMin == repMax) "$repMax" else stringResource(R.string.set_side_goal_range, repMin, repMax)
    is ExerciseTarget.Timed -> "$durationSeconds"
}

private fun tileText(value: String, goal: String) = buildAnnotatedString {
    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(value.ifBlank { "–" }) }
    withStyle(SpanStyle(fontSize = 0.72.em)) { append("/$goal") }
}

@Composable
private fun SetTile(exercise: SessionExercise, set: SessionSet, index: Int, entry: SetEntry, current: Boolean,
    busy: Boolean, onPrimary: () -> Unit, onEdit: () -> Unit, onRemove: () -> Unit) {
    val timed = exercise.trackingType == TrackingType.TIME
    val removeLabel = stringResource(R.string.ui_remover_serie_1_s, index)
    val timedGoal = (exercise.target as? ExerciseTarget.Timed)?.durationSeconds?.toString().orEmpty()
    val summary = if (timed) stringResource(R.string.set_tile_summary_time, index, entry.duration.ifBlank { "–" }, timedGoal)
        else stringResource(R.string.set_tile_summary, index, entry.reps.ifBlank { "–" }, exercise.target.tileGoal(),
            entry.weight.ifBlank { "–" })
    // S16: em série de tempo pendente o toque inicia o cronômetro.
    val primaryLabel = stringResource(when {
        set.isCompleted -> R.string.set_edit
        timed -> R.string.set_timer_start_for
        else -> R.string.ui_concluir_serie_1_s_de_2_s
    }, index, exercise.name)
    Column(Modifier.width(IntrinsicSize.Max).widthIn(min = TileWidth).testTag("set-row-${set.id}").semantics {
        isTraversalGroup = true
        if (!set.isCompleted && !busy) customActions = listOf(CustomAccessibilityAction(removeLabel) { onRemove(); true })
    }) {
        TileBody(
            top = tileText(if (timed) com.loggym.ui.util.formatSetDurationText(entry.duration) else entry.reps, exercise.target.tileGoal()),
            // S16: série de tempo mostra a carga opcional quando houver.
            bottom = if (timed && entry.weight.isBlank()) stringResource(R.string.set_tile_edit_short)
                else stringResource(R.string.set_tile_weight, entry.weight.ifBlank { "–" }),
            completed = set.isCompleted,
            current = current,
            busy = busy,
            primaryLabel = primaryLabel,
            editLabel = stringResource(R.string.set_edit, index, exercise.name),
            description = primaryLabel,
            state = stringResource(if (set.isCompleted) R.string.set_completed else R.string.set_pending) + ". " + summary,
            badge = null,
            tag = "set-${set.id}",
            onPrimary = onPrimary,
            onEdit = onEdit,
        )
    }
}

/** Bloco de duas áreas usado pela série bilateral e por cada lado da unilateral. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TileBody(top: AnnotatedString, bottom: String, completed: Boolean, current: Boolean, busy: Boolean,
    primaryLabel: String, editLabel: String, description: String, state: String?, badge: String?, tag: String,
    onPrimary: () -> Unit, onEdit: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val topColor by animateColorAsState(when {
        completed -> scheme.primary
        current -> scheme.primaryContainer
        else -> scheme.surfaceContainerHigh
    }, tween(150), label = "set-top")
    val topContent = when {
        completed -> scheme.onPrimary
        current -> scheme.onPrimaryContainer
        else -> scheme.onSurfaceVariant
    }
    val bottomColor = if (completed || current) scheme.secondaryContainer else scheme.surfaceContainer
    val bottomContent = if (completed || current) scheme.onSecondaryContainer else scheme.onSurfaceVariant
    Column(Modifier.fillMaxWidth()) {
        Surface(color = topColor, contentColor = topContent,
            shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp),
            border = if (current && !completed) BorderStroke(2.dp, scheme.primary) else null,
            modifier = Modifier.fillMaxWidth()) {
            // Interação dentro do Surface para o ripple respeitar o recorte e o feedback visual aparecer ao segurar.
            Box(Modifier.fillMaxWidth().heightIn(min = if (badge == null) 64.dp else 56.dp)
                .combinedClickable(
                    enabled = !busy,
                    role = Role.Button,
                    onClickLabel = primaryLabel,
                    onClick = onPrimary,
                    onLongClickLabel = editLabel,
                    onLongClick = onEdit,
                )
                .testTag("$tag-primary")
                .semantics(mergeDescendants = true) {
                    contentDescription = description
                    if (state != null) stateDescription = state
                    selected = completed
                },
                contentAlignment = Alignment.Center) {
                badge?.let {
                    Text(it, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold,
                        modifier = Modifier.align(Alignment.TopStart).padding(start = 8.dp, top = 3.dp).clearAndSetSemantics {})
                }
                FitSingleLineText(
                    text = top,
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp, lineHeight = 22.sp),
                    // Com a letra do lado, o valor desce para não dividir a linha com ela nem com o check.
                    modifier = Modifier.padding(start = 6.dp, end = 6.dp, top = if (badge == null) 10.dp else 18.dp,
                        bottom = if (badge == null) 10.dp else 4.dp),
                )
                if (completed) {
                    Icon(Icons.Filled.Check, null,
                        Modifier.align(Alignment.TopEnd).padding(top = 4.dp, end = 5.dp).size(13.dp))
                }
            }
        }
        Spacer(Modifier.height(2.dp))
        Surface(color = bottomColor, contentColor = bottomContent,
            shape = RoundedCornerShape(bottomStart = 14.dp, bottomEnd = 14.dp),
            modifier = Modifier.fillMaxWidth()) {
            Box(Modifier.fillMaxWidth().heightIn(min = 48.dp)
                .clickable(enabled = !busy, role = Role.Button, onClickLabel = editLabel, onClick = onEdit)
                .testTag("$tag-edit")
                .semantics(mergeDescendants = true) { contentDescription = editLabel },
                contentAlignment = Alignment.Center) {
                FitSingleLineText(
                    text = AnnotatedString(bottom),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                )
            }
        }
    }
}

/** Mantém o conteúdo em uma única linha; só reduz a fonte se exceder a largura máxima disponível. */
@Composable
private fun FitSingleLineText(text: AnnotatedString, style: TextStyle, modifier: Modifier = Modifier) {
    val fontScale = LocalDensity.current.fontScale
    var scale by remember(text.text, style.fontSize, fontScale) { mutableFloatStateOf(1f) }
    Text(
        text = text,
        style = style.copy(fontSize = style.fontSize * scale),
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Clip,
        onTextLayout = { result ->
            if (result.didOverflowWidth && scale > 0.65f) {
                scale = (scale * 0.9f).coerceAtLeast(0.65f)
            }
        },
        modifier = modifier,
    )
}

/** Valores válidos e completos permitem concluir com um toque. */
internal fun SetEntry.readyToComplete(type: TrackingType): Boolean = try {
    !values(type).isIncomplete(type)
} catch (_: IllegalArgumentException) { false }

internal fun SideEntry.readyToConfirm(type: TrackingType): Boolean = try {
    !values(type).isIncomplete(type)
} catch (_: IllegalArgumentException) { false }
