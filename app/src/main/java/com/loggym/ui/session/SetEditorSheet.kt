package com.loggym.ui.session

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.loggym.R
import com.loggym.ui.exercises.picker.labelRes
import com.loggym.domain.model.SetSide
import com.loggym.domain.logic.WeightFormat
import com.loggym.domain.model.*
import com.loggym.ui.components.LogGymSheet
import com.loggym.ui.components.LogGymSheetHeader
import com.loggym.ui.components.CompactNumberField
import com.loggym.ui.theme.LogGymSpacing
import java.math.BigDecimal

/** Valores digitados na folha; só chegam ao ViewModel ao salvar, concluir ou fechar. */
internal data class SetDraft(val weight: String, val reps: String, val duration: String, val applyWeightToNext: Boolean,
    /** UX-FB-62: só vale ao confirmar o lado; salvar ou fechar não preenche o outro. Nulo quando a folha não oferece a escolha. */
    val mirrorToOther: Boolean? = null) {
    val side: SideEntry get() = SideEntry(weight, reps, duration)
}

/**
 * S11: edição de uma série em folha inferior, com atalhos de repetições/duração e passos de carga.
 * Série concluída fica somente leitura até ser desmarcada, como na execução anterior (RF-80/RF-82).
 * S18: com [side], a folha mostra, confirma e desmarca só aquele lado da série unilateral.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun SetEditorSheet(exercise: SessionExercise, set: SessionSet, index: Int, entry: SideEntry, busy: Boolean,
    applyWeightDefault: Boolean, onDismiss: (SetDraft) -> Unit, onSave: (SetDraft) -> Unit, onComplete: (SetDraft) -> Unit,
    onUncomplete: () -> Unit, onRemove: () -> Unit, onStartTimer: ((SetDraft) -> Unit)? = null, side: SetSide? = null,
    mirrorDefault: Boolean = false) {
    val timed = exercise.trackingType == TrackingType.TIME
    val done = if (side == null) set.isCompleted else set.isConfirmed(side)
    var weight by remember(set.id, side, done) { mutableStateOf(entry.weight) }
    var reps by remember(set.id, side, done) { mutableStateOf(entry.reps) }
    var duration by remember(set.id, side, done) { mutableStateOf(entry.duration) }
    var applyNext by remember(set.id, side) { mutableStateOf(applyWeightDefault) }
    var mirror by remember(set.id, side) { mutableStateOf(mirrorDefault) }
    // Com o outro lado já confirmado não há o que preencher.
    val canMirror = side != null && !timed && !done && !set.isConfirmed(side.other)
    fun current() = SetDraft(weight, reps, duration, applyNext, mirror.takeIf { canMirror })
    val draft = current()
    val error = try { draft.side.values(exercise.trackingType); null }
        catch (e: IllegalArgumentException) { (e as? SetInputException)?.messageId ?: R.string.invalid_weight }
    val editable = !done && !busy
    val hasNext = exercise.sets.dropWhile { it.id != set.id }.drop(1)
        .any { if (side == null) !it.isCompleted else !it.isConfirmed(side) }
    val sideName = side?.let { stringResource(it.label()).lowercase() }
    // Lê os estados no momento do fechamento: a folha pode manter o primeiro lambda recebido.
    LogGymSheet({ onDismiss(current()) }, Modifier.testTag("set-editor-${set.id}" + side?.let { "-" + it.name.lowercase() }.orEmpty())) {
        // Valores rolam; as ações principais ficam fixas no rodapé, visíveis mesmo em telas pequenas/teclado aberto.
        Column(Modifier.fillMaxWidth().weight(1f, fill = false).verticalScroll(rememberScrollState())) {
            LogGymSheetHeader(if (sideName == null) stringResource(R.string.set_number, index) else stringResource(R.string.set_side_title, index, sideName),
                stringResource(R.string.sheet_close), { onDismiss(current()) }, Modifier.padding(bottom = LogGymSpacing.medium),
                subtitle = exercise.name + " · " + exercise.target.summary(exercise.isPerSide),
                status = if (!done) null else ({ AssistChip(onClick = {}, enabled = false, label = {
                    Text(stringResource(if (side == null) R.string.set_completed else R.string.set_side_confirmed))
                }) }))
            Column(Modifier.padding(horizontal = LogGymSpacing.screen), verticalArrangement = Arrangement.spacedBy(LogGymSpacing.medium)) {
                if (timed) {
                    SectionTitle(stringResource(R.string.set_sheet_duration))
                    QuickValues(durationChoices(exercise.target.durationSeconds), duration.toIntOrNull(),
                        exercise.target.durationSeconds?.let { it..it }, editable, label = { com.loggym.ui.util.formatSetDuration(it) }) { duration = it.toString() }
                    Stepper(duration, { duration = it }, stringResource(R.string.set_duration_field, index),
                        stringResource(R.string.set_sheet_duration), editable, KeyboardType.Number,
                        { step(duration, -5, 1) }, { step(duration, 5, 1) }, "set-${set.id}-duration")
                    // S16: carga opcional (colete, anilha) — referência, fora do volume.
                    SectionTitle(stringResource(R.string.set_sheet_weight_optional))
                    Stepper(weight, { weight = it }, stringResource(R.string.set_weight_field, index),
                        stringResource(R.string.set_sheet_weight), editable, KeyboardType.Decimal,
                        { stepWeight(weight, BigDecimal("-2.5")) }, { stepWeight(weight, BigDecimal("2.5")) }, "set-${set.id}-weight")
                    if (onStartTimer != null && editable) FilledTonalButton(onClick = { onStartTimer(draft) }, enabled = error == null,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("set-${set.id}-start-timer")) {
                        Text(stringResource(R.string.set_timer_start))
                    }
                } else {
                    SectionTitle(stringResource(R.string.set_sheet_reps))
                    QuickValues(remember(set.id, side) { repChoices(exercise.target.repMax, entry.reps.toIntOrNull()) }, reps.toIntOrNull(),
                        targetRange(exercise.target.repMin, exercise.target.repMax), editable) { reps = it.toString() }
                    Stepper(reps, { reps = it }, stringResource(R.string.set_reps_field, index),
                        stringResource(R.string.set_sheet_reps), editable, KeyboardType.Number,
                        { step(reps, -1, 0) }, { step(reps, 1, 0) }, "set-${set.id}-reps")
                    SectionTitle(stringResource(R.string.set_sheet_weight))
                    Stepper(weight, { weight = it }, stringResource(R.string.set_weight_field, index),
                        stringResource(R.string.set_sheet_weight), editable, KeyboardType.Decimal,
                        { stepWeight(weight, BigDecimal("-2.5")) }, { stepWeight(weight, BigDecimal("2.5")) }, "set-${set.id}-weight")
                    exercise.loadMode?.let { com.loggym.ui.components.FormHelp(stringResource(it.labelRes()), Modifier.testTag("set-load-mode")) }
                    if (canMirror) SwitchRow(stringResource(R.string.set_sheet_mirror), mirror, !busy, "set-mirror") { mirror = it }
                    if (editable && hasNext) SwitchRow(stringResource(R.string.set_sheet_apply_next), applyNext, true, "set-apply-next") { applyNext = it }
                }
                error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                if (!done && !set.isCompleted) FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(onClick = onRemove, enabled = !busy, modifier = Modifier.heightIn(min = 48.dp),
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) {
                        Text(stringResource(if (side == null) R.string.ui_remover_serie_1_s else R.string.remove_whole_set, index))
                    }
                    TextButton(onClick = { weight = ""; reps = ""; duration = "" }, enabled = editable,
                        modifier = Modifier.heightIn(min = 48.dp)) {
                        Icon(Icons.Filled.Close, null, Modifier.size(18.dp)); Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.set_sheet_clear))
                    }
                }
            }
        }
        Surface(tonalElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = LogGymSpacing.screen, vertical = LogGymSpacing.medium),
                horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.small)) {
                if (done) {
                    OutlinedButton(onClick = onUncomplete, enabled = !busy, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                        Text(if (sideName == null) stringResource(R.string.set_sheet_uncomplete)
                            else stringResource(R.string.set_side_uncomplete, sideName))
                    }
                } else {
                    OutlinedButton(onClick = { onSave(draft) }, enabled = editable && error == null,
                        modifier = Modifier.weight(1f).heightIn(min = 56.dp), contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)) { Text(stringResource(R.string.set_sheet_save)) }
                    // Um lado de tempo sem duração não tem o que confirmar.
                    Button(onClick = { onComplete(draft) },
                        enabled = editable && error == null && (side == null || !timed || duration.isNotBlank()),
                        modifier = Modifier.weight(1.4f).heightIn(min = 56.dp), contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)) {
                        Text(stringResource(if (side == null) R.string.set_sheet_complete else R.string.set_side_complete), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    }
                }
            }
        }
    }
}

/** A linha inteira alterna, e o leitor de tela anuncia o texto junto com o estado. */
@Composable
internal fun SwitchRow(text: String, checked: Boolean, enabled: Boolean, tag: String, help: String? = null, onChange: (Boolean) -> Unit) =
    Row(Modifier.fillMaxWidth().heightIn(min = LogGymSpacing.touchTarget).testTag(tag)
        .toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.small)) {
        Column(Modifier.weight(1f)) {
            Text(text, style = MaterialTheme.typography.bodyMedium)
            if (help != null) Text(help, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked, onCheckedChange = null, enabled = enabled)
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
