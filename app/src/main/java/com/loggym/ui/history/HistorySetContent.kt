package com.loggym.ui.history

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.unit.dp
import com.loggym.R
import com.loggym.domain.model.SessionSet
import com.loggym.domain.model.TrackingType
import com.loggym.ui.util.formatLoad
import com.loggym.ui.util.historySetValue

/**
 * S15: série em uma linha compacta ("1   60 kg × 10"). O TalkBack recebe a descrição completa,
 * mantendo a distinção entre valor ausente e zero.
 */
@Composable
internal fun HistorySetContent(number: Int, set: SessionSet, type: TrackingType, modifier: Modifier = Modifier,
    unilateral: Boolean = false, loadMode: com.loggym.domain.model.LoadMode? = null, onClick: (() -> Unit)? = null) {
    val description = buildList {
        add(stringResource(R.string.set_number, number))
        if (type == TrackingType.TIME) {
            add(if (set.durationSeconds == null) stringResource(R.string.history_set_duration_missing)
                else stringResource(R.string.history_set_duration, set.durationSeconds.toString()))
            if (set.sidesSplit) add(stringResource(R.string.history_set_right, historySetValue(set, type, unilateral, loadMode).substringAfter(" · D ")))
        } else if (set.sidesSplit) {
            add(stringResource(R.string.history_set_sides, historySetValue(set, type, unilateral, loadMode)))
        } else {
            add(if (set.weightKg == null) stringResource(R.string.history_set_weight_missing)
                else stringResource(R.string.history_set_weight, formatLoad(set.weightKg, loadMode)))
            add(if (set.reps == null) stringResource(R.string.history_set_reps_missing)
                else stringResource(R.string.history_set_reps, set.reps.toString()))
            if (unilateral) add(stringResource(R.string.history_set_per_side))
        }
    }.joinToString(", ")
    val editLabel = stringResource(R.string.history_edit_set)
    Row(
        modifier.fillMaxWidth().heightIn(min = if (onClick != null) 48.dp else 32.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .testTag("history-set-${set.id}")
            .clearAndSetSemantics {
                contentDescription = description
                if (onClick != null) onClick(label = editLabel) { onClick(); true }
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(number.toString(), Modifier.width(28.dp), style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(historySetValue(set, type, unilateral, loadMode), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        if (onClick != null) Icon(Icons.Filled.Edit, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
