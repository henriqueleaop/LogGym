package com.loggym.e2e

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.loggym.domain.model.WeekStart
import com.loggym.ui.components.DateFilterChip
import com.loggym.ui.components.DateRangeDialog
import com.loggym.ui.components.DateWheels
import com.loggym.ui.components.SingleDateDialog
import com.loggym.ui.components.rangeLabel
import com.loggym.ui.theme.LogGymTheme
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import java.io.File
import java.time.LocalDate

/** RF-268 a RF-270: seletor de datas único, com calendário, rodas e limpeza. */
@RunWith(AndroidJUnit4::class)
class DateDialogTest {
    @get:Rule val compose = createComposeRule()
    private val today = LocalDate.of(2026, 12, 25)
    private fun day(day: Int, month: Int = 12, year: Int = 2026) = LocalDate.of(year, month, day)
    /** O filtro da tela que abriu o seletor. */
    private var filter by mutableStateOf<Pair<LocalDate, LocalDate>?>(null)
    private var cleared = 0
    private var dismissed = 0

    private fun range(from: LocalDate? = null, to: LocalDate? = null, latest: LocalDate? = null, weekStart: WeekStart = WeekStart.SUNDAY,
        scale: Float? = null): StateRestorationTester {
        filter = if (from != null && to != null) from to to else null
        return show(scale) { DateRangeDialog(filter?.first, filter?.second, today, weekStart, latest, { dismissed++ }, { cleared++; filter = null }) { a, b -> filter = a to b } }
    }

