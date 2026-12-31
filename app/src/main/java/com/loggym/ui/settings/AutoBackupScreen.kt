package com.loggym.ui.settings

import com.loggym.ui.components.NameField
import com.loggym.ui.components.SupportedField
import android.content.ActivityNotFoundException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.loggym.ui.components.DialogAction
import com.loggym.ui.components.FormGroup
import com.loggym.ui.components.FormHelp
import com.loggym.ui.components.FormSwitchRow
import com.loggym.ui.components.LogGymDialog
import com.loggym.ui.components.TitleWithInfo
import com.loggym.R
import com.loggym.domain.backup.BackupFileFormat
import com.loggym.domain.backup.BackupMode
import com.loggym.domain.backup.auto.*
import com.loggym.ui.components.LoadError
import com.loggym.ui.components.LoadingState
import com.loggym.ui.theme.LogGymSpacing
import com.loggym.ui.components.ProblemNotice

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
            verticalArrangement = Arrangement.spacedBy(LogGymSpacing.screen)) {
            val overview = ui.overview
            when {
                ui.failed -> LoadError(viewModel::retry)
                overview == null -> LoadingState()
                else -> AutoBackupOptions(overview, task, message, viewModel)
            }
        }
    }
}

/** Falhas que escolher de novo o mesmo destino pode resolver. */
private val RECONNECTABLE = setOf(AutoBackupFailure.ACCESS_LOST, AutoBackupFailure.DESTINATION_MISSING, AutoBackupFailure.UNAVAILABLE)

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
    // O tipo pedido ao seletor: em arquivo único, só passa a valer junto com o novo arquivo.
    var requestedFormat by rememberSaveable { mutableStateOf(config.format) }
    val folder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) {
        viewModel.chooseDestination(DestinationKind.FOLDER, it?.toString(), enableAfterChoice, config.format)
    }
    val file = rememberLauncherForActivityResult(CreateBackupFile()) {
        viewModel.chooseDestination(DestinationKind.FILE, it?.toString(), enableAfterChoice, requestedFormat)
    }
    val sameFile = rememberLauncherForActivityResult(OpenBackupFile()) { viewModel.reconnect(it?.toString()) }
    val openFile = { name: String, format: BackupFileFormat ->
        requestedFormat = format
        try { file.launch(NewBackupFile(name + format.extension, format)) } catch (_: ActivityNotFoundException) { pickerMissing = true }
    }
    val choose = { enable: Boolean -> enableAfterChoice = enable; pickerMissing = false; dialog = OpenDialog.DESTINATION }

    FormGroup(stringResource(R.string.auto_backup_status)) {
        FormSwitchRow(stringResource(R.string.auto_backup_switch), null, config.enabled, enabled, "auto-backup-enabled", stringResource(R.string.auto_backup_help)) { on ->
            if (on && destination == null) choose(true) else viewModel.configure { it.copy(enabled = on) }
        }
        Column(Modifier.padding(horizontal = LogGymSpacing.screen, vertical = LogGymSpacing.small), verticalArrangement = Arrangement.spacedBy(LogGymSpacing.small)) {
            AutoBackupStatusPanel(overview, message) {
                when (overview.status) {
                    AutoBackupStatus.RESTORE_CONFIRMATION -> Button(viewModel::confirmRestored, enabled = enabled) { Text(stringResource(R.string.auto_backup_confirm_restored)) }
                    AutoBackupStatus.NAME_TAKEN -> FlowRow(horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.small), verticalArrangement = Arrangement.spacedBy(LogGymSpacing.small)) {
                        Button({ dialog = OpenDialog.NAME }, enabled = enabled) { Text(stringResource(R.string.auto_backup_file_name_edit)) }
                        OutlinedButton({ dialog = OpenDialog.REPLACE }, enabled = enabled) { Text(stringResource(R.string.auto_backup_replace)) }
                    }
                    else -> if (destination != null) {
                        val broken = overview.state.failure in RECONNECTABLE
                        if (broken && destination.kind == DestinationKind.FILE) FormHelp(stringResource(R.string.auto_backup_reconnect_help, destination.name))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.small), verticalArrangement = Arrangement.spacedBy(LogGymSpacing.small)) {
                            // Sem acesso ao destino, reconectar é o que resolve; o resto fica em segundo plano.
                            if (broken) {
                                Button({
                                    enableAfterChoice = false; pickerMissing = false
                                    try { if (destination.kind == DestinationKind.FILE) sameFile.launch(destination.uri) else folder.launch(destination.uri.toUri()) }
                                    catch (_: ActivityNotFoundException) { pickerMissing = true }
                                }, Modifier.testTag("auto-backup-reconnect"), enabled = enabled) { Text(stringResource(R.string.auto_backup_reconnect)) }
                                OutlinedButton(viewModel::backupNow, enabled = enabled && overview.canWriteNow) { Text(stringResource(R.string.auto_backup_now)) }
                            } else Button(viewModel::backupNow, enabled = enabled && overview.canWriteNow) { Text(stringResource(R.string.auto_backup_now)) }
                        }
                    }
                }
                overview.state.problem?.let { AutoBackupProblemButton(it) }
            }
        }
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
        if (pickerMissing) ProblemNotice(stringResource(R.string.auto_backup_not_changed), stringResource(R.string.auto_backup_picker_missing))
        OutlinedButton({ choose(false) }, enabled = enabled) {
            Text(stringResource(if (destination == null) R.string.auto_backup_destination_choose else R.string.auto_backup_destination_change))
        }
        // Segurança: fica sempre à vista, ao contrário das explicações.
        FormHelp(stringResource(R.string.auto_backup_privacy))
    }

    Section(R.string.auto_backup_when) {
        Column(Modifier.selectableGroup()) {
            AutoBackupFrequency.entries.forEach { option ->
                val (title, info) = when (option) {
                    AutoBackupFrequency.AFTER_WORKOUT -> R.string.auto_backup_after_workout to null
                    AutoBackupFrequency.EVERY_CHANGE -> R.string.auto_backup_every_change to R.string.auto_backup_every_change_help
                    AutoBackupFrequency.PERIODIC -> R.string.auto_backup_periodic to R.string.auto_backup_periodic_help
                }
                RadioRow(stringResource(title), info?.let { stringResource(it) }, config.frequency == option, enabled) {
                    viewModel.configure { it.copy(frequency = option) }
                }
            }
        }
        if (config.frequency == AutoBackupFrequency.PERIODIC) Choices(AutoBackupConfig.INTERVALS, config.intervalHours, enabled,
            label = { stringResource(R.string.auto_backup_hours, it) },
            description = { pluralStringResource(R.plurals.auto_backup_hours_description, it, it) },
            onSelect = { hours -> viewModel.configure { it.copy(intervalHours = hours) } })
    }

    Section(R.string.auto_backup_content) {
        BackupModeChoice(config.mode, enabled) { mode -> viewModel.configure { it.copy(mode = mode) } }
    }

    val single = destination?.kind == DestinationKind.FILE
    Section(R.string.auto_backup_file) {
        Column(Modifier.semantics(mergeDescendants = true) {}) {
            Text(stringResource(R.string.auto_backup_file_name), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(if (single) destination.name else config.fullName, Modifier.testTag("auto-backup-full-name"), style = MaterialTheme.typography.bodyLarge)
        }
        // No arquivo único, o nome é dado no seletor e não há onde guardar cópias anteriores.
        if (!single && overview.status != AutoBackupStatus.NAME_TAKEN)
            OutlinedButton({ dialog = OpenDialog.NAME }, enabled = enabled) { Text(stringResource(R.string.auto_backup_file_name_edit)) }
        val changing = if (destination == null) null else if (single) R.string.auto_backup_format_file_help else R.string.auto_backup_format_folder_help
        TitleWithInfo(stringResource(R.string.backup_format), listOfNotNull(R.string.backup_format_help, changing).map { stringResource(it) }.joinToString("\n\n"))
        BackupFormatChoice(config.format, enabled) { format ->
            if (format != config.format) {
                if (single) {
                    enableAfterChoice = false; pickerMissing = false
                    openFile(AutoBackupConfig.cleanName(destination.name) ?: config.fileName, format)
                } else viewModel.configure { it.copy(format = format) }
            }
        }
        if (!single) Column {
            Text(stringResource(R.string.auto_backup_previous), style = MaterialTheme.typography.bodyLarge)
            // Apaga arquivos: não pode depender de um toque no "i".
            FormHelp(stringResource(R.string.auto_backup_previous_help))
        }
        if (!single) Choices(AutoBackupConfig.PREVIOUS_COPIES, config.previousCopies, enabled,
            label = { if (it == 0) stringResource(R.string.auto_backup_previous_none) else it.toString() }, description = { null },
            onSelect = { copies -> viewModel.configure { it.copy(previousCopies = copies) } })
    }

    FormGroup(stringResource(R.string.auto_backup_conditions)) {
        // Gravar no próprio aparelho não usa a rede.
        if (destination?.remote != false) FormSwitchRow(stringResource(R.string.auto_backup_unmetered), null,
            config.unmeteredOnly, enabled, "auto-backup-unmetered", stringResource(R.string.auto_backup_unmetered_help)) { on -> viewModel.configure { it.copy(unmeteredOnly = on) } }
        FormSwitchRow(stringResource(R.string.auto_backup_charging), null,
            config.chargingOnly, enabled, "auto-backup-charging", stringResource(R.string.auto_backup_charging_help)) { on -> viewModel.configure { it.copy(chargingOnly = on) } }
    }

    val close = { dialog = OpenDialog.NONE }
    when (dialog) {
        OpenDialog.NONE -> Unit
        OpenDialog.DESTINATION -> DestinationDialog(close) { kind ->
            close()
            if (kind == DestinationKind.FILE) openFile(config.fileName, config.format)
            else try { folder.launch(null) } catch (_: ActivityNotFoundException) { pickerMissing = true }
        }
        OpenDialog.NAME -> NameDialog(config.fileName, config.format, close) { name -> close(); viewModel.configure { it.copy(fileName = name) } }
        OpenDialog.REPLACE -> LogGymDialog(
            onDismissRequest = close,
            title = stringResource(R.string.auto_backup_replace_title),
            confirmButton = { DialogAction(stringResource(R.string.auto_backup_replace), { close(); viewModel.replaceExisting() }, destructive = true) },
            dismissButton = { DialogAction(stringResource(R.string.ui_cancelar), close) },
        ) {
            Text(stringResource(if (config.previousCopies == 0) R.string.auto_backup_replace_text_delete else R.string.auto_backup_replace_text,
                config.fullName))
        }
    }
}

