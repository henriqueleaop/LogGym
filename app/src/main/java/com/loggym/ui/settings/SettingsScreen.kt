package com.loggym.ui.settings

import com.loggym.ui.navigation.RootNavigationLock

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.loggym.ui.theme.LogGymSpacing
import com.loggym.ui.components.LoadingState
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.loggym.R
import com.loggym.domain.model.ThemeMode
import com.loggym.ui.components.LoadError
import com.loggym.ui.components.OperationError

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onConfigureAutoBackup: () -> Unit, viewModel: SettingsViewModel = hiltViewModel(),
    autoBackup: AutoBackupViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val failed by viewModel.operationFailed.collectAsStateWithLifecycle()
    val backup by viewModel.backupState.collectAsStateWithLifecycle()
    var backupLocked by remember { mutableStateOf(false) }
    val blocked = busy || backup.busy || backup.step in setOf(com.loggym.domain.backup.BackupStep.PREVIEW, com.loggym.domain.backup.BackupStep.DESTINATION)
    RootNavigationLock(blocked || backupLocked || failed)
    Scaffold(topBar = { TopAppBar(title = { Text(stringResource(R.string.settings_title)) }) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(LogGymSpacing.medium)) {
            if (failed) OperationError(viewModel::dismissError)
            if (state.failed) LoadError(viewModel::retry)
            else if (state.settings == null) LoadingState()
            state.settings?.let { settings ->
                com.loggym.ui.components.SectionHeading(stringResource(R.string.settings_appearance))
                Column(Modifier.selectableGroup()) {
                    ThemeMode.entries.forEach { mode ->
                        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            .selectable(settings.themeMode == mode, enabled = !blocked, role = Role.RadioButton,
                                onClick = { viewModel.setTheme(mode) }).padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = settings.themeMode == mode, onClick = null, enabled = !blocked)
                            Text(stringResource(when (mode) {
                                ThemeMode.SYSTEM -> R.string.theme_system
                                ThemeMode.LIGHT -> R.string.theme_light
                                ThemeMode.DARK -> R.string.theme_dark
                            }), Modifier.padding(start = 12.dp))
                        }
                    }
                }
                HorizontalDivider()
                com.loggym.ui.components.SectionHeading(stringResource(R.string.settings_training))
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(settings.prefillEnabled,
                    enabled = !blocked, role = Role.Switch, onValueChange = viewModel::setPrefill), verticalAlignment = Alignment.CenterVertically) {
                    SwitchLabel(stringResource(R.string.prefill_label), stringResource(R.string.prefill_help), Modifier.weight(1f))
                    Switch(checked = settings.prefillEnabled, onCheckedChange = null, enabled = !blocked)
                }
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(settings.autoCompleteEnabled,
                    enabled = !blocked, role = Role.Switch, onValueChange = viewModel::setAutoComplete), verticalAlignment = Alignment.CenterVertically) {
                    SwitchLabel(stringResource(R.string.auto_complete_label), stringResource(R.string.auto_complete_help), Modifier.weight(1f))
                    Switch(checked = settings.autoCompleteEnabled, onCheckedChange = null, enabled = !blocked)
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("settings-rest-sound")
                        .toggleable(
                            value = settings.restSoundEnabled,
                            enabled = !blocked,
                            role = Role.Switch,
                            onValueChange = viewModel::setRestSound,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SwitchLabel(
                        stringResource(R.string.rest_sound_label),
                        stringResource(R.string.rest_sound_help),
                        Modifier.weight(1f),
                    )
                    Switch(checked = settings.restSoundEnabled, onCheckedChange = null, enabled = !blocked)
                }
                BackupSection(backup, !busy, viewModel::export, viewModel::writeExport, viewModel::importBackup,
                    viewModel::confirmImport, viewModel::cancelBackup, onNavigationLock = { backupLocked = it })
                AutoBackupSummary(autoBackup, enabled = !blocked && !backupLocked, onConfigure = onConfigureAutoBackup)
            }
        }
    }
}

@Composable
internal fun SwitchLabel(title: String, help: String, modifier: Modifier = Modifier) {
    Column(modifier.padding(vertical = LogGymSpacing.small, horizontal = 0.dp).padding(end = LogGymSpacing.medium)) {
        Text(title, style = MaterialTheme.typography.bodyLarge)
        Text(help, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
