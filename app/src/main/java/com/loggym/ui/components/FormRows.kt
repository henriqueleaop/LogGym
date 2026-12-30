package com.loggym.ui.components

import androidx.compose.material.icons.filled.Add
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.loggym.ui.theme.LogGymSpacing

/** Um valor maior que isto não divide a linha com o título. */
private const val LONG_VALUE = 22

/** UX-FB-39: um assunto em um cartão, com o título acima, nas Configurações e no cadastro. As linhas trazem a própria margem. */
@Composable
internal fun FormGroup(title: String, action: (@Composable () -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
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

/** A linha inteira alterna. [help] fica à vista; [info] só aparece ao tocar no "i" (UX-FB-72). */
@Composable
internal fun FormSwitchRow(title: String, help: String?, checked: Boolean, enabled: Boolean, tag: String, info: String? = null, onChange: (Boolean) -> Unit) =
    FormRow(Modifier.testTag(tag).toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = onChange)) {
        FormText(title, enabled, Modifier.weight(1f), info = info) { help?.let { FormHelp(it) } }
        Switch(checked = checked, onCheckedChange = null, enabled = enabled)
    }

/** Abre uma tela, uma janela ou um campo. [leading] mostra a situação, quando há uma. [destructive] usa a cor de erro, para o que apaga dados. */
@Composable
internal fun FormActionRow(title: String, enabled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null, icon: ImageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
    destructive: Boolean = false, details: @Composable ColumnScope.() -> Unit = {}) {
    val erases = destructive && enabled
    FormRow(modifier.clickable(enabled = enabled, role = Role.Button, onClick = onClick)) {
        leading?.invoke()
        FormText(title, enabled, Modifier.weight(1f), if (erases) MaterialTheme.colorScheme.error else null, details = details)
        Icon(icon, contentDescription = null, tint = if (erases) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Escolha única em um menu, com o valor atual na linha. Sem largura para os dois, o valor desce. O que cria uma opção ([isAction]) vem com "+" e separado das demais. */
@Composable
internal fun <T> FormDropdownRow(title: String, options: List<Pair<T, String>>, selected: T, enabled: Boolean, tag: String,
    optionTag: (T) -> String, help: String? = null, isAction: (T) -> Boolean = { false },
    /** Desenho à esquerda de cada opção; quando existe, todas guardam o lugar dele. */
    sketch: (@Composable (T) -> Unit)? = null, onSelect: (T) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxWidth()) {
        FormValueRow(title, options.first { it.first == selected }.second, enabled, tag, help, Icons.Filled.ArrowDropDown, Role.DropdownList) { open = true }
        // O menu nasce na ponta em que está o valor.
        Box(Modifier.align(Alignment.BottomEnd)) {
            DropdownMenu(open && enabled, { open = false }) {
                options.forEach { (option, label) ->
                    if (isAction(option)) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    DropdownMenuItem({ Text(label) }, { open = false; if (option != selected) onSelect(option) },
                        Modifier.testTag(optionTag(option)).semantics { this.selected = option == selected },
                        leadingIcon = if (isAction(option)) ({ Icon(Icons.Filled.Add, contentDescription = null) }) else sketch?.let { { it(option) } },
                        trailingIcon = if (option != selected) null else ({ Icon(Icons.Filled.Check, contentDescription = null) }))
                }
            }
        }
    }
}

/** O valor atual e o que [onClick] abre para trocá-lo. Sem largura para o título e o valor, o valor desce. */
@Composable
internal fun FormValueRow(title: String, value: String, enabled: Boolean, tag: String, help: String? = null,
    icon: ImageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight, role: Role = Role.Button, onClick: () -> Unit) =
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val stacked = maxWidth / LocalDensity.current.fontScale < 300.dp || value.length > LONG_VALUE
        val current: @Composable () -> Unit = {
            Text(value, style = MaterialTheme.typography.bodyLarge,
                color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
        }
        FormRow(Modifier.testTag(tag).clickable(enabled = enabled, role = role, onClick = onClick)) {
            FormText(title, enabled, Modifier.weight(1f)) {
                if (stacked) current()
                help?.let { FormHelp(it) }
            }
            if (!stacked) current()
            if (enabled) Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }

@Composable
internal fun FormHelp(text: String, modifier: Modifier = Modifier) =
    Text(text, modifier, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

@Composable
private fun FormRow(modifier: Modifier, content: @Composable RowScope.() -> Unit) =
    Row(Modifier.fillMaxWidth().then(modifier).heightIn(min = 56.dp).padding(horizontal = LogGymSpacing.screen, vertical = LogGymSpacing.small),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.medium), content = content)

@Composable
private fun FormText(title: String, enabled: Boolean, modifier: Modifier, color: Color? = null, info: String? = null,
    details: @Composable ColumnScope.() -> Unit) = Column(modifier) {
    TitleWithInfo(title, info, color ?: if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant, atEnd = true)
    details()
}

/** O "i" vem logo após o título ou, com [atEnd], na ponta da linha: onde a linha inteira é tocável, ele não fica sob o dedo de quem a aciona. */
@Composable
internal fun TitleWithInfo(title: String, info: String?, color: Color = Color.Unspecified, atEnd: Boolean = false) =
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.extraSmall)) {
        Text(title, Modifier.weight(1f, fill = atEnd), style = MaterialTheme.typography.bodyLarge, color = color)
        info?.let { InfoTip(title, it) }
    }
