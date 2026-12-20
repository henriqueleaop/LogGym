package com.loggym.ui.settings

import android.content.ActivityNotFoundException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.loggym.R
import com.loggym.domain.backup.BackupMode
import com.loggym.domain.backup.auto.*
import com.loggym.ui.components.LoadError
import com.loggym.ui.components.LoadingState
import com.loggym.ui.components.SectionHeading
import com.loggym.ui.theme.LogGymSpacing

/** S19: todas as opções do backup automático. Cada escolha vale na hora. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AutoBackupScreen(onBack: () -> Unit, viewModel: AutoBackupViewModel = hiltViewModel()) {
    val ui by viewModel.uiState.collectAsStateWithLifecycle()
    val task by viewModel.task.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    Scaffold(topBar = { TopAppBar(title = { Text(stringResource(R.string.auto_backup_title)) }, navigationIcon = {
        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) }
    }) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(LogGymSpacing.medium)) {
            val overview = ui.overview
            when {
                ui.failed -> LoadError(viewModel::retry)
                overview == null -> LoadingState()
                else -> AutoBackupOptions(overview, task, message, viewModel)
            }
        }
    }
}

private enum class OpenDialog { NONE, DESTINATION, NAME, REPLACE }

@Composable
private fun AutoBackupOptions(overview: AutoBackupOverview, task: AutoBackupTask?, message: AutoBackupMessage?, viewModel: AutoBackupViewModel) {
    val config = overview.state.config
    val destination = config.destination
    val enabled = task == null
    var dialog by rememberSaveable { mutableStateOf(OpenDialog.NONE) }
    // Ligar sem destino abre a escolha e só liga se ela terminar bem.
    var enableAfterChoice by rememberSaveable { mutableStateOf(false) }
    var pickerMissing by rememberSaveable { mutableStateOf(false) }
    val folder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) {
        viewModel.chooseDestination(DestinationKind.FOLDER, it?.toString(), enableAfterChoice)
    }
    val file = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) {
        viewModel.chooseDestination(DestinationKind.FILE, it?.toString(), enableAfterChoice)
    }
    val choose = { enable: Boolean -> enableAfterChoice = enable; pickerMissing = false; dialog = OpenDialog.DESTINATION }

    SwitchRow(stringResource(R.string.auto_backup_switch), stringResource(R.string.auto_backup_help), config.enabled, enabled, "auto-backup-enabled") { on ->
        if (on && destination == null) choose(true) else viewModel.configure { it.copy(enabled = on) }
    }
    AutoBackupStatusPanel(overview, message)
    when (overview.status) {
        AutoBackupStatus.RESTORE_CONFIRMATION -> Button(viewModel::confirmRestored, enabled = enabled) { Text(stringResource(R.string.auto_backup_confirm_restored)) }
        AutoBackupStatus.NAME_TAKEN -> FlowRow(horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.small)) {
            Button({ dialog = OpenDialog.NAME }, enabled = enabled) { Text(stringResource(R.string.auto_backup_file_name_edit)) }
            OutlinedButton({ dialog = OpenDialog.REPLACE }, enabled = enabled) { Text(stringResource(R.string.auto_backup_replace)) }
        }
        else -> if (destination != null) Button(viewModel::backupNow, enabled = enabled && overview.canWriteNow) { Text(stringResource(R.string.auto_backup_now)) }
    }

    Section(R.string.auto_backup_destination) {
        if (destination == null) Text(stringResource(R.string.auto_backup_destination_none), color = MaterialTheme.colorScheme.onSurfaceVariant)
        else Column(Modifier.semantics(mergeDescendants = true) {}) {
            Text(destination.name, style = MaterialTheme.typography.bodyLarge)
            val kind = stringResource(if (destination.kind == DestinationKind.FOLDER) R.string.auto_backup_destination_folder else R.string.auto_backup_destination_file)
            Text(listOf(kind, destination.provider).filter { it.isNotEmpty() }.joinToString(" · "),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (task == AutoBackupTask.TESTING_DESTINATION) {
            LinearProgressIndicator(Modifier.fillMaxWidth())
            Text(stringResource(R.string.auto_backup_destination_testing), style = MaterialTheme.typography.bodyMedium)
        }
        if (pickerMissing) Text(stringResource(R.string.auto_backup_picker_missing), color = MaterialTheme.colorScheme.error)
        OutlinedButton({ choose(false) }, enabled = enabled) {
            Text(stringResource(if (destination == null) R.string.auto_backup_destination_choose else R.string.auto_backup_destination_change))
        }
        Text(stringResource(if (config.mode == BackupMode.FULL) R.string.auto_backup_privacy_full else R.string.auto_backup_privacy_without_history),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }

    Section(R.string.auto_backup_when) {
        Column(Modifier.selectableGroup()) {
            AutoBackupFrequency.entries.forEach { option ->
                val (title, help) = when (option) {
                    AutoBackupFrequency.AFTER_WORKOUT -> R.string.auto_backup_after_workout to null
                    AutoBackupFrequency.EVERY_CHANGE -> R.string.auto_backup_every_change to R.string.auto_backup_every_change_help
                    AutoBackupFrequency.PERIODIC -> R.string.auto_backup_periodic to R.string.auto_backup_periodic_help
                }
                RadioRow(stringResource(title), help?.let { stringResource(it) }, config.frequency == option, enabled) {
                    viewModel.configure { it.copy(frequency = option) }
                }
            }
        }
        if (config.frequency == AutoBackupFrequency.PERIODIC) Choices(AutoBackupConfig.INTERVALS, config.intervalHours, enabled,
            label = { stringResource(R.string.auto_backup_hours, it) },
            description = { if (it == 1) stringResource(R.string.auto_backup_hour_description) else stringResource(R.string.auto_backup_hours_description, it) },
            onSelect = { hours -> viewModel.configure { it.copy(intervalHours = hours) } })
    }

    Section(R.string.auto_backup_content) {
        Column(Modifier.selectableGroup()) {
            BackupMode.entries.forEach { mode ->
                val full = mode == BackupMode.FULL
                RadioRow(stringResource(if (full) R.string.backup_full else R.string.backup_without_history),
                    stringResource(if (full) R.string.auto_backup_full_help else R.string.auto_backup_without_history_help),
                    config.mode == mode, enabled) { viewModel.configure { it.copy(mode = mode) } }
            }
        }
    }

    // No arquivo único, o nome é dado no seletor e não há onde guardar cópias anteriores.
    if (destination?.kind != DestinationKind.FILE) Section(R.string.auto_backup_file) {
        Column(Modifier.semantics(mergeDescendants = true) {}) {
            Text(stringResource(R.string.auto_backup_file_name), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(config.fileName + AutoBackupConfig.EXTENSION, style = MaterialTheme.typography.bodyLarge)
        }
        if (overview.status != AutoBackupStatus.NAME_TAKEN)
            OutlinedButton({ dialog = OpenDialog.NAME }, enabled = enabled) { Text(stringResource(R.string.auto_backup_file_name_edit)) }
        Column {
            Text(stringResource(R.string.auto_backup_previous), style = MaterialTheme.typography.bodyLarge)
            Text(stringResource(R.string.auto_backup_previous_help), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Choices(AutoBackupConfig.PREVIOUS_COPIES, config.previousCopies, enabled,
            label = { if (it == 0) stringResource(R.string.auto_backup_previous_none) else it.toString() }, description = { null },
            onSelect = { copies -> viewModel.configure { it.copy(previousCopies = copies) } })
    }

    Section(R.string.auto_backup_conditions) {
        // Gravar no próprio aparelho não usa a rede.
        if (destination?.remote != false) SwitchRow(stringResource(R.string.auto_backup_unmetered), stringResource(R.string.auto_backup_unmetered_help),
            config.unmeteredOnly, enabled, "auto-backup-unmetered") { on -> viewModel.configure { it.copy(unmeteredOnly = on) } }
        SwitchRow(stringResource(R.string.auto_backup_charging), stringResource(R.string.auto_backup_charging_help),
            config.chargingOnly, enabled, "auto-backup-charging") { on -> viewModel.configure { it.copy(chargingOnly = on) } }
    }

    val close = { dialog = OpenDialog.NONE }
    when (dialog) {
        OpenDialog.NONE -> Unit
        OpenDialog.DESTINATION -> DestinationDialog(close) { kind ->
            close()
            try {
                if (kind == DestinationKind.FOLDER) folder.launch(null) else file.launch(config.fileName + AutoBackupConfig.EXTENSION)
            } catch (_: ActivityNotFoundException) { pickerMissing = true }
        }
        OpenDialog.NAME -> NameDialog(config.fileName, close) { name -> close(); viewModel.configure { it.copy(fileName = name) } }
        OpenDialog.REPLACE -> AlertDialog(onDismissRequest = close,
            title = { Text(stringResource(R.string.auto_backup_replace_title)) },
            text = { Text(stringResource(if (config.previousCopies == 0) R.string.auto_backup_replace_text_delete else R.string.auto_backup_replace_text,
                config.fileName + AutoBackupConfig.EXTENSION), Modifier.verticalScroll(rememberScrollState())) },
            confirmButton = { TextButton({ close(); viewModel.replaceExisting() }) { Text(stringResource(R.string.auto_backup_replace)) } },
            dismissButton = { TextButton(close) { Text(stringResource(R.string.ui_cancelar)) } })
    }
}

@Composable
private fun Section(title: Int, content: @Composable ColumnScope.() -> Unit) {
    HorizontalDivider()
    Column(verticalArrangement = Arrangement.spacedBy(LogGymSpacing.small)) { SectionHeading(stringResource(title)); content() }
}

@Composable
private fun SwitchRow(title: String, help: String, checked: Boolean, enabled: Boolean, tag: String, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag(tag).toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically) {
        SwitchLabel(title, help, Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = null, enabled = enabled)
    }
}

@Composable
private fun RadioRow(title: String, help: String?, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).selectable(selected, enabled = enabled, role = Role.RadioButton, onClick = onClick).padding(8.dp),
        verticalAlignment = Alignment.CenterVertically) {
        RadioButton(selected = selected, onClick = null, enabled = enabled)
        Column(Modifier.padding(start = LogGymSpacing.medium)) {
            Text(title)
            help?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
}

@Composable
private fun <T> Choices(options: List<T>, selected: T, enabled: Boolean, label: @Composable (T) -> String, description: @Composable (T) -> String?,
    onSelect: (T) -> Unit) {
    FlowRow(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.small)) {
        options.forEach { option ->
            val spoken = description(option)
            FilterChip(selected = option == selected, onClick = { onSelect(option) }, enabled = enabled, label = { Text(label(option)) },
                modifier = if (spoken == null) Modifier else Modifier.semantics { contentDescription = spoken })
        }
    }
}

@Composable
private fun DestinationDialog(onDismiss: () -> Unit, onChoose: (DestinationKind) -> Unit) {
    AlertDialog(onDismissRequest = onDismiss, title = { Text(stringResource(R.string.auto_backup_choose_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(LogGymSpacing.small)) {
                DestinationOption(R.string.auto_backup_choose_folder, R.string.auto_backup_choose_folder_help) { onChoose(DestinationKind.FOLDER) }
                DestinationOption(R.string.auto_backup_choose_file, R.string.auto_backup_choose_file_help) { onChoose(DestinationKind.FILE) }
            }
        },
        confirmButton = { TextButton(onDismiss) { Text(stringResource(R.string.ui_cancelar)) } })
}

@Composable
private fun DestinationOption(title: Int, help: Int, onClick: () -> Unit) {
    OutlinedCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(LogGymSpacing.medium)) {
            Text(stringResource(title), style = MaterialTheme.typography.titleSmall)
            Text(stringResource(help), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun NameDialog(current: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var text by rememberSaveable { mutableStateOf(current) }
    val name = AutoBackupConfig.cleanName(text)
    val save = { if (name != null) onSave(name) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(stringResource(R.string.auto_backup_file_name)) },
        text = {
            OutlinedTextField(text, { text = it }, Modifier.fillMaxWidth().testTag("auto-backup-name"), singleLine = true, isError = name == null,
                suffix = { Text(AutoBackupConfig.EXTENSION) },
                supportingText = if (name == null) { { Text(stringResource(R.string.auto_backup_file_name_error)) } } else null,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { save() }))
        },
        confirmButton = { TextButton(save, enabled = name != null) { Text(stringResource(R.string.ui_salvar)) } },
        dismissButton = { TextButton(onDismiss) { Text(stringResource(R.string.ui_cancelar)) } })
}
