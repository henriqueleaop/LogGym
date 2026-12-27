package com.loggym.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AssistChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.loggym.R
import com.loggym.domain.model.TrackingType
import com.loggym.ui.plans.RepetitionMode
import com.loggym.ui.plans.TargetForm
import com.loggym.ui.plans.TargetFormError
import com.loggym.ui.theme.LogGymSpacing

/**
 * Diálogo da prescrição (séries, repetições/duração e descanso) de um exercício que já está na divisão.
 */
@Composable
internal fun ExerciseTargetDialog(
    exerciseName: String,
    form: TargetForm,
    error: TargetFormError?,
    onChange: ((TargetForm) -> TargetForm) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
    confirmEnabled: Boolean = true,
) {
    val resources = LocalResources.current
    LogGymDialog(
        onDismissRequest = onDismiss,
        title = exerciseName,
        confirmButton = { DialogAction(resources.getString(R.string.ui_salvar), onSave, enabled = confirmEnabled && (!form.unilateral || form.sideRestValue != null)) },
        dismissButton = { DialogAction(resources.getString(R.string.ui_cancelar), onDismiss) },
        withKeyboard = true,
    ) { TargetFields(form, error, onChange) }
}

/** Séries, repetições ou duração e descansos; os mesmos campos na edição da meta e na escolha do exercício. */
@Composable
internal fun ColumnScope.TargetFields(form: TargetForm, error: TargetFormError?, onChange: ((TargetForm) -> TargetForm) -> Unit) {
    val resources = LocalResources.current
    // RF-143: o padrão só entra por escolha do usuário.
    AssistChip(
        onClick = { onChange { it.withDefault() } },
        label = {
            Text(
                if (form.trackingType == TrackingType.TIME) {
                    resources.getString(R.string.ui_usar_padrao_3_30_s_1_30)
                } else {
                    resources.getString(R.string.ui_usar_padrao_3_812_1_30)
                },
            )
        },
    )
    PrescriptionNumberField(resources.getString(R.string.ui_series), form.sets) { value ->
        onChange { it.copy(sets = value) }
    }
    if (form.trackingType == TrackingType.TIME) {
        PrescriptionNumberField(
            resources.getString(R.string.ui_duracao_por_serie_s),
            form.durationSeconds,
            maxDigits = 6,
        ) { value -> onChange { it.copy(durationSeconds = value) } }
    } else {
        FlowRow(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, itemVerticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.ui_repeticoes), Modifier.semantics { heading() }, style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.small)) {
                RepetitionMode.entries.forEach { mode ->
                    ChoiceChip(form.repetitionMode == mode, { onChange { it.copy(repetitionMode = mode) } },
                        label = { Text(stringResource(if (mode == RepetitionMode.FIXED) R.string.reps_fixed else R.string.reps_range)) })
                }
            }
        }
        if (form.repetitionMode == RepetitionMode.FIXED) {
            PrescriptionNumberField(resources.getString(R.string.reps_per_set), form.fixedReps) { value ->
                onChange { it.copy(fixedReps = value) }
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.small)) {
                PrescriptionNumberField(
                    resources.getString(R.string.ui_rep_min),
                    form.repMin,
                    Modifier.weight(1f),
                ) { value -> onChange { it.copy(repMin = value) } }
                PrescriptionNumberField(
                    resources.getString(R.string.ui_rep_max),
                    form.repMax,
                    Modifier.weight(1f),
                ) { value -> onChange { it.copy(repMax = value) } }
            }
        }
    }
    RestField(form, onChange)
    if (form.unilateral) OutlinedTextField(
        value = form.sideRestSeconds,
        onValueChange = { value -> onChange { it.copy(sideRestSeconds = value) } },
        label = { Text(resources.getString(R.string.side_rest_field), maxLines = 1) },
        placeholder = { Text("0") },
        supportingText = if (form.sideRestValue != null) null else ({ Text(resources.getString(R.string.invalid_side_rest)) }),
        trailingIcon = { InfoTip(resources.getString(R.string.side_rest_title), resources.getString(R.string.side_rest_hint)) },
        singleLine = true,
        isError = form.sideRestValue == null,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth().testTag("target-side-rest"),
    )
    // O erro do intervalo entre lados já aparece no próprio campo.
    error?.takeIf { it != TargetFormError.INVALID_SIDE_REST }?.let {
        Text(it.message(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
    }
}

/** Descanso em segundos, com os ajustes de 15 s ao lado. Com fonte grande, eles descem para o nome do campo caber. */
@Composable
private fun RestField(form: TargetForm, onChange: ((TargetForm) -> TargetForm) -> Unit) {
    @Composable
    fun field(modifier: Modifier) = OutlinedTextField(form.restSeconds, { value -> onChange { it.copy(restSeconds = value) } }, modifier.testTag("target-rest"),
        label = { Text(stringResource(R.string.rest_field), maxLines = 1) }, singleLine = true, isError = form.restValue == null,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))

    @Composable
    fun steps() = Row(Modifier.padding(top = LogGymSpacing.small), horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.small)) {
        listOf(-1 to R.string.ui_15_s, +1 to R.string.ui_15_s_2).forEach { (step, label) ->
            OutlinedButton({ onChange { it.adjustRest(step) } }, enabled = form.restValue != null, contentPadding = PaddingValues(horizontal = 12.dp)) {
                Text(stringResource(label), maxLines = 1)
            }
        }
    }
    if (LocalDensity.current.fontScale > 1.5f) Column { field(Modifier.fillMaxWidth()); steps() }
    else Row(horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.small), verticalAlignment = Alignment.CenterVertically) { field(Modifier.weight(1f)); steps() }
}

@Composable
private fun PrescriptionNumberField(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    maxDigits: Int = TargetForm.MAX_DIGITS,
    onChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { if (it.length <= maxDigits) onChange(it) },
        label = { Text(label, maxLines = 1) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier.fillMaxWidth(),
    )
}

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
