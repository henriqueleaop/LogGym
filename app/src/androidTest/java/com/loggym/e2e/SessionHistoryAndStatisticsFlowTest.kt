package com.loggym.e2e

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.loggym.MainActivity
import com.loggym.domain.model.TrackingType
import com.loggym.domain.repository.*
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import java.io.File
import javax.inject.Inject

/** Fluxo real de navegação e Room: prescrever, executar parcialmente e consultar snapshots. */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class SessionHistoryAndStatisticsFlowTest {
    @get:Rule(order = 0) val hilt = HiltAndroidRule(this)
    @get:Rule(order = 2) val compose = createAndroidComposeRule<MainActivity>()
    @Inject lateinit var exercises: ExerciseRepository
    @Inject lateinit var sessions: SessionRepository

    @Before fun setup() {
        hilt.inject()
        // A recuperação inicial deve liberar a UI antes de preparar dados do cenário.
        waitFor("Escolha seu plano")
        // Cadastro por tempo já é coberto pelo TimedExerciseFlowTest; aqui reutilizamos a biblioteca.
        runBlocking { exercises.createCustom(ExerciseDraft("Prancha S3", trackingType = TrackingType.TIME)) }
    }

    @Test fun onboardingMixedPartialSessionHistoryAndReadOnlyDetail() {
        click("Criar plano personalizado")
        compose.waitUntil(10_000) { compose.onAllNodesWithTag("root-navigation").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("tab-plans").assertIsSelected()
        compose.pressBackWhenWindowFocused()
        compose.onNodeWithTag("tab-home").assertIsSelected()
        click("Estatísticas")
        waitFor("Sua evolução começa aqui")
        // UX-FB-46: sem treino concluído não há abas; elas aparecem quando há o que mostrar.
        assertTrue(compose.onAllNodesWithTag("statistics-tab-GENERAL").fetchSemanticsNodes().isEmpty())
        click("Ir para o Início")
        compose.onNodeWithTag("tab-home").assertIsSelected()
        click("Estatísticas")
        waitFor("Sua evolução começa aqui")
        // RF-169: sem sessões finalizadas, o resumo não exibe zeros no lugar do estado vazio.
        assertTrue(compose.onAllNodesWithTag("history-summary").fetchSemanticsNodes().isEmpty())
        click("Histórico")
        waitFor("Nenhum treino ainda")
        assertTrue(compose.onAllNodesWithTag("history-summary").fetchSemanticsNodes().isEmpty())
        compose.pressBackWhenWindowFocused()
        compose.onNodeWithTag("tab-home").assertIsSelected()
        click("Planos")
        waitFor("Monte seu primeiro plano")
        click("Novo plano")
        type("Meu plano S3")
        click("Criar")
        click("Ativar este plano")
        click("Adicionar divisão")
        type("Treino misto S3")
        click("Salvar")
        click("Adicionar exercício")
        compose.addExercise("agachamento livre", "Agachamento")
        click("Adicionar exercício")
        compose.addExercise("Prancha", "Prancha S3")
        waitFor("3 × 0:30 · 1:30")
        compose.pressBackWhenWindowFocused()
        waitFor("Usar um plano pronto")
        compose.onNodeWithTag("tab-plans").assertIsSelected()
        compose.pressBackWhenWindowFocused()
        compose.onNodeWithTag("tab-home").assertIsSelected()
        click("Iniciar")
        openSet(1, "Agachamento livre")
        typeIn("Carga da série 1, em kg", "0"); typeIn("Repetições da série 1", "0")
        click("Concluir série")
        openSet(1, "Prancha S3")
        typeIn("Duração da série 1, em segundos", "45")
        click("Concluir série")
        // Sem duração, concluir pela folha gera série incompleta (S16: o toque no bloco inicia o cronômetro).
        openSet(2, "Prancha S3")
        click("Concluir série")
        compose.waitUntil(10_000) { runBlocking { sessions.observeDraft().first()?.completedSetCount == 3 } }
        click("Finalizar")
        waitFor("3 séries não concluídas serão excluídas.")
        waitFor("1 série será salva com campos vazios.")
        click("Cancelar")
        assertNotNull(runBlocking { sessions.observeDraft().first() })
        click("Finalizar")
        click("Finalizar")
        // UX-FB-42: três das seis séries foram feitas; as outras não são registradas.
        waitFor("Treino concluído"); compose.onNodeWithTag("summary-sets").assert(hasText("3")); click("Concluir")
        click("Estatísticas")
        // RF-169: resumo geral migrado para a aba Estatísticas, calculado só com a sessão finalizada.
        waitFor("Resumo")
        compose.onNodeWithTag("history-summary-total").assert(hasText("1"))
        compose.onNodeWithTag("history-summary-7").assert(hasText("1"))
        compose.onNodeWithTag("history-summary-30").assert(hasText("1"))
        compose.onNodeWithTag("history-summary-last").assert(hasText("Último: Treino misto S3", substring = true))
        click("Histórico")
        waitFor("Treino misto S3")
        assertTrue(compose.onAllNodesWithTag("history-summary").fetchSemanticsNodes().isEmpty())
        compose.openHistorySession("Treino misto S3")
        waitFor("Detalhes do treino")
        compose.waitForDescriptionPart("Carga: 0 kg, Repetições: 0")
        compose.waitForDescriptionPart("Duração: 45 s")
        compose.waitForDescriptionPart("Duração: não informada")
        waitFor("3 × 0:30 · Descanso 1:30")
        assertEquals(0, compose.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().size)
        val session = runBlocking { sessions.observeSession(sessions.observeHistory().first().single().id).first()!! }
        assertEquals(3, session.completedSetCount)
        assertEquals(2, session.exercises[1].sets.size)
        assertNull(runBlocking { sessions.observeDraft().first() })
        val output = File(InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null), "s3-preview")
        output.mkdirs()
        File(output, "history-detail.png").outputStream().use {
            compose.onRoot().captureToImage().asAndroidBitmap().compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    private fun waitFor(text: String) = compose.waitForNode(text)
    private fun click(text: String) = compose.clickNode(text)
    private fun type(text: String) { compose.onAllNodes(hasSetTextAction()).onFirst().performTextInput(text); compose.waitForIdle() }
    private fun openSet(index: Int, exercise: String) = compose.openSetTile(index, exercise)
    private fun typeIn(description: String, value: String) = compose.typeInField(description, value)
}
