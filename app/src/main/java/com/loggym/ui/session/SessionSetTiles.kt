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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.loggym.R
import com.loggym.domain.logic.SetValues
import com.loggym.domain.model.*
import com.loggym.ui.theme.LogGymSpacing

internal val TileWidth = 76.dp
private val TileShape = RoundedCornerShape(14.dp)

/** Meta curta exibida após a barra: "8", "8–12" ou (S16) "0:30". */
internal fun ExerciseTarget.tileGoal(): String = when (this) {
    is ExerciseTarget.Repetitions -> if (repMin == repMax) "$repMax" else "$repMin–$repMax"
    is ExerciseTarget.Timed -> com.loggym.ui.util.formatSetDuration(durationSeconds)
}

/**
 * S11: séries como blocos tocáveis. A parte superior conclui a série em um toque quando os valores
 * estão completos (senão abre a folha de edição), e pressionar e segurar sempre abre a folha sem
 * concluir assim que o limite de long press é atingido; a inferior sempre abre a folha.
 * Conclusão e escrita continuam no ViewModel.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SetTilesRow(exercise: SessionExercise, entries: Map<Long, SetEntry>, busy: Boolean,
    completing: Set<Long>, onPrimary: (SessionSet) -> Unit, onEdit: (SessionSet) -> Unit,
    onRemove: (SessionSet) -> Unit, onAdd: () -> Unit, onSideRest: (SessionSet) -> Unit = {}) {
    val nextId = exercise.sets.firstOrNull { !it.isCompleted }?.id
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.small),
        verticalArrangement = Arrangement.spacedBy(LogGymSpacing.small)) {
        exercise.sets.forEachIndexed { position, set ->
            SetTile(exercise, set, position + 1, entries[set.id] ?: SetEntry.from(set), set.id == nextId,
                busy || set.id in completing, { onPrimary(set) }, { onEdit(set) }, { onRemove(set) })
        }
        val addLabel = stringResource(R.string.ui_adicionar_serie)
        OutlinedCard(onClick = onAdd, enabled = !busy, shape = TileShape,
            modifier = Modifier.width(TileWidth).heightIn(min = 112.dp).testTag("exercise-add-${exercise.id}")
                .semantics { contentDescription = addLabel }) {
            Box(Modifier.fillMaxWidth().heightIn(min = 112.dp), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Add, null, tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
    // UX-FB-15: só aparece quando o exercício tem descanso entre lados configurado.
    val sideRest = exercise.target.sideRestSeconds ?: 0
    val current = exercise.sets.firstOrNull { it.id == nextId }
    if (current != null && sideRest > 0 && exercise.isUnilateral && exercise.trackingType == TrackingType.WEIGHT_REPS) {
        TextButton(onClick = { onSideRest(current) }, enabled = !busy,
            modifier = Modifier.heightIn(min = 48.dp).testTag("side-rest-${exercise.id}")) {
            Text(stringResource(R.string.side_rest_start, com.loggym.ui.util.formatSetDuration(sideRest)))
        }
    }
    // Avisos continuam textuais, fora dos blocos, para não depender só de cor.
    exercise.sets.forEachIndexed { position, set ->
        val entry = entries[set.id] ?: SetEntry.from(set)
        val warning = entry.error ?: if (set.isCompleted &&
            SetValues(set.weightKg, set.reps, set.durationSeconds, set.sidesSplit, set.weightKgRight, set.repsRight,
                set.durationSecondsRight).isIncomplete(exercise.trackingType))
            R.string.incomplete_set_warning else null
        if (warning != null) Text(stringResource(R.string.set_warning, position + 1, stringResource(warning)),
            color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(top = LogGymSpacing.extraSmall))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SetTile(exercise: SessionExercise, set: SessionSet, index: Int, entry: SetEntry, current: Boolean,
    busy: Boolean, onPrimary: () -> Unit, onEdit: () -> Unit, onRemove: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val timed = exercise.trackingType == TrackingType.TIME
    val topColor by animateColorAsState(when {
        set.isCompleted -> scheme.primary
        current -> scheme.primaryContainer
        else -> scheme.surfaceContainerHigh
    }, tween(150), label = "set-top")
    val topContent = when {
        set.isCompleted -> scheme.onPrimary
        current -> scheme.onPrimaryContainer
        else -> scheme.onSurfaceVariant
    }
    val bottomColor = if (set.isCompleted || current) scheme.secondaryContainer else scheme.surfaceContainer
    val bottomContent = if (set.isCompleted || current) scheme.onSecondaryContainer else scheme.onSurfaceVariant
    // S16: unilateral com divisão mostra os dois lados ("E10 D8"); sem divisão, o valor vale por lado.
    val split = exercise.isUnilateral && entry.sidesSplit
    val value = when {
        split && timed -> "E" + com.loggym.ui.util.formatSetDurationText(entry.duration).ifBlank { "–" } +
            " D" + com.loggym.ui.util.formatSetDurationText(entry.durationRight).ifBlank { "–" }
        split -> "E" + entry.reps.ifBlank { "–" } + " D" + entry.repsRight.ifBlank { "–" }
        timed -> com.loggym.ui.util.formatSetDurationText(entry.duration)
        else -> entry.reps
    }
    val weightText = when {
        split && !timed && entry.weightRight != entry.weight -> entry.weight.ifBlank { "–" } + "|" + entry.weightRight.ifBlank { "–" }
        else -> entry.weight.ifBlank { "–" }
    }
    // S16: em série de tempo pendente o toque inicia o cronômetro.
    val primaryLabel = stringResource(when {
        set.isCompleted -> R.string.set_edit
        timed -> R.string.set_timer_start_for
        else -> R.string.ui_concluir_serie_1_s_de_2_s
    }, index, exercise.name)
    val editLabel = stringResource(R.string.set_edit, index, exercise.name)
    val removeLabel = stringResource(R.string.ui_remover_serie_1_s, index)
    val state = stringResource(if (set.isCompleted) R.string.set_completed else R.string.set_pending)
    val timedGoal = (exercise.target as? com.loggym.domain.model.ExerciseTarget.Timed)?.durationSeconds?.toString().orEmpty()
    val leftSummary = if (timed) stringResource(R.string.set_tile_summary_time, index, entry.duration.ifBlank { "–" }, timedGoal)
        else stringResource(R.string.set_tile_summary, index, entry.reps.ifBlank { "–" }, exercise.target.tileGoal(),
            entry.weight.ifBlank { "–" })
    val summary = when {
        split && timed -> leftSummary + ". " + stringResource(R.string.set_tile_summary_right_time, entry.durationRight.ifBlank { "–" })
        split -> leftSummary + ". " + stringResource(R.string.set_tile_summary_right, entry.repsRight.ifBlank { "–" }, entry.weightRight.ifBlank { "–" })
        exercise.isUnilateral -> leftSummary + ", " + stringResource(R.string.history_set_per_side)
        else -> leftSummary
    }
    val topText = buildAnnotatedString {
        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(value.ifBlank { "–" }) }
        withStyle(SpanStyle(fontSize = 0.72.em)) {
            if (!split) append("/" + exercise.target.tileGoal())
        }
    }
    // S16: série de tempo mostra a carga opcional quando houver.
    val bottomText = (if (timed && entry.weight.isBlank()) stringResource(R.string.set_tile_edit_short)
        else stringResource(R.string.set_tile_weight, weightText)) +
        if (exercise.isUnilateral && !split && !(timed && entry.weight.isBlank())) stringResource(R.string.per_side_suffix) else ""
    Column(Modifier.width(IntrinsicSize.Max).widthIn(min = TileWidth).testTag("set-row-${set.id}").semantics {
        isTraversalGroup = true
        if (!set.isCompleted && !busy) customActions = listOf(CustomAccessibilityAction(removeLabel) { onRemove(); true })
    }) {
        Surface(color = topColor, contentColor = topContent,
            shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp),
            border = if (current && !set.isCompleted) BorderStroke(2.dp, scheme.primary) else null,
            modifier = Modifier.fillMaxWidth()) {
            // Interação dentro do Surface para o ripple respeitar o recorte e o feedback visual aparecer ao segurar.
            Box(Modifier.fillMaxWidth().heightIn(min = 64.dp)
                .combinedClickable(
                    enabled = !busy,
                    role = Role.Button,
                    onClickLabel = primaryLabel,
                    onClick = onPrimary,
                    onLongClickLabel = editLabel,
                    onLongClick = onEdit,
                )
                .testTag("set-${set.id}-primary")
                .semantics(mergeDescendants = true) {
                    contentDescription = primaryLabel
                    stateDescription = "$state. $summary"
                    selected = set.isCompleted
                },
                contentAlignment = Alignment.Center) {
                FitSingleLineText(
                    text = topText,
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp, lineHeight = 22.sp),
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
                )
                if (set.isCompleted) {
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
                .testTag("set-${set.id}-edit")
                .semantics(mergeDescendants = true) { contentDescription = editLabel },
                contentAlignment = Alignment.Center) {
                FitSingleLineText(
                    text = AnnotatedString(bottomText),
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
