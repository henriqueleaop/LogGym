package com.loggym.e2e

import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.loggym.MainActivity
import com.loggym.domain.model.ThemeMode
import com.loggym.domain.model.TrackingType
import com.loggym.domain.repository.*
import dagger.hilt.android.testing.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import javax.inject.Inject

@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class PrescriptionClearAndPrefillFlowTest {
    @get:Rule(order = 0) val hilt = HiltAndroidRule(this)
    @get:Rule(order = 2) val compose = createAndroidComposeRule<MainActivity>()
    @Inject lateinit var plans: PlanRepository
    @Inject lateinit var sessions: SessionRepository
    @Inject lateinit var preferences: UserPreferencesRepository
    @Before fun setup() { hilt.inject() }

    @Test fun prescribeCreateClearRecoverAndDisableNextPrefill() {
        click("Criar plano personalizado")
        click("Novo plano"); type("Plano S4"); click("Criar")
        click("Ativar este plano")
        click("Adicionar divisão"); type("Misto S4"); click("Salvar")
        click("Adicionar exercício"); type("agachamento livre"); compose.hideKeyboard()
        compose.openBase("Agachamento", "exercise-picker-list"); compose.defineTarget()
        click("Fixas")
        // O número fixo começa no máximo da faixa.
        compose.onNodeWithTag("target-reps-12").assertIsSelected()
        compose.onNodeWithTag("target-reps-10").performClick().assertIsSelected()
        compose.typeTarget("target-rest", "37")
        compose.onNodeWithTag("target-rest-more").performScrollTo().performClick()
        compose.onNodeWithTag("target-rest").assertTextEquals("52")
        compose.onNodeWithTag("target-rest-less").performClick(); compose.hideKeyboard()
        compose.onNodeWithTag("variation-confirm").performClick()
        waitFor("3 × 10 · 0:37")
        click("Adicionar exercício"); type("busca cancelada")
        click("Cadastrar exercício"); click("Cancelar")
        compose.onNodeWithText("busca cancelada").assertExists()
        click("Cadastrar exercício")
        compose.onNodeWithText("Nome").performTextInput("Prancha S4")
        compose.chooseOption("exercise-tracking", "exercise-tracking-${TrackingType.TIME.key}")
        compose.onNodeWithTag("exercise-tracking").assertTextContains("Tempo (seg.)")
        compose.activityRule.scenario.recreate()
        waitFor("Prancha S4")
        compose.onNodeWithTag("exercise-tracking").assertTextContains("Tempo (seg.)")
        click("Salvar")
        waitFor("Prancha S4")
        assertEquals(1, runBlocking { plans.observeActivePlan().first()!!.workouts.single().exercises.size })
        // O exercício recém-cadastrado já abre escolhido.
        compose.defineTarget()
        compose.typeTarget("target-rest", "37")
        compose.hideKeyboard(); compose.onNodeWithTag("variation-confirm").performClick(); waitFor("3 × 0:30 · 0:37")
        compose.waitUntil(10_000) { compose.onAllNodesWithTag("variation-sheet").fetchSemanticsNodes().isEmpty() }
        compose.pressBackWhenWindowFocused(); waitFor("Usar um plano pronto"); compose.pressBackWhenWindowFocused(); click("Iniciar")
        openSet(1, "Agachamento livre")
        typeIn("Carga da série 1, em kg", "0"); typeIn("Repetições da série 1", "0")
        runBlocking { preferences.setThemeMode(ThemeMode.DARK) }
        // A troca de tema não perde o rascunho da folha.
        compose.onNodeWithContentDescription("Carga da série 1, em kg").assertTextEquals("0")
        compose.onNodeWithContentDescription("Repetições da série 1").assertTextEquals("0")
        click("Concluir série")
        openSet(1, "Prancha S4")
        typeIn("Duração da série 1, em segundos", "45")
        click("Concluir série")
        compose.waitUntil(10_000) {
            runBlocking { sessions.observeDraft().first()?.exercises?.sumOf { ex -> ex.sets.count { it.isCompleted } } == 2 }
        }
        val before = runBlocking { sessions.observeDraft().first()!! }
        click("Mais opções de Agachamento livre"); click("Limpar exercício"); click("Cancelar")
        assertEquals(before.exercises[0].sets, runBlocking { sessions.observeDraft().first()!!.exercises[0].sets })
        click("Mais opções de Agachamento livre"); click("Limpar exercício"); click("Limpar")
        compose.waitUntil(10_000) { runBlocking { sessions.observeDraft().first()!!.exercises[0].sets.none { it.isCompleted } } }
        val cleared = runBlocking { sessions.observeDraft().first()!! }
        assertEquals(before.restTimer, cleared.restTimer)
        assertEquals(before.exercises[1], cleared.exercises[1])
        assertEquals(before.exercises[0].sets.map { it.id }, cleared.exercises[0].sets.map { it.id })
        click("Voltar e salvar"); click("Retomar")
        assertEquals(cleared, runBlocking { sessions.observeDraft().first()!! })
        click("Finalizar"); click("Finalizar"); click("Concluir")
        click("Histórico"); compose.openHistorySession("Misto S4"); compose.waitForDescriptionPart("Duração: 45 s")
        androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK); androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK); click("Configurações")
        click("Tema"); click("Claro"); click("Usar valores do último treino")
        compose.waitUntil(10_000) { runBlocking { !preferences.settings.first().prefillEnabled } }
        androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK); click("Iniciar")
        compose.waitUntil(10_000) { runBlocking { sessions.observeDraft().first() != null } }
        val next = runBlocking { sessions.observeDraft().first()!! }
        assertTrue(next.exercises.flatMap { it.sets }.all { it.weightKg == null && it.reps == null && it.durationSeconds == null && !it.isCompleted })
    }

    private fun waitFor(text: String) = compose.waitForNode(text)
    private fun click(text: String) = compose.clickNode(text)
    private fun type(text: String) { compose.onAllNodes(hasSetTextAction()).onFirst().performTextInput(text); compose.waitForIdle() }
    private fun openSet(index: Int, exercise: String) = compose.openSetTile(index, exercise)
    private fun typeIn(description: String, value: String) = compose.typeInField(description, value)
}
