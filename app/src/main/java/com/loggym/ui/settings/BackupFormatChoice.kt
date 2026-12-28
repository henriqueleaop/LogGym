package com.loggym.ui.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.loggym.R
import com.loggym.domain.backup.BackupFileFormat
import com.loggym.domain.backup.BackupMode
import com.loggym.ui.theme.LogGymSpacing

data class NewBackupFile(val name: String, val format: BackupFileFormat)

/** Seletor do sistema com o tipo decidido a cada pedido, e não ao montar a tela. */
class CreateBackupFile : ActivityResultContract<NewBackupFile, Uri?>() {
    override fun createIntent(context: Context, input: NewBackupFile): Intent =
        ActivityResultContracts.CreateDocument(input.format.mimeType).createIntent(context, input.name)
    override fun parseResult(resultCode: Int, intent: Intent?): Uri? = intent.takeIf { resultCode == android.app.Activity.RESULT_OK }?.data
}

/** Um arquivo que já existe, aberto perto de onde estava. Qualquer tipo: cada serviço declara o do `.loggym` de um jeito. */
class OpenBackupFile : ActivityResultContract<String, Uri?>() {
    override fun createIntent(context: Context, input: String): Intent = ActivityResultContracts.OpenDocument().createIntent(context, arrayOf("*/*"))
        .addCategory(Intent.CATEGORY_OPENABLE).putExtra(android.provider.DocumentsContract.EXTRA_INITIAL_URI, input.toUri())
    override fun parseResult(resultCode: Int, intent: Intent?): Uri? = intent.takeIf { resultCode == android.app.Activity.RESULT_OK }?.data
}

@Composable
internal fun BackupModeChoice(selected: BackupMode, enabled: Boolean, onSelect: (BackupMode) -> Unit) {
    Column(Modifier.selectableGroup()) {
        BackupMode.entries.forEach { mode ->
            val full = mode == BackupMode.FULL
            RadioRow(stringResource(if (full) R.string.backup_full else R.string.backup_without_history),
                stringResource(if (full) R.string.auto_backup_full_help else R.string.auto_backup_without_history_help),
                selected == mode, enabled) { onSelect(mode) }
        }
    }
}

@Composable
internal fun BackupFormatChoice(selected: BackupFileFormat, enabled: Boolean, onSelect: (BackupFileFormat) -> Unit) {
    Column(Modifier.selectableGroup()) {
        BackupFileFormat.entries.forEach { format ->
            RadioRow(format.extension, stringResource(when (format) {
                BackupFileFormat.LOGGYM -> R.string.backup_format_loggym_help
                BackupFileFormat.TXT -> R.string.backup_format_txt_help
            }), selected == format, enabled) { onSelect(format) }
        }
    }
}

@Composable
internal fun RadioRow(title: String, help: String?, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).selectable(selected, enabled = enabled, role = Role.RadioButton, onClick = onClick).padding(vertical = LogGymSpacing.small),
        verticalAlignment = Alignment.CenterVertically) {
        RadioButton(selected = selected, onClick = null, enabled = enabled)
        Column(Modifier.padding(start = LogGymSpacing.medium)) {
            Text(title)
            help?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
}