    private fun show(scale: Float? = null, content: @Composable () -> Unit) = StateRestorationTester(compose).also { tester ->
        val dark = InstrumentationRegistry.getArguments().getString("evidenceTheme") == "dark"
        tester.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, scale ?: density.fontScale)) { LogGymTheme(darkTheme = dark, content = content) }
        }
    }

    private fun tap(day: LocalDate) = compose.onNodeWithTag("date-day-$day").scrollIfNeeded().performClick()
    private fun toggle() = compose.onNodeWithTag("calendar-title").scrollIfNeeded().performClick()
    private fun title(text: String) = compose.onNodeWithTag("calendar-title").assert(hasText(text))
    /** A descrição é a mesma nos dois formatos do campo, lado a lado ou em linha. */
    private fun field(tag: String, day: LocalDate?) = compose.onNodeWithTag(tag).assert(hasContentDescription((if (tag == "date-start") "Início: " else "Fim: ") +
        (day?.let(java.time.format.DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM 'de' yyyy", java.util.Locale.forLanguageTag("pt-BR"))::format) ?: "Não escolhido")))
    private fun described(day: LocalDate, text: String) = compose.onNodeWithTag("date-day-$day").assert(hasContentDescription(text, substring = true))
    private fun apply() = compose.onNodeWithTag("date-apply").performClick()

    @Test fun twoTapsApplyARangeAcrossWeeks() {
        range(); title("Dezembro 2026")
        field("date-start", null).assertIsSelected(); compose.onNodeWithTag("date-end").assertIsNotEnabled()
        compose.onNodeWithTag("date-apply").assertIsNotEnabled(); compose.onNodeWithTag("date-clear").assertIsNotEnabled()
        tap(day(8)); field("date-start", day(8)); compose.onNodeWithTag("date-end").assertIsSelected()
        tap(day(16)); field("date-end", day(16))
        described(day(8), "terça-feira, 8 de dezembro de 2026, início do período"); described(day(12), "no período"); described(day(16), "fim do período")
        described(today, "hoje"); capture("intervalo")
        assertNull("marcar não é aplicar", filter)
        apply(); assertEquals(day(8) to day(16), filter)
    }

    /** A faixa é contínua, reta nas quebras de semana e arredondada só no início e no fim. */
    @Test fun theBandIsRoundedOnlyAtTheEnds() {
        range(day(8), day(16), scale = 1f)
        val band = color(day(9), 0.5f, 0.2f)
        fun edge(day: Int, x: Float) = color(this.day(day), x, 0.12f)
        for (middle in listOf(9, 10, 11, 12, 13, 14, 15)) { assertEquals("$middle", band, edge(middle, 0.02f)); assertEquals("$middle", band, edge(middle, 0.98f)) }
        assertEquals(band, edge(8, 0.98f)); assertNotEquals(band, edge(8, 0.02f))
        assertEquals(band, edge(16, 0.02f)); assertNotEquals(band, edge(16, 0.98f))
        assertNotEquals(band, edge(7, 0.98f)); assertNotEquals(band, edge(17, 0.02f))
    }

    private fun color(day: LocalDate, x: Float, y: Float): androidx.compose.ui.graphics.Color {
        val map = compose.onNodeWithTag("date-day-$day").scrollIfNeeded().captureToImage().toPixelMap()
        return map[(x * (map.width - 1)).toInt(), (y * (map.height - 1)).toInt()]
    }

    @Test fun opensWithTheAppliedRangeAndSurvivesRecreation() {
        val tester = range(day(20, 3, 2024), day(2, 4, 2024))
        title("Março 2024"); field("date-start", day(20, 3, 2024)); field("date-end", day(2, 4, 2024))
        compose.onNodeWithTag("date-outside-${day(2, 4, 2024)}").assertExists()
        compose.onNodeWithTag("date-end").performClick(); title("Abril 2024")
        tap(day(5, 4, 2024)); toggle()
        tester.emulateSavedInstanceStateRestore()
        field("date-end", day(5, 4, 2024)).assertIsSelected(); wheel("wheel-month", "abril"); toggle(); title("Abril 2024")
        apply(); assertEquals(day(20, 3, 2024) to day(5, 4, 2024), filter)
    }

    @Test fun arrowsAndNeighbourDaysChangeTheMonth() {
        range(weekStart = WeekStart.MONDAY)
        compose.onNodeWithTag("calendar-previous").performClick(); title("Novembro 2026")
        compose.onNodeWithTag("calendar-next").performClick(); compose.onNodeWithTag("calendar-next").performClick(); title("Janeiro 2027")
        compose.onNodeWithTag("date-outside-${day(31)}").scrollIfNeeded().performClick(); title("Dezembro 2026"); described(day(31), "início do período")
        compose.onNodeWithTag("date-pages").performTouchInput { swipeLeft() }; title("Janeiro 2027")
    }

    @Test fun theWeekStartsOnTheChosenDay() {
        var start by mutableStateOf(WeekStart.SUNDAY)
        show(1f) { DateRangeDialog(null, null, today, start, null, {}, {}) { _, _ -> } }
        // 1º/12/2026 é uma terça-feira.
        for ((choice, column) in listOf(WeekStart.SUNDAY to 2, WeekStart.MONDAY to 1, WeekStart.SATURDAY to 3)) {
            compose.runOnIdle { start = choice }
            val cell = compose.onNodeWithTag("date-day-${day(1)}").getUnclippedBoundsInRoot(); val pages = compose.onNodeWithTag("date-pages").getUnclippedBoundsInRoot()
            assertEquals("$choice", column, ((cell.left - pages.left) / (cell.right - cell.left)).let { Math.round(it) })
        }
    }

    @Test fun wheelsReachAnOldDateAndGoBackToTheCalendar() {
        range(day(8), day(16)); toggle(); capture("rodas")
        compose.onNodeWithTag("date-pages").assertDoesNotExist(); compose.onNodeWithTag("calendar-previous").assertDoesNotExist()
        wheel("wheel-day", "8"); wheel("wheel-month", "dezembro"); wheel("wheel-year", "2026")
        spin("wheel-year", 2019); spin("wheel-month", 2); spin("wheel-day", 3)
        title("Fevereiro 2019"); field("date-start", day(3, 2, 2019)); field("date-end", day(16))
        toggle(); title("Fevereiro 2019"); described(day(3, 2, 2019), "início do período")
        apply(); assertEquals(day(3, 2, 2019) to day(16), filter)
    }

    /** O gesto de verdade, e não só a ação de acessibilidade. */
    @Test fun wheelsFollowTheFinger() {
        range(day(8), day(16)); toggle()
        compose.onNodeWithTag("wheel-month").scrollIfNeeded().performTouchInput { swipe(center, center + androidx.compose.ui.geometry.Offset(0f, 64.dp.toPx() + viewConfiguration.touchSlop), 1_000) }
        compose.waitForIdle(); wheel("wheel-month", "novembro"); field("date-start", day(8, 11))
        compose.onNodeWithTag("wheel-year").performTouchInput { click(androidx.compose.ui.geometry.Offset(centerX, height / 6f)) }
        compose.waitForIdle(); wheel("wheel-year", "2025"); field("date-start", day(8, 11, 2025))
    }

    /** Depois de DEZ vem JAN, sem mudar o ano; com limite no ano, a roda para nele. */
    @Test fun fullWheelsGoAround() {
        range(day(31), day(31), latest = day(31, 10, 2027)); toggle()
        fun next(tag: String) { compose.onNodeWithTag(tag).scrollIfNeeded().performTouchInput { click(androidx.compose.ui.geometry.Offset(centerX, height * 5 / 6f)) }; compose.waitForIdle() }
        next("wheel-month"); wheel("wheel-month", "janeiro"); wheel("wheel-year", "2026"); next("wheel-day"); wheel("wheel-day", "1"); wheel("wheel-month", "janeiro")
        spin("wheel-month", 10); spin("wheel-year", 2027); limits("wheel-month", 1, 10); next("wheel-month"); wheel("wheel-month", "outubro")
        next("wheel-year"); wheel("wheel-year", "2027")
    }

    @Test fun wheelsAdjustDaysThatDoNotExist() {
        range(day(31, 1, 2024), day(16)); toggle()
        spin("wheel-month", 2); wheel("wheel-day", "29"); spin("wheel-year", 2023); wheel("wheel-day", "28")
        field("date-start", day(28, 2, 2023))
    }

    @Test fun anInvertedRangeIsExplainedAndCannotBeApplied() {
        range(day(8), day(16)); toggle(); spin("wheel-day", 20)
        compose.onNodeWithTag("date-error").assert(hasText("O fim não pode ser antes do início.")); compose.onNodeWithTag("date-apply").assertIsNotEnabled(); capture("invertido")
        spin("wheel-month", 11); compose.onNodeWithTag("date-error").assertDoesNotExist()
        apply(); assertEquals(day(20, 11) to day(16), filter)
    }

    /** Nas Estatísticas, o período termina no máximo hoje. */
    @Test fun nothingAfterTheLatestDateCanBeChosen() {
        range(day(8, 6), day(20), latest = day(20))
        compose.onNodeWithTag("date-end").performClick(); title("Dezembro 2026"); compose.onNodeWithTag("calendar-next").assertIsNotEnabled()
        compose.onNodeWithTag("date-day-${day(21)}").assertIsNotEnabled().scrollIfNeeded().performClick(); field("date-end", day(20))
        toggle(); limits("wheel-year", 1900, 2026); limits("wheel-month", 1, 12); limits("wheel-day", 1, 20)
        spin("wheel-year", 2025); limits("wheel-day", 1, 31); spin("wheel-day", 31); spin("wheel-year", 2026); wheel("wheel-day", "20")
        apply(); assertEquals(day(8, 6) to day(20), filter)
    }

    /** Limpar tira o filtro na hora, sem outra confirmação, e a janela continua aberta para uma nova escolha. */
    @Test fun clearRemovesTheAppliedRangeAtOnce() {
        range(day(8), day(16)); toggle(); compose.onNodeWithTag("date-clear").assertIsEnabled().performClick()
        assertNull(filter); assertEquals(1, cleared); assertEquals(0, dismissed)
        field("date-start", null).assertIsSelected(); field("date-end", null); compose.onNodeWithTag("date-pages").assertExists()
        compose.onNodeWithTag("date-apply").assertIsNotEnabled(); compose.onNodeWithTag("date-clear").assertIsNotEnabled(); capture("limpo")
        compose.onNodeWithTag("date-cancel").assert(hasText("Fechar")).performClick(); assertEquals(1, dismissed); assertNull(filter)
        tap(day(3)); compose.onNodeWithTag("date-cancel").assert(hasText("Cancelar")); apply(); assertEquals(day(3) to day(3), filter)
    }

    @Test fun clearingAChoiceThatWasNeverAppliedDoesNotTouchTheScreen() {
        range(); tap(day(8)); compose.onNodeWithTag("date-clear").performClick()
        assertEquals(0, cleared); field("date-start", null); compose.onNodeWithTag("date-cancel").assert(hasText("Cancelar"))
    }

    @Test fun cancelKeepsTheAppliedRange() {
        range(day(8), day(16)); tap(day(3)); compose.onNodeWithTag("date-cancel").performClick()
        assertEquals(day(8) to day(16), filter); assertEquals(1, dismissed); assertEquals(0, cleared)
    }

    @Test fun aSingleDateCanBeChosenAndClearedOnlyWhenOptional() {
        var chosen by mutableStateOf<LocalDate?>(day(8)); var optional by mutableStateOf(false)
        show { key(optional) { SingleDateDialog(chosen, today, WeekStart.MONDAY, onDismiss = {}, onClear = if (optional) ({ chosen = null }) else null) { chosen = it } } }
        compose.onNodeWithTag("date-clear").assertDoesNotExist(); compose.onNodeWithTag("date-start").assertDoesNotExist()
        compose.onNodeWithTag("date-fields").assert(hasAnyDescendant(hasText("ter., 8 de dez."))); capture("data-unica")
        tap(day(10)); apply(); assertEquals(day(10), chosen)
        compose.runOnIdle { optional = true }
        compose.onNodeWithTag("date-clear").performClick(); assertNull(chosen); compose.onNodeWithTag("date-apply").assertIsNotEnabled()
    }

    /** UX-FB-28: as datas não quebram no meio de uma palavra e os botões continuam na janela. */
    @Test fun fitsEveryWidthAndFontSize() {
        var scale by mutableStateOf(1f)
        show { CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, scale)) { DateRangeDialog(day(20, 9), day(30, 9), today, WeekStart.SUNDAY, null, {}, {}) { _, _ -> } } }
        for (value in listOf(1f, 1.3f, 1.6f, 2f)) {
            compose.runOnIdle { scale = value }; compose.waitForIdle(); var checked = 0
            for (word in listOf("dom., 20 de set.", "qua., 30 de set.", "20 set. 2026", "30 set. 2026")) {
                if (compose.onAllNodesWithText(word, useUnmergedTree = true).fetchSemanticsNodes().isEmpty()) continue
                checked++
                val layout = mutableListOf<TextLayoutResult>()
                compose.onNodeWithText(word, useUnmergedTree = true).performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layout) }
                val text = layout.single()
                if (!word.contains(" de ")) assertEquals("$word em $value", 1, text.lineCount)
                for (line in 0 until text.lineCount - 1) assertEquals("$word em $value", ' ', word[text.getLineEnd(line) - 1])
            }
            assertEquals(2, checked)
            val window = compose.onNodeWithTag("date-dialog").getBoundsInRoot()
            for (tag in listOf("date-clear", "date-cancel", "date-apply")) compose.onNodeWithTag(tag).assertIsDisplayed().getBoundsInRoot().let {
                assertTrue("$tag em $value", it.left >= window.left && it.right <= window.right && it.bottom <= window.bottom)
            }
        }
    }

    /** O "X" só remove o filtro; o resto do campo abre o seletor. */
    @Test fun theFieldHasSeparateTargetsToOpenAndToClear() {
        var opened = 0; var scale by mutableStateOf(1f); filter = day(8) to day(18)
        show { CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, scale)) { Box(Modifier.width(280.dp)) {
            DateFilterChip("campo", "Período", filter?.let { rangeLabel(it.first, it.second) }, { opened++ }) { filter = null }
        } } }
        for (value in listOf(1f, 2f)) {
            compose.runOnIdle { scale = value; filter = day(8) to day(18) }
            compose.onNodeWithTag("campo").assert(hasText("08/12/26 a 18/12/26")).assertHeightIsAtLeast(48.dp).performTouchInput { click(centerLeft + androidx.compose.ui.geometry.Offset(8f, 0f)) }
            compose.onNodeWithTag("campo-clear").assert(hasContentDescription("Remover filtro de data")).assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp).performClick()
            assertNull(filter); compose.onNodeWithTag("campo-clear").assertDoesNotExist(); compose.onNodeWithTag("campo").assert(hasText("Período"))
        }
        assertEquals("o X não abre o seletor", 2, opened)
        compose.runOnIdle { filter = day(8) to day(8) }; compose.onNodeWithTag("campo").assert(hasText("08/12/26"))
    }

    /** No calendário do Histórico, o intervalo vai do primeiro mês com treino até o atual. */
    @Test fun monthWheelsRespectBothLimits() {
        var month by mutableStateOf(day(1))
        show { DateWheels(month, day(1, 10, 2025), day(31), withDay = false) { month = it } }
        compose.onNodeWithTag("wheel-day").assertDoesNotExist(); limits("wheel-year", 2025, 2026); limits("wheel-month", 1, 12)
        spin("wheel-year", 2025); limits("wheel-month", 10, 12); wheel("wheel-month", "dezembro"); spin("wheel-month", 10); assertEquals(day(1, 10, 2025), month)
        spin("wheel-year", 2026); wheel("wheel-month", "outubro"); assertEquals(day(1, 10), month)
    }

    private fun spin(tag: String, value: Int) {
        compose.onNodeWithTag(tag).performSemanticsAction(SemanticsActions.SetProgress) { it(value.toFloat()) }; compose.waitForIdle()
    }
    private fun wheel(tag: String, value: String) = compose.onNodeWithTag(tag).assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, value))
    private fun limits(tag: String, first: Int, last: Int) =
        assertEquals(tag, first.toFloat()..last.toFloat(), compose.onNodeWithTag(tag).fetchSemanticsNode().config[SemanticsProperties.ProgressBarRangeInfo].range)

    private fun capture(name: String) {
        val label = InstrumentationRegistry.getArguments().getString("evidenceTheme") ?: return
        compose.waitForIdle()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val configuration = instrumentation.targetContext.resources.configuration
        val dir = File(instrumentation.targetContext.getExternalFilesDir(null), "datas-evidence").apply { mkdirs() }
        File(dir, "$name-$label-${configuration.screenWidthDp}-${configuration.fontScale}.png").outputStream().use {
            assertTrue(requireNotNull(instrumentation.uiAutomation.takeScreenshot()).compress(Bitmap.CompressFormat.PNG, 100, it))
        }
    }
}
