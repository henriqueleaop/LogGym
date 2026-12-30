package com.loggym.e2e

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.core.app.ActivityOptionsCompat
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.loggym.domain.backup.BackupFileFormat
import com.loggym.domain.backup.BackupMode
import com.loggym.domain.backup.auto.*
import com.loggym.ui.settings.AutoBackupScreen
import com.loggym.ui.settings.AutoBackupViewModel
import com.loggym.ui.theme.LogGymTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith

/** S19: a tela, o seletor do sistema (por registry controlado) e as decisões pedidas à pessoa. */
@RunWith(AndroidJUnit4::class)
class AutoBackupScreenTest {
    @get:Rule val compose = createComposeRule()

    private class FakeController : AutoBackupController {
        val state = MutableStateFlow(AutoBackupState())
        var forced: AutoBackupStatus? = null
        var choice = DestinationChoice.ADOPTED
        var result = ManualBackupResult.WRITTEN
        val calls = mutableListOf<String>()
        private val revision = BackupRevision(1, 1, 0, "")
        private val ready = DeviceConditions(connected = true, unmetered = true, charging = true)
        override val overview = state.map { AutoBackupOverview(it, forced ?: AutoBackupStatusRules.of(it, revision, false, ready)) }
        override suspend fun configure(change: (AutoBackupConfig) -> AutoBackupConfig) {
            state.update { AutoBackupRules.reconfigure(it, change(it.config), revision) }
        }
        override suspend fun chooseDestination(kind: DestinationKind, uri: String, enable: Boolean, format: BackupFileFormat): DestinationChoice {
            calls += "$kind $uri $enable"
            if (choice == DestinationChoice.ADOPTED) configure { it.copy(format = format, enabled = it.enabled || enable, destination = AutoBackupDestination(kind, uri, "Meus backups",
                if (kind == DestinationKind.FILE) "Google Drive" else "", remote = kind == DestinationKind.FILE)) }
            return choice
        }
        override suspend fun reconnect(uri: String): DestinationChoice {
            calls += "reconnect $uri"
            if (choice == DestinationChoice.ADOPTED) state.update { AutoBackupRules.reconnected(it, it.config.destination!!.copy(uri = uri), revision) }
            return choice
        }
        override suspend fun backupNow(): ManualBackupResult {
            calls += "now"
            if (result == ManualBackupResult.WRITTEN) state.update { it.copy(published = revision, publishedMode = it.config.mode, lastSuccessAt = 1_767_268_800_000) }
            return result
        }
        override suspend fun confirmRestored(): ManualBackupResult { calls += "confirm"; state.update { it.copy(confirmRestored = false) }; return backupNow() }
        override suspend fun replaceExisting(): ManualBackupResult { calls += "replace"; state.update { it.copy(failure = null) }; return backupNow() }
    }

    private val controller = FakeController()
    private val config get() = controller.state.value.config
    private var request = 0
    private var intent: Intent? = null
    private val registry = object : ActivityResultRegistry() {
        override fun <I, O> onLaunch(requestCode: Int, contract: ActivityResultContract<I, O>, input: I, options: ActivityOptionsCompat?) {
            request = requestCode
            intent = contract.createIntent(ApplicationProvider.getApplicationContext<Context>(), input)
        }
    }
    private fun open() {
        val viewModel = AutoBackupViewModel(controller)
        compose.setContent {
            CompositionLocalProvider(LocalActivityResultRegistryOwner provides object : ActivityResultRegistryOwner {
                override val activityResultRegistry = registry
            }) { LogGymTheme(darkTheme = false) { AutoBackupScreen(onBack = {}, viewModel = viewModel) } }
        }
        compose.waitForNode("Destino")
    }
    private fun pick(uri: String?) = compose.runOnIdle {
        if (uri == null) registry.dispatchResult(request, Activity.RESULT_CANCELED, null)
        else registry.dispatchResult(request, Activity.RESULT_OK, Intent().setData(Uri.parse(uri)))
    }
    private fun switch() = compose.onNodeWithTag("auto-backup-enabled").performScrollTo()
    private fun withDestination(kind: DestinationKind = DestinationKind.FOLDER, enabled: Boolean = true) {
        controller.state.value = AutoBackupState(AutoBackupConfig(enabled = enabled, destination = AutoBackupDestination(kind, "content://a", "Meus backups",
            if (kind == DestinationKind.FILE) "Google Drive" else "", remote = kind == DestinationKind.FILE)))
    }

