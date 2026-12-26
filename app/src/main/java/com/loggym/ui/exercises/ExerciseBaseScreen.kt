package com.loggym.ui.exercises

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.loggym.R
import com.loggym.domain.model.Exercise
import com.loggym.domain.model.TrackingType
import com.loggym.ui.components.*
import com.loggym.ui.theme.LogGymSpacing
import com.loggym.ui.util.formatDay
import java.time.Instant

/** UX-FB-30: um exercício pai, com as variações salvas, as que ficaram fora da biblioteca e a criação de outra. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseBaseScreen(onBack: () -> Unit, onEditExercise: (Long) -> Unit, onCreateVariation: () -> Unit,
    viewModel: ExerciseBaseViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val operationFailed by viewModel.operationFailed.collectAsStateWithLifecycle()
    val dialog by viewModel.dialog.collectAsStateWithLifecycle()
    var historyId by rememberSaveable { mutableStateOf<Long?>(null) }
    var showOthers by rememberSaveable { mutableStateOf(false) }
    val base = state.base
    LaunchedEffect(state.isLoading, state.failed, base == null) { if (!state.isLoading && !state.failed && base == null) onBack() }
    Scaffold(topBar = {
        TopAppBar(title = { Text(base?.name.orEmpty()) },
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) } },
            actions = {
                if (base?.isCustom == true) IconButton(onClick = viewModel::openRename, enabled = !busy, modifier = Modifier.testTag("base-rename")) {
                    Icon(Icons.Filled.Edit, stringResource(R.string.base_rename))
                }
            })
    }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).testTag("exercise-base-list"), contentPadding = PaddingValues(bottom = LogGymSpacing.screen)) {
            if (operationFailed) item(key = "error") { OperationError(viewModel::dismissError) }
            if (state.isLoading) item(key = "loading") { LoadingState(Modifier.padding(horizontal = LogGymSpacing.screen)) }
            if (state.failed) item(key = "failed") { Box(Modifier.padding(horizontal = LogGymSpacing.screen)) { LoadError(viewModel::retry) } }
            if (base == null) return@LazyColumn
            item(key = "group") { (base.mainGroup ?: (state.saved + state.others).firstOrNull()?.mainGroup)?.let {
                Text(it.label(), Modifier.padding(start = LogGymSpacing.screen, end = LogGymSpacing.screen, top = LogGymSpacing.small), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } }
            item(key = "note") {
                val note = base.note
                TextButton(onClick = viewModel::openBaseNote, enabled = !busy, contentPadding = PaddingValues(vertical = 8.dp),
                    modifier = Modifier.padding(horizontal = LogGymSpacing.screen).testTag("base-note")) {
                    if (note == null) Text(stringResource(R.string.user_note_add))
                    else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.small), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Text(note, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                        Icon(Icons.Filled.Edit, stringResource(R.string.base_note_edit), Modifier.size(18.dp))
                    }
                }
            }
            item(key = "create") {
                OutlinedButton(onClick = onCreateVariation, enabled = !busy,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = LogGymSpacing.screen, vertical = LogGymSpacing.small).testTag("base-create-variation")) {
                    Icon(Icons.Filled.Add, null, Modifier.size(18.dp)); Spacer(Modifier.width(LogGymSpacing.extraSmall)); Text(stringResource(R.string.base_create_variation))
                }
            }
            item(key = "saved-title") {
                Text(stringResource(R.string.base_saved_title), Modifier.padding(horizontal = LogGymSpacing.screen, vertical = LogGymSpacing.small).semantics { heading() },
                    style = MaterialTheme.typography.titleMedium)
            }
            if (state.saved.isEmpty()) item(key = "saved-empty") {
                Text(stringResource(R.string.base_saved_empty), Modifier.padding(horizontal = LogGymSpacing.screen), style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            fun row(exercise: Exercise) = item(key = exercise.id) {
                ExerciseRow(exercise, state.lastTrained[exercise.id], !busy, onClick = { viewModel.openDetails(exercise) },
                    onEdit = { onEditExercise(exercise.id) }, onDelete = { viewModel.requestDelete(exercise) })
            }
            state.saved.forEach(::row)
            if (state.others.isNotEmpty()) {
                item(key = "others-title") {
                    val label = stringResource(if (showOthers) R.string.family_expanded else R.string.family_collapsed)
                    ListItem(colors = ListItemDefaults.colors(containerColor = androidx.compose.ui.graphics.Color.Transparent),
                        headlineContent = { Text(stringResource(R.string.base_others_title, state.others.size), style = MaterialTheme.typography.titleMedium) },
                        supportingContent = { Text(stringResource(R.string.base_others_hint)) },
                        trailingContent = { Icon(if (showOthers) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown, null) },
                        modifier = Modifier.clickable { showOthers = !showOthers }.semantics { heading(); stateDescription = label }.testTag("base-others"))
                }
                if (showOthers) state.others.forEach(::row)
            }
        }
    }
    historyId?.let { id -> state.find(id)?.let { com.loggym.ui.history.ExerciseHistoryHost(it.id, it.name, it.trackingType, onClose = { historyId = null }) } }
    when (val current = dialog) {
        is ExerciseDialog.Details -> state.find(current.exerciseId)?.let { exercise ->
            ExerciseDetailsDialog(
                exercise = exercise,
                onSaveNote = { note -> viewModel.saveNote(exercise.id, note) },
                onPrefillChange = { viewModel.setPrefillOverride(exercise.id, it) },
                onEdit = { viewModel.dismissDialog(); onEditExercise(exercise.id) },
                onDelete = { viewModel.requestDelete(exercise) },
                onDismiss = viewModel::dismissDialog,
                onHistory = { viewModel.dismissDialog(); historyId = exercise.id },
                onLibraryChange = { viewModel.setInLibrary(exercise.id, it) },
            )
        }
        is ExerciseDialog.ConfirmDelete -> ConfirmDeleteDialog(current, viewModel::confirmDelete, viewModel::dismissDialog)
        is ExerciseDialog.BaseNote -> LogGymDialog(onDismissRequest = viewModel::dismissDialog, title = stringResource(R.string.base_note_title, base?.name.orEmpty()),
            confirmButton = { DialogAction(stringResource(R.string.ui_salvar), viewModel::saveBaseNote, Modifier.testTag("base-note-save"), enabled = !busy) },
            dismissButton = { DialogAction(stringResource(R.string.ui_cancelar), viewModel::dismissDialog) }, withKeyboard = true) {
            UserNoteField(current.text, viewModel::onBaseNoteChange, Modifier.testTag("base-note-field"))
            Text(stringResource(R.string.base_note_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        is ExerciseDialog.RenameBase -> LogGymDialog(onDismissRequest = viewModel::dismissDialog, title = stringResource(R.string.base_rename),
            confirmButton = { DialogAction(stringResource(R.string.ui_salvar), viewModel::saveBaseName, enabled = !busy) },
            dismissButton = { DialogAction(stringResource(R.string.ui_cancelar), viewModel::dismissDialog) }, withKeyboard = true) {
            OutlinedTextField(current.name, viewModel::onBaseNameChange, Modifier.fillMaxWidth().testTag("base-name"), label = { Text(stringResource(R.string.ui_nome)) },
                singleLine = true, isError = current.error != null, supportingText = current.error?.let { error -> { Text(stringResource(
                    if (error == ExerciseDialog.RenameBase.Error.BLANK) R.string.ui_informe_um_nome else R.string.base_name_taken)) } })
        }
        null -> Unit
    }
}

/** UX-FB-21: todos podem ser editados, só os personalizados excluídos (RF-19). Um nativo alterado é identificado. */
@Composable
private fun ExerciseRow(exercise: Exercise, lastTrained: Instant?, enabled: Boolean, onClick: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    val resources = LocalResources.current
    ListItem(
        colors = ListItemDefaults.colors(containerColor = androidx.compose.ui.graphics.Color.Transparent),
        headlineContent = { Text(exercise.name) },
        supportingContent = {
            Column {
                ExerciseSubtitle(exercise)
                ExerciseNoteText(exercise.userNote)
                lastTrained?.let { Text(stringResource(R.string.base_last_trained, it.formatDay()), style = MaterialTheme.typography.bodySmall) }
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
    onLibraryChange: ((Boolean) -> Unit)? = null,
) {
    val resources = LocalResources.current
    var note by remember(exercise.id, exercise.userNote) { mutableStateOf(exercise.userNote.orEmpty()) }
    val noteChanged = note.trim() != exercise.userNote.orEmpty()

    LogGymDialog(
        onDismissRequest = onDismiss,
        title = exercise.name,
        confirmButton = { DialogAction(resources.getString(R.string.ui_fechar), onDismiss) },
        dismissButton = {
            if (onEdit != null || onDelete != null) {
                Row {
                    // RF-19: nativos não podem ser excluídos.
                    if (exercise.isCustom && onDelete != null) TextButton(onClick = onDelete) { Text(resources.getString(R.string.ui_excluir)) }
                    if (onEdit != null) TextButton(onClick = onEdit) { Text(resources.getString(R.string.ui_editar)) }
                }
            }
        },
        withKeyboard = true,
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
        val groups = exercise.muscles.factorLabels()
        if (groups.isNotEmpty()) Text(groups, style = MaterialTheme.typography.bodyMedium)
        Text((if (exercise.trackingType == TrackingType.TIME) resources.getString(R.string.ui_tempo_segundos) else resources.getString(R.string.ui_carga_e_repeticoes)) +
            exercise.variationLabel().let { if (it.isEmpty()) "" else " · $it" })
        exercise.description?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
        // RF-133: observação do usuário, inclusive em nativos.
        UserNoteField(note, { note = it })
        if (noteChanged) {
            TextButton(onClick = { onSaveNote(note) }) { Text(resources.getString(R.string.ui_salvar_observacao)) }
        }
        if (onHistory != null) TextButton(onClick = onHistory, modifier = Modifier.testTag("exercise-details-history")) {
            Text(resources.getString(R.string.exercise_history_details))
        }
        if (onLibraryChange != null) TextButton(onClick = { onLibraryChange(!exercise.inLibrary) }, modifier = Modifier.testTag("exercise-library-toggle")) {
            Text(resources.getString(if (exercise.inLibrary) R.string.base_remove_from_library else R.string.picker_save))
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
    LogGymDialog(
        onDismissRequest = onDismiss,
        title = resources.getString(R.string.ui_excluir_1_s, confirm.exercise.name),
        confirmButton = { DialogAction(resources.getString(R.string.ui_excluir), onConfirm, destructive = true) },
        dismissButton = { DialogAction(resources.getString(R.string.ui_cancelar), onDismiss) },
    ) {
        Text(resources.getString(R.string.ui_1_sos_treinos_ja_registrados_no_historico_nao_mudam, usage))
    }
}
