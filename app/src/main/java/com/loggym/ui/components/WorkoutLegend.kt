package com.loggym.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.loggym.R
import com.loggym.ui.theme.LogGymSpacing
import com.loggym.ui.theme.WorkoutPalette

/** Marca de uma legenda: um quadradinho na cor da série, com contorno quando [outline] é informado. */
@Composable
fun LegendMark(color: Color, size: DpSize = DpSize(10.dp, 10.dp), shape: Shape = LegendSquare, outline: Color? = null) =
    Box(Modifier.size(size).background(color, shape).then(if (outline != null) Modifier.border(1.dp, outline, shape) else Modifier))

val LegendSquare: Shape = RoundedCornerShape(2.dp)

/**
 * Cor e nome das divisões. [partial] acrescenta o contorno do parcial. A marca segue o desenho que ela explica: quadrada nos
 * gráficos e redonda no calendário do Histórico.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkoutLegend(workouts: List<Pair<Int, String>>, modifier: Modifier = Modifier, partial: Boolean = false, shape: Shape = LegendSquare) {
    FlowRow(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.medium),
        verticalArrangement = Arrangement.spacedBy(LogGymSpacing.extraSmall)) {
        workouts.forEach { (color, name) -> LegendItem(WorkoutPalette.color(color), name, shape) }
        if (partial) LegendItem(Color.Transparent, stringResource(R.string.activity_legend_partial), shape, MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun LegendItem(color: Color, label: String, shape: Shape = LegendSquare, outline: Color? = null) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        LegendMark(color, shape = shape, outline = outline)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
