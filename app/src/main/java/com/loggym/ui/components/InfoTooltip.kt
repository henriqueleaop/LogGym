package com.loggym.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.loggym.R
import com.loggym.ui.theme.LogGymSpacing
import kotlinx.coroutines.launch

/**
 * Explicação curta que abre e fecha pelo toque em [content], ancorada a ele. A janela recebe o foco: um toque fora ou no
 * próprio elemento só a fecha, sem acionar o que está embaixo, e o leitor de tela vai direto ao texto.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TapTooltip(text: String, modifier: Modifier = Modifier, content: @Composable (isOpen: Boolean, toggle: () -> Unit) -> Unit) {
    val state = rememberTooltipState(isPersistent = true)
    val scope = rememberCoroutineScope()
    val maxHeight = LocalWindowInfo.current.containerDpSize.height * 0.4f
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
        tooltip = {
            PlainTooltip(Modifier.testTag("tooltip"), maxWidth = 288.dp, shape = MaterialTheme.shapes.medium,
                containerColor = MaterialTheme.colorScheme.inverseSurface, contentColor = MaterialTheme.colorScheme.inverseOnSurface) {
                // Um texto longo com letra grande rola, em vez de sair da tela.
                Text(text, Modifier.heightIn(max = maxHeight).verticalScroll(rememberScrollState()).padding(LogGymSpacing.extraSmall),
                    style = MaterialTheme.typography.bodySmall)
            }
        },
        state = state, modifier = modifier, focusable = true, enableUserInput = false,
    ) {
        content(state.isVisible) { if (state.isVisible) state.dismiss() else scope.launch { state.show() } }
    }
}

/** Ícone "i" que explica [subject]: contorno quando fechado, cheio enquanto a explicação está aberta. */
@Composable
fun InfoTip(subject: String, text: String, modifier: Modifier = Modifier, emphasized: Boolean = false,
    openLabel: String = stringResource(R.string.info_open, subject)) = TapTooltip(text, modifier) { open, toggle ->
    // O desenho é pequeno para caber ao lado do título; o Compose amplia a área de toque até 48 dp.
    Box(Modifier.size(28.dp).clickable(remember { MutableInteractionSource() }, ripple(bounded = false, radius = 20.dp), role = Role.Button, onClick = toggle)
        .testTag("info-$subject"), contentAlignment = Alignment.Center) {
        Icon(if (open) Icons.Filled.Info else Icons.Outlined.Info,
            if (open) stringResource(R.string.info_close, subject) else openLabel, Modifier.size(18.dp),
            tint = if (open || emphasized) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
