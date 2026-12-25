package com.loggym.e2e

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.loggym.domain.logic.HistoryFilter
import com.loggym.domain.logic.HistoryPeriod
import com.loggym.domain.model.WeekStart
import com.loggym.ui.components.RangeDialog
import com.loggym.ui.components.rangeLocale
import com.loggym.ui.components.RangeHeadline
import com.loggym.ui.theme.LogGymTheme
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import java.io.File
import java.time.LocalDate

/** UX-FB-28: datas legíveis no cabeçalho e o mesmo comportamento de escolha do período. */
@RunWith(AndroidJUnit4::class)
class HistoryRangeDialogTest {
    @get:Rule val compose = createComposeRule()
    private val from = LocalDate.of(2026, 12, 15)
    private val to = LocalDate.of(2026, 12, 20)
    private val filter = HistoryFilter(HistoryPeriod.CUSTOM, from, to)
    private var applied: Pair<LocalDate, LocalDate>? = null
    private var dismissed = 0
    /** O rótulo do botão de modo é do Material e segue o idioma do aparelho. */
    private val modeToggle = hasContentDescription("text input", substring = true, ignoreCase = true) or
        hasContentDescription("entrada de texto", substring = true, ignoreCase = true)

    @Test fun datesNeverBreakInsideAWord() {
        var width by mutableStateOf(0); var scale by mutableStateOf(1f)
        compose.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, scale)) {
                LogGymTheme { Box(Modifier.width(width.dp)) { RangeHeadline(from, to) } }
            }
        }
        // 232 dp: o que sobra ao lado do botão de modo na tela de 320 dp.
        for (w in listOf(232, 272, 320)) for (s in listOf(1f, 1.3f, 1.5f, 2f)) {
            compose.runOnIdle { width = w; scale = s }
            listOf("Início", "15 dez. 2026", "Fim", "20 dez. 2026").forEach { text ->
                assertEquals("$text em $w dp e fonte $s", 1, lines(text))
            }
        }
    }

    private fun lines(text: String): Int {
        val results = mutableListOf<TextLayoutResult>()
        compose.onNodeWithText(text, useUnmergedTree = true).assertIsDisplayed()
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(results) }
        return results.single().lineCount
    }

    private fun show(filter: HistoryFilter, weekStart: WeekStart = WeekStart.DEFAULT): StateRestorationTester = StateRestorationTester(compose).also { tester ->
        val dark = InstrumentationRegistry.getArguments().getString("evidenceTheme") == "dark"
        tester.setContent { LogGymTheme(darkTheme = dark) { RangeDialog(filter.from, filter.to, weekStart, onDismiss = { dismissed++ }) { a, b -> applied = a to b } } }
    }

    @Test fun opensWithTheCurrentRangeKeepsItAndApplies() {
        val tester = show(filter)
        assertHeadline("15 dez. 2026", "20 dez. 2026"); capture("calendario")
        compose.onNodeWithTag("history-range-headline").assert(hasAnyDescendant(hasText("Início")))
        // Alternar para digitação e recriar mantém a seleção.
        compose.onNode(hasClickAction() and modeToggle).performClick()
        assertHeadline("15 dez. 2026", "20 dez. 2026"); capture("digitacao")
        tester.emulateSavedInstanceStateRestore()
        assertHeadline("15 dez. 2026", "20 dez. 2026")
        val window = compose.onNodeWithTag("history-range").getBoundsInRoot()
        assertTrue("botão cortado pela janela", compose.onNodeWithText("Aplicar").getBoundsInRoot().right <= window.right)
        compose.onNodeWithText("Aplicar").assertIsDisplayed().performClick()
        assertEquals(from to to, applied)
    }

    @Test fun aSingleDayIsBothStartAndEnd() {
        show(HistoryFilter(HistoryPeriod.CUSTOM, from, null))
        assertHeadline("15 dez. 2026", "Não escolhido")
        compose.onNodeWithText("Aplicar").performClick()
        assertEquals(from to from, applied)
    }

    /** Nas Estatísticas, o período termina no máximo hoje. */
    @Test fun daysAfterTheLatestAreRejected() {
        compose.setContent { LogGymTheme { RangeDialog(from, null, WeekStart.DEFAULT, latest = to, onDismiss = {}) { a, b -> applied = a to b } } }
        compose.onNode(hasClickAction() and modeToggle).performClick()
        val end = compose.onAllNodes(hasSetTextAction() and hasAnyAncestor(hasTestTag("history-range")))[1]
        end.performTextInput("21122026"); assertHeadline("15 dez. 2026", "Não escolhido")
        end.performTextClearance(); end.performTextInput("20122026"); assertHeadline("15 dez. 2026", "20 dez. 2026")
        compose.onNodeWithText("Aplicar").performClick(); assertEquals(from to to, applied)
    }

    @Test fun nothingChosenCannotBeAppliedAndCancelKeepsTheFilter() {
        show(HistoryFilter())
        assertEquals(2, compose.onAllNodesWithText("Não escolhido", useUnmergedTree = true).fetchSemanticsNodes().size)
        compose.onNodeWithText("Aplicar").assertIsNotEnabled()
        compose.onNodeWithText("Cancelar").assertIsDisplayed().performClick()
        assertEquals(1, dismissed); assertNull(applied)
    }

    /** UX-FB-31: o Material tira o primeiro dia da região do idioma; conferido no aparelho, que usa as próprias tabelas. */
    @Test fun localeOfThePickerStartsOnTheChosenDayAndStaysInPortuguese() {
        WeekStart.entries.forEach { start ->
            val locale = rangeLocale(start)
            assertEquals(start.day, java.time.temporal.WeekFields.of(locale).firstDayOfWeek)
            assertEquals("pt", locale.language)
            assertEquals("dezembro", java.time.Month.DECEMBER.getDisplayName(java.time.format.TextStyle.FULL_STANDALONE, locale).lowercase())
            assertEquals("dd/MM/y", android.text.format.DateFormat.getBestDateTimePattern(locale, "yMMdd"))
        }
    }

    private fun assertHeadline(start: String, end: String) {
        compose.waitForIdle()
        listOf(start, end).forEach { compose.onNode(hasText(it) and hasAnyAncestor(hasTestTag("history-range-headline")), useUnmergedTree = true).assertIsDisplayed() }
    }

    private fun capture(name: String) {
        val label = InstrumentationRegistry.getArguments().getString("evidenceTheme") ?: return
        compose.waitForIdle()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val configuration = instrumentation.targetContext.resources.configuration
        val dir = File(instrumentation.targetContext.getExternalFilesDir(null), "s21-evidence").apply { mkdirs() }
        File(dir, "periodo-$name-$label-${configuration.screenWidthDp}-${configuration.fontScale}.png").outputStream().use {
            assertTrue(requireNotNull(instrumentation.uiAutomation.takeScreenshot()).compress(Bitmap.CompressFormat.PNG, 100, it))
        }
    }
}
