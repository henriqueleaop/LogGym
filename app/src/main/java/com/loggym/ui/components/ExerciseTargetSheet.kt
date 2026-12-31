package com.loggym.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.loggym.R
import com.loggym.domain.model.InputRules
import com.loggym.domain.model.TrackingType
import com.loggym.ui.plans.RepetitionMode
import com.loggym.ui.plans.TargetForm
import com.loggym.ui.plans.TargetFormError
import com.loggym.ui.theme.LogGymSpacing

/** Folha da meta de um exercício que já está na divisão, igual à segunda etapa da escolha. */
@Composable
internal fun ExerciseTargetSheet(exerciseName: String, form: TargetForm, error: TargetFormError?, onChange: ((TargetForm) -> TargetForm) -> Unit,
    onSave: () -> Unit, onDismiss: () -> Unit, confirmEnabled: Boolean = true, title: Int = R.string.picker_target,
    /** Abre já na parte do descanso, a última. */
    startsAtRest: Boolean = false, extra: @Composable ColumnScope.() -> Unit = {}) = LogGymSheet(onDismiss, Modifier.testTag("target-sheet")) {
    LogGymSheetHeader(stringResource(title), stringResource(R.string.ui_fechar), onDismiss, subtitle = exerciseName)
    TargetStep(form, error, onChange, R.string.ui_salvar, "target-save", confirmEnabled, Modifier.weight(1f, fill = false), startsAtRest, extra, onSave)
}

/** A meta e o botão que a confirma, sempre à vista. */
@Composable
internal fun TargetStep(form: TargetForm, error: TargetFormError?, onChange: ((TargetForm) -> TargetForm) -> Unit, confirm: Int, confirmTag: String,
    enabled: Boolean, modifier: Modifier, startsAtRest: Boolean = false, extra: @Composable ColumnScope.() -> Unit = {}, onConfirm: () -> Unit) {
    val scroll = rememberScrollState(if (startsAtRest) Int.MAX_VALUE else 0)
    var attempts by remember { mutableIntStateOf(0) }
    // O erro fica no fim das opções e precisa entrar na área visível.
    LaunchedEffect(error, attempts) { if (error != null && attempts > 0) scroll.animateScrollTo(scroll.maxValue) }
    Column(modifier.verticalScroll(scroll).padding(LogGymSpacing.screen), verticalArrangement = Arrangement.spacedBy(LogGymSpacing.medium)) {
        TargetFields(form, error, onChange)
        extra()
    }
    Button({ attempts++; onConfirm() }, enabled = enabled && (!form.unilateral || form.sideRestValue != null), modifier = Modifier.fillMaxWidth()
        .padding(horizontal = LogGymSpacing.screen, vertical = LogGymSpacing.small).heightIn(min = 48.dp).testTag(confirmTag)) { Text(stringResource(confirm)) }
}

private val SETS = listOf(1, 2, 3, 4, 5)
private val RANGES = listOf(4 to 6, 6 to 8, 8 to 10, 8 to 12, 10 to 12, 12 to 15, 15 to 20)
private val FIXED = listOf(5, 6, 8, 10, 12, 15, 20)
private val DURATIONS = listOf(20, 30, 45, 60, 90)
private val RESTS = listOf(30, 60, 90, 120, 180)
private val SIDE_RESTS = listOf(0, 5, 10, 15, 30)

/**
 * UX-FB-43: séries, repetições ou duração e descansos em um toque. Os valores comuns são opções; "Outro" abre o ajuste com − e +,
 * e o número também pode ser digitado.
 */
