package com.loggym.e2e

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.loggym.ui.statistics.composedBar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Diretas e indiretas formam uma barra só: pontas arredondadas por fora e encontro reto, em qualquer proporção. */
@RunWith(AndroidJUnit4::class)
class ComposedBarTest {
    @get:Rule val compose = createComposeRule()
    private var split by mutableStateOf(0)
    private var end by mutableStateOf(W)
    private var vertical by mutableStateOf(false)

    private fun draw(split: Int, end: Int = W, vertical: Boolean = false): PixelMap {
        this.split = split; this.end = end; this.vertical = vertical
        compose.waitForIdle()
        return compose.onNodeWithTag("bar").captureToImage().toPixelMap()
    }

    /** [along] mede a partir do começo da barra; em pé, o começo é embaixo. */
    private fun PixelMap.at(along: Int, across: Int) = if (vertical) this[across, W - 1 - along] else this[along, across]

    @Test fun onlyTheOuterEndsAreRounded() {
        compose.setContent {
            val size = with(LocalDensity.current) { W.toDp() }
            Canvas(Modifier.size(size).background(Color.White).testTag("bar")) {
                val w = W.toFloat(); val h = H.toFloat(); val s = split.toFloat(); val e = end.toFloat()
                if (vertical) composedBar(Color.Black, Rect(0f, w - s, h, w), Rect(0f, w - e, h, w - s), CornerRadius(R))
                else composedBar(Color.Black, Rect(0f, 0f, s, h), Rect(s, 0f, e, h), CornerRadius(R))
            }
        }
        listOf(false, true).forEach { vertical ->
            // Das indiretas quase ausentes às diretas quase ausentes, inclusive menores que o raio.
            listOf(4, 40, 100, 160, W - 4).forEach { split ->
                val image = draw(split, vertical = vertical); val name = "em pé=$vertical, encontro em $split"
                listOf(0 to 0, 0 to H - 1, W - 1 to 0, W - 1 to H - 1).forEach { (x, y) -> assertEquals("$name: ponta $x,$y", Color.White, image.at(x, y)) }
                // Uma parte menor que o raio: a curva de fora continua na outra, e o encontro reto não chega à borda.
                if (split > R && W - split > R) {
                    listOf(0, H / 2, H - 1).forEach { assertEquals("$name: fim das diretas em $it", Color.Black, image.at(split - 1, it)) }
                    // Contorno nas bordas e tom claro no meio, sem vão entre as partes.
                    listOf(0, H - 1).forEach { assertEquals("$name: começo das indiretas em $it", Color.Black, image.at(split, it)) }
                    val middle = image.at(split, H / 2); assertNotEquals(name, Color.White, middle); assertNotEquals(name, Color.Black, middle)
                }
            }
            // Uma parte sozinha tem as quatro pontas arredondadas.
            listOf(120 to 120, 0 to 120).forEach { (split, end) ->
                val image = draw(split, end, vertical)
                listOf(0 to 0, 0 to H - 1, end - 1 to 0, end - 1 to H - 1).forEach { (x, y) -> assertEquals("sozinha $split: $x,$y", Color.White, image.at(x, y)) }
                assertNotEquals(Color.White, image.at(end / 2, H / 2)); assertEquals(Color.White, image.at(end, H / 2))
            }
        }
    }

    private companion object { const val W = 200; const val H = 40; const val R = 12f }
}
