package com.loggym.ui.settings

import com.loggym.ui.navigation.RootNavigationLock
import com.loggym.ui.components.FormDropdownRow
import com.loggym.ui.components.FormGroup
import com.loggym.ui.components.FormSwitchRow

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.loggym.ui.theme.LogGymSpacing
import com.loggym.ui.components.LoadingState
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.loggym.R
import com.loggym.domain.backup.BackupFileFormat
import com.loggym.domain.backup.BackupMode
import com.loggym.domain.model.ThemeMode
import com.loggym.domain.model.WeekStart
import com.loggym.domain.model.WorkoutOrder
import com.loggym.ui.home.label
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
    val history by viewModel.history.collectAsStateWithLifecycle()
    val cleared by viewModel.clearedWorkouts.collectAsStateWithLifecycle()
    val automatic by autoBackup.uiState.collectAsStateWithLifecycle()
    var backupLocked by remember { mutableStateOf(false) }
    var clearing by remember { mutableStateOf(false) }
    val blocked = busy || backup.busy || backup.step in setOf(com.loggym.domain.backup.BackupStep.PREVIEW, com.loggym.domain.backup.BackupStep.DESTINATION)
    RootNavigationLock(blocked || backupLocked || clearing || failed)
    Scaffold(topBar = { TopAppBar(title = { Text(stringResource(R.string.settings_title)) }) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(LogGymSpacing.screen)) {
            if (failed) OperationError(viewModel::dismissError)
            if (state.failed) LoadError(viewModel::retry)
            else if (state.settings == null) LoadingState()
            state.settings?.let { settings ->
                // Do que mais se ajusta ao que quase nunca se usa; o que apaga dados fica por último e isolado.
                FormGroup(stringResource(R.string.settings_training)) {
                    FormDropdownRow(stringResource(R.string.settings_workout_order), WorkoutOrder.entries.map { it to stringResource(it.label()) },
                        settings.workoutOrder, !blocked, "settings-order", { "settings-order-${it.name}" }, stringResource(R.string.settings_workout_order_help),
                        onSelect = viewModel::setWorkoutOrder)
                    FormSwitchRow(stringResource(R.string.prefill_label), stringResource(R.string.prefill_help), settings.prefillEnabled,
                        !blocked, "settings-prefill", viewModel::setPrefill)
                    FormSwitchRow(stringResource(R.string.rest_sound_label), stringResource(R.string.rest_sound_help), settings.restSoundEnabled,
                        !blocked, "settings-rest-sound", viewModel::setRestSound)
                }
                FormGroup(stringResource(R.string.settings_general)) {
                    FormDropdownRow(stringResource(R.string.settings_theme), ThemeMode.entries.map { it to stringResource(it.label()) },
                        settings.themeMode, !blocked, "settings-theme", { "settings-theme-${it.name}" }, onSelect = viewModel::setTheme)
                    FormDropdownRow(stringResource(R.string.settings_week_start), WeekStart.entries.map { it to stringResource(it.label()) },
                        settings.weekStart, !blocked, "settings-week", { "settings-week-${it.key}" }, stringResource(R.string.settings_week_start_help),
                        onSelect = viewModel::setWeekStart)
                }
                BackupSection(backup, !busy, viewModel::export, viewModel::writeExport, viewModel::importBackup,
                    viewModel::confirmImport, viewModel::cancelBackup, onNavigationLock = { backupLocked = it }) {
                    AutoBackupRow(autoBackup, enabled = !blocked && !backupLocked, onConfigure = onConfigureAutoBackup)
                }
                ClearHistorySection(history, cleared, enabled = !blocked && !backupLocked,
                    pausesAutoBackup = automatic.overview?.state?.config?.let { it.destination != null && it.mode == BackupMode.FULL } == true,
                    onExport = { viewModel.export(BackupMode.FULL, BackupFileFormat.LOGGYM) }, onClear = { viewModel.clearHistory() },
                    onNavigationLock = { clearing = it })
            }
        }
    }
}

@StringRes
private fun ThemeMode.label(): Int = when (this) {
    ThemeMode.SYSTEM -> R.string.theme_system
    ThemeMode.LIGHT -> R.string.theme_light
    ThemeMode.DARK -> R.string.theme_dark
}

@StringRes
private fun WeekStart.label(): Int = when (this) {
    WeekStart.SUNDAY -> R.string.week_start_sunday
    WeekStart.MONDAY -> R.string.week_start_monday
    WeekStart.TUESDAY -> R.string.week_start_tuesday
    WeekStart.WEDNESDAY -> R.string.week_start_wednesday
    WeekStart.THURSDAY -> R.string.week_start_thursday
    WeekStart.FRIDAY -> R.string.week_start_friday
    WeekStart.SATURDAY -> R.string.week_start_saturday
}