@Composable
private fun TargetFields(form: TargetForm, error: TargetFormError?, onChange: ((TargetForm) -> TargetForm) -> Unit) {
    val sets = stringResource(R.string.ui_series)
    PresetChoice(sets, SETS.map { "$it" to "$it" }, form.sets, "target-sets", { value -> onChange { it.copy(sets = value) } }) {
        NumberStepper(sets, form.sets, "target-sets", { text -> onChange { it.copy(sets = text) } }) { step ->
            onChange { it.copy(sets = it.sets.stepped(step, 1)) }
        }
    }
    if (form.trackingType == TrackingType.TIME) DurationChoice(form, onChange) else RepetitionChoice(form, onChange)
    val seconds = stringResource(R.string.target_in_seconds)
    PresetChoice(stringResource(R.string.rest_title), RESTS.map { "$it" to timeLabel(it) }, form.restSeconds.ifBlank { "0" }, "target-rest",
        { value -> onChange { it.copy(restSeconds = value) } }) {
        NumberStepper(seconds, form.restSeconds, "target-rest", { text -> onChange { it.copy(restSeconds = text) } }, form.restValue == null) { step ->
            onChange { it.adjustRest(step) }
        }
    }
    if (form.unilateral) {
        val title = stringResource(R.string.side_rest_title)
        PresetChoice(title, SIDE_RESTS.map { "$it" to timeLabel(it) }, form.sideRestSeconds.ifBlank { "0" }, "target-side-rest",
            { value -> onChange { it.copy(sideRestSeconds = value) } }, info = stringResource(R.string.side_rest_hint)) {
            NumberStepper(seconds, form.sideRestSeconds, "target-side-rest", { text -> onChange { it.copy(sideRestSeconds = text) } }, form.sideRestValue == null) { step ->
                onChange { it.copy(sideRestSeconds = it.sideRestSeconds.stepped(step * SIDE_REST_STEP, 0, InputRules.REST_MAX_SECONDS.toInt())) }
            }
            if (form.sideRestValue == null) ErrorLine(stringResource(R.string.invalid_side_rest))
        }
    }
    // O erro do intervalo entre lados já aparece junto dele.
    error?.takeIf { it != TargetFormError.INVALID_SIDE_REST }?.let { ErrorLine(it.message()) }
}

private const val SIDE_REST_STEP = 5
private const val DURATION_STEP = 5

private fun String.stepped(delta: Int, min: Int, max: Int = TargetForm.MAX_STEPPED): String = ((toIntOrNull() ?: 0) + delta).coerceIn(min, max).toString()

@Composable
private fun DurationChoice(form: TargetForm, onChange: ((TargetForm) -> TargetForm) -> Unit) =
    PresetChoice(stringResource(R.string.ui_duracao_por_serie_s), DURATIONS.map { "$it" to timeLabel(it) }, form.durationSeconds, "target-duration",
        { value -> onChange { it.copy(durationSeconds = value) } }) {
        NumberStepper(stringResource(R.string.target_in_seconds), form.durationSeconds, "target-duration", { text -> onChange { it.copy(durationSeconds = text) } }, maxDigits = 6) { step ->
            onChange { it.copy(durationSeconds = it.durationSeconds.stepped(step * DURATION_STEP, 1, 999_999)) }
        }
    }

@Composable
private fun RepetitionChoice(form: TargetForm, onChange: ((TargetForm) -> TargetForm) -> Unit) {
    val title = stringResource(R.string.ui_repeticoes)
    val mode: @Composable () -> Unit = {
        SingleChoiceSegmentedButtonRow {
            listOf(RepetitionMode.RANGE to R.string.reps_range, RepetitionMode.FIXED to R.string.reps_fixed).forEachIndexed { index, (mode, label) ->
                SegmentedButton(form.repetitionMode == mode, { onChange { it.withMode(mode) } }, SegmentedButtonDefaults.itemShape(index, 2),
                    Modifier.testTag("target-mode-${mode.name.lowercase()}"), icon = {}, colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = MaterialTheme.colorScheme.primaryContainer, activeContentColor = MaterialTheme.colorScheme.onPrimaryContainer)) { Text(stringResource(label), maxLines = 1) }
            }
        }
    }
    // Cada modo tem as próprias opções e o próprio ajuste aberto ou fechado.
    key(form.repetitionMode) {
        if (form.repetitionMode == RepetitionMode.FIXED) PresetChoice(title, FIXED.map { "$it" to "$it" }, form.fixedReps, "target-reps",
            { value -> onChange { it.copy(fixedReps = value) } }, trailing = mode) {
            NumberStepper(title, form.fixedReps, "target-reps", { text -> onChange { it.copy(fixedReps = text) } }) { step ->
                onChange { it.copy(fixedReps = it.fixedReps.stepped(step, 1)) }
            }
        } else PresetChoice(title, RANGES.map { (min, max) -> "$min-$max" to stringResource(R.string.target_range, min, max) }, "${form.repMin}-${form.repMax}", "target-reps",
            { value -> onChange { it.copy(repMin = value.substringBefore('-'), repMax = value.substringAfter('-')) } }, trailing = mode) {
            NumberStepper(stringResource(R.string.ui_rep_min), form.repMin, "target-rep-min", { text -> onChange { it.copy(repMin = text) } }) { step -> onChange { it.adjustRepMin(step) } }
            NumberStepper(stringResource(R.string.ui_rep_max), form.repMax, "target-rep-max", { text -> onChange { it.copy(repMax = text) } }) { step -> onChange { it.adjustRepMax(step) } }
        }
    }
}

