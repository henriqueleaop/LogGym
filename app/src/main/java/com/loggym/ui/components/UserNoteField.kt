package com.loggym.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.loggym.R
import com.loggym.domain.model.InputRules

/**
 * RF-133: observação do usuário, a mesma no exercício pai, na variação e no cadastro. O cursor começa no fim do texto. Sem
 * [labelled], o título de quem o abre já diz o que é.
 */
@Composable
internal fun UserNoteField(note: String, onChange: (String) -> Unit, tag: String, modifier: Modifier = Modifier, labelled: Boolean = true,
    fieldModifier: Modifier = Modifier) {
    val label = stringResource(R.string.ui_minha_observacao)
    var edited by remember { mutableStateOf(TextFieldValue(note, TextRange(note.length))) }
    SupportedField("${note.length}/${InputRules.USER_NOTE_MAX_LENGTH}", modifier, supportModifier = Modifier.testTag("$tag-counter")) {
        OutlinedTextField(
            value = if (edited.text == note) edited else TextFieldValue(note, TextRange(note.length)),
            onValueChange = { edited = it.copy(text = it.text.take(InputRules.USER_NOTE_MAX_LENGTH)); onChange(edited.text) },
            label = if (labelled) ({ Text(label) }) else null,
            placeholder = { Text(stringResource(R.string.user_note_example)) },
            modifier = fieldModifier.fillMaxWidth().testTag(tag).then(if (labelled) Modifier else Modifier.semantics { contentDescription = label }),
        )
    }
}

/** Janela da observação, do exercício pai ou de uma variação: abre pronta para digitar, e uma já gravada pode ser apagada em um toque. */
@Composable
internal fun UserNoteDialog(hint: String, note: String, original: String, busy: Boolean, onChange: (String) -> Unit, onSave: () -> Unit, onDelete: () -> Unit, onDismiss: () -> Unit) {
    val focus = remember { FocusRequester() }
    val editing = original.isNotEmpty()
    LogGymDialog(onDismissRequest = onDismiss, title = stringResource(if (editing) R.string.base_note_edit else R.string.user_note_add),
        confirmButton = { DialogAction(stringResource(R.string.ui_salvar), onSave, Modifier.testTag("user-note-save"), enabled = !busy && note.trim() != original) },
        dismissButton = {
            Row {
                if (editing) DialogAction(stringResource(R.string.user_note_delete), onDelete, Modifier.testTag("user-note-delete"), enabled = !busy, destructive = true)
                DialogAction(stringResource(R.string.ui_cancelar), onDismiss)
            }
        }, withKeyboard = true) {
        Text(hint, style = MaterialTheme.typography.bodyMedium)
        UserNoteField(note, onChange, "user-note-field", labelled = false, fieldModifier = Modifier.focusRequester(focus))
        LaunchedEffect(Unit) { focus.requestFocus() }
    }
}
