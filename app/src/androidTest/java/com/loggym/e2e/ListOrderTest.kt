package com.loggym.e2e

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.loggym.domain.model.Equipment
import com.loggym.domain.model.TraitKind
import com.loggym.domain.model.VariationTraits
import com.loggym.ui.components.SortMenu
import com.loggym.ui.exercises.picker.EquipmentDialog
import com.loggym.ui.exercises.picker.TraitRows
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** UX-FB-61: a ordem em que as listas aparecem de fato na tela. */
@RunWith(AndroidJUnit4::class)
class ListOrderTest {
    @get:Rule val compose = createComposeRule()

    /** De cima para baixo, contando o que ainda está fora da área rolada. */
    private fun assertTopDown(vararg tags: String) {
        val tops = tags.map { compose.onNode(hasTestTag(it), useUnmergedTree = true).fetchSemanticsNode().positionInRoot.y }
        assertEquals(tags.toList(), tags.indices.sortedBy { tops[it] }.map { tags[it] }); assertEquals(tops.size, tops.toSet().size)
    }

    @Test fun moreTraitsAreAlphabeticalAndInformingOneDoesNotMoveIt() {
        val kinds = listOf(TraitKind.WIDTH, TraitKind.GRIP, TraitKind.HANDLE, TraitKind.POSITION, TraitKind.SUPPORT, TraitKind.RANGE)
        var traits by mutableStateOf(VariationTraits.NONE)
        val restoration = StateRestorationTester(compose)
        restoration.setContent { Column(Modifier.verticalScroll(rememberScrollState())) {
            TraitRows(traits, kinds, kinds.filter { it == TraitKind.WIDTH || it == TraitKind.GRIP || traits[it] != null }, "t", { it.options }) { traits = it } } }
        compose.onNodeWithTag("t-trait-handle").assertDoesNotExist()
        compose.onNodeWithTag("t-traits-more").performScrollTo().performClick()
        val order = arrayOf("t-trait-width", "t-trait-grip", "t-trait-range", "t-trait-support", "t-trait-handle", "t-trait-position")
        assertTopDown(*order)
        compose.onNodeWithTag("t-trait-position").performScrollTo().performClick()
        // Todas cabem no menu, sem rolar: a semântica traz a posição de cada uma.
        assertTopDown("variation-trait-none", "variation-trait-position=kneeling", "variation-trait-position=prone", "variation-trait-position=side", "variation-trait-position=lying",
            "variation-trait-position=standing", "variation-trait-position=half_kneeling", "variation-trait-position=all_fours", "variation-trait-position=seated", "variation-trait-position=hanging")
        compose.onNodeWithTag("variation-trait-position=kneeling").performScrollTo().performClick()
        compose.runOnIdle { assertTrue(traits[TraitKind.POSITION] != null) }
        assertTopDown(*order)
        restoration.emulateSavedInstanceStateRestore(); assertTopDown(*order)
    }

    @Test fun theDefaultSortComesFirstAndTheOthersByName() {
        compose.setContent { SortMenu(listOf(1 to "Volume total", 2 to "Zebra", 3 to "Água"), 1, "sort") {} }
        compose.onNodeWithTag("sort").performClick(); assertTopDown("sort-1", "sort-3", "sort-2")
    }

    @Test fun equipmentGroupsAndItemsAreAlphabeticalAfterTheSuggested() {
        compose.setContent { EquipmentDialog(null, "e", allowsNone = true, suggested = listOf(Equipment.SMITH, Equipment.BARBELL), onDismiss = {}) {} }
        compose.onNodeWithText("Sugeridos").assertExists()
        assertTopDown("e-option-none", "e-option-${Equipment.BARBELL.key}", "e-option-${Equipment.SMITH.key}", "e-option-${Equipment.BODYWEIGHT.key}", "e-option-${Equipment.MACHINE.key}", "e-option-${Equipment.KETTLEBELL.key}")
    }
}