@Composable
private fun timeLabel(seconds: Int): String = when {
    seconds == 0 -> stringResource(R.string.target_none)
    seconds < 60 -> stringResource(R.string.target_seconds, seconds)
    seconds % 60 == 0 -> stringResource(R.string.target_minutes, seconds / 60)
    else -> stringResource(R.string.target_minutes_seconds, seconds / 60, seconds % 60)
}

/** Opções comuns de um valor e, em "Outro", o ajuste livre ([custom]), que já vem aberto quando o valor não é uma delas. */
@Composable
private fun PresetChoice(title: String, presets: List<Pair<String, String>>, value: String, tag: String, onPick: (String) -> Unit, info: String? = null,
    trailing: @Composable () -> Unit = {}, custom: @Composable ColumnScope.() -> Unit) = Column {
    val known = presets.any { it.first == value }
    var open by rememberSaveable { mutableStateOf(!known) }
    val adjusting = open || !known
    FlowRow(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, itemVerticalAlignment = Alignment.CenterVertically) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, Modifier.weight(1f, fill = false).semantics { heading() }, style = MaterialTheme.typography.labelLarge)
            if (info != null) InfoTip(title, info)
        }
        trailing()
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        presets.forEach { (key, label) ->
            ChoiceChip(!adjusting && key == value, { open = false; onPick(key) },
                // A largura mínima é do texto: na caixa, ele ficaria encostado no começo.
                label = { Text(label, Modifier.widthIn(min = 16.dp), textAlign = TextAlign.Center) }, modifier = Modifier.testTag("$tag-$key"))
        }
        ChoiceChip(adjusting, { open = true }, label = { Text(stringResource(R.string.target_other)) }, modifier = Modifier.testTag("$tag-other"))
    }
    if (adjusting) custom()
}

/** − e + ao lado do número, que também aceita digitação. */
@Composable
private fun NumberStepper(label: String, value: String, tag: String, onText: (String) -> Unit, isError: Boolean = false, maxDigits: Int = TargetForm.MAX_DIGITS,
    onStep: (Int) -> Unit) = FlowRow(Modifier.fillMaxWidth().padding(vertical = LogGymSpacing.extraSmall), Arrangement.SpaceBetween, itemVerticalAlignment = Alignment.CenterVertically) {
    Text(label, style = MaterialTheme.typography.bodyLarge)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.small)) {
        StepButton("−", stringResource(R.string.target_less, label), "$tag-less") { onStep(-1) }
        OutlinedTextField(value, { if (it.length <= maxDigits) onText(it) }, Modifier.width(72.dp * LocalDensity.current.fontScale.coerceIn(1f, 1.5f))
            .semantics { contentDescription = label }.testTag(tag), textStyle = MaterialTheme.typography.titleMedium.copy(textAlign = TextAlign.Center),
            singleLine = true, isError = isError, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
        StepButton("+", stringResource(R.string.target_more, label), "$tag-more") { onStep(+1) }
    }
}

@Composable
private fun StepButton(symbol: String, description: String, tag: String, onClick: () -> Unit) =
    FilledTonalIconButton(onClick, Modifier.size(48.dp).semantics { contentDescription = description }.testTag(tag)) {
        Text(symbol, Modifier.clearAndSetSemantics {}, style = MaterialTheme.typography.titleLarge)
    }

@Composable
private fun ErrorLine(text: String) = Text(text, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)

@Composable
private fun TargetFormError.message(): String {
    val resources = LocalResources.current
    return when (this) {
        TargetFormError.INVALID_SIDE_REST -> resources.getString(R.string.invalid_side_rest)
        TargetFormError.INVALID_REST -> resources.getString(R.string.invalid_rest)
        TargetFormError.INVALID_DURATION -> resources.getString(R.string.ui_informe_uma_duracao_em_segundos_maior_que_zero)
        TargetFormError.MISSING_SETS -> resources.getString(R.string.ui_informe_a_quantidade_de_series)
        TargetFormError.INVALID_SETS -> resources.getString(R.string.ui_as_series_devem_ser_maiores_que_zero)
        TargetFormError.MISSING_REPS -> resources.getString(R.string.ui_informe_a_faixa_de_repeticoes)
        TargetFormError.INVALID_REPS -> resources.getString(R.string.invalid_reps_prescription)
        TargetFormError.MIN_GREATER_THAN_MAX -> resources.getString(R.string.ui_a_repeticao_minima_nao_pode_ser_maior_que_a_maxima)
    }
}
