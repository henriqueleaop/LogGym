package com.loggym.ui.exercises

import com.loggym.domain.logic.sortedByLabel
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import com.loggym.domain.logic.VariationOptions
import com.loggym.domain.model.CatalogVariation
import com.loggym.domain.model.Exercise
import com.loggym.domain.model.ExerciseTraining
import com.loggym.domain.model.TrackingType
import com.loggym.ui.components.*
import com.loggym.ui.exercises.picker.label
import com.loggym.ui.exercises.picker.labelInBase
import com.loggym.ui.theme.LogGymSpacing
import com.loggym.ui.util.formatDay
import java.time.Instant

/** UX-FB-30: um exercício pai, com as variações salvas, as que ficaram fora da biblioteca e a criação de outra. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseBaseScreen(onBack: () -> Unit, onEditExercise: (Long) -> Unit, onCreateVariation: () -> Unit, onOpenStatistics: (Exercise) -> Unit,
    viewModel: ExerciseBaseViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val operationFailed by viewModel.operationFailed.collectAsStateWithLifecycle()
    val dialog by viewModel.dialog.collectAsStateWithLifecycle()
    var historyId by rememberSaveable { mutableStateOf<Long?>(null) }
    var showOthers by rememberSaveable { mutableStateOf(false) }
    // Sem nada salvo, as comuns são o que há para ver.
    var openCommon by rememberSaveable { mutableStateOf<Boolean?>(null) }
    val showCommon = openCommon ?: (state.saved.isEmpty() && state.others.isEmpty())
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
        val common = state.common.map { it to VariationOptions.formOf(it).label() }.sortedByLabel { it.second }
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
                ExerciseRow(exercise, state.training[exercise.id], !busy, onClick = { viewModel.openDetails(exercise) },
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
            if (state.common.isNotEmpty()) {
                item(key = "common-title") {
                    val label = stringResource(if (showCommon) R.string.family_expanded else R.string.family_collapsed)
                    ListItem(colors = ListItemDefaults.colors(containerColor = androidx.compose.ui.graphics.Color.Transparent),
                        headlineContent = { Text(stringResource(R.string.base_common_title, state.common.size), style = MaterialTheme.typography.titleMedium) },
                        supportingContent = { Text(stringResource(R.string.base_common_hint)) },
                        trailingContent = { Icon(if (showCommon) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown, null) },
                        modifier = Modifier.clickable { openCommon = !showCommon }.semantics { heading(); stateDescription = label }.testTag("base-common"))
                }
                if (showCommon) items(common, key = { it.first.nativeKey }) { (variation, label) -> CommonRow(variation, label, !busy) { viewModel.saveCommon(variation) } }
            }
        }
    }
    historyId?.let { id -> state.find(id)?.let { com.loggym.ui.history.ExerciseHistoryHost(it.id, it.name, it.trackingType, onClose = { historyId = null }, onOpenFull = { onOpenStatistics(it) }) } }
    // A folha continua aberta por baixo da observação.
    val details = dialog.let { (it as? ExerciseDialog.Details)?.exerciseId ?: (it as? ExerciseDialog.Note)?.exerciseId }?.let(state::find)
    if (details != null) ExerciseDetailsSheet(
        exercise = details,
        lastTrained = state.training[details.id]?.last,
        onHistory = { viewModel.dismissDialog(); historyId = details.id },
        onNote = { viewModel.openNote(details) },
        onPrefillChange = { viewModel.setPrefillOverride(details.id, it) },
        onLibraryChange = { viewModel.setInLibrary(details.id, it) },
        onEdit = { viewModel.dismissDialog(); onEditExercise(details.id) },
        onDelete = { viewModel.requestDelete(details) },
        onDismiss = viewModel::dismissDialog,
    )
    when (val current = dialog) {
        is ExerciseDialog.Details -> Unit
        is ExerciseDialog.ConfirmDelete -> ConfirmDeleteDialog(current, viewModel::confirmDelete, viewModel::dismissDialog)
        is ExerciseDialog.Note -> UserNoteDialog(
            hint = if (current.exerciseId == null) stringResource(R.string.base_note_hint, base?.name.orEmpty()) else stringResource(R.string.variation_note_hint, details?.name.orEmpty()),
            note = current.text, original = current.original, busy = busy, onChange = viewModel::onNoteChange, onSave = viewModel::saveNote, onDelete = viewModel::deleteNote, onDismiss = viewModel::dismissDialog)
        is ExerciseDialog.RenameBase -> LogGymDialog(onDismissRequest = viewModel::dismissDialog, title = stringResource(R.string.base_rename),
            confirmButton = { DialogAction(stringResource(R.string.ui_salvar), viewModel::saveBaseName, enabled = !busy) },
            dismissButton = { DialogAction(stringResource(R.string.ui_cancelar), viewModel::dismissDialog) }, withKeyboard = true) {
            SupportedField(current.error?.let { stringResource(if (it == ExerciseDialog.RenameBase.Error.BLANK) R.string.ui_informe_um_nome else R.string.base_name_taken) }, isError = true) {
                NameField(current.name, viewModel::onBaseNameChange, Modifier.testTag("base-name"), label = stringResource(R.string.ui_nome),
                    isError = current.error != null, onDone = { if (!busy) viewModel.saveBaseName() })
            }
        }
        null -> Unit
    }
}

/** UX-FB-21: todos podem ser editados, só os personalizados excluídos (RF-19). Um nativo alterado é identificado. */
@Composable
private fun ExerciseRow(exercise: Exercise, training: ExerciseTraining?, enabled: Boolean, onClick: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    val resources = LocalResources.current
    ListItem(
        colors = ListItemDefaults.colors(containerColor = androidx.compose.ui.graphics.Color.Transparent),
        // O nome do exercício já está no topo da tela: aqui basta o que diferencia a variação, a não ser que a pessoa tenha dado um nome.
        headlineContent = { ExerciseNameText(if (exercise.shortTitle == null) exercise.name else exercise.labelInBase(), style = MaterialTheme.typography.bodyLarge) },
        supportingContent = {
            Column {
                val details = listOf(exercise.muscles.labels(), if (exercise.shortTitle == null) exercise.variationLabel() else "").filter { it.isNotEmpty() }.joinToString(" · ")
                if (details.isNotEmpty()) Text(details)
                ExerciseNoteText(exercise.userNote)
                training?.let { Text(it.label(exercise), style = MaterialTheme.typography.bodyMedium) }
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

/** Combinação comum ainda não salva; o "+" a guarda como está no catálogo. */
@Composable
private fun CommonRow(variation: CatalogVariation, label: String, enabled: Boolean, onSave: () -> Unit) =
    ListItem(colors = ListItemDefaults.colors(containerColor = androidx.compose.ui.graphics.Color.Transparent),
        headlineContent = { Text(label) }, supportingContent = { Text(variation.muscles.labels()) },
        trailingContent = { IconButton(onSave, enabled = enabled, modifier = Modifier.size(LogGymSpacing.touchTarget)) { Icon(Icons.Filled.Add, stringResource(R.string.base_common_save, label)) } },
        modifier = Modifier.testTag("common-${variation.nativeKey}"))

/** Uma variação: o que ela é e, em linhas, o que dá para fazer com ela. */
@Composable
private fun ExerciseDetailsSheet(exercise: Exercise, lastTrained: Instant?, onHistory: () -> Unit, onNote: () -> Unit, onPrefillChange: (Boolean?) -> Unit,
    onLibraryChange: (Boolean) -> Unit, onEdit: () -> Unit, onDelete: () -> Unit, onDismiss: () -> Unit) = LogGymSheet(onDismiss, Modifier.testTag("exercise-details")) {
    LogGymSheetHeader(exercise.name, stringResource(R.string.ui_fechar), onDismiss, subtitle = stringResource(when {
        exercise.isCustom -> R.string.ui_exercicio_personalizado
        exercise.isEditedNative -> R.string.exercise_native_edited_details
        else -> R.string.ui_exercicio_nativo
    }))
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(top = LogGymSpacing.small, bottom = LogGymSpacing.screen)) {
        Column(Modifier.padding(horizontal = LogGymSpacing.screen), verticalArrangement = Arrangement.spacedBy(LogGymSpacing.small)) {
            exercise.description?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
            val muscles = exercise.muscles.factorLabels()
            if (muscles.isNotEmpty()) Fact(stringResource(R.string.ui_grupos_musculares), muscles)
            val variation = exercise.variationLabel()
            if (variation.isNotEmpty()) Fact(stringResource(R.string.exercise_details_equipment), variation)
            Fact(stringResource(R.string.exercise_details_tracking), stringResource(if (exercise.trackingType == TrackingType.TIME) R.string.ui_tempo_segundos else R.string.ui_carga_e_repeticoes))
        }
        HorizontalDivider(Modifier.padding(vertical = LogGymSpacing.small), color = MaterialTheme.colorScheme.outlineVariant)
        FormActionRow(stringResource(R.string.exercise_history_details), enabled = true, onHistory, Modifier.testTag("exercise-details-history")) {
            FormHelp(lastTrained?.let { stringResource(R.string.base_last_trained, it.formatDay()) } ?: stringResource(R.string.exercise_details_untrained))
        }
        FormActionRow(stringResource(R.string.ui_minha_observacao), enabled = true, onNote, Modifier.testTag("exercise-details-note"), icon = Icons.Filled.Edit) {
            FormHelp(exercise.userNote ?: stringResource(R.string.exercise_details_no_note))
        }
        FormDropdownRow(stringResource(R.string.exercise_prefill_title), listOf(null to stringResource(R.string.exercise_prefill_default),
            true to stringResource(R.string.exercise_prefill_always), false to stringResource(R.string.exercise_prefill_never)), exercise.prefillOverride,
            enabled = true, tag = "exercise-details-prefill", optionTag = { "exercise-prefill-${it ?: "default"}" }, onSelect = onPrefillChange)
        FormSwitchRow(stringResource(R.string.exercise_details_library), stringResource(R.string.exercise_details_library_hint), exercise.inLibrary, enabled = true,
            tag = "exercise-library-toggle", onChange = onLibraryChange)
        FilledTonalButton(onEdit, Modifier.fillMaxWidth().padding(horizontal = LogGymSpacing.screen, vertical = LogGymSpacing.small).heightIn(min = 48.dp).testTag("exercise-details-edit")) {
            Icon(Icons.Filled.Edit, null, Modifier.size(18.dp)); Spacer(Modifier.width(LogGymSpacing.small)); Text(stringResource(R.string.ui_editar_exercicio))
        }
        // RF-19: nativos não podem ser excluídos.
        if (exercise.isCustom) FormActionRow(stringResource(R.string.exercise_details_delete), enabled = true, onDelete, Modifier.testTag("exercise-details-delete"),
            icon = Icons.Filled.Delete, destructive = true)
    }
}

@Composable
private fun Fact(label: String, value: String) = Column(Modifier.semantics(mergeDescendants = true) {}) {
    Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(value, style = MaterialTheme.typography.bodyMedium)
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
