package com.loggym.ui.session

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.loggym.R
import com.loggym.domain.logic.WeightFormat
import com.loggym.domain.model.*
import com.loggym.ui.components.CompactNumberField
import com.loggym.ui.theme.LogGymSpacing
import java.math.BigDecimal

/** Valores digitados na folha; só chegam ao ViewModel ao salvar, concluir ou fechar. */
internal data class SetDraft(val weight: String, val reps: String, val duration: String, val applyWeightToNext: Boolean,
    val sidesSplit: Boolean = false, val weightRight: String = "", val repsRight: String = "", val durationRight: String = "")

/**
 * S11: edição de uma série em folha inferior, com atalhos de repetições/duração e passos de carga.
 * Série concluída fica somente leitura até ser desmarcada, como na execução anterior (RF-80/RF-82).
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun SetEditorSheet(exercise: SessionExercise, set: SessionSet, index: Int, entry: SetEntry, busy: Boolean,
    applyWeightDefault: Boolean, onDismiss: (SetDraft) -> Unit, onSave: (SetDraft) -> Unit, onComplete: (SetDraft) -> Unit,
    onUncomplete: () -> Unit, onRemove: () -> Unit, onStartTimer: (() -> Unit)? = null) {
    val timed = exercise.trackingType == TrackingType.TIME
    var weight by remember(set.id, set.isCompleted) { mutableStateOf(entry.weight) }
    var reps by remember(set.id, set.isCompleted) { mutableStateOf(entry.reps) }
    var duration by remember(set.id, set.isCompleted) { mutableStateOf(entry.duration) }
    // S16 (unilateral): "Cada lado" usa os campos-base; "Esq/Dir" acrescenta a direita, que espelha a esquerda ao abrir.
    var split by remember(set.id, set.isCompleted) { mutableStateOf(exercise.isUnilateral && entry.sidesSplit) }
    var weightRight by remember(set.id, set.isCompleted) { mutableStateOf(entry.weightRight) }
    var repsRight by remember(set.id, set.isCompleted) { mutableStateOf(entry.repsRight) }
    var durationRight by remember(set.id, set.isCompleted) { mutableStateOf(entry.durationRight) }
    var applyNext by remember(set.id) { mutableStateOf(applyWeightDefault) }
    fun current() = SetDraft(weight, reps, duration, applyNext, split, if (split) weightRight else "",
        if (split) repsRight else "", if (split) durationRight else "")
    val draft = current()
    val error = try { SetEntry(weight, reps, duration, split, draft.weightRight, draft.repsRight, draft.durationRight)
        .values(exercise.trackingType); null }
        catch (e: IllegalArgumentException) { (e as? SetInputException)?.messageId ?: R.string.invalid_weight }
    val editable = !set.isCompleted && !busy
    val hasNext = exercise.sets.dropWhile { it.id != set.id }.drop(1).any { !it.isCompleted }
    // Lê os estados no momento do fechamento: a folha pode manter o primeiro lambda recebido.
    ModalBottomSheet(onDismissRequest = { onDismiss(current()) },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        modifier = Modifier.testTag("set-editor-${set.id}")) {
        // Valores rolam; as ações principais ficam fixas no rodapé, visíveis mesmo em telas pequenas/teclado aberto.
        Column(Modifier.fillMaxWidth().weight(1f, fill = false).verticalScroll(rememberScrollState())
            .padding(horizontal = LogGymSpacing.screen), verticalArrangement = Arrangement.spacedBy(LogGymSpacing.medium)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.set_number, index), Modifier.semantics { heading() },
                        style = MaterialTheme.typography.titleLarge)
                    Text(exercise.name + " · " + exercise.target.summary(exercise.isPerSide), style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (set.isCompleted) AssistChip(onClick = {}, enabled = false, label = { Text(stringResource(R.string.set_completed)) })
            }
            if (exercise.isUnilateral) {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().testTag("set-sides-mode")) {
                    SegmentedButton(selected = !split, onClick = { split = false }, enabled = editable,
                        shape = SegmentedButtonDefaults.itemShape(0, 2)) { Text(stringResource(R.string.set_sides_each)) }
                    SegmentedButton(selected = split, enabled = editable, onClick = {
                        if (!split) { weightRight = weight; repsRight = reps; durationRight = duration }
                        split = true
                    }, shape = SegmentedButtonDefaults.itemShape(1, 2)) { Text(stringResource(R.string.set_sides_split)) }
                }
            }
            if (timed) {
                SectionTitle(stringResource(if (split) R.string.set_sheet_duration_left else R.string.set_sheet_duration))
                QuickValues(durationChoices(exercise.target.durationSeconds), duration.toIntOrNull(),
                    exercise.target.durationSeconds?.let { it..it }, editable, label = { com.loggym.ui.util.formatSetDuration(it) }) { duration = it.toString() }
                Stepper(duration, { duration = it }, stringResource(R.string.set_duration_field, index),
                    stringResource(R.string.set_sheet_duration), editable, KeyboardType.Number,
                    { step(duration, -5, 1) }, { step(duration, 5, 1) }, "set-${set.id}-duration")
                if (split) {
                    SectionTitle(stringResource(R.string.set_sheet_duration_right))
                    Stepper(durationRight, { durationRight = it }, stringResource(R.string.set_duration_field, index),
                        stringResource(R.string.set_sheet_duration), editable, KeyboardType.Number,
                        { step(durationRight, -5, 1) }, { step(durationRight, 5, 1) }, "set-${set.id}-duration-right")
                }
                // S16: carga opcional (colete, anilha) — referência, fora do volume.
                SectionTitle(stringResource(R.string.set_sheet_weight_optional))
                Stepper(weight, { weight = it }, stringResource(R.string.set_weight_field, index),
                    stringResource(R.string.set_sheet_weight), editable, KeyboardType.Decimal,
                    { stepWeight(weight, BigDecimal("-2.5")) }, { stepWeight(weight, BigDecimal("2.5")) }, "set-${set.id}-weight")
                if (onStartTimer != null && editable) FilledTonalButton(onClick = onStartTimer, enabled = error == null,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("set-${set.id}-start-timer")) {
                    Text(stringResource(R.string.set_timer_start))
                }
            } else if (split) {
                SectionTitle(stringResource(R.string.set_sheet_reps_left))
                QuickValues(remember(set.id) { repChoices(exercise.target.repMax, entry.reps.toIntOrNull()) }, reps.toIntOrNull(),
                    targetRange(exercise.target.repMin, exercise.target.repMax), editable) { reps = it.toString() }
                Stepper(reps, { reps = it }, stringResource(R.string.set_reps_field, index),
                    stringResource(R.string.set_sheet_reps), editable, KeyboardType.Number,
                    { step(reps, -1, 0) }, { step(reps, 1, 0) }, "set-${set.id}-reps")
                Stepper(weight, { weight = it }, stringResource(R.string.set_weight_field, index),
                    stringResource(R.string.set_sheet_weight), editable, KeyboardType.Decimal,
                    { stepWeight(weight, BigDecimal("-2.5")) }, { stepWeight(weight, BigDecimal("2.5")) }, "set-${set.id}-weight")
                SectionTitle(stringResource(R.string.set_sheet_reps_right))
                Stepper(repsRight, { repsRight = it }, stringResource(R.string.set_reps_field, index),
                    stringResource(R.string.set_sheet_reps), editable, KeyboardType.Number,
                    { step(repsRight, -1, 0) }, { step(repsRight, 1, 0) }, "set-${set.id}-reps-right")
                Stepper(weightRight, { weightRight = it }, stringResource(R.string.set_weight_field, index),
                    stringResource(R.string.set_sheet_weight), editable, KeyboardType.Decimal,
                    { stepWeight(weightRight, BigDecimal("-2.5")) }, { stepWeight(weightRight, BigDecimal("2.5")) }, "set-${set.id}-weight-right")
            } else {
                SectionTitle(stringResource(R.string.set_sheet_reps))
                QuickValues(remember(set.id) { repChoices(exercise.target.repMax, entry.reps.toIntOrNull()) }, reps.toIntOrNull(),
                    targetRange(exercise.target.repMin, exercise.target.repMax), editable) { reps = it.toString() }
                Stepper(reps, { reps = it }, stringResource(R.string.set_reps_field, index),
                    stringResource(R.string.set_sheet_reps), editable, KeyboardType.Number,
                    { step(reps, -1, 0) }, { step(reps, 1, 0) }, "set-${set.id}-reps")
                SectionTitle(stringResource(R.string.set_sheet_weight))
                Stepper(weight, { weight = it }, stringResource(R.string.set_weight_field, index),
                    stringResource(R.string.set_sheet_weight), editable, KeyboardType.Decimal,
                    { stepWeight(weight, BigDecimal("-2.5")) }, { stepWeight(weight, BigDecimal("2.5")) }, "set-${set.id}-weight")
                if (editable && hasNext) Row(Modifier.fillMaxWidth().heightIn(min = LogGymSpacing.touchTarget),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.set_sheet_apply_next), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    Switch(applyNext, { applyNext = it }, modifier = Modifier.testTag("set-apply-next"))
                }
            }
            error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            if (!set.isCompleted) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onRemove, enabled = !busy, modifier = Modifier.heightIn(min = 48.dp),
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) {
                    Text(stringResource(R.string.ui_remover_serie_1_s, index))
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = { weight = ""; reps = ""; duration = ""; weightRight = ""; repsRight = ""; durationRight = "" }, enabled = editable,
                    modifier = Modifier.heightIn(min = 48.dp)) {
                    Icon(Icons.Filled.Close, null, Modifier.size(18.dp)); Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.set_sheet_clear))
                }
            }
        }
        Surface(tonalElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = LogGymSpacing.screen, vertical = LogGymSpacing.medium),
                horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.small)) {
                if (set.isCompleted) {
                    OutlinedButton(onClick = onUncomplete, enabled = !busy, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                        Text(stringResource(R.string.set_sheet_uncomplete))
                    }
                } else {
                    OutlinedButton(onClick = { onSave(draft) }, enabled = editable && error == null,
                        modifier = Modifier.weight(1f).heightIn(min = 56.dp)) { Text(stringResource(R.string.set_sheet_save)) }
                    Button(onClick = { onComplete(draft) }, enabled = editable && error == null,
                        modifier = Modifier.weight(1.4f).heightIn(min = 56.dp)) { Text(stringResource(R.string.set_sheet_complete)) }
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) = Text(text, style = MaterialTheme.typography.titleSmall,
    color = MaterialTheme.colorScheme.onSurfaceVariant)

/**
 * Atalhos de valor. Os valores da meta (faixa de repetições ou duração) recebem fundo tonal e texto
 * pleno; os de fora ficam só contornados e com texto mais suave, mas continuam habilitados.
 * Nenhum valor não selecionado usa borda de destaque, para não parecer marcado.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuickValues(values: List<Int>, current: Int?, target: IntRange?, enabled: Boolean,
    label: (Int) -> String = Int::toString, onPick: (Int) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)) {
        values.forEach { value ->
            val selected = value == current
            val inTarget = target != null && value in target
            val colors = when {
                selected -> ButtonDefaults.buttonColors()
                inTarget -> ButtonDefaults.outlinedButtonColors(containerColor = scheme.primary.copy(alpha = 0.2f),
                    contentColor = scheme.onSurface)
                else -> ButtonDefaults.outlinedButtonColors(contentColor = scheme.onSurfaceVariant)
            }
            val border = when {
                selected || inTarget -> null
                else -> BorderStroke(1.dp, scheme.outlineVariant)
            }
            OutlinedButton(onClick = { onPick(value) }, enabled = enabled, shape = RoundedCornerShape(10.dp),
                colors = colors, contentPadding = PaddingValues(0.dp), border = border,
                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("quick-value-$value")
                    .semantics { this.selected = selected }) {
                Text(label(value), style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (inTarget || selected) FontWeight.SemiBold else FontWeight.Normal)
            }
        }
    }
}

@Composable
private fun Stepper(value: String, onChange: (String) -> Unit, description: String, unit: String, enabled: Boolean,
    keyboard: KeyboardType, minus: () -> String, plus: () -> String, tag: String) {
    val decrease = stringResource(R.string.set_sheet_decrease, unit)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.medium)) {
        FilledTonalIconButton(onClick = { onChange(minus()) }, enabled = enabled, shape = CircleShape,
            modifier = Modifier.size(56.dp).semantics { contentDescription = decrease }) {
            Text("−", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.clearAndSetSemantics {})
        }
        CompactNumberField(value, onChange, description, Modifier.weight(1f).testTag(tag), enabled,
            keyboardType = keyboard, imeAction = ImeAction.Done)
        FilledTonalIconButton(onClick = { onChange(plus()) }, enabled = enabled, shape = CircleShape,
            modifier = Modifier.size(56.dp)) { Icon(Icons.Filled.Add, stringResource(R.string.set_sheet_increase, unit)) }
    }
}

/** 14 atalhos que sempre incluem o valor atual; 0–13 para metas baixas. */
internal fun repChoices(goal: Int?, current: Int?): List<Int> {
    val top = goal ?: 10
    val anchor = current ?: top
    if (top <= 13 && anchor <= 13) return (0..13).toList()
    var start = maxOf(0, minOf(anchor - 2, top - 11))
    if (anchor > start + 13) start = anchor - 11
    return (start..start + 13).toList()
}
/** Faixa da meta de repetições; nula quando a prescrição não tem repetições. */
internal fun targetRange(min: Int?, max: Int?): IntRange? = when {
    max == null -> null
    min == null -> max..max
    else -> minOf(min, max)..max
}
internal fun durationChoices(goal: Int?): List<Int> =
    (listOf(15, 30, 45, 60, 90, 120) + listOfNotNull(goal)).distinct().sorted()
internal fun step(text: String, delta: Int, min: Int): String {
    val base = text.toIntOrNull() ?: return (if (delta > 0) maxOf(delta, min) else min).toString()
    return (base + delta).coerceAtLeast(min).toString()
}
internal fun stepWeight(text: String, delta: BigDecimal): String {
    val current = WeightFormat.parse(text)?.let { BigDecimal.valueOf(it) } ?: BigDecimal.ZERO
    val next = (current + delta).max(BigDecimal.ZERO)
    return WeightFormat.format(next.toDouble())
}
