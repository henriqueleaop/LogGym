package com.loggym.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.loggym.ui.theme.LogGymSpacing

/**
 * UX-FB-38: folha inferior padrão, sempre aberta por inteiro. O canto é o mesmo das janelas, definido no tema. O título vem em
 * [LogGymSheetHeader], que fica fixo ou rola com o conteúdo, conforme o que a folha precisa manter à vista. Com [onBack], o
 * gesto de voltar muda de etapa em vez de fechar a folha.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogGymSheet(onDismissRequest: () -> Unit, modifier: Modifier = Modifier, onBack: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) =
    ModalBottomSheet(onDismissRequest = onDismissRequest, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        modifier = modifier, properties = ModalBottomSheetProperties(shouldDismissOnBackPress = onBack == null)) {
        BackHandler(enabled = onBack != null) { onBack?.invoke() }
        content()
    }

/** Título à esquerda e fechar à direita, no mesmo lugar em todas as folhas. Com [onBack], uma seta antes do título volta uma etapa. */
@Composable
fun LogGymSheetHeader(title: String, closeLabel: String, onClose: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true,
    subtitle: String? = null, backLabel: String = "", onBack: (() -> Unit)? = null, status: (@Composable () -> Unit)? = null) =
    Row(modifier.fillMaxWidth().padding(start = if (onBack == null) LogGymSpacing.screen else LogGymSpacing.extraSmall, end = LogGymSpacing.extraSmall), verticalAlignment = Alignment.CenterVertically) {
        if (onBack != null) IconButton(onClick = onBack, enabled = enabled) { Icon(Icons.AutoMirrored.Filled.ArrowBack, backLabel) }
        Column(Modifier.weight(1f)) {
            Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
            subtitle?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        status?.invoke()
        IconButton(onClick = onClose, enabled = enabled) { Icon(Icons.Filled.Close, closeLabel) }
    }
