package com.loggym.ui.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.loggym.R
import com.loggym.ui.components.FormActionRow
import com.loggym.ui.components.FormHelp
import com.loggym.domain.backup.auto.*
import com.loggym.ui.components.LoadError
import com.loggym.ui.components.ProblemNotice
import com.loggym.ui.theme.LogGymSpacing
import com.loggym.ui.util.formatSessionDate
import java.time.Instant

/** Situação em Configurações; as opções e "Fazer backup agora" ficam na tela própria. */
@Composable
internal fun AutoBackupRow(viewModel: AutoBackupViewModel, enabled: Boolean, onConfigure: () -> Unit) {
    val ui by viewModel.uiState.collectAsStateWithLifecycle()
    val overview = ui.overview
    if (ui.failed) { LoadError(viewModel::retry); return }
    FormActionRow(stringResource(R.string.auto_backup_title), enabled && overview != null, onConfigure, Modifier.testTag("auto-backup-configure")) {
        if (overview == null) return@FormActionRow
        val attention = overview.needsAttention
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.extraSmall)) {
            if (attention) Icon(Icons.Filled.Warning, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
            Text(overview.statusLabel(), style = MaterialTheme.typography.bodySmall,
                color = if (attention) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
        }
        overview.state.lastSuccessAt?.let {
            FormHelp(stringResource(R.string.auto_backup_last_success, Instant.ofEpochMilli(it).formatSessionDate()))
        }
    }
}

/** Situações em que gravar agora exige antes uma decisão não têm como dar certo pelo botão comum. */
internal val AutoBackupOverview.canWriteNow get() =
    state.config.destination != null && !state.onHold && status != AutoBackupStatus.RUNNING && status != AutoBackupStatus.NAME_TAKEN