    @Test fun enablingWithoutDestinationAsksForOneAndCancellingChangesNothing() {
        open()
        switch().assertIsOff().performClick()
        compose.clickNode("Cancelar"); switch().assertIsOff(); assertNull(intent)

        switch().performClick(); compose.onNodeWithText("Em uma pasta").performClick()
        compose.runOnIdle { assertEquals(Intent.ACTION_OPEN_DOCUMENT_TREE, intent!!.action) }
        pick(null); switch().assertIsOff()
        assertEquals(AutoBackupState(), controller.state.value); assertTrue(controller.calls.isEmpty())

        switch().performClick(); compose.onNodeWithText("Em uma pasta").performClick(); pick("content://pasta")
        compose.waitUntil(5_000) { config.enabled }
        switch().assertIsOn(); compose.waitForNode("Meus backups")
    }

    @Test fun singleFileUsesTheTextFormatByDefaultAndHidesFolderOptions() {
        open()
        compose.clickNode("Escolher destino"); compose.onNodeWithText("Em um arquivo único").performClick()
        compose.runOnIdle {
            assertEquals(Intent.ACTION_CREATE_DOCUMENT, intent!!.action)
            assertEquals("text/plain", intent!!.type)
            assertEquals("LogGym-backup.txt", intent!!.getStringExtra(Intent.EXTRA_TITLE))
        }
        pick("content://drive/1"); compose.waitForNode("Arquivo único · Google Drive")
        assertFalse("escolher o destino não liga sozinho", config.enabled)
        compose.onNodeWithText("Cópias anteriores").assertDoesNotExist()
        compose.onNodeWithTag("auto-backup-unmetered").performScrollTo().performClick()
        compose.waitUntil(5_000) { config.unmeteredOnly }
    }

    @Test fun folderFormatIsAppliedAtOnceAndPreviewsTheFinalName() {
        withDestination(); open()
        compose.onNodeWithTag("auto-backup-full-name", useUnmergedTree = true).assertTextEquals("LogGym-backup.txt")
        compose.onNodeWithText(".loggym").performScrollTo().performClick()
        compose.waitUntil(5_000) { config.format == BackupFileFormat.LOGGYM }
        compose.onNodeWithTag("auto-backup-full-name", useUnmergedTree = true).assertTextEquals("LogGym-backup.loggym")
        assertTrue(controller.state.value.republish); assertNull(intent)
        compose.clickNode("Alterar nome"); compose.onNode(hasText(".loggym") and hasAnyAncestor(isDialog()), useUnmergedTree = true).assertExists()
    }

    /** Em arquivo único, tipo e destino mudam juntos: fechar o seletor ou errar a extensão mantém tudo. */
    @Test fun singleFileFormatNeedsANewFile() {
        controller.state.value = AutoBackupState(AutoBackupConfig(enabled = true, format = BackupFileFormat.LOGGYM,
            destination = AutoBackupDestination(DestinationKind.FILE, "content://a", "Meus treinos.loggym", "Google Drive", remote = true)))
        val before = controller.state.value; open()
        fun ask() { compose.onNodeWithText(".txt").performScrollTo().performClick(); compose.waitForIdle() }
        ask()
        compose.runOnIdle { assertEquals("Meus treinos.txt", intent!!.getStringExtra(Intent.EXTRA_TITLE)); assertEquals("text/plain", intent!!.type) }
        pick(null); assertEquals(before, controller.state.value)
        controller.choice = DestinationChoice.WRONG_EXTENSION; ask(); pick("content://b")
        compose.waitUntil(5_000) { compose.onAllNodesWithText("O nome do arquivo precisa terminar", substring = true).fetchSemanticsNodes().isNotEmpty() }; assertEquals(before, controller.state.value)
        controller.choice = DestinationChoice.ADOPTED; ask(); pick("content://b")
        compose.waitUntil(5_000) { config.format == BackupFileFormat.TXT }
        assertEquals("content://b", config.destination!!.uri); assertTrue(config.enabled); assertTrue(controller.state.value.republish)
    }

