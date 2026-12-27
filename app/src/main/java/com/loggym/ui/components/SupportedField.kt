package com.loggym.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.loggym.ui.theme.LogGymSpacing

/**
 * Um campo e o texto abaixo dele (ajuda, contador ou erro), alinhado à borda esquerda. Use no lugar de `supportingText`: o do
 * Material tem recuo de 16 dp e fica desalinhado da caixa. `FieldAlignmentTest` recusa o parâmetro.
 */
@Composable
internal fun SupportedField(support: String?, modifier: Modifier = Modifier, isError: Boolean = false, supportModifier: Modifier = Modifier, field: @Composable () -> Unit) =
    Column(modifier, verticalArrangement = Arrangement.spacedBy(LogGymSpacing.extraSmall)) {
        field()
        if (support != null) Text(support, if (isError) supportModifier.semantics { liveRegion = LiveRegionMode.Polite } else supportModifier,
            style = MaterialTheme.typography.bodySmall, color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
    }
