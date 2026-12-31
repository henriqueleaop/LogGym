package com.loggym.ui.settings

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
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
import com.loggym.ui.components.DialogAction
import com.loggym.ui.components.FormActionRow
import com.loggym.ui.components.FormGroup
import com.loggym.ui.components.InfoTip
import com.loggym.ui.components.LogGymDialog
import com.loggym.R
import com.loggym.domain.backup.*
import com.loggym.ui.theme.LogGymSpacing
import com.loggym.ui.util.formatSessionDate
import java.time.Instant
import androidx.compose.ui.platform.testTag
import com.loggym.ui.components.ProblemNotice

@Composable
fun BackupSection(state: BackupState, enabled: Boolean, export: (BackupMode, BackupFileFormat) -> Unit,
    write: (String, String?) -> Unit, import: (String) -> Unit, confirm: (String) -> Unit, cancel: () -> Unit, onNavigationLock: (Boolean) -> Unit = {},
    automatic: @Composable () -> Unit = {}) {
    var chooseMode by rememberSaveable { mutableStateOf(false) }
    var mode by rememberSaveable { mutableStateOf(BackupMode.FULL) }
    var format by rememberSaveable { mutableStateOf(BackupFileFormat.LOGGYM) }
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
    SideEffect { onNavigationLock(locked || chooseMode) }
    BackHandler(locked) { if (!state.busy && !importPicker && state.step != BackupStep.DESTINATION) cancel() }
    FormGroup(stringResource(R.string.settings_data), action = {
        InfoTip(stringResource(R.string.settings_data), stringResource(R.string.backup_help) + "\n\n" + stringResource(R.string.backup_plaintext),
            openLabel = stringResource(R.string.backup_info))
    }) {
        automatic()
        FormActionRow(stringResource(R.string.backup_export), enabled && !locked,
            { mode = BackupMode.FULL; format = BackupFileFormat.LOGGYM; chooseMode = true })
        FormActionRow(stringResource(R.string.backup_import), enabled && !locked, { importPicker = true; input.launch(arrayOf("*/*")) })
        BackupFeedback(state, onDismiss = cancel)
    }
    if (chooseMode) LogGymDialog(
        onDismissRequest = { chooseMode = false },
        title = stringResource(R.string.backup_export),
        confirmButton = { DialogAction(stringResource(R.string.backup_export_action), { chooseMode = false; export(mode, format) }) },
        dismissButton = { DialogAction(stringResource(R.string.ui_cancelar), { chooseMode = false }) },
    ) {
        Text(stringResource(R.string.auto_backup_content), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleSmall)
        BackupModeChoice(mode, enabled = true) { mode = it }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.extraSmall)) {
            Text(stringResource(R.string.backup_format), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleSmall)
            InfoTip(stringResource(R.string.backup_format), stringResource(R.string.backup_format_help))
        }
        BackupFormatChoice(format, enabled = true) { format = it }
        Text(stringResource(R.string.backup_plaintext), style = MaterialTheme.typography.bodySmall)
    }
    state.summary?.takeIf { state.step == BackupStep.PREVIEW }?.let { summary ->
        LogGymDialog(
            onDismissRequest = cancel,
            title = stringResource(R.string.backup_restore_confirm),
            confirmButton = { DialogAction(stringResource(R.string.backup_replace), { confirm(summary.token) }, destructive = true) },
            dismissButton = { DialogAction(stringResource(R.string.ui_cancelar), cancel) },
        ) {
            Text(stringResource(if (summary.mode == BackupMode.FULL) R.string.backup_full else R.string.backup_without_history))
            Text(Instant.ofEpochMilli(summary.createdAt).formatSessionDate())
            Text(stringResource(R.string.backup_summary, summary.customExercises, summary.plans, summary.workouts, summary.sessions, summary.sets))
            Text(stringResource(if (summary.hasDraft) R.string.backup_has_draft else R.string.backup_no_draft))
            Text(stringResource(R.string.backup_replace_warning))
            if (summary.mode == BackupMode.WITHOUT_HISTORY) Text(stringResource(R.string.backup_remove_sessions))
        }
    }
}

/** Andamento e resultado da última operação, no mesmo cartão das ações. */
@Composable
private fun BackupFeedback(state: BackupState, onDismiss: () -> Unit) {
    if (!state.busy && state.step != BackupStep.SUCCESS && state.step != BackupStep.ERROR) return
    Column(Modifier.fillMaxWidth().padding(horizontal = LogGymSpacing.screen, vertical = LogGymSpacing.small),
        verticalArrangement = Arrangement.spacedBy(LogGymSpacing.small)) {
        val feedback = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
        if (state.busy) { LinearProgressIndicator(Modifier.fillMaxWidth()); Text(stringResource(R.string.backup_working), feedback) }
        if (state.step == BackupStep.SUCCESS) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(stringResource(R.string.backup_success), feedback)
        }
        if (state.step == BackupStep.ERROR) {
            val (title, text) = when (state.error) {
                BackupFailure.ROLLED_BACK -> R.string.backup_rolled_back_title to R.string.backup_rolled_back
                BackupFailure.INCOMPATIBLE_VERSION -> R.string.backup_incompatible_version_title to R.string.backup_incompatible_version
                else -> R.string.backup_failed_title to R.string.backup_failed
            }
            ProblemNotice(stringResource(title), stringResource(text), Modifier.testTag("backup-error"), onDismiss)
        }
    }
}
