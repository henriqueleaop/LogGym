package com.loggym.ui.exercises

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

import com.loggym.ui.components.LoadError
import com.loggym.ui.components.OperationError
import com.loggym.R
import androidx.compose.ui.platform.LocalResources
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.loggym.ui.theme.LogGymSpacing
import com.loggym.ui.components.LoadingState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.loggym.domain.model.TrackingType
import com.loggym.domain.model.Exercise
import com.loggym.domain.model.MuscleGroupId
import com.loggym.domain.model.InputRules
import com.loggym.ui.components.MuscleGroupFilterRow
import com.loggym.ui.components.KeepFamilyInView
import com.loggym.ui.components.exerciseTree
import com.loggym.ui.components.exerciseTreeItems
import com.loggym.ui.components.factorLabels
import com.loggym.ui.components.variationLabel

/** Conteúdo reutilizável da biblioteca sem Scaffold próprio, para composição na aba Planos | Exercícios. */
@Composable
internal fun ExerciseLibraryContent(
    viewModel: ExerciseLibraryViewModel,
    listState: LazyListState,
    onEditExercise: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val resources = LocalResources.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val operationFailed by viewModel.operationFailed.collectAsStateWithLifecycle()
    val allExercises by viewModel.allExercises.collectAsStateWithLifecycle()
    val dialog by viewModel.dialog.collectAsStateWithLifecycle()
    var historyId by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<Long?>(null) }

    Column(modifier) {
        OutlinedTextField(
            value = state.query,
            onValueChange = viewModel::onQueryChange,
            placeholder = { Text(resources.getString(R.string.ui_buscar_exercicio)) },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        )
        MuscleGroupFilterRow(selected = state.groupFilter, onSelect = viewModel::onGroupFilterChange, exercises = allExercises)
        HorizontalDivider()
        if (operationFailed) OperationError(viewModel::dismissError)
        if (state.isLoading) LoadingState(Modifier.padding(horizontal = LogGymSpacing.screen))
        if (state.failed) androidx.compose.foundation.layout.Box(Modifier.padding(horizontal = LogGymSpacing.screen)) { LoadError(viewModel::retry) }
        if (!state.isLoading && !state.failed && state.exercises.isEmpty()) {
            com.loggym.ui.components.EmptyState(resources.getString(R.string.ui_nenhum_exercicio_encontrado),
                Modifier.padding(horizontal = LogGymSpacing.screen))
        }
        val searching = state.query.isNotBlank()
        val tree = remember(state.exercises, searching) { exerciseTree(state.exercises, searching) }
        androidx.activity.compose.BackHandler(enabled = !searching && state.expandedFamily != null) {
            state.expandedFamily?.let(viewModel::toggleFamily)
        }
        KeepFamilyInView(listState, tree, state.expandedFamily)
        // Busca ou filtro novos mostram o começo do resultado; abrir a tela de novo mantém a posição.
        var previousFilter by remember { mutableStateOf<Pair<String, MuscleGroupId?>?>(null) }
        LaunchedEffect(state.isLoading, state.query, state.groupFilter) {
            if (state.isLoading) return@LaunchedEffect
            val filter = state.query to state.groupFilter
            if (previousFilter != null && previousFilter != filter) listState.scrollToItem(0)
            previousFilter = filter
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag("exercise-library-list"),
            state = listState,
            contentPadding = PaddingValues(bottom = 96.dp),
        ) {
            exerciseTreeItems(tree, state.expandedFamily, searching, viewModel::toggleFamily) { exercise ->
                ExerciseRow(exercise = exercise, enabled = !busy, onClick = { viewModel.openDetails(exercise) },
                    onEdit = { onEditExercise(exercise.id) }, onDelete = { viewModel.requestDelete(exercise) })
            }
        }
    }

    historyId?.let { id ->
        allExercises.firstOrNull { it.id == id }?.let { com.loggym.ui.history.ExerciseHistoryHost(it.id, it.name, it.trackingType, onClose = { historyId = null }) }
    }
    when (val current = dialog) {
        is ExerciseDialog.Details -> allExercises.firstOrNull { it.id == current.exerciseId }?.let { exercise ->
            ExerciseDetailsDialog(
                exercise = exercise,
                onSaveNote = { note -> viewModel.saveNote(exercise.id, note) },
                onPrefillChange = { viewModel.setPrefillOverride(exercise.id, it) },
                onEdit = { viewModel.dismissDialog(); onEditExercise(exercise.id) },
                onDelete = { viewModel.requestDelete(exercise) },
                onDismiss = viewModel::dismissDialog,
                onHistory = { viewModel.dismissDialog(); historyId = exercise.id },
            )
        }
        is ExerciseDialog.ConfirmDelete -> ConfirmDeleteDialog(
            confirm = current,
            onConfirm = viewModel::confirmDelete,
            onDismiss = viewModel::dismissDialog,
        )
        null -> Unit
    }
}

