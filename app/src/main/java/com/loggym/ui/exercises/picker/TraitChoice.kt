package com.loggym.ui.exercises.picker

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.loggym.R
import com.loggym.domain.logic.VariationForm
import com.loggym.domain.logic.VariationOptions
import com.loggym.domain.model.TraitKind
import com.loggym.domain.model.VariationTrait
import com.loggym.domain.model.VariationTraits
import com.loggym.ui.components.ChoiceChip

/** UX-FB-48: as características que combinam com o exercício ficam à vista; as outras, em "Mais características". */
@Composable
internal fun TraitChoice(options: VariationOptions, form: VariationForm, onChange: (VariationTraits) -> Unit) {
    val main = options.mainTraitKinds(form)
    val more = options.traitKinds(form) - main.toSet()
    var open by rememberSaveable(options.base.key) { mutableStateOf(false) }
    // A explicação é a mesma para todas: fica só na primeira.
    main.forEachIndexed { i, kind -> TraitOptions(options, form, kind, hasInfo = i == 0, onChange) }
    if (more.isEmpty()) return
    val state = stringResource(if (open) R.string.family_expanded else R.string.family_collapsed)
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.Button) { open = !open }.semantics { stateDescription = state }.testTag("variation-traits-more"),
        verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.trait_more), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Icon(if (open) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    if (open) more.forEachIndexed { i, kind -> TraitOptions(options, form, kind, hasInfo = i == 0 && main.isEmpty(), onChange) }
}

/** Tocar na opção marcada a desmarca: a característica volta a não informada. */
@Composable
private fun TraitOptions(options: VariationOptions, form: VariationForm, kind: TraitKind, hasInfo: Boolean, onChange: (VariationTraits) -> Unit) = Column {
    ChoiceHeader(kind.labelRes(), info = if (hasInfo) stringResource(R.string.trait_info) else null)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.traitOptions(form, kind).forEach { trait ->
            val selected = trait in form.traits
            ChoiceChip(selected, { onChange(form.traits.with(kind, trait.takeUnless { selected })) }, label = { Text(stringResource(trait.labelRes())) },
                modifier = Modifier.testTag("variation-trait-${trait.code}"))
        }
    }
}

internal fun TraitKind.labelRes(): Int = when (this) {
    TraitKind.WIDTH -> R.string.trait_kind_width
    TraitKind.GRIP -> R.string.trait_kind_grip
    TraitKind.HANDLE -> R.string.trait_kind_handle
    TraitKind.POSITION -> R.string.trait_kind_position
    TraitKind.FEET -> R.string.trait_kind_feet
    TraitKind.PULLEY -> R.string.trait_kind_pulley
}

/** Embaixo do título da característica: "Altos". */
internal fun VariationTrait.labelRes(): Int = when (this) {
    VariationTrait.NARROW -> R.string.trait_narrow
    VariationTrait.MEDIUM -> R.string.trait_medium
    VariationTrait.WIDE -> R.string.trait_wide
    VariationTrait.PRONATED -> R.string.trait_pronated
    VariationTrait.SEMI_PRONATED -> R.string.trait_semi_pronated
    VariationTrait.NEUTRAL -> R.string.trait_neutral
    VariationTrait.SEMI_SUPINATED -> R.string.trait_semi_supinated
    VariationTrait.SUPINATED -> R.string.trait_supinated
    VariationTrait.STRAIGHT_BAR -> R.string.trait_straight_bar
    VariationTrait.V_BAR -> R.string.trait_v_bar
    VariationTrait.ROPE -> R.string.trait_rope
    VariationTrait.TRIANGLE -> R.string.trait_triangle
    VariationTrait.RING -> R.string.trait_ring
    VariationTrait.STANDING -> R.string.trait_standing
    VariationTrait.SEATED -> R.string.trait_seated
    VariationTrait.LYING -> R.string.trait_lying
    VariationTrait.INCLINED -> R.string.trait_inclined
    VariationTrait.CHEST_SUPPORTED -> R.string.trait_chest_supported
    VariationTrait.FEET_CENTERED -> R.string.trait_feet_centered
    VariationTrait.FEET_HIGH -> R.string.trait_feet_high
    VariationTrait.FEET_LOW -> R.string.trait_feet_low
    VariationTrait.FEET_APART -> R.string.trait_feet_apart
    VariationTrait.FEET_CLOSE -> R.string.trait_feet_close
    VariationTrait.PULLEY_HIGH -> R.string.trait_pulley_high
    VariationTrait.PULLEY_MID -> R.string.trait_pulley_mid
    VariationTrait.PULLEY_LOW -> R.string.trait_pulley_low
}

/** Sozinha, numa linha de detalhes: "Pés altos". */
internal fun VariationTrait.detailRes(): Int = when (this) {
    VariationTrait.FEET_CENTERED -> R.string.trait_feet_centered_full
    VariationTrait.FEET_HIGH -> R.string.trait_feet_high_full
    VariationTrait.FEET_LOW -> R.string.trait_feet_low_full
    VariationTrait.FEET_APART -> R.string.trait_feet_apart_full
    VariationTrait.FEET_CLOSE -> R.string.trait_feet_close_full
    VariationTrait.PULLEY_HIGH -> R.string.trait_pulley_high_full
    VariationTrait.PULLEY_MID -> R.string.trait_pulley_mid_full
    VariationTrait.PULLEY_LOW -> R.string.trait_pulley_low_full
    else -> labelRes()
}
