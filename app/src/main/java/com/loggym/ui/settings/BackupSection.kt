package com.loggym.ui.settings

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import com.loggym.R
import com.loggym.domain.backup.*
import com.loggym.ui.util.formatSessionDate
import java.time.Instant

@Composable
fun BackupSection(state: BackupState, enabled: Boolean, export: (BackupMode, BackupFileFormat) -> Unit,
    write: (String, String?) -> Unit, import: (String) -> Unit, confirm: (String) -> Unit, cancel: () -> Unit, onNavigationLock: (Boolean) -> Unit = {}) {
    var chooseMode by rememberSaveable { mutableStateOf(false) }
    var format by rememberSaveable { mutableStateOf(BackupFileFormat.LOGGYM) }
    var showInfo by rememberSaveable { mutableStateOf(false) }
    var destinationToken by rememberSaveable { mutableStateOf<String?>(null) }
    var importPicker by rememberSaveable { mutableStateOf(false) }
    val output = rememberLauncherForActivityResult(CreateBackupFile()) { uri ->
        destinationToken?.let { write(it, uri?.toString()) }; destinationToken = null
    }
    val input = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        importPicker = false; uri?.let { import(it.toString()) }
    }
    LaunchedEffect(state.step, state.token) {
        if (state.step == BackupStep.DESTINATION && state.token != null && destinationToken != state.token) {
            destinationToken = state.token
            output.launch(NewBackupFile(requireNotNull(state.filename), state.format))
        }
    }
    val locked = state.busy || state.step in setOf(BackupStep.DESTINATION, BackupStep.PREVIEW) || importPicker
    SideEffect { onNavigationLock(locked || chooseMode || showInfo) }
    BackHandler(locked) { if (!state.busy && !importPicker && state.step != BackupStep.DESTINATION) cancel() }
    HorizontalDivider()
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.backup_title), Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.titleMedium)
        IconButton(onClick = { showInfo = true }) {
            Icon(Icons.Filled.Info, contentDescription = stringResource(R.string.backup_info))
        }
    }
    Button(onClick = { format = BackupFileFormat.LOGGYM; chooseMode = true }, enabled = enabled && !locked) { Text(stringResource(R.string.backup_export)) }
    OutlinedButton(onClick = { importPicker = true; input.launch(arrayOf("*/*")) }, enabled = enabled && !locked) { Text(stringResource(R.string.backup_import)) }
    val feedback = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
    if (state.busy) { LinearProgressIndicator(Modifier.fillMaxWidth()); Text(stringResource(R.string.backup_working), feedback) }
    if (state.step == BackupStep.SUCCESS) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text(stringResource(R.string.backup_success), feedback)
    }
    if (state.step == BackupStep.ERROR) Text(stringResource(when (state.error) {
        BackupFailure.ROLLED_BACK -> R.string.backup_rolled_back
        BackupFailure.INCOMPATIBLE_VERSION -> R.string.backup_incompatible_version
        else -> R.string.backup_failed
    }), feedback, color = MaterialTheme.colorScheme.error)
    if (showInfo) AlertDialog(onDismissRequest = { showInfo = false },
        title = { Text(stringResource(R.string.backup_title)) },
        text = { BackupExplanation() },
        confirmButton = { TextButton(onClick = { showInfo = false }) { Text(stringResource(R.string.backup_understood)) } })
    if (chooseMode) AlertDialog(onDismissRequest = { chooseMode = false },
        title = { Text(stringResource(R.string.backup_export)) },
        text = { BackupExplanation {
            Text(stringResource(R.string.backup_format), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleSmall)
            BackupFormatChoice(format, enabled = true) { format = it }
        } },
        confirmButton = { TextButton(onClick = { chooseMode = false; export(BackupMode.FULL, format) }) { Text(stringResource(R.string.backup_full)) } },
        dismissButton = { TextButton(onClick = { chooseMode = false; export(BackupMode.WITHOUT_HISTORY, format) }) { Text(stringResource(R.string.backup_without_history)) } })
    state.summary?.takeIf { state.step == BackupStep.PREVIEW }?.let { summary ->
        AlertDialog(onDismissRequest = cancel,
            title = { Text(stringResource(R.string.backup_restore_confirm)) },
            text = { Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(stringResource(if (summary.mode == BackupMode.FULL) R.string.backup_full else R.string.backup_without_history))
                Text(Instant.ofEpochMilli(summary.createdAt).formatSessionDate())
                Text(stringResource(R.string.backup_summary, summary.customExercises, summary.plans, summary.workouts, summary.sessions, summary.sets))
                Text(stringResource(if (summary.hasDraft) R.string.backup_has_draft else R.string.backup_no_draft))
                Text(stringResource(R.string.backup_replace_warning))
                if (summary.mode == BackupMode.WITHOUT_HISTORY) Text(stringResource(R.string.backup_remove_sessions))
            } },
            confirmButton = { TextButton(onClick = { confirm(summary.token) }) { Text(stringResource(R.string.backup_replace)) } },
            dismissButton = { TextButton(onClick = cancel) { Text(stringResource(R.string.ui_cancelar)) } })
    }
}

@Composable
private fun BackupExplanation(extra: @Composable ColumnScope.() -> Unit = {}) {
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.backup_help))
        Text(stringResource(R.string.backup_plaintext))
        extra()
    }
}
