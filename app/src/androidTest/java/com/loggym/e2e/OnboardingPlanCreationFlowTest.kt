package com.loggym.e2e

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.loggym.MainActivity
import com.loggym.domain.model.InputRules
import com.loggym.domain.repository.SessionRepository
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import javax.inject.Inject

/**
 * Critério de pronto da Sprint 1 (docs/projeto/SPRINTS.md), no dispositivo:
 * um plano personalizado é criado do zero e iniciado pela home, e os exercícios nativos
 * não podem ser editados nem excluídos.
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class OnboardingPlanCreationFlowTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 2)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Inject
    lateinit var sessionRepository: SessionRepository

    @Before
    fun setUp() = hiltRule.inject()

    @Test
    fun planoPersonalizadoCriadoDoZeroEIniciadoPelaHome() {
        // Onboarding com aviso de saúde (RF-03, RF-06, RF-147).
        waitFor("Escolha seu plano")
        waitFor("O LogGym não substitui a orientação de um profissional de educação física ou de saúde.")
        click("Pular")

        // Nativos: com edição e sem exclusão (RF-223, RF-19), com observação do usuário (RF-133).
        waitFor("Nenhum plano ativo")
        composeRule.onNodeWithTag("tab-plans").assertIsDisplayed().performClick().assertIsSelected()
        composeRule.waitUntil(15_000) {
            composeRule.onAllNodes(hasTestTag("plans-subtab-exercises")).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("plans-subtab-exercises").performClick().assertIsSelected()
        // O exercício pai da busca traz a variação encontrada; criada sem mudanças, ela é a do catálogo.
        typeInto("stiff")
        composeRule.hideKeyboard()
        composeRule.openBase("Levantamento terra")
        composeRule.awaitTag("base-create-variation")
        composeRule.onNodeWithTag("base-create-variation").performScrollTo().performClick()
        composeRule.awaitTag("exercise-variation")
        composeRule.chooseOption("exercise-variation", "variation-type-stiff")
        composeRule.onNodeWithTag("exercise-equipment").performScrollTo().assertTextContains("Barra")
        // Dentro de cada grupo, os equipamentos seguem a ordem alfabética; "Dois halteres" já está nos sugeridos.
        composeRule.onNodeWithTag("exercise-equipment").performClick(); composeRule.awaitTag("exercise-equipment-option-none")
        val free = listOf("Anilha ou peso extra", "Barra W", "Um halter", "Kettlebell").map { composeRule.onNode(hasText(it) and hasClickAction()).fetchSemanticsNode().positionInRoot.y }
        assertEquals(free.sorted(), free)
        click("Cancelar")
        click("Salvar")
        click("Stiff")
        waitFor("Exercício nativo")
        waitFor("Minha observação")
        waitFor("Editar exercício")
        assertAbsent("Excluir exercício")
        click("Fechar")
        composeRule.pressBackWhenWindowFocused()
        composeRule.awaitTag("exercise-library-list")
        composeRule.pressBackWhenWindowFocused()
        // Primeiro Voltar pode apenas fechar o IME da busca; a aba é o retorno explícito à raiz.
        composeRule.waitUntil(15_000) {
            composeRule.onAllNodes(hasTestTag("tab-home") and isEnabled()).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("tab-home").assertIsDisplayed().performClick().assertIsSelected()

        // Sem plano ativo, a home direciona para planos (RF-07). Plano criado do zero (RF-23, RF-24).
        click("Ir para planos")
        click("Novo plano")
        typeInto("Meu ABC")
        click("Criar")

        // Editor: ativar, criar divisão e adicionar exercício com o padrão (RF-31, RF-41, RF-46, RF-143).
        click("Ativar este plano")
        waitFor("Plano ativo")
        click("Adicionar divisão")
        typeInto("Treino A")
        click("Salvar")
        waitFor("Treino A")
        click("Adicionar exercício")
        composeRule.addExercise("agachamento livre", "Agachamento") {
            composeRule.assertVariation("Agachamento livre", null, "Variação nova, com histórico próprio")
        }
        waitFor("3 × 8–12 · 1:30")

        // Home: inicia o treino da divisão criada (RF-58).
        composeRule.pressBackWhenWindowFocused()
        waitFor("Usar um plano pronto")
        composeRule.pressBackWhenWindowFocused()
        waitFor("Meu ABC")
        click("Iniciar")

        val draft = runBlocking { withTimeout(10_000) { sessionRepository.observeDraft().first { it != null } } }!!
        assertEquals("Meu ABC", draft.planName)
        assertEquals("Treino A", draft.workoutName)
        val exercise = draft.exercises.single()
        assertEquals("Agachamento livre", exercise.name)
        assertEquals(InputRules.DEFAULT_TARGET, exercise.target)
        assertEquals(InputRules.DEFAULT_TARGET.targetSets, exercise.sets.size)
    }

    /** Texto visível ou descrição de acessibilidade (ícones e FABs). */
    private fun waitFor(text: String) = composeRule.waitForNode(text)

    private fun click(text: String) = composeRule.clickNode(text)

    private fun typeInto(text: String) {
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodes(hasSetTextAction()).onFirst().performTextInput(text)
        composeRule.waitForIdle()
    }

    private fun assertAbsent(text: String) {
        assertEquals("\"$text\" não deveria aparecer", 0, composeRule.onAllNodes(hasText(text)).fetchSemanticsNodes().size)
    }
}
