package com.loggym.e2e

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.loggym.domain.model.Equipment
import com.loggym.domain.model.TraitKind
import com.loggym.domain.model.VariationTrait
import com.loggym.ui.exercises.picker.EquipmentSketch
import com.loggym.ui.exercises.picker.TraitSketch
import com.loggym.ui.exercises.picker.hasSketch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** UX-FB-66: toda opção tem um desenho, dentro da área dele e diferente dos outros da mesma lista. */
@RunWith(AndroidJUnit4::class)
class SketchTest {
    @get:Rule val compose = createComposeRule()
    private var content by mutableStateOf<@Composable () -> Unit>({})

    /** Os pontos pintados sobre o fundo amarelo, que nenhum tema usa. */
    private fun painted(sketch: @Composable () -> Unit): Set<Pair<Int, Int>> {
        content = sketch; compose.waitForIdle()
        val map = compose.onNodeWithTag("sketch").captureToImage().toPixelMap()
        return buildSet { for (x in 0 until map.width) for (y in 0 until map.height) if (map[x, y] != Color.Yellow) add(x to y) }
    }

    @Test fun everyOptionHasItsOwnSketch() {
        compose.setContent { Box(Modifier.background(Color.Yellow).testTag("sketch")) { content() } }
        // A braçadeira e a tornozeleira são a mesma peça em lugares do corpo diferentes.
        val lists = TraitKind.entries.filter { it.hasSketch }.associate { kind -> kind.name to (kind.options - VariationTrait.ANKLE_STRAP).associate { it.name to painted { TraitSketch(kind, it) } } } +
            ("EQUIPMENT" to Equipment.families.associate { it.name to painted { EquipmentSketch(it) } })
        for ((list, sketches) in lists) {
            sketches.forEach { (name, points) -> assertTrue("$list $name tem ${points.size} pontos", points.size > 150) }
            assertEquals("$list tem desenhos iguais", sketches.size, sketches.values.toSet().size)
        }
        assertEquals("Sem opção, só guarda o lugar", emptySet<Pair<Int, Int>>(), painted { EquipmentSketch(null) } + painted { TraitSketch(TraitKind.GRIP, null) })
    }
}
