package com.loggym.e2e

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.loggym.MainActivity
import com.loggym.domain.backup.*
import com.loggym.domain.model.ThemeMode
import com.loggym.domain.model.TrackingType
import com.loggym.domain.repository.*
import dagger.hilt.android.testing.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds

@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class RootNavigationTest {
    @get:Rule(order = 0) val hilt = HiltAndroidRule(this)
    @get:Rule(order = 1) val compose = createAndroidComposeRule<MainActivity>()
    @Inject lateinit var plans: PlanRepository
    @Inject lateinit var backup: BackupRepository
    @Inject lateinit var exercises: ExerciseRepository
    @Inject lateinit var preferences: UserPreferencesRepository
    @Before fun setup() {
        hilt.inject()
        compose.waitUntil(15000) {
            if (compose.onAllNodesWithText("Pular por enquanto").fetchSemanticsNodes().isEmpty()) {
                val lists = compose.onAllNodes(hasScrollAction())
                repeat(lists.fetchSemanticsNodes().size) { index ->
                    runCatching { lists[index].performScrollToNode(hasText("Pular por enquanto")) }
                }
            }
            compose.onAllNodesWithText("Pular por enquanto").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Pular por enquanto").performScrollTo().assertIsDisplayed().performClick()
        awaitTab("home")
    }
    private fun awaitTab(tab: String) {
        compose.waitUntil(10000) { compose.onAllNodesWithTag("tab-$tab").fetchSemanticsNodes().isNotEmpty() }
    }
    private fun tab(tab: String) {
        awaitTab(tab)
        compose.onNodeWithTag("tab-$tab").performClick()
        compose.onNodeWithTag("tab-$tab").assertIsSelected()
    }
    private fun subtab(section: String) {
        compose.waitUntil(10000) { compose.onAllNodesWithTag("plans-subtab-$section").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("plans-subtab-$section").performClick()
        compose.onNodeWithTag("plans-subtab-$section").assertIsSelected()
    }
    private fun back() = compose.pressBackWhenWindowFocused()
    @Test fun rootsDoNotAccumulateAndInternalDestinationsHideTheBar() {
        runBlocking { plans.createPlan("Plano S7") }
        assertTrue(compose.onAllNodesWithTag("tab-exercises").fetchSemanticsNodes().isEmpty())
        for (name in listOf("plans", "statistics", "history", "settings")) {
            tab(name); tab(name)
            back()
            compose.onNodeWithTag("tab-home").assertIsSelected()
        }
        tab("plans")
        compose.onNodeWithTag("plans-subtab-plans").assertIsSelected()
        compose.onNodeWithText("Plano S7").performClick()
        compose.onNodeWithTag("root-navigation").assertDoesNotExist()
        back()
        compose.onNodeWithTag("tab-plans").assertIsSelected()
        back()
        compose.onNodeWithTag("tab-home").assertIsSelected()
    }
    @Test fun libraryQueryFilterSurviveTabsBackAndRecreation() {
        tab("plans"); subtab("exercises")
        compose.onNode(hasSetTextAction()).performTextReplacement("supino")
        androidx.test.espresso.Espresso.closeSoftKeyboard()
        compose.waitUntil(10000) { compose.onAllNodesWithTag("root-navigation").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("tab-plans").assertIsSelected()
        compose.onNodeWithTag("plans-subtab-exercises").assertIsSelected()
        compose.onNodeWithTag("muscle-filter-row").performScrollToNode(hasTestTag("muscle-filter-chest"))
        compose.onNodeWithTag("muscle-filter-chest").performClick()
        subtab("plans"); subtab("exercises")
        compose.onNode(hasSetTextAction()).assertTextContains("supino")
        assertChestSelected()
        tab("statistics"); tab("plans")
        compose.onNodeWithTag("plans-subtab-exercises").assertIsSelected()
        compose.onNode(hasSetTextAction()).assertTextContains("supino")
        assertChestSelected()
        compose.activityRule.scenario.recreate()
        awaitTab("plans")
        compose.onNodeWithTag("tab-plans").assertIsSelected()
        compose.onNodeWithTag("plans-subtab-exercises").assertIsSelected()
        compose.onNode(hasSetTextAction()).assertTextContains("supino")
        assertChestSelected()
        back()
        compose.onNodeWithTag("tab-home").assertIsSelected()
        tab("plans")
        compose.onNodeWithTag("plans-subtab-exercises").assertIsSelected()
        compose.onNode(hasSetTextAction()).assertTextContains("supino")
        assertChestSelected()
    }
    @Test fun libraryScrollSurvivesTabSwitchAndActivityRecreation() {
        tab("plans"); subtab("exercises")
        fun loaded() = compose.waitUntil(10000) {
            compose.onAllNodes(hasTestTag("muscle-filter-row")).fetchSemanticsNodes().isNotEmpty()
        }
        fun position() = compose.onNodeWithTag("exercise-library-list").fetchSemanticsNode()
            .config[androidx.compose.ui.semantics.SemanticsProperties.VerticalScrollAxisRange].value()
        loaded()
        // Com busca ativa a posição também precisa sobreviver; a busca nova é que volta ao começo.
        compose.onNode(hasSetTextAction()).performTextReplacement("a")
        androidx.test.espresso.Espresso.closeSoftKeyboard()
        compose.waitForIdle()
        compose.onNodeWithTag("exercise-library-list").performScrollToIndex(20)
        val expected = position()
        assertTrue(expected > 0f)
        subtab("plans"); subtab("exercises"); loaded()
        assertEquals(expected, position(), 1f)
        tab("statistics"); tab("plans"); loaded()
        compose.onNodeWithTag("plans-subtab-exercises").assertIsSelected()
        assertEquals(expected, position(), 1f)
        compose.activityRule.scenario.recreate()
        awaitTab("plans"); loaded()
        compose.onNodeWithTag("plans-subtab-exercises").assertIsSelected()
        assertEquals(expected, position(), 1f)
    }
    @Test fun libraryUsesSharedCreationAndPreservesQueryAfterCancelSaveAndRecreation() {
        runBlocking { preferences.setThemeMode(ThemeMode.DARK) }
        tab("plans"); subtab("exercises")
        compose.onNode(hasSetTextAction()).performClick().performTextReplacement("supino")
        androidx.test.espresso.Espresso.closeSoftKeyboard()
        compose.waitUntil(10000) { compose.onAllNodesWithTag("root-navigation").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("tab-plans").assertIsSelected()
        compose.onNodeWithTag("plans-subtab-exercises").assertIsSelected()
        click("Novo exercício")
        compose.onNodeWithTag("root-navigation").assertDoesNotExist()
        compose.onNodeWithText("Nome").performTextInput("Cancelado S7")
        click("Cancelar"); click("Continuar editando")
        compose.onNodeWithText("Nome").assertTextContains("Cancelado S7")
        click("Cancelar"); click("Descartar")
        compose.onNodeWithTag("tab-plans").assertIsSelected()
        compose.onNodeWithTag("plans-subtab-exercises").assertIsSelected()
        compose.onNode(hasSetTextAction()).assertTextContains("supino")
        assertTrue(runBlocking { exercises.observeAll().first().none { it.name == "Cancelado S7" } })
        click("Novo exercício")
        compose.onNodeWithText("Nome").performTextInput("Prancha compartilhada S7")
        compose.chooseOption("exercise-tracking", "exercise-tracking-${TrackingType.TIME.key}")
        compose.activityRule.scenario.recreate()
        compose.onNodeWithText("Nome").assertTextContains("Prancha compartilhada S7")
        click("Salvar")
        awaitTab("plans")
        compose.onNodeWithTag("tab-plans").assertIsSelected()
        compose.onNodeWithTag("plans-subtab-exercises").assertIsSelected()
        compose.onNode(hasSetTextAction()).assertTextContains("supino")
        val created = runBlocking { exercises.observeAll().first().filter { it.name == "Prancha compartilhada S7" } }
        assertEquals(1, created.size)
        assertEquals(TrackingType.TIME, created.single().trackingType)
        compose.onNode(hasSetTextAction()).performClick().performTextReplacement("")
        androidx.test.espresso.Espresso.closeSoftKeyboard()
        compose.waitUntil(10000) { compose.onAllNodesWithTag("root-navigation").fetchSemanticsNodes().isNotEmpty() }
        runBlocking { preferences.setThemeMode(ThemeMode.LIGHT) }
        tab("home"); tab("plans")
        compose.activityRule.scenario.recreate()
        awaitTab("plans")
        compose.onNodeWithTag("plans-subtab-exercises").assertIsSelected()
        compose.waitUntil(15000) {
            runCatching { compose.onNodeWithTag("exercise-library-list").performScrollToNode(hasText("Prancha compartilhada S7")) }
            compose.onAllNodesWithText("Prancha compartilhada S7").fetchSemanticsNodes().isNotEmpty()
        }
        val fabTop = compose.onAllNodesWithContentDescription("Novo exercício").fetchSemanticsNodes().firstOrNull()?.boundsInRoot?.top
        val rowBounds = compose.onNodeWithText("Prancha compartilhada S7").fetchSemanticsNode().boundsInRoot
        if (fabTop != null && rowBounds.bottom > fabTop) {
            val delta = rowBounds.bottom - fabTop + 64f
            compose.onNodeWithTag("exercise-library-list").performTouchInput {
                swipe(
                    start = androidx.compose.ui.geometry.Offset(left + 24f, bottom - 24f),
                    end = androidx.compose.ui.geometry.Offset(left + 24f, (bottom - 24f - delta).coerceAtLeast(top)),
                )
            }
        }
        compose.onNodeWithText("Prancha compartilhada S7").assertIsDisplayed().performClick()
        compose.awaitTag("exercise-base-list")
        compose.onNodeWithTag("root-navigation").assertDoesNotExist()
        compose.onNodeWithContentDescription("Editar Prancha compartilhada S7").performClick()
        compose.onNodeWithText("Nome").performTextReplacement("Prancha editada S12")
        click("Salvar")
        compose.waitUntil(10000) {
            runBlocking { exercises.observeAll().first().any { it.name == "Prancha editada S12" } }
        }
        // Salvar volta ao exercício pai, e dele, à biblioteca.
        compose.awaitTag("exercise-base-list"); back(); awaitTab("plans")
        compose.onNode(hasSetTextAction()).assert(SemanticsMatcher.expectValue(
            androidx.compose.ui.semantics.SemanticsProperties.EditableText, androidx.compose.ui.text.AnnotatedString("")))
    }

    @Test fun existingPlanKeepsPickerQueryOnCancelAndSearchesCreatedExerciseOnlyAfterSave() {
        val planId = runBlocking {
            preferences.setThemeMode(ThemeMode.LIGHT)
            plans.createPlan("Editar plano S7").also { plans.addWorkout(it, "Divisão S7") }
        }
        tab("plans"); click("Editar plano S7"); click("Adicionar exercício")
        compose.onNode(hasSetTextAction()).performTextReplacement("busca anterior")
        click("Cadastrar exercício")
        compose.onNodeWithTag("root-navigation").assertDoesNotExist()
        compose.onNodeWithText("Nome").performTextInput("Voltar sem salvar S7")
        compose.onNodeWithContentDescription("Voltar").performClick()
        click("Descartar")
        compose.onNode(hasSetTextAction()).assertTextContains("busca anterior")
        assertTrue(runBlocking { exercises.observeAll().first().none { it.name == "Voltar sem salvar S7" } })
        click("Cadastrar exercício")
        compose.onNodeWithText("Nome").performTextInput("Carga compartilhada S7")
        click("Salvar")
        compose.waitUntil(10000) {
            compose.onAllNodes(hasTestTag("variation-name") and hasText("Carga compartilhada S7"), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(runBlocking { plans.observePlan(planId).first()!!.workouts.single().exercises.isEmpty() })
        click("Usar padrão (3 × 8–12, 1:30)")
        compose.onNodeWithTag("variation-confirm").performClick()
        compose.waitUntil(10000) {
            runBlocking { plans.observePlan(planId).first()!!.workouts.single().exercises.size == 1 }
        }
    }

    private fun assertChestSelected() {
        compose.onNodeWithTag("muscle-filter-row").performScrollToNode(hasTestTag("muscle-filter-chest"))
        compose.onNodeWithTag("muscle-filter-chest").assertIsSelected()
    }

    private fun click(text: String) {
        val match = (hasText(text) or hasContentDescription(text)) and !hasSetTextAction()
        compose.waitUntil(15000) {
            if (compose.onAllNodes(match and hasClickAction() and isEnabled()).fetchSemanticsNodes().isEmpty()) {
                val lists = compose.onAllNodes(hasScrollAction())
                repeat(lists.fetchSemanticsNodes().size) { i -> runCatching { lists[i].performScrollToNode(match) } }
            }
            compose.onAllNodes(match and hasClickAction() and isEnabled()).fetchSemanticsNodes().isNotEmpty()
        }
        val node = compose.onAllNodes(match and hasClickAction() and isEnabled()).onFirst()
        runCatching { node.performScrollTo() }
        node.assertIsDisplayed().performClick()
        compose.waitForIdle()
    }

    @Test fun backupDestinationLocksNavigationAndCancelPreservesContext() {
        tab("plans")
        subtab("exercises")
        compose.onNode(hasSetTextAction()).performTextReplacement("supino")
        androidx.test.espresso.Espresso.closeSoftKeyboard()
        compose.waitUntil(10_000) { compose.onAllNodesWithTag("root-navigation").fetchSemanticsNodes().isNotEmpty() }

        tab("settings")
        click("Exportar backup")
        compose.onNodeWithTag("tab-home").assertIsNotEnabled()
        val host = compose.activity
        compose.onNode(hasText("Exportar") and hasClickAction() and isEnabled())
            .assertIsDisplayed()
            .performClick()

        val destination = runBlocking {
            withTimeout(15.seconds) {
                backup.state.first { it.step == BackupStep.DESTINATION || it.step == BackupStep.ERROR }
            }
        }
        assertEquals(BackupStep.DESTINATION, destination.step)
        assertNotNull(destination.token)

        compose.cancelExternalActivityAndAwaitReturn(host)

        val cancelled = runBlocking {
            withTimeout(15.seconds) {
                backup.state.first { it.step == BackupStep.IDLE || it.step == BackupStep.ERROR }
            }
        }
        assertEquals(BackupStep.IDLE, cancelled.step)
        assertNull(cancelled.token)
        assertNull(cancelled.error)

        awaitTab("settings")
        compose.onNodeWithTag("tab-settings").assertIsSelected()
        compose.onNodeWithTag("tab-home").assertIsEnabled()
        tab("home")
        tab("plans")
        compose.onNodeWithTag("plans-subtab-exercises").assertIsSelected()
        compose.onNode(hasSetTextAction()).assertTextContains("supino")
    }
}
