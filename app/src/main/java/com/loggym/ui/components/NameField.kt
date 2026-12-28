package com.loggym.ui.components

import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue

/**
 * UX-FB-45: campo de um nome. Um nome longo quebra em até [MAX_LINES] linhas e, depois disso, rola: numa linha só, arrastar o
 * cursor para na borda e o fim do texto fica fora de alcance. Continua sendo um nome: Enter conclui, e uma quebra de linha
 * colada vira espaço. O cursor começa no fim.
 */
@Composable
internal fun NameField(name: String, onChange: (String) -> Unit, modifier: Modifier = Modifier, label: String? = null, placeholder: String? = null,
    suffix: String? = null, isError: Boolean = false, capitalize: Boolean = true, onDone: (() -> Unit)? = null) {
    var edited by remember { mutableStateOf(TextFieldValue(name, TextRange(name.length))) }
    OutlinedTextField(
        // Quem guarda o nome é a tela, que pode recusar ou cortar o que foi digitado; a posição do cursor é daqui.
        value = if (edited.text == name) edited else edited.copy(text = name),
        onValueChange = { next ->
            val previous = edited.text
            edited = next.copy(text = next.text.replace(LINE_BREAK, " "))
            if (edited.text != previous || edited.text != name) onChange(edited.text)
        },
        // O Enter de um teclado físico não passa pela ação do teclado da tela.
        modifier = modifier.fillMaxWidth().onPreviewKeyEvent { event ->
            (event.key == Key.Enter || event.key == Key.NumPadEnter).also { if (it && event.type == KeyEventType.KeyDown) onDone?.invoke() }
        },
        label = label?.let { { Text(it) } },
        placeholder = placeholder?.let { { Text(it) } },
        suffix = suffix?.let { { Text(it) } },
        isError = isError,
        maxLines = MAX_LINES,
        keyboardOptions = KeyboardOptions(capitalization = if (capitalize) KeyboardCapitalization.Sentences else KeyboardCapitalization.Unspecified, imeAction = ImeAction.Done),
        keyboardActions = if (onDone == null) KeyboardActions.Default else KeyboardActions(onDone = { onDone() }),
    )
}

private const val MAX_LINES = 3
/** Cada quebra vira um espaço, do mesmo tamanho, para o cursor não sair do lugar. */
private val LINE_BREAK = Regex("[\\r\\n]")
