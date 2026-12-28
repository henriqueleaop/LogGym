package com.loggym.ui.exercises

import com.loggym.ui.components.EmptyArt
import com.loggym.ui.components.NameField
import com.loggym.ui.components.SupportedField
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.platform.LocalResources
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.loggym.ui.components.DialogAction
import com.loggym.ui.components.LogGymDialog
import com.loggym.R
import com.loggym.domain.logic.MuscleGroupNames
import com.loggym.domain.model.CustomMuscleGroup
import com.loggym.domain.model.MuscleGroupId
import com.loggym.domain.repository.AffectedExercise
import com.loggym.domain.repository.MuscleGroupDeletion
import com.loggym.ui.components.LocalMuscleGroups
import com.loggym.ui.components.factorLabels
import com.loggym.ui.components.label
import com.loggym.ui.components.name
import com.loggym.ui.components.sortedMuscleGroups
import com.loggym.ui.components.EmptyState
import com.loggym.ui.components.LoadError
import com.loggym.ui.components.LoadingState
import com.loggym.ui.components.OperationError
import com.loggym.ui.theme.LogGymSpacing

/** UX-FB-22/34: cadastro dos grupos e subgrupos personalizados; os nativos aparecem só para consulta. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MuscleGroupsScreen(onBack: () -> Unit, viewModel: MuscleGroupsViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val failed by viewModel.operationFailed.collectAsStateWithLifecycle()
    val form by viewModel.form.collectAsStateWithLifecycle()
    val dialog by viewModel.dialog.collectAsStateWithLifecycle()
    var expanded by rememberSaveable { mutableStateOf(emptyList<String>()) }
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
                        EmptyState(stringResource(R.string.muscle_groups_empty), Modifier.padding(horizontal = LogGymSpacing.screen), EmptyArt.PLANS)
                    }
                    items(state.custom, key = { it.id.key }) { group ->
                        CustomGroupRow(group, !busy, onEdit = { viewModel.openEdit(group) }, onArchive = { viewModel.requestArchive(group) },
                            onReactivate = { viewModel.reactivate(group) }, onDelete = { viewModel.requestDelete(group) })
                    }
                    item(key = "native-header") { GroupsHeader(R.string.muscle_groups_native) }
                    items(state.native, key = { it.name }) { (name, subgroups) ->
                        NativeGroup(name, subgroups, open = name in expanded) { expanded = if (name in expanded) expanded - name else expanded + name }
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

/** Só o grupo com subgrupos tem seta; a linha inteira abre e recolhe. */
@Composable
private fun NativeGroup(name: String, subgroups: List<String>, open: Boolean, onToggle: () -> Unit) {
    val colors = ListItemDefaults.colors(containerColor = Color.Transparent)
    if (subgroups.isEmpty()) { ListItem(headlineContent = { Text(name) }, colors = colors); return }
    val action = stringResource(if (open) R.string.muscle_groups_collapse else R.string.muscle_groups_expand, name)
    Column {
        ListItem(headlineContent = { Text(name) }, colors = colors,
            trailingContent = {
                Box(Modifier.size(LogGymSpacing.touchTarget), Alignment.Center) {
                    Icon(if (open) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown, action)
                }
            },
            modifier = Modifier.clickable(role = Role.Button, onClickLabel = action, onClick = onToggle).testTag("native-group-$name"))
        AnimatedVisibility(open) {
            Column {
                subgroups.forEach { subgroup ->
                    ListItem(headlineContent = { Text(subgroup, style = MaterialTheme.typography.bodyMedium) }, colors = colors,
                        modifier = Modifier.padding(start = LogGymSpacing.screen))
                }
            }
        }
    }
}

