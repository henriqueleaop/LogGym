package com.loggym.ui.components

import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Opção de um grupo de escolhas: a marcada tem fundo e contorno da cor principal, para se destacar das vizinhas. */
@Composable
internal fun ChoiceChip(selected: Boolean, onClick: () -> Unit, label: @Composable () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val scheme = MaterialTheme.colorScheme
    FilterChip(selected, onClick, label, modifier, enabled,
        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = scheme.primaryContainer, selectedLabelColor = scheme.onPrimaryContainer),
        border = FilterChipDefaults.filterChipBorder(enabled, selected, selectedBorderColor = scheme.primary, selectedBorderWidth = 1.dp))
}
