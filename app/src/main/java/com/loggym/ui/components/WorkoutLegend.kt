package com.loggym.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.loggym.R
import com.loggym.ui.theme.LogGymSpacing
import com.loggym.ui.theme.WorkoutPalette

/** Cor e nome das divisões, no mapa de frequência e no calendário do Histórico. [partial] acrescenta o contorno do parcial. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkoutLegend(workouts: List<Pair<Int, String>>, modifier: Modifier = Modifier, partial: Boolean = false) {
    FlowRow(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.medium),
        verticalArrangement = Arrangement.spacedBy(LogGymSpacing.extraSmall)) {
        workouts.forEach { (color, name) -> LegendItem(WorkoutPalette.color(color), name) }
        if (partial) LegendItem(Color.Transparent, stringResource(R.string.activity_legend_partial), outlined = true)
    }
}

@Composable
fun LegendItem(color: Color, label: String, shape: Shape = CircleShape, outlined: Boolean = false,
    outline: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.size(10.dp).background(color, shape).then(if (outlined) Modifier.border(1.dp, outline, shape) else Modifier))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