@Composable
private fun CustomGroupRow(group: CustomMuscleGroup, enabled: Boolean, onEdit: () -> Unit, onArchive: () -> Unit,
    onReactivate: () -> Unit, onDelete: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    ListItem(
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        headlineContent = { Text(group.name) },
        supportingContent = listOfNotNull(group.parent?.let { stringResource(R.string.muscle_groups_subgroup_of, it.label()) },
            if (group.isArchived) stringResource(R.string.muscle_groups_archived) else null)
            .takeIf { it.isNotEmpty() }?.let { notes -> { Text(notes.joinToString(" · ")) } },
        trailingContent = {
            IconButton(onClick = { menu = true }, enabled = enabled, modifier = Modifier.size(LogGymSpacing.touchTarget).testTag("group-menu-${group.name}")) {
                Icon(Icons.Filled.MoreVert, stringResource(R.string.muscle_groups_options, group.name))
            }
            DropdownMenu(menu, { menu = false }) {
                @Composable
                fun option(label: Int, action: () -> Unit) = DropdownMenuItem({ Text(stringResource(label)) }, { menu = false; action() })
                option(R.string.ui_editar, onEdit)
                if (group.isArchived) option(R.string.muscle_groups_reactivate, onReactivate) else option(R.string.muscle_groups_archive, onArchive)
                option(R.string.ui_excluir, onDelete)
            }
        },
    )
}

@Composable
private fun NameForm(form: GroupNameForm, busy: Boolean, failed: Boolean, viewModel: MuscleGroupsViewModel) = LogGymDialog(
    onDismissRequest = viewModel::closeForm,
    title = stringResource(if (form.id == null) R.string.muscle_groups_new else R.string.muscle_groups_edit),
    confirmButton = { DialogAction(stringResource(R.string.ui_salvar), viewModel::save, enabled = form.canSave && !busy) },
    dismissButton = { DialogAction(stringResource(R.string.ui_cancelar), viewModel::closeForm, enabled = !busy) },
    withKeyboard = true,
) {
    if (failed) OperationError(viewModel::dismissError)
    SupportedField(when (form.error) {
        GroupNameError.BLANK -> stringResource(R.string.ui_informe_um_nome)
        GroupNameError.TOO_LONG -> stringResource(R.string.muscle_groups_name_too_long, MuscleGroupNames.MAX_LENGTH)
        GroupNameError.TAKEN -> stringResource(R.string.muscle_groups_name_taken)
        null -> null
    }, isError = true) {
        NameField(form.name, viewModel::onNameChange, Modifier.testTag("group-name"), label = stringResource(R.string.muscle_groups_name), isError = form.error != null)
    }
    ParentField(form, viewModel::onParentChange)
}

