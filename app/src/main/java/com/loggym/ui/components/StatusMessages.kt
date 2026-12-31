package com.loggym.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.loggym.ui.theme.LogGymSpacing
import androidx.compose.ui.res.stringResource
import com.loggym.R
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.ripple
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion

@Composable
fun LoadError(onRetry: () -> Unit, message: String = stringResource(R.string.load_failed)) {
    Column(Modifier.padding(vertical = LogGymSpacing.small), verticalArrangement = Arrangement.spacedBy(LogGymSpacing.extraSmall)) {
        Text(message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
        TextButton(onClick = onRetry) { Text(stringResource(R.string.retry)) }
    }
}

@Composable
fun LoadingState(modifier: Modifier = Modifier) {
    Row(modifier.padding(vertical = LogGymSpacing.screen), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.medium)) {
        CircularProgressIndicator(Modifier.size(24.dp))
        Text(stringResource(R.string.loading), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun SectionHeading(title: String) {
    Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
}

@Composable
fun OperationError(onDismiss: () -> Unit) {
    LogGymDialog(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.operation_failed_title),
        confirmButton = { DialogAction(stringResource(R.string.dismiss_error), onDismiss) },
    ) {
        Text(stringResource(R.string.operation_failed))
    }
}

/**
 * UX-FB-77: o que deu errado, num bloco só: o problema em poucas palavras, o que fazer e, embaixo, as ações que resolvem. Vale para
 * falhas que ficam na tela; as de uma ação qualquer continuam em [OperationError].
 */
@Composable
internal fun ProblemNotice(title: String, text: String?, modifier: Modifier = Modifier, onDismiss: (() -> Unit)? = null, actions: (@Composable ColumnScope.() -> Unit)? = null) =
    Surface(modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainer, contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f))) {
        Column(Modifier.padding(LogGymSpacing.medium), Arrangement.spacedBy(LogGymSpacing.medium)) {
            Row(horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.medium)) {
                Icon(Icons.Filled.Warning, contentDescription = null, Modifier.size(24.dp), tint = MaterialTheme.colorScheme.error)
                Column(Modifier.weight(1f).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }, Arrangement.spacedBy(2.dp)) {
                    Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.error)
                    if (text != null) Text(text, style = MaterialTheme.typography.bodyMedium)
                }
                if (onDismiss != null) Box(Modifier.size(24.dp).clickable(remember { MutableInteractionSource() }, ripple(bounded = false, radius = 20.dp), role = Role.Button, onClick = onDismiss)
                    .testTag("notice-dismiss"), contentAlignment = Alignment.Center) { Icon(Icons.Filled.Close, stringResource(R.string.dismiss_error), Modifier.size(20.dp)) }
            }
            actions?.invoke(this)
        }
    }

@Composable
internal fun Fact(label: String, value: String) = Column(Modifier.semantics(mergeDescendants = true) {}) {
    Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
}
