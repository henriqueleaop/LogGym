package com.loggym.ui.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import com.loggym.R
import com.loggym.ui.components.*
import com.loggym.ui.util.formatDay
import kotlinx.coroutines.delay

private const val KEYBOARD_CLOSING_MILLIS = 350L

/**
 * Última seção das Configurações, longe das opções do dia a dia. Tocar não apaga nada: a janela diz o que sai e o que fica,
 * oferece um backup e só libera a ação depois que a palavra é digitada.
 */
@Composable
internal fun ClearHistorySection(history: HistoryTotals?, cleared: Int?, enabled: Boolean, pausesAutoBackup: Boolean, onExport: () -> Unit,
    onClear: () -> Unit, onNavigationLock: (Boolean) -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    val workouts = history?.workouts ?: 0
    val showing = open && workouts > 0
    SideEffect { onNavigationLock(showing) }
    // O teclado da janela pode ter rolado a tela: o resultado precisa estar à vista.
    val row = remember { BringIntoViewRequester() }
    LaunchedEffect(cleared) { if (cleared != null) { delay(KEYBOARD_CLOSING_MILLIS); row.bringIntoView() } }
    FormGroup(stringResource(R.string.settings_erase)) {
        FormActionRow(stringResource(R.string.clear_history), enabled && workouts > 0, { open = true }, Modifier.bringIntoViewRequester(row).testTag("settings-clear-history"),
            icon = Icons.Filled.Delete, destructive = true) {
            FormHelp(when {
                history == null -> ""
                workouts > 0 -> pluralStringResource(R.plurals.clear_history_count, workouts, workouts)
                cleared != null && cleared > 0 -> pluralStringResource(R.plurals.clear_history_done, cleared, cleared)
                else -> stringResource(R.string.clear_history_empty)
            }, Modifier.testTag("settings-clear-history-status").semantics { liveRegion = LiveRegionMode.Polite })
        }
    }
    if (showing) ClearHistoryDialog(history!!, pausesAutoBackup, onDismiss = { open = false },
        onExport = { open = false; onExport() }, onConfirm = { open = false; onClear() })
}

@Composable
private fun ClearHistoryDialog(history: HistoryTotals, pausesAutoBackup: Boolean, onDismiss: () -> Unit, onExport: () -> Unit, onConfirm: () -> Unit) {
    val word = stringResource(R.string.clear_history_word)
    var typed by rememberSaveable { mutableStateOf("") }
    LogGymDialog(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.clear_history_title),
        confirmButton = { DialogAction(stringResource(R.string.clear_history_confirm), onConfirm, Modifier.testTag("clear-history-confirm"),
            enabled = typed.trim().equals(word, ignoreCase = true), destructive = true) },
        dismissButton = { DialogAction(stringResource(R.string.ui_cancelar), onDismiss) },
        withKeyboard = true,
    ) {
        val first = history.first?.formatDay().orEmpty()
        val last = history.last?.formatDay().orEmpty()
        Text(pluralStringResource(R.plurals.clear_history_text, history.workouts, history.workouts, first, last))
        Text(stringResource(R.string.clear_history_keeps))
        if (pausesAutoBackup) Text(stringResource(R.string.clear_history_auto_backup))
        OutlinedButton(onExport, Modifier.fillMaxWidth().testTag("clear-history-export")) { Text(stringResource(R.string.clear_history_export)) }
        OutlinedTextField(typed, { typed = it.take(word.length + 4) }, Modifier.fillMaxWidth().testTag("clear-history-word"),
            label = { Text(stringResource(R.string.clear_history_type, word)) }, singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, autoCorrectEnabled = false))
    }
}
