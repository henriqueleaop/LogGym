package com.loggym.e2e

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.unit.height
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.loggym.ui.components.NameField
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** UX-FB-45: um nome longo precisa ficar à vista e editável até o fim. */
@RunWith(AndroidJUnit4::class)
class NameFieldTest {
    @get:Rule val compose = createComposeRule()
    private var name by mutableStateOf("")
    private var done = 0
    private val field get() = compose.onNode(hasSetTextAction())

    private fun show(initial: String, limit: Int = Int.MAX_VALUE) {
        name = initial
        compose.setContent { NameField(name, { name = it.take(limit) }, Modifier.width(280.dp).testTag("name"), label = "Nome", onDone = { done++ }) }
    }

    @Test fun aLongNameWrapsAndStopsGrowingAtThreeLines() {
        show("Prancha")
        val one = field.getBoundsInRoot().height
        compose.runOnIdle { name = "Remada cavalinho com apoio de peito e pegada" }
        val two = field.getBoundsInRoot().height
        compose.runOnIdle { name = LONG }
        val three = field.getBoundsInRoot().height
        compose.runOnIdle { name = LONG + LONG }
        assertTrue("$one, $two, $three", one < two && two < three)
        assertEquals("depois de três linhas, rola", three, field.getBoundsInRoot().height)
    }

    @Test fun editingStartsAtTheEndAndKeepsTheCursor() {
        show(LONG)
        field.performTextInput(" final")
        compose.runOnIdle { assertEquals("$LONG final", name) }
        assertEquals(TextRange(name.length), field.fetchSemanticsNode().config[SemanticsProperties.TextSelectionRange])
    }

    @Test fun aNameNeverHasLineBreaksAndEnterConcludes() {
        show("")
        field.performTextInput("Remada\nsentada\r\nneutra")
        compose.runOnIdle { assertEquals("Remada sentada  neutra", name) }
        field.performImeAction()
        field.performKeyInput { pressKey(Key.Enter) }
        compose.runOnIdle { assertEquals(2, done); assertEquals("Remada sentada  neutra", name) }
    }

    /** A tela pode cortar o nome: o campo mostra o que ela guardou e continua aceitando edição. */
    @Test fun theScreenDecidesWhatStays() {
        show("", limit = 5)
        field.performTextInput("Supino reto")
        compose.runOnIdle { assertEquals("Supin", name) }
        assertEquals("Supin", field.fetchSemanticsNode().config[SemanticsProperties.EditableText].text)
        field.performTextClearance()
        field.performTextInput("Voo")
        compose.runOnIdle { assertEquals("Voo", name) }
    }

    private companion object { val LONG = "Remada cavalinho com apoio de peito e pegada semipronada ".repeat(3).take(120).trim() }
}
