package com.loggym.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.loggym.ui.theme.LogGymSpacing
import kotlin.math.roundToInt

/**
 * Faixa acima de um gráfico com os valores do ponto tocado, centralizados sobre ele e sem sair da tela. A altura de [lines]
 * linhas fica reservada, para o gráfico não se mover nem ser coberto. [centerX] recebe a largura, em pixels, e devolve a
 * posição do ponto; nulo mostra [idle].
 */
@Composable
internal fun ChartCallout(centerX: ((Float) -> Float)?, lines: Int, modifier: Modifier = Modifier, idle: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit) {
    val height = with(LocalDensity.current) { 20.sp.toDp() } * lines + 12.dp
    Box(modifier.fillMaxWidth().heightIn(min = height)) {
        if (centerX == null) idle()
        else Surface(Modifier.layout { measurable, constraints ->
            val placeable = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
            layout(constraints.maxWidth, placeable.height) {
                val free = (constraints.maxWidth - placeable.width).coerceAtLeast(0)
                placeable.place((centerX(constraints.maxWidth.toFloat()) - placeable.width / 2f).roundToInt().coerceIn(0, free), 0)
            }
        }.testTag("chart-callout").semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
            shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.surfaceContainerHighest) {
            Column(Modifier.padding(horizontal = LogGymSpacing.small, vertical = 6.dp), content = content)
        }
    }
}
