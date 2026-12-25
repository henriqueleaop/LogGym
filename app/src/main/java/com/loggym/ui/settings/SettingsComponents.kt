package com.loggym.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.loggym.ui.components.LogGymCardDefaults
import com.loggym.ui.components.SectionHeading
import com.loggym.ui.theme.LogGymSpacing

/** UX-FB-39: um assunto das Configurações em um cartão, com o título acima. As linhas trazem a própria margem. */
@Composable
internal fun SettingsGroup(title: String, action: (@Composable () -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(LogGymSpacing.extraSmall)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 32.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { SectionHeading(title) }
            action?.invoke()
        }
        OutlinedCard(Modifier.fillMaxWidth(), colors = LogGymCardDefaults.colors(), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
            Column(Modifier.padding(vertical = LogGymSpacing.extraSmall), content = content)
        }
    }
}

/** A linha inteira alterna. */
@Composable
internal fun SettingsSwitchRow(title: String, help: String, checked: Boolean, enabled: Boolean, tag: String, onChange: (Boolean) -> Unit) =
    SettingsRow(Modifier.testTag(tag).toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = onChange)) {
        SettingsText(title, enabled, Modifier.weight(1f)) { SettingsHelp(help) }
        Switch(checked = checked, onCheckedChange = null, enabled = enabled)
    }

/** Abre uma tela ou uma janela. [leading] mostra a situação, quando há uma. */
@Composable
internal fun SettingsActionRow(title: String, enabled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null, details: @Composable ColumnScope.() -> Unit = {}) =
    SettingsRow(modifier.clickable(enabled = enabled, role = Role.Button, onClick = onClick)) {
        leading?.invoke()
        SettingsText(title, enabled, Modifier.weight(1f), details)
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }

/** Escolha única em um menu, com o valor atual na linha. Sem largura para os dois, o valor desce. */
@Composable
internal fun <T> SettingsDropdownRow(title: String, options: List<Pair<T, String>>, selected: T, enabled: Boolean, tag: String,
    optionTag: (T) -> String, help: String? = null, onSelect: (T) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val current = options.first { it.first == selected }.second
    val value: @Composable () -> Unit = {
        Text(current, style = MaterialTheme.typography.bodyLarge,
            color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val stacked = maxWidth / LocalDensity.current.fontScale < 300.dp
        SettingsRow(Modifier.testTag(tag).clickable(enabled = enabled, role = Role.DropdownList) { open = true }) {
            SettingsText(title, enabled, Modifier.weight(1f)) {
                if (stacked) value()
                help?.let { SettingsHelp(it) }
            }
            if (!stacked) value()
            Icon(Icons.Filled.ArrowDropDown, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        // O menu nasce na ponta em que está o valor.
        Box(Modifier.align(Alignment.BottomEnd)) {
            DropdownMenu(open && enabled, { open = false }) {
                options.forEach { (option, label) ->
                    DropdownMenuItem({ Text(label) }, { open = false; if (option != selected) onSelect(option) },
                        Modifier.testTag(optionTag(option)).semantics { this.selected = option == selected },
                        trailingIcon = if (option != selected) null else ({ Icon(Icons.Filled.Check, contentDescription = null) }))
                }
            }
        }
    }
}

@Composable
internal fun SettingsHelp(text: String, modifier: Modifier = Modifier) =
    Text(text, modifier, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

@Composable
private fun SettingsRow(modifier: Modifier, content: @Composable RowScope.() -> Unit) =
    Row(Modifier.fillMaxWidth().then(modifier).heightIn(min = 56.dp).padding(horizontal = LogGymSpacing.screen, vertical = LogGymSpacing.small),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.medium), content = content)

@Composable
private fun SettingsText(title: String, enabled: Boolean, modifier: Modifier, details: @Composable ColumnScope.() -> Unit) = Column(modifier) {
    Text(title, style = MaterialTheme.typography.bodyLarge,
        color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
    details()
}
