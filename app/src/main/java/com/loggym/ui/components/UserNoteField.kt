package com.loggym.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.loggym.R
import com.loggym.domain.model.InputRules

/** RF-133: observação do usuário, a mesma no exercício pai, na variação e no cadastro. */
@Composable
internal fun UserNoteField(note: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) = OutlinedTextField(
    value = note,
    onValueChange = { onChange(it.take(InputRules.USER_NOTE_MAX_LENGTH)) },
    label = { Text(stringResource(R.string.ui_minha_observacao)) },
    placeholder = { Text(stringResource(R.string.user_note_example)) },
    supportingText = { Text("${note.length}/${InputRules.USER_NOTE_MAX_LENGTH}") },
    modifier = modifier.fillMaxWidth(),
)