    @Test fun refusedDestinationExplainsAndKeepsEverything() {
        controller.choice = DestinationChoice.REFUSED; open()
        switch().performClick(); compose.onNodeWithText("Em uma pasta").performClick(); pick("content://pasta")
        compose.waitForNode("Este destino não permite gravar e atualizar o backup. Nada foi alterado. Escolha outro.")
        switch().assertIsOff(); assertEquals(AutoBackupState(), controller.state.value)
    }

    /** UX-FB-44: abre um arquivo que já existe, em vez de criar outro, e explica o problema sem expor o destino. */
    @Test fun reconnectingAsksForTheSameFileAndKeepsTheOptions() {
        withDestination(DestinationKind.FILE)
        val problem = AutoBackupProblem(1_767_268_800_000, AutoBackupStep.ACCESS, AutoBackupFailure.DESTINATION_MISSING, "FileNotFoundException", true, "1.0.0")
        controller.state.update { it.copy(failure = AutoBackupFailure.UNAVAILABLE, problem = problem) }; open()
        compose.waitForNode("Google Drive não respondeu. O destino continua escolhido, e uma nova tentativa será feita automaticamente.")
        compose.onNodeWithTag("auto-backup-problem").performScrollTo().performClick()
        compose.onNodeWithTag("auto-backup-problem-text").assertTextContains("FileNotFoundException", substring = true)
        compose.onNodeWithTag("auto-backup-problem-text").assertTextContains("Permissão guardada pelo Android: sim", substring = true)
        compose.onNodeWithTag("auto-backup-problem-copy").performClick()
        controller.choice = DestinationChoice.DIFFERENT_FILE
        compose.onNodeWithTag("auto-backup-reconnect").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(Intent.ACTION_OPEN_DOCUMENT, intent!!.action) }
        pick("content://outro"); compose.waitForNode("O arquivo escolhido não é o backup que estava em uso. Nada foi alterado.")
        controller.choice = DestinationChoice.ADOPTED; val before = config
        compose.onNodeWithTag("auto-backup-reconnect").performScrollTo().performClick(); pick("content://b")
        compose.waitUntil(5_000) { config.destination!!.uri == "content://b" }
        assertEquals(before.copy(destination = before.destination!!.copy(uri = "content://b")), config)
        compose.waitUntil(5_000) { compose.onAllNodesWithTag("auto-backup-reconnect").fetchSemanticsNodes().isEmpty() }
    }

    @Test fun everyOptionIsAppliedImmediately() {
        withDestination(); open()
        compose.onNodeWithText("6 h").assertDoesNotExist()
        compose.onNodeWithText("Em intervalos").performScrollTo().performClick()
        compose.waitUntil(5_000) { config.frequency == AutoBackupFrequency.PERIODIC }
        compose.onNodeWithContentDescription("A cada 6 horas").performScrollTo().performClick()
        compose.waitUntil(5_000) { config.intervalHours == 6 }
        compose.onNodeWithText("Sem histórico").performScrollTo().performClick()
        compose.waitUntil(5_000) { config.mode == BackupMode.WITHOUT_HISTORY }
        compose.onNodeWithText("7").performScrollTo().performClick()
        compose.waitUntil(5_000) { config.previousCopies == 7 }
        compose.onNodeWithTag("auto-backup-charging").performScrollTo().performClick()
        compose.waitUntil(5_000) { config.chargingOnly }
        compose.onNodeWithTag("auto-backup-unmetered").assertDoesNotExist()
        switch().performClick(); compose.waitUntil(5_000) { !config.enabled }
        assertNotNull("desligar conserva o destino", config.destination)
    }

    /** UX-FB-72: explicação só ao tocar no "i", sem acionar a linha; o que envolve segurança ou apagar arquivos fica à vista. */
    @Test fun explanationsWaitForATapWhileWarningsStayVisible() {
        withDestination(); open()
        compose.onNodeWithText("O arquivo não é criptografado. Quem tiver acesso ao destino poderá ler tudo.").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("As mais antigas são apagadas ao passar do limite.").performScrollTo().assertIsDisplayed()
        val before = config
        mapOf("Gravar automaticamente" to "Grava um arquivo de backup", "A cada alteração" to "Alterações seguidas são reunidas",
            "Em intervalos" to "O Android pode adiar", "Completo" to "Tudo, inclusive histórico", "Sem histórico" to "Planos, exercícios e configurações.",
            "Tipo do arquivo" to "O atual segue a regra das cópias anteriores.", "Só com o aparelho carregando" to "Não vale para").forEach { (subject, text) ->
            val explanation = hasText(text, substring = true)
            compose.onNode(explanation).assertDoesNotExist()
            val info = compose.onNodeWithTag("info-$subject", useUnmergedTree = true)
            info.performScrollTo().performClick()
            compose.waitUntil(5_000) { compose.onAllNodes(explanation).fetchSemanticsNodes().isNotEmpty() }
            info.performClick()
            compose.waitUntil(5_000) { compose.onAllNodesWithTag("tooltip").fetchSemanticsNodes().isEmpty() }
        }
        assertEquals("ler a explicação não muda a opção", before, config); assertTrue(controller.calls.isEmpty())
    }

    @Test fun fileNameIsValidatedBeforeSaving() {
        withDestination(); open()
        compose.clickNode("Alterar nome")
        val field = compose.onNodeWithTag("auto-backup-name")
        field.performTextReplacement("a/b")
        compose.onNodeWithText("Salvar").assertIsNotEnabled()
        field.performTextReplacement("Treinos.loggym"); compose.onNodeWithText("Salvar").performClick()
        compose.waitUntil(5_000) { config.fileName == "Treinos" }
        compose.waitForNode("Treinos.txt")
    }

    @Test fun manualBackupWorksWhileDisabledAndReportsTheOutcome() {
        withDestination(enabled = false); open()
        compose.waitForNode("Desligado"); compose.clickNode("Fazer backup agora")
        compose.waitForNode("Arquivo gravado no destino."); compose.onNodeWithText("Última gravação:", substring = true).assertExists()
        controller.result = ManualBackupResult.INVALID_INPUT; compose.clickNode("Fazer backup agora")
        compose.waitForNode("Há um valor inválido no treino em andamento. Corrija e tente novamente.")
        compose.onNodeWithText("Arquivo gravado no destino.").assertDoesNotExist()
    }

    @Test fun restoredDataIsSentOnlyAfterConfirmation() {
        withDestination(); controller.state.update { it.copy(confirmRestored = true) }; open()
        compose.onNodeWithText("Fazer backup agora").assertDoesNotExist(); assertTrue(controller.calls.isEmpty())
        compose.clickNode("Gravar dados atuais")
        compose.waitUntil(5_000) { controller.calls == listOf("confirm", "now") }
    }

    @Test fun replacingAnExistingFileNeedsConfirmationAndTellsWhatHappensToIt() {
        withDestination(); controller.state.update { it.copy(failure = AutoBackupFailure.NAME_TAKEN, config = it.config.copy(previousCopies = 0)) }; open()
        compose.clickNode("Substituir arquivo")
        compose.onNodeWithText("será apagado", substring = true).assertExists()
        compose.onNodeWithText("Cancelar").performClick(); assertTrue(controller.calls.isEmpty())
        compose.clickNode("Substituir arquivo"); compose.onNode(hasText("Substituir arquivo") and hasAnyAncestor(isDialog())).performClick()
        compose.waitUntil(5_000) { controller.calls == listOf("replace", "now") }
    }

    @Test fun controlsAreReachableAndSpokenWithTheirState() {
        withDestination(DestinationKind.FILE); open()
        val node = compose.onNodeWithTag("auto-backup-enabled").fetchSemanticsNode()
        assertEquals(ToggleableState.On, node.config[SemanticsProperties.ToggleableState])
        assertNotNull(compose.onNodeWithTag("auto-backup-status").fetchSemanticsNode().config.getOrNull(SemanticsProperties.LiveRegion))
        val density = node.layoutInfo.density.density
        val actions = compose.onAllNodes(hasClickAction() and hasAnyAncestor(hasScrollAction()))
        actions.fetchSemanticsNodes().forEachIndexed { index, item ->
            actions[index].performScrollTo()
            assertTrue("${item.config}", item.touchBoundsInRoot.height / density >= 47.5f)
        }
    }
}

private fun <T> androidx.compose.ui.semantics.SemanticsConfiguration.getOrNull(key: androidx.compose.ui.semantics.SemanticsPropertyKey<T>): T? =
    getOrElseNullable(key) { null }
