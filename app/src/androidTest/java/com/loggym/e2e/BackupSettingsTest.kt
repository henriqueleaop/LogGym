package com.loggym.e2e

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.core.app.ActivityOptionsCompat
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.loggym.domain.backup.*
import com.loggym.ui.settings.BackupSection
import com.loggym.ui.theme.LogGymTheme
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith

/** Contratos reais do SAF; registry controlado evita depender de um provider/idioma específico. */
@RunWith(AndroidJUnit4::class)
class BackupSettingsTest {
    @get:Rule val compose = createComposeRule()
    private val state = mutableStateOf(BackupState())
    private var mode: BackupMode? = null
    private var format: BackupFileFormat? = null
    private var confirmed: String? = null
    private var cancelled = false
    private var delivered: Pair<String, String?>? = null
    private var imported: String? = null
    private var request = 0
    private var intent: Intent? = null
    private val registry = object : ActivityResultRegistry() {
        override fun <I, O> onLaunch(requestCode: Int, contract: ActivityResultContract<I, O>, input: I, options: ActivityOptionsCompat?) {
            request = requestCode
            intent = contract.createIntent(ApplicationProvider.getApplicationContext<Context>(), input)
        }
    }
    @Before fun setup() {
        compose.setContent {
            CompositionLocalProvider(LocalActivityResultRegistryOwner provides object : ActivityResultRegistryOwner {
                override val activityResultRegistry = registry
            }) {
                LogGymTheme(darkTheme = true) { Column {
                    BackupSection(state.value, true, { m, f -> mode = m; format = f }, { t, uri -> delivered = t to uri },
                        { imported = it }, { confirmed = it }, { cancelled = true })
                } }
            }
        }
    }
    @Test fun exportOffersTwoModesThenUsesCreateDocumentAndAcceptsCancellation() {
        compose.onNodeWithText("Exportar backup").performClick()
        compose.onNodeWithText("Completo").assertIsSelected()
        // UX-FB-72: a explicação espera o toque no "i", que não muda a escolha; o aviso de segurança fica à vista.
        compose.onNodeWithText("Tudo, inclusive histórico e treino em andamento.").assertDoesNotExist()
        compose.onNodeWithTag("info-Sem histórico", useUnmergedTree = true).performClick()
        compose.waitForNode("Planos, exercícios e configurações."); compose.onNodeWithText("Completo").assertIsSelected()
        compose.onNodeWithTag("info-Sem histórico", useUnmergedTree = true).performClick()
        compose.waitUntil(5000) { compose.onAllNodesWithTag("tooltip").fetchSemanticsNodes().isEmpty() }
        compose.onNodeWithText("Este arquivo não está criptografado. Quem tiver acesso a ele poderá ler seus dados.").assertExists()
        compose.onNodeWithText("Sem histórico").performClick().assertIsSelected(); assertNull("escolher não exporta", mode)
        compose.onNodeWithText("Exportar").performClick()
        assertEquals(BackupMode.WITHOUT_HISTORY, mode); assertEquals("padrão do manual", BackupFileFormat.LOGGYM, format)
        compose.runOnIdle { state.value = BackupState(BackupStep.DESTINATION, "token", "teste.loggym") }
        compose.waitUntil(5000) { intent != null }
        assertEquals(Intent.ACTION_CREATE_DOCUMENT, intent!!.action)
        assertEquals("teste.loggym", intent!!.getStringExtra(Intent.EXTRA_TITLE)); assertEquals("application/octet-stream", intent!!.type)
        compose.runOnIdle { registry.dispatchResult(request, Activity.RESULT_CANCELED, null) }
        assertEquals("token" to null, delivered)
    }
    @Test fun textFormatReachesThePickerAndIsNotRememberedForTheNextExport() {
        compose.onNodeWithText("Exportar backup").performClick()
        compose.onNodeWithText(".txt").performScrollTo().performClick()
        compose.onNodeWithText(".txt").assertIsSelected(); compose.onNodeWithText(".loggym").assertIsNotSelected()
        compose.onNodeWithText("Exportar").performClick()
        assertEquals(BackupMode.FULL, mode); assertEquals(BackupFileFormat.TXT, format)
        compose.runOnIdle { state.value = BackupState(BackupStep.DESTINATION, "token", "teste.txt", format = BackupFileFormat.TXT) }
        compose.waitUntil(5000) { intent != null }
        assertEquals("teste.txt", intent!!.getStringExtra(Intent.EXTRA_TITLE)); assertEquals("text/plain", intent!!.type)
        compose.runOnIdle { registry.dispatchResult(request, Activity.RESULT_OK, Intent().setData(Uri.parse("content://a/teste.txt"))); state.value = BackupState() }
        assertEquals("token" to "content://a/teste.txt", delivered)
        compose.onNodeWithText("Exportar backup").performClick()
        compose.onNodeWithText(".loggym").assertIsSelected()
        // Cancelar tem o próprio lugar e não exporta.
        mode = null; compose.onNodeWithText("Cancelar").performClick()
        compose.onNodeWithText("Tipo do arquivo").assertDoesNotExist(); assertNull(mode)
    }
    @Test fun informationIsAvailableOnDemandAndDoesNotStartAnOperation() {
        val explanation = hasText("Completo: tudo", substring = true)
        val warning = "Este arquivo não está criptografado. Quem tiver acesso a ele poderá ler seus dados."
        compose.onNode(explanation).assertDoesNotExist()
        compose.onNodeWithText(warning).assertDoesNotExist()
        compose.onNodeWithContentDescription("Sobre backup e restauração").performClick()
        compose.waitUntil(5000) { compose.onAllNodes(explanation).fetchSemanticsNodes().isNotEmpty() }
        compose.onNode(hasText(warning, substring = true)).assertExists()
        assertNull(mode); assertNull(confirmed); assertNull(intent)
        compose.onNodeWithContentDescription("Fechar explicação: Backup").performClick()
        compose.waitUntil(5000) { compose.onAllNodesWithTag("tooltip").fetchSemanticsNodes().isEmpty() }
        compose.onNode(explanation).assertDoesNotExist()
        compose.onNode(hasText(warning, substring = true)).assertDoesNotExist()
        compose.onNodeWithText("Exportar backup").assertIsEnabled()
    }
    @Test fun importUsesOpenDocumentAndDoesNotConfirmBeforeExplicitAction() {
        compose.onNodeWithText("Importar backup").performClick()
        assertEquals(Intent.ACTION_OPEN_DOCUMENT, intent!!.action)
        compose.runOnIdle { registry.dispatchResult(request, Activity.RESULT_OK, Intent().setData(Uri.parse("content://provider/backup"))) }
        assertEquals("content://provider/backup", imported)
        compose.runOnIdle { state.value = BackupState(BackupStep.PREVIEW, "preview", summary = BackupSummary("preview", BackupMode.WITHOUT_HISTORY, 1000, 2, 1, 1, 0, 0, false)) }
        compose.onNodeWithText("O histórico e o treino em andamento atuais serão removidos.").assertExists()
        assertNull(confirmed)
        compose.onNodeWithText("Substituir dados").performClick()
        assertEquals("preview", confirmed)
    }
    /** UX-FB-77: a falha diz o que houve e o que fazer, num bloco que a pessoa pode fechar. */
    @Test fun eachFailureHasItsOwnNoticeAndCanBeDismissed() {
        for ((error, texts) in mapOf(BackupFailure.OPERATION to ("Backup não concluído" to "Confira se o arquivo é um backup do LogGym"),
            BackupFailure.ROLLED_BACK to ("Backup não restaurado" to "Seus dados continuam como estavam."),
            BackupFailure.INCOMPATIBLE_VERSION to ("Versão incompatível" to "Atualize o LogGym"))) {
            compose.runOnIdle { state.value = BackupState(BackupStep.ERROR, error = error) }
            compose.onNodeWithTag("backup-error").assertIsDisplayed()
            compose.onNode(hasText(texts.first) and hasText(texts.second, substring = true)).assertIsDisplayed(); capture("60-falha-${error.name}")
        }
        compose.onNodeWithText("Importar backup").assertIsEnabled()
        compose.onNodeWithContentDescription("Fechar aviso").performClick(); assertTrue(cancelled)
    }
    private fun capture(name: String) {
        if (androidx.test.platform.app.InstrumentationRegistry.getArguments().getString("evidenceTheme") == null) return
        compose.waitForIdle()
        val instrumentation = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation()
        val dir = java.io.File(instrumentation.targetContext.getExternalFilesDir(null), "s18-evidence/backup-${instrumentation.targetContext.resources.configuration.fontScale}").apply { mkdirs() }
        java.io.File(dir, "$name.png").outputStream().use { instrumentation.uiAutomation.takeScreenshot().compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
    }
    @Test fun processingDisablesActionsAndPreviewCanBeCancelledWithoutMutation() {
        compose.runOnIdle { state.value = BackupState(BackupStep.WRITING) }
        compose.onNodeWithText("Exportar backup").assertIsNotEnabled()
        compose.onNodeWithText("Importar backup").assertIsNotEnabled()
        compose.runOnIdle { state.value = BackupState(BackupStep.PREVIEW, "p", summary = BackupSummary("p", BackupMode.FULL, 1000, 2, 1, 1, 3, 8, true)) }
        compose.onNodeWithText("Inclui treino em andamento.").assertExists()
        compose.onNodeWithText("Cancelar").performClick()
        assertTrue(cancelled); assertNull(confirmed)
    }
}