/** UX-FB-34: "Faz parte de". Quem já tem subgrupos não muda de nível: a hierarquia tem só dois. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ParentField(form: GroupNameForm, onChange: (MuscleGroupId?) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val catalog = LocalMuscleGroups.current
    val enabled = form.parents.isNotEmpty()
    val resources = LocalResources.current
    val options = remember(form.parents, catalog) { sortedMuscleGroups(form.parents) { it.name(resources, catalog) } }
    SupportedField(when {
        !enabled -> stringResource(R.string.muscle_groups_parent_locked)
        form.hasInvalidParent -> stringResource(R.string.muscle_groups_parent_invalid)
        form.parent != null -> stringResource(R.string.muscle_groups_parent_hint)
        else -> null
    }, isError = enabled && form.hasInvalidParent) { ExposedDropdownMenuBox(open, { open = it && enabled }) {
        OutlinedTextField(form.parent?.label() ?: stringResource(R.string.muscle_groups_parent_none), {}, readOnly = true, enabled = enabled,
            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled).testTag("group-parent"),
            label = { Text(stringResource(R.string.muscle_groups_parent)) }, isError = form.hasInvalidParent,
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(open) })
        ExposedDropdownMenu(open, { open = false }) {
            (listOf<MuscleGroupId?>(null) + options).forEach { group ->
                DropdownMenuItem({ Text(group?.label() ?: stringResource(R.string.muscle_groups_parent_none)) }, { open = false; onChange(group) },
                    modifier = Modifier.testTag("group-parent-${group?.key ?: "none"}"))
            }
        }
    } }
}

@Composable
private fun ConfirmDialog(dialog: MuscleGroupDialog, busy: Boolean, viewModel: MuscleGroupsViewModel) = when (dialog) {
    is MuscleGroupDialog.Archive -> LogGymDialog(
        onDismissRequest = viewModel::dismissDialog,
        title = stringResource(R.string.muscle_groups_archive_title, dialog.group.name),
        confirmButton = { DialogAction(stringResource(R.string.muscle_groups_archive), viewModel::confirmArchive, enabled = !busy) },
        dismissButton = { DialogAction(stringResource(R.string.ui_cancelar), viewModel::dismissDialog, enabled = !busy) },
    ) {
        Text(stringResource(R.string.muscle_groups_archive_text))
    }
    is MuscleGroupDialog.Delete -> LogGymDialog(
        onDismissRequest = viewModel::dismissDialog,
        title = stringResource(R.string.ui_excluir_1_s, dialog.group.name),
        confirmButton = { DialogAction(stringResource(R.string.ui_excluir), viewModel::confirmDelete, enabled = !busy, destructive = true) },
        dismissButton = { DialogAction(stringResource(R.string.ui_cancelar), viewModel::dismissDialog, enabled = !busy) },
        scrollable = false,
    ) {
        DeletionImpact(dialog.deletion, dialog.isUpdated)
    }
}

/** Subgrupos que saem junto e cada exercício afetado: onde está e como fica classificado. Tudo rola, com os botões fixos. */
@Composable
private fun DeletionImpact(deletion: MuscleGroupDeletion, isUpdated: Boolean) {
    val exercises = deletion.exercises
    LazyColumn(Modifier.testTag("group-deletion"), verticalArrangement = Arrangement.spacedBy(LogGymSpacing.small)) {
        if (isUpdated) item { Text(stringResource(R.string.muscle_groups_delete_updated), color = MaterialTheme.colorScheme.error,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }) }
        if (deletion.subgroups.isNotEmpty()) item {
            Column {
                Text(stringResource(R.string.muscle_groups_delete_family_text))
                deletion.subgroups.forEach { Text("• " + it.name, color = MaterialTheme.colorScheme.onSurface) }
            }
        }
        if (exercises.isEmpty()) item {
            Text(stringResource(if (deletion.subgroups.isEmpty()) R.string.muscle_groups_delete_text else R.string.muscle_groups_delete_family_note))
        } else {
            item { Text(pluralStringResource(R.plurals.muscle_groups_delete_affected, exercises.size, exercises.size),
                style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.semantics { heading() }) }
            item {
                val parent = deletion.group.parent
                Text(if (parent != null) stringResource(R.string.muscle_groups_delete_to_parent, deletion.group.name, parent.label())
                    else stringResource(R.string.muscle_groups_delete_to_none, deletion.group.name))
            }
            items(exercises) { AffectedExerciseRow(it) }
            item { Text(stringResource(R.string.muscle_groups_delete_note)) }
            if (!deletion.group.isArchived) item { Text(stringResource(R.string.muscle_groups_delete_archive_hint)) }
        }
    }
}

@Composable
private fun AffectedExerciseRow(exercise: AffectedExercise) = Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}) {
    Text(if (exercise.isDeleted) stringResource(R.string.muscle_groups_affected_deleted, exercise.name) else exercise.name,
        style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
    val where = listOfNotNull(
        exercise.plans.takeIf { it.isNotEmpty() }?.let { pluralStringResource(R.plurals.muscle_groups_affected_plans, it.size, it.joinToString(", ")) },
        exercise.completedSessions.takeIf { it > 0 }?.let { pluralStringResource(R.plurals.muscle_groups_affected_sessions, it, it) },
        if (exercise.inDraft) stringResource(R.string.muscle_groups_affected_draft) else null)
    Text(if (where.isEmpty()) stringResource(R.string.muscle_groups_affected_unused) else where.joinToString(" · "), style = MaterialTheme.typography.bodySmall)
    Text(if (exercise.after.groups.isEmpty()) stringResource(R.string.muscle_groups_affected_none)
        else stringResource(R.string.muscle_groups_affected_after, exercise.after.factorLabels()), style = MaterialTheme.typography.bodySmall)
}
