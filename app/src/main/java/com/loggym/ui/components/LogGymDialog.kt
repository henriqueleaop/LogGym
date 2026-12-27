package com.loggym.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.window.DialogProperties
import com.loggym.R
import com.loggym.ui.theme.LogGymSpacing

/**
 * Janela padrão do app. Formato, margens e tipografia são os do Material 3; aqui ficam as medidas que cada tela escolhia:
 * o espaço entre os itens do conteúdo, a rolagem e a ordem das ações.
 *
 * @param spacing espaço entre os itens; as listas de opções, cujas linhas já têm a própria altura, usam menos.
 * @param scrollable falso quando o conteúdo já tem a própria lista rolável.
 * @param withKeyboard a janela respeita o teclado: título e ações continuam à vista enquanto se digita.
 */
@Composable
fun LogGymDialog(
    onDismissRequest: () -> Unit,
    title: String?,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    spacing: Dp = LogGymSpacing.medium,
    scrollable: Boolean = true,
    withKeyboard: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) = AlertDialog(
    onDismissRequest = onDismissRequest,
    confirmButton = confirmButton,
    modifier = if (withKeyboard) modifier.safeDrawingPadding() else modifier,
    dismissButton = dismissButton,
    title = title?.let { { Text(it, Modifier.semantics { heading() }) } },
    text = {
        Column(if (scrollable) Modifier.fillMaxWidth().verticalScroll(rememberScrollState()) else Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(spacing), content = content)
    },
    properties = if (withKeyboard) DialogProperties(decorFitsSystemWindows = false) else DialogProperties(),
)

/** Ação de uma janela. [destructive] usa a cor de erro para o que apaga dados. */
@Composable
fun DialogAction(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, destructive: Boolean = false) =
    TextButton(onClick, modifier, enabled = enabled,
        colors = if (destructive) ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error) else ButtonDefaults.textButtonColors()) {
        Text(label)
    }

/** Janela de um nome só, como o de um plano ou de uma divisão. */
@Composable
fun NameDialog(title: String, label: String, name: String, showBlankError: Boolean, onNameChange: (String) -> Unit, onConfirm: () -> Unit,
    onDismiss: () -> Unit, confirmLabel: String = stringResource(R.string.ui_salvar)) = LogGymDialog(
    onDismissRequest = onDismiss,
    title = title,
    confirmButton = { DialogAction(confirmLabel, onConfirm) },
    dismissButton = { DialogAction(stringResource(R.string.ui_cancelar), onDismiss) },
    withKeyboard = true,
) {
    SupportedField(if (showBlankError) stringResource(R.string.ui_informe_um_nome) else null, isError = true) {
        OutlinedTextField(name, onNameChange, Modifier.fillMaxWidth(), label = { Text(label) }, singleLine = true, isError = showBlankError)
    }
}