/** UX-FB-21: todos podem ser editados, só os personalizados excluídos (RF-19). Um nativo alterado é identificado. */
@Composable
private fun ExerciseRow(exercise: Exercise, enabled: Boolean, onClick: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    val resources = LocalResources.current
    ListItem(
        colors = ListItemDefaults.colors(containerColor = androidx.compose.ui.graphics.Color.Transparent),
        headlineContent = { Text(exercise.name) },
        supportingContent = {
            Column {
                com.loggym.ui.components.ExerciseSubtitle(exercise)
                if (exercise.isEditedNative) Text(resources.getString(R.string.exercise_native_edited), style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        trailingContent = {
            Row {
                IconButton(onClick = onEdit, enabled = enabled, modifier = Modifier.size(LogGymSpacing.touchTarget).testTag("exercise-edit-${exercise.id}")) {
                    Icon(Icons.Filled.Edit, contentDescription = resources.getString(R.string.exercise_edit_action, exercise.name))
                }
                if (exercise.isCustom) IconButton(onClick = onDelete, enabled = enabled, modifier = Modifier.size(LogGymSpacing.touchTarget).testTag("exercise-delete-${exercise.id}")) {
                    Icon(Icons.Filled.Delete, contentDescription = resources.getString(R.string.exercise_delete_action, exercise.name))
                }
            }
        },
        modifier = Modifier.clickable(onClick = onClick).testTag("exercise-row-${exercise.id}"),
    )
}

/** Detalhes e observação; sem [onEdit]/[onDelete] (fora da biblioteca) mostra só a leitura. */
@Composable
internal fun ExerciseDetailsDialog(
    exercise: Exercise,
    onSaveNote: (String) -> Unit,
    onPrefillChange: (Boolean?) -> Unit,
    onEdit: (() -> Unit)?,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit,
    onHistory: (() -> Unit)? = null,
) {
    val resources = LocalResources.current
    var note by remember(exercise.id, exercise.userNote) { mutableStateOf(exercise.userNote.orEmpty()) }
    val noteChanged = note.trim() != exercise.userNote.orEmpty()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(exercise.name) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(LogGymSpacing.medium),
            ) {
                Text(
                    resources.getString(when {
                        exercise.isCustom -> R.string.ui_exercicio_personalizado
                        exercise.isEditedNative -> R.string.exercise_native_edited_details
                        else -> R.string.ui_exercicio_nativo
                    }),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                exercise.catalog?.let {
                    Text(resources.getString(R.string.exercise_family_of, it.parentName), style = MaterialTheme.typography.bodyMedium)
                }
                val groups = exercise.muscles.factorLabels()
                if (groups.isNotEmpty()) Text(groups, style = MaterialTheme.typography.bodyMedium)
                Text((if (exercise.trackingType == TrackingType.TIME) resources.getString(R.string.ui_tempo_segundos) else resources.getString(R.string.ui_carga_e_repeticoes)) +
                    exercise.variationLabel().let { if (it.isEmpty()) "" else " · $it" })
                exercise.description?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                // RF-133: observação do usuário, inclusive em nativos.
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(InputRules.USER_NOTE_MAX_LENGTH) },
                    label = { Text(resources.getString(R.string.ui_minha_observacao)) },
                    supportingText = { Text("${note.length}/${InputRules.USER_NOTE_MAX_LENGTH}") },
                    modifier = Modifier.fillMaxWidth(),
                )
                if (noteChanged) {
                    TextButton(onClick = { onSaveNote(note) }) { Text(resources.getString(R.string.ui_salvar_observacao)) }
                }
                if (onHistory != null) TextButton(onClick = onHistory, modifier = Modifier.testTag("exercise-details-history")) {
                    Text(resources.getString(R.string.exercise_history_details))
                }
                Text(resources.getString(R.string.exercise_prefill_title), style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.small)) {
                    listOf(null to R.string.exercise_prefill_default, true to R.string.exercise_prefill_always,
                        false to R.string.exercise_prefill_never).forEach { (value, label) ->
                        FilterChip(selected = exercise.prefillOverride == value, onClick = { onPrefillChange(value) },
                            label = { Text(resources.getString(label)) })
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(resources.getString(R.string.ui_fechar)) } },
        dismissButton = {
            if (onEdit != null || onDelete != null) {
                Row {
                    // RF-19: nativos não podem ser excluídos.
                    if (exercise.isCustom && onDelete != null) TextButton(onClick = onDelete) { Text(resources.getString(R.string.ui_excluir)) }
                    if (onEdit != null) TextButton(onClick = onEdit) { Text(resources.getString(R.string.ui_editar)) }
                }
            }
        },
    )
}

/** RF-17 e RF-21: confirmação, com aviso quando o exercício está em planos. */
@Composable
private fun ConfirmDeleteDialog(
    confirm: ExerciseDialog.ConfirmDelete,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val resources = LocalResources.current
    val usage = if (confirm.planUsages == 0) "" else resources.getQuantityString(
        R.plurals.plan_usages, confirm.planUsages, confirm.planUsages)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(resources.getString(R.string.ui_excluir_1_s, confirm.exercise.name)) },
        text = { Text(resources.getString(R.string.ui_1_sos_treinos_ja_registrados_no_historico_nao_mudam, usage)) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(resources.getString(R.string.ui_excluir)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(resources.getString(R.string.ui_cancelar)) } },
    )
}
