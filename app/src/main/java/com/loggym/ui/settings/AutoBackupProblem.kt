package com.loggym.ui.settings

import android.content.ClipData
import androidx.annotation.StringRes
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.loggym.R
import com.loggym.domain.backup.auto.AutoBackupFailure
import com.loggym.domain.backup.auto.AutoBackupProblem
import com.loggym.domain.backup.auto.AutoBackupStep
import com.loggym.ui.components.DialogAction
import com.loggym.ui.components.LogGymDialog
import com.loggym.ui.util.formatSessionDate
import kotlinx.coroutines.launch
import java.time.Instant
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import com.loggym.ui.components.Fact
import com.loggym.ui.theme.LogGymSpacing

/** UX-FB-44: a causa da última falha, para quem precisar relatar. Não traz endereço, conta nem nome de arquivo. */
@Composable
internal fun AutoBackupProblemButton(problem: AutoBackupProblem) {
    var open by rememberSaveable { mutableStateOf(false) }
    TextButton({ open = true }, Modifier.testTag("auto-backup-problem")) { Text(stringResource(R.string.auto_backup_problem)) }
    if (!open) return
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val title = stringResource(R.string.auto_backup_problem_title)
    // Do que a pessoa entende para o que só interessa a quem for investigar.
    val facts = listOf(
        R.string.auto_backup_problem_cause to stringResource(problem.failure.labelRes()),
        R.string.auto_backup_problem_when to Instant.ofEpochMilli(problem.at).formatSessionDate(),
        R.string.auto_backup_problem_step to stringResource(problem.step.labelRes()),
        R.string.auto_backup_problem_permission to stringResource(if (problem.hadPermission) R.string.auto_backup_problem_permission_yes else R.string.auto_backup_problem_permission_no),
        R.string.auto_backup_problem_error to problem.error.ifEmpty { stringResource(R.string.auto_backup_problem_no_error) },
        R.string.auto_backup_problem_version to stringResource(R.string.auto_backup_problem_version_value, problem.appVersion, android.os.Build.VERSION.RELEASE),
    ).map { (label, value) -> stringResource(label) to value }
    val text = facts.joinToString("\n") { (label, value) -> "$label: $value" }
    LogGymDialog(
        onDismissRequest = { open = false },
        title = title,
        confirmButton = { DialogAction(stringResource(R.string.auto_backup_problem_copy), { scope.launch { clipboard.setClipEntry(ClipEntry(ClipData.newPlainText(title, text))); open = false } },
            Modifier.testTag("auto-backup-problem-copy")) },
        dismissButton = { DialogAction(stringResource(R.string.ui_fechar), { open = false }) },
    ) {
        SelectionContainer(Modifier.testTag("auto-backup-problem-text")) {
            Column(verticalArrangement = Arrangement.spacedBy(LogGymSpacing.medium)) { facts.forEach { (label, value) -> Fact(label, value) } }
        }
    }
}

@StringRes
private fun AutoBackupStep.labelRes() = when (this) {
    AutoBackupStep.ACCESS -> R.string.auto_backup_step_access
    AutoBackupStep.REPAIR -> R.string.auto_backup_step_repair
    AutoBackupStep.PREPARE -> R.string.auto_backup_step_prepare
    AutoBackupStep.WRITE -> R.string.auto_backup_step_write
}

@StringRes
private fun AutoBackupFailure.labelRes() = when (this) {
    AutoBackupFailure.ACCESS_LOST -> R.string.auto_backup_cause_access
    AutoBackupFailure.DESTINATION_MISSING -> R.string.auto_backup_cause_missing
    AutoBackupFailure.UNAVAILABLE -> R.string.auto_backup_cause_unavailable
    AutoBackupFailure.NAME_TAKEN -> R.string.auto_backup_cause_name
    AutoBackupFailure.INVALID_INPUT, AutoBackupFailure.WRITE_FAILED -> R.string.auto_backup_cause_write
}
