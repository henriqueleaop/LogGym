package com.loggym.ui.exercises

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.loggym.R
import com.loggym.domain.logic.MuscleGroupNames
import com.loggym.domain.model.CustomMuscleGroup
import com.loggym.ui.components.EmptyState
import com.loggym.ui.components.LoadError
import com.loggym.ui.components.LoadingState
import com.loggym.ui.components.OperationError
import com.loggym.ui.theme.LogGymSpacing

/** UX-FB-22: cadastro dos grupos personalizados; os nativos aparecem só para consulta. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MuscleGroupsScreen(onBack: () -> Unit, viewModel: MuscleGroupsViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val failed by viewModel.operationFailed.collectAsStateWithLifecycle()
    val form by viewModel.form.collectAsStateWithLifecycle()
    val dialog by viewModel.dialog.collectAsStateWithLifecycle()
    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(R.string.muscle_groups_title)) }, navigationIcon = {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) }
        }) },
        floatingActionButton = {
            val label = stringResource(R.string.muscle_groups_new)
            ExtendedFloatingActionButton(onClick = viewModel::openCreate, icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text(label) }, modifier = Modifier.semantics { contentDescription = label })
        },
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).testTag("muscle-groups-list"), contentPadding = PaddingValues(bottom = 96.dp)) {
            if (failed && form == null) item(key = "error") { Box(Modifier.padding(horizontal = LogGymSpacing.screen)) { OperationError(viewModel::dismissError) } }
            when {
                state.isLoading -> item(key = "loading") { LoadingState(Modifier.padding(horizontal = LogGymSpacing.screen)) }
                state.failed -> item(key = "failed") { Box(Modifier.padding(horizontal = LogGymSpacing.screen)) { LoadError(viewModel::retry) } }
                else -> {
                    item(key = "custom-header") { GroupsHeader(R.string.muscle_groups_custom) }
                    if (state.custom.isEmpty()) item(key = "empty") {
                        EmptyState(stringResource(R.string.muscle_groups_empty), Modifier.padding(horizontal = LogGymSpacing.screen))
                    }
                    items(state.custom, key = { it.id.key }) { group ->
                        CustomGroupRow(group, !busy, onRename = { viewModel.openRename(group) }, onArchive = { viewModel.requestArchive(group) },
                            onReactivate = { viewModel.reactivate(group) }, onDelete = { viewModel.requestDelete(group) })
                    }
                    item(key = "native-header") { GroupsHeader(R.string.muscle_groups_native) }
                    items(state.native, key = { it }) { name ->
                        ListItem(headlineContent = { Text(name) }, colors = ListItemDefaults.colors(containerColor = Color.Transparent))
                    }
                }
            }
        }
    }
    form?.let { NameForm(it, busy, failed, viewModel) }
    dialog?.let { ConfirmDialog(it, busy, viewModel) }
}

@Composable
private fun GroupsHeader(title: Int) = Text(stringResource(title), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary,
    modifier = Modifier.padding(horizontal = LogGymSpacing.screen, vertical = LogGymSpacing.small).semantics { heading() })

@Composable
private fun CustomGroupRow(group: CustomMuscleGroup, enabled: Boolean, onRename: () -> Unit, onArchive: () -> Unit,
    onReactivate: () -> Unit, onDelete: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    ListItem(
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        headlineContent = { Text(group.name) },
        supportingContent = if (group.isArchived) ({ Text(stringResource(R.string.muscle_groups_archived)) }) else null,
        trailingContent = {
            IconButton(onClick = { menu = true }, enabled = enabled, modifier = Modifier.size(LogGymSpacing.touchTarget).testTag("group-menu-${group.name}")) {
                Icon(Icons.Filled.MoreVert, stringResource(R.string.muscle_groups_options, group.name))
            }
            DropdownMenu(menu, { menu = false }) {
                @Composable
                fun option(label: Int, action: () -> Unit) = DropdownMenuItem({ Text(stringResource(label)) }, { menu = false; action() })
                option(R.string.muscle_groups_rename_action, onRename)
                if (group.isArchived) option(R.string.muscle_groups_reactivate, onReactivate) else option(R.string.muscle_groups_archive, onArchive)
                option(R.string.ui_excluir, onDelete)
            }
        },
    )
}

@Composable
private fun NameForm(form: GroupNameForm, busy: Boolean, failed: Boolean, viewModel: MuscleGroupsViewModel) = AlertDialog(
    onDismissRequest = viewModel::closeForm,
    title = { Text(stringResource(if (form.id == null) R.string.muscle_groups_new else R.string.muscle_groups_rename)) },
    text = {
        Column {
            if (failed) OperationError(viewModel::dismissError)
            OutlinedTextField(form.name, viewModel::onNameChange, Modifier.fillMaxWidth().testTag("group-name"), singleLine = true,
                label = { Text(stringResource(R.string.muscle_groups_name)) }, isError = form.error != null,
                supportingText = form.error?.let { error -> {
                    Text(when (error) {
                        GroupNameError.BLANK -> stringResource(R.string.ui_informe_um_nome)
                        GroupNameError.TOO_LONG -> stringResource(R.string.muscle_groups_name_too_long, MuscleGroupNames.MAX_LENGTH)
                        GroupNameError.TAKEN -> stringResource(R.string.muscle_groups_name_taken)
                    })
                } })
        }
    },
    confirmButton = { TextButton(viewModel::save, enabled = form.canSave && !busy) { Text(stringResource(R.string.ui_salvar)) } },
    dismissButton = { TextButton(viewModel::closeForm, enabled = !busy) { Text(stringResource(R.string.ui_cancelar)) } },
)

@Composable
private fun ConfirmDialog(dialog: MuscleGroupDialog, busy: Boolean, viewModel: MuscleGroupsViewModel) {
    val name = dialog.group.name
    val canArchive = dialog is MuscleGroupDialog.Archive || (dialog is MuscleGroupDialog.InUse && !dialog.group.isArchived)
    AlertDialog(
        onDismissRequest = viewModel::dismissDialog,
        title = { Text(when (dialog) {
            is MuscleGroupDialog.Archive -> stringResource(R.string.muscle_groups_archive_title, name)
            is MuscleGroupDialog.Delete -> stringResource(R.string.ui_excluir_1_s, name)
            is MuscleGroupDialog.InUse -> stringResource(R.string.muscle_groups_in_use_title, name)
        }) },
        text = { Text(stringResource(when (dialog) {
            is MuscleGroupDialog.Archive -> R.string.muscle_groups_archive_text
            is MuscleGroupDialog.Delete -> R.string.muscle_groups_delete_text
            is MuscleGroupDialog.InUse -> if (canArchive) R.string.muscle_groups_in_use_text else R.string.muscle_groups_in_use_archived_text
        })) },
        confirmButton = {
            if (canArchive) TextButton(viewModel::confirmArchive, enabled = !busy) { Text(stringResource(R.string.muscle_groups_archive)) }
            if (dialog is MuscleGroupDialog.Delete) TextButton(viewModel::confirmDelete, enabled = !busy) { Text(stringResource(R.string.ui_excluir)) }
        },
        dismissButton = { TextButton(viewModel::dismissDialog, enabled = !busy) {
            Text(stringResource(if (canArchive || dialog is MuscleGroupDialog.Delete) R.string.ui_cancelar else R.string.ui_fechar))
        } },
    )
}
