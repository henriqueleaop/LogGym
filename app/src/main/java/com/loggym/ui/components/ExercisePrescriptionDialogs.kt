package com.loggym.ui.components

import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.loggym.R
import com.loggym.domain.model.Exercise
import com.loggym.domain.model.MuscleGroupId
import com.loggym.domain.model.TrackingType
import com.loggym.ui.plans.RepetitionMode
import com.loggym.ui.plans.TargetForm
import com.loggym.ui.plans.TargetFormError
import com.loggym.ui.theme.LogGymSpacing

/**
 * Diálogo reutilizado para selecionar um exercício da biblioteca tanto no editor de plano
 * quanto para adicionar exercícios livres em uma sessão em andamento (UX-FB-04).
 */
@Composable
internal fun PickExerciseDialog(
    title: String,
    query: String,
    exercises: List<Exercise>,
    onQueryChange: (String) -> Unit,
    onPick: (Exercise) -> Unit,
    onDismiss: () -> Unit,
    failed: Boolean,
    onRetry: () -> Unit,
    initialIndex: Int,
    initialOffset: Int,
    onPosition: (Int, Int) -> Unit,
    onCreate: (() -> Unit)?,
) {
    val resources = LocalResources.current
    val listState = rememberLazyListState(initialIndex, initialOffset)
    // A chave (e não o enum) sobrevive à recriação; "Cadastrar exercício" limpa o filtro para o novo aparecer na volta.
    var groupKey by rememberSaveable { mutableStateOf<String?>(null) }
    val group = groupKey?.let(MuscleGroupId::parse)
    val hierarchy = LocalMuscleGroups.current.hierarchy
    val visible = remember(exercises, group, hierarchy) { if (group == null) exercises else exercises.filter { hierarchy.matches(it, group) } }
    val tree = remember(visible, query.isBlank()) { exerciseTree(visible, searching = query.isNotBlank()) }
    var expanded by rememberSaveable { mutableStateOf<String?>(null) }
    var previousFilter by remember { mutableStateOf(query to groupKey) }
    LaunchedEffect(query, groupKey) {
        if (previousFilter != query to groupKey) {
            listState.scrollToItem(0)
            previousFilter = query to groupKey
        }
    }
    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
            .collect { (index, offset) -> onPosition(index, offset) }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(LogGymSpacing.small)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    placeholder = { Text(resources.getString(R.string.ui_buscar_exercicio)) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                MuscleGroupFilterRow(group, { groupKey = it?.key }, exercises, PaddingValues())
                if (failed) LoadError(onRetry)
                else if (visible.isEmpty()) Text(resources.getString(R.string.ui_nenhum_exercicio_encontrado))
                if (onCreate != null) {
                    TextButton(onClick = {
                        onPosition(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset)
                        groupKey = null
                        onCreate()
                    }) { Text(resources.getString(R.string.create_exercise)) }
                }
                val searching = query.isNotBlank()
                BackHandler(enabled = !searching && expanded != null) { expanded = null }
                KeepFamilyInView(listState, tree, expanded)
                LazyColumn(Modifier.heightIn(max = 360.dp).testTag("exercise-picker-list"), state = listState) {
                    exerciseTreeItems(tree, expanded, searching, { expanded = it.takeIf { key -> key != expanded } }) { exercise ->
                        ListItem(
                            headlineContent = { Text(exercise.name) },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            supportingContent = { ExerciseSubtitle(exercise) },
                            modifier = Modifier.clickable { onPick(exercise) },
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(resources.getString(R.string.ui_cancelar)) } },
    )
}

/**
 * Diálogo reutilizado para configurar a prescrição (séries, repetições/duração e descanso)
 * ao adicionar ou editar um exercício na divisão ou adicionar um exercício livre à sessão.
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
    AlertDialog(
        onDismissRequest = onDismiss,
        // A janela respeita as barras do sistema e o teclado: Salvar continua à vista enquanto se digita.
        modifier = Modifier.safeDrawingPadding(),
        properties = DialogProperties(decorFitsSystemWindows = false),
        title = { Text(exerciseName) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(LogGymSpacing.medium),
            ) {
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
                    Row(horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.small)) {
                        RepetitionMode.entries.forEach { mode ->
                            FilterChip(
                                selected = form.repetitionMode == mode,
                                onClick = { onChange { it.copy(repetitionMode = mode) } },
                                label = {
                                    Text(
                                        resources.getString(
                                            if (mode == RepetitionMode.FIXED) R.string.reps_fixed else R.string.reps_range,
                                        ),
                                    )
                                },
                            )
                        }
                    }
                    if (form.repetitionMode == RepetitionMode.FIXED) {
                        PrescriptionNumberField(resources.getString(R.string.ui_repeticoes), form.fixedReps) { value ->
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
                Text(resources.getString(R.string.rest_title), style = MaterialTheme.typography.labelLarge)
                OutlinedTextField(
                    value = form.restSeconds,
                    onValueChange = { value -> onChange { it.copy(restSeconds = value) } },
                    label = { Text(resources.getString(R.string.rest_seconds)) },
                    singleLine = true,
                    isError = form.restValue == null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.small)) {
                    OutlinedButton(
                        onClick = { onChange { it.adjustRest(-1) } },
                        enabled = form.restValue != null,
                    ) { Text(resources.getString(R.string.ui_15_s)) }
                    OutlinedButton(
                        onClick = { onChange { it.adjustRest(+1) } },
                        enabled = form.restValue != null,
                    ) { Text(resources.getString(R.string.ui_15_s_2)) }
                }
                if (form.unilateral) OutlinedTextField(
                    value = form.sideRestSeconds,
                    onValueChange = { value -> onChange { it.copy(sideRestSeconds = value) } },
                    label = { Text(resources.getString(R.string.side_rest_field), maxLines = 1) },
                    placeholder = { Text("0") },
                    supportingText = {
                        Text(resources.getString(if (form.sideRestValue == null) R.string.invalid_side_rest else R.string.side_rest_hint))
                    },
                    singleLine = true,
                    isError = form.sideRestValue == null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("target-side-rest"),
                )
                // O erro do intervalo entre lados já aparece no próprio campo.
                error?.takeIf { it != TargetFormError.INVALID_SIDE_REST }?.let {
                    Text(it.message(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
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
            }
        },
        confirmButton = {
            TextButton(onClick = onSave, enabled = confirmEnabled && (!form.unilateral || form.sideRestValue != null)) { Text(resources.getString(R.string.ui_salvar)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(resources.getString(R.string.ui_cancelar)) } },
    )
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
        label = { Text(label) },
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
