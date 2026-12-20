package com.loggym.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import com.loggym.domain.model.Exercise

/** Linha de apoio das listagens de exercício: grupos musculares e, discreta, a variação (UX-FB-14). */
@Composable
internal fun ExerciseSubtitle(exercise: Exercise, style: TextStyle = MaterialTheme.typography.bodyMedium) {
    val groups = exercise.muscleGroups.labels(exercise.mainGroup)
    val badge = exercise.variationLabel()
    if (groups.isEmpty() && badge.isEmpty()) return
    val accent = MaterialTheme.colorScheme.primary
    Text(
        buildAnnotatedString {
            append(groups)
            if (badge.isNotEmpty()) {
                if (groups.isNotEmpty()) append(" · ")
                withStyle(SpanStyle(color = accent, fontWeight = FontWeight.Medium)) { append(badge) }
            }
        },
        style = style,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