@Composable
private fun Section(title: Int, content: @Composable ColumnScope.() -> Unit) = FormGroup(stringResource(title)) {
    Column(Modifier.fillMaxWidth().padding(horizontal = LogGymSpacing.screen, vertical = LogGymSpacing.small),
        verticalArrangement = Arrangement.spacedBy(LogGymSpacing.small), content = content)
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
    LogGymDialog(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.auto_backup_choose_title),
        confirmButton = {},
        dismissButton = { DialogAction(stringResource(R.string.ui_cancelar), onDismiss) },
    ) {
        DestinationOption(R.string.auto_backup_choose_folder, R.string.auto_backup_choose_folder_help) { onChoose(DestinationKind.FOLDER) }
        DestinationOption(R.string.auto_backup_choose_file, R.string.auto_backup_choose_file_help) { onChoose(DestinationKind.FILE) }
    }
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
private fun NameDialog(current: String, format: BackupFileFormat, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var text by rememberSaveable { mutableStateOf(current) }
    val name = AutoBackupConfig.cleanName(text)
    val save = { if (name != null) onSave(name) }
    LogGymDialog(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.auto_backup_file_name),
        confirmButton = { DialogAction(stringResource(R.string.ui_salvar), save, enabled = name != null) },
        dismissButton = { DialogAction(stringResource(R.string.ui_cancelar), onDismiss) },
        withKeyboard = true,
    ) {
        SupportedField(if (name == null) stringResource(R.string.auto_backup_file_name_error) else null, isError = true) {
            NameField(text, { text = it }, Modifier.testTag("auto-backup-name"), suffix = format.extension, isError = name == null, capitalize = false, onDone = save)
        }
    }
}