/** A situação e, em [actions], o que a pessoa pode fazer com ela. Um problema reúne tudo no mesmo bloco (UX-FB-77). */
@Composable
internal fun AutoBackupStatusPanel(overview: AutoBackupOverview, message: AutoBackupMessage?, actions: @Composable ColumnScope.() -> Unit) {
    val status = overview.status
    val attention = overview.needsAttention
    val spoken = message?.labelRes(status, attention)?.let { stringResource(it) }
    val last = overview.state.lastSuccessAt?.let { stringResource(R.string.auto_backup_last_success, Instant.ofEpochMilli(it).formatSessionDate()) }
    if (attention) return ProblemNotice(overview.statusLabel(), listOfNotNull(overview.statusHelp(), last, spoken).joinToString("\n").ifEmpty { null },
        Modifier.testTag("auto-backup-status"), actions = actions)
    Column(verticalArrangement = Arrangement.spacedBy(LogGymSpacing.small)) {
        Row(Modifier.fillMaxWidth().testTag("auto-backup-status").semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.medium)) {
            when (status) {
                AutoBackupStatus.RUNNING -> CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                AutoBackupStatus.UP_TO_DATE -> Icon(Icons.Filled.CheckCircle, null, tint = MaterialTheme.colorScheme.primary)
                else -> Icon(Icons.Filled.Info, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Column(Modifier.weight(1f)) {
                Text(overview.statusLabel(), style = MaterialTheme.typography.bodyLarge)
                listOfNotNull(overview.statusHelp(), last).forEach { FormHelp(it) }
            }
        }
        // A situação acima já explica sucesso e falhas do destino; aqui entra só o que ela não diz.
        if (spoken != null) {
            if (message == AutoBackupMessage.WRITTEN) Text(spoken, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.bodyMedium)
            else ProblemNotice(stringResource(if (message in NOTHING_CHANGED) R.string.auto_backup_not_changed else R.string.auto_backup_status_failed), spoken, Modifier.testTag("auto-backup-message"))
        }
        actions()
    }
}

/** Falhas ao escolher o destino ou mudar uma opção: o que valia continua valendo. As outras são de gravação. */
private val NOTHING_CHANGED = setOf(AutoBackupMessage.DESTINATION_REFUSED, AutoBackupMessage.WRONG_EXTENSION, AutoBackupMessage.DIFFERENT_FILE, AutoBackupMessage.SAVE_FAILED)

private val ATTENTION = setOf(AutoBackupStatus.NO_DESTINATION, AutoBackupStatus.RESTORE_CONFIRMATION, AutoBackupStatus.ACCESS_LOST,
    AutoBackupStatus.DESTINATION_MISSING, AutoBackupStatus.NAME_TAKEN, AutoBackupStatus.FAILED)

/** Um destino que não respondeu agora é tentado de novo sozinho; só chama a atenção quando isso dura. */
private val AutoBackupOverview.needsAttention get() = status in ATTENTION || status == AutoBackupStatus.UNAVAILABLE && AutoBackupRules.isUnavailableForLong(state)

@Composable
private fun AutoBackupOverview.statusLabel(): String =
    if (status == AutoBackupStatus.UNAVAILABLE) stringResource(R.string.auto_backup_status_unavailable,
        state.config.destination?.provider?.ifBlank { null } ?: stringResource(R.string.auto_backup_destination_generic))
    else stringResource(status.labelRes())

/** O que fazer ou o que esperar; nulo quando o nome da situação já basta. */
@Composable
private fun AutoBackupOverview.statusHelp(): String? = when (status) {
    AutoBackupStatus.RESTORE_CONFIRMATION -> R.string.auto_backup_status_restore_help
    AutoBackupStatus.ACCESS_LOST -> R.string.auto_backup_status_access_lost_help
    AutoBackupStatus.DESTINATION_MISSING -> R.string.auto_backup_status_missing_help
    AutoBackupStatus.NAME_TAKEN -> R.string.auto_backup_status_name_taken_help
    AutoBackupStatus.FAILED -> if (state.config.enabled) R.string.auto_backup_retry_auto else R.string.auto_backup_retry_manual
    AutoBackupStatus.UNAVAILABLE -> if (state.config.enabled) R.string.auto_backup_status_unavailable_help else R.string.auto_backup_status_unavailable_manual_help
    else -> null
}?.let { stringResource(it) }

@StringRes
private fun AutoBackupStatus.labelRes(): Int = when (this) {
    AutoBackupStatus.DISABLED -> R.string.auto_backup_status_disabled
    AutoBackupStatus.NO_DESTINATION -> R.string.auto_backup_status_no_destination
    AutoBackupStatus.RUNNING -> R.string.auto_backup_status_running
    AutoBackupStatus.RESTORE_CONFIRMATION -> R.string.auto_backup_status_restore
    AutoBackupStatus.ACCESS_LOST -> R.string.auto_backup_status_access_lost
    AutoBackupStatus.DESTINATION_MISSING -> R.string.auto_backup_status_missing
    AutoBackupStatus.NAME_TAKEN -> R.string.auto_backup_status_name_taken
    AutoBackupStatus.FAILED -> R.string.auto_backup_status_failed
    AutoBackupStatus.UNAVAILABLE -> R.string.auto_backup_status_failed
    AutoBackupStatus.WAITING_CONNECTION -> R.string.auto_backup_status_connection
    AutoBackupStatus.WAITING_UNMETERED -> R.string.auto_backup_status_unmetered
    AutoBackupStatus.WAITING_CHARGER -> R.string.auto_backup_status_charger
    AutoBackupStatus.PENDING -> R.string.auto_backup_status_pending
    AutoBackupStatus.UP_TO_DATE -> R.string.auto_backup_status_up_to_date
    AutoBackupStatus.NOT_YET -> R.string.auto_backup_status_not_yet
}

@StringRes
private fun AutoBackupMessage.labelRes(status: AutoBackupStatus, attention: Boolean): Int? = when (this) {
    AutoBackupMessage.WRITTEN -> R.string.auto_backup_written.takeUnless { status == AutoBackupStatus.UP_TO_DATE || attention }
    AutoBackupMessage.INVALID_INPUT -> R.string.auto_backup_invalid_input
    AutoBackupMessage.BUSY -> R.string.auto_backup_busy
    AutoBackupMessage.NOT_WRITTEN -> R.string.auto_backup_retry_manual.takeUnless { attention }
    // A situação já diz que o destino não respondeu.
    AutoBackupMessage.UNAVAILABLE -> null
    AutoBackupMessage.NOT_FOUND -> R.string.auto_backup_not_found.takeUnless { status == AutoBackupStatus.DESTINATION_MISSING }
    AutoBackupMessage.DESTINATION_REFUSED -> R.string.auto_backup_destination_refused
    AutoBackupMessage.WRONG_EXTENSION -> R.string.auto_backup_wrong_extension
    AutoBackupMessage.DIFFERENT_FILE -> R.string.auto_backup_different_file
    AutoBackupMessage.SAVE_FAILED -> R.string.operation_failed
}
