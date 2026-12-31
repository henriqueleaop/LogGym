package com.loggym.ui.exercises

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.loggym.ui.components.DialogAction
import com.loggym.ui.components.LogGymDialog
import com.loggym.R
import com.loggym.ui.components.FormHelp
import com.loggym.ui.components.LoadError
import com.loggym.ui.components.LoadingState
import com.loggym.ui.components.OperationError

/** Cadastro e edição de exercício; sair com alterações pede confirmação. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseEditorScreen(onBack: () -> Unit, onSaved: (Long) -> Unit, onManageGroups: () -> Unit = {},
    viewModel: ExerciseEditorViewModel = hiltViewModel()) {
    val library by viewModel.library.collectAsStateWithLifecycle()
    val conflict by viewModel.conflict.collectAsStateWithLifecycle()
    val editor by viewModel.editor.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val failed by viewModel.failed.collectAsStateWithLifecycle()
    val saved by viewModel.savedId.collectAsStateWithLifecycle()
    val load by viewModel.load.collectAsStateWithLifecycle()
    var confirmLeave by rememberSaveable { mutableStateOf(false) }
    var confirmRestore by rememberSaveable { mutableStateOf(false) }
    val historyChange by viewModel.historyChange.collectAsStateWithLifecycle()
    val source by viewModel.source.collectAsStateWithLifecycle()
    val leave = { if (viewModel.hasChanges) confirmLeave = true else onBack() }
    LaunchedEffect(saved) { saved?.let(onSaved) }
    LaunchedEffect(load) { if (load == EditorLoad.NOT_FOUND) onBack() }
    val groups = com.loggym.ui.components.LocalMuscleGroups.current
    LaunchedEffect(load, groups) { if (groups.loaded) viewModel.onGroupsChanged(groups.custom) }
    BackHandler { if (!busy) leave() }
    val title = stringResource(if (viewModel.editingId == null) R.string.create_exercise else R.string.ui_editar_exercicio)
    Scaffold(topBar = { TopAppBar(title = { Text(title) }, navigationIcon = {
        IconButton(onClick = leave, enabled = !busy) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) }
    }) }, bottomBar = {
        Column(Modifier.navigationBarsPadding().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // O campo com erro pode estar fora da tela: o motivo de não poder salvar fica junto do botão.
            if (editor.hasInvalidFactor) Text(stringResource(R.string.exercise_factor_blocks_save), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                // Margem interna menor para "Cancelar" caber inteiro com fonte grande.
                OutlinedButton(onClick = leave, enabled = !busy, modifier = Modifier.weight(1f), contentPadding = PaddingValues(8.dp)) { Text(stringResource(R.string.ui_cancelar)) }
                Button(onClick = { viewModel.save() }, enabled = !busy && load == EditorLoad.READY && !editor.isIncomplete && conflict == null,
                    modifier = Modifier.weight(1f)) { Text(stringResource(R.string.ui_salvar)) }
            }
        }
    }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).imePadding().padding(16.dp)) {
            if (failed) OperationError(viewModel::dismissError)
            when (load) {
                EditorLoad.READY -> ExerciseEditorFields(editor, viewModel::update, Modifier.weight(1f),
                    isNative = source?.isCustom == false, onManageGroups = onManageGroups,
                    onRestoreOriginal = if (source?.isEditedNative == true) ({ confirmRestore = true }) else null,
                    library = library, conflict = conflict, onBase = viewModel::setBase)
                EditorLoad.FAILED -> LoadError(viewModel::retryLoad)
                else -> LoadingState()
            }
        }
    }
    historyChange?.let { HistoryChangeDialog(it, viewModel::save, viewModel::dismissHistoryChange) }
    if (confirmRestore) LogGymDialog(
        onDismissRequest = { confirmRestore = false },
        title = stringResource(R.string.exercise_restore_title),
        confirmButton = { DialogAction(stringResource(R.string.exercise_restore_confirm), { confirmRestore = false; viewModel.restoreOriginal() }) },
        dismissButton = { DialogAction(stringResource(R.string.ui_cancelar), { confirmRestore = false }) },
    ) {
        Text(stringResource(R.string.exercise_restore_text))
    }
    if (confirmLeave) LogGymDialog(
        onDismissRequest = { confirmLeave = false },
        title = stringResource(R.string.exercise_discard_title),
        confirmButton = { DialogAction(stringResource(R.string.ui_descartar), { confirmLeave = false; onBack() }, destructive = true) },
        dismissButton = { DialogAction(stringResource(R.string.exercise_discard_keep), { confirmLeave = false }) },
    ) {
        Text(stringResource(R.string.exercise_discard_text))
    }
}

/** UX-FB-60: nenhuma opção vem marcada; cancelar volta ao formulário sem gravar. */
@Composable
private fun HistoryChangeDialog(change: HistoryChange, onDecide: (HistoryDecision) -> Unit, onDismiss: () -> Unit) = LogGymDialog(
    onDismissRequest = onDismiss,
    title = stringResource(R.string.history_change_title),
    confirmButton = {},
    dismissButton = { DialogAction(stringResource(R.string.ui_cancelar), onDismiss) },
) {
    Text(pluralStringResource(R.plurals.history_change_text, change.sessions, change.sessions))
    Column {
        @Composable
        fun option(title: Int, hint: Int, decision: HistoryDecision) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Column(Modifier.fillMaxWidth().clickable(role = Role.Button) { onDecide(decision) }.testTag("history-change-${decision.name.lowercase()}")
                .heightIn(min = 48.dp).padding(vertical = 12.dp)) {
                Text(stringResource(title), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary)
                FormHelp(stringResource(hint))
            }
        }
        if (change.canCreate) option(R.string.history_change_new, R.string.history_change_new_hint, HistoryDecision.CREATE)
        option(R.string.history_change_forward, R.string.history_change_forward_hint, HistoryDecision.FORWARD)
        if (change.canRecalculate) option(R.string.history_change_all, R.string.history_change_all_hint, HistoryDecision.RECALCULATE)
    }
}
