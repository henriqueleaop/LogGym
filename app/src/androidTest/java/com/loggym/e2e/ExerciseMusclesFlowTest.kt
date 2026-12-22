package com.loggym.e2e

import android.graphics.Bitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.loggym.MainActivity
import com.loggym.domain.logic.SetValues
import com.loggym.domain.model.*
import com.loggym.domain.repository.*
import dagger.hilt.android.testing.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import java.io.File
import java.time.Duration
import javax.inject.Inject

/** S21: grupos personalizados, edição de nativo e participação dos grupos no histórico, pelas telas. */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class ExerciseMusclesFlowTest {
    @get:Rule(order = 0) val hilt = HiltAndroidRule(this)
    @get:Rule(order = 1) val compose = createAndroidComposeRule<MainActivity>()
    @Inject lateinit var plans: PlanRepository
    @Inject lateinit var exercises: ExerciseRepository
    @Inject lateinit var groups: MuscleGroupRepository
    @Inject lateinit var sessions: SessionRepository
    @Inject lateinit var preferences: UserPreferencesRepository
    private val arguments get() = InstrumentationRegistry.getArguments()
    private var pulldown = 0L

    /** Um treino concluído de puxada frontal: 3 × 50 kg × 10. */
    @Before fun setup() {
        hilt.inject(); compose.waitForNode("Bem-vindo ao LogGym")
        runBlocking {
            preferences.setThemeMode(if (arguments.getString("evidenceTheme") == "dark") ThemeMode.DARK else ThemeMode.LIGHT)
            pulldown = exercises.observeAll().first().single { it.name == PULLDOWN }.id
            val plan = plans.createPlan("Plano S21"); plans.setActivePlan(plan)
            val workout = plans.addWorkout(plan, "Costas S21")
            plans.addExerciseToWorkout(workout, pulldown, ExerciseTarget.Repetitions(3, 8, 12, Duration.ofSeconds(60)))
            sessions.startSession(workout)
            val draft = sessions.observeDraft().first()!!
            draft.exercises.single().sets.forEach { sessions.saveSetAndSetCompleted(it.id, SetValues(50.0, 10), true) }
            sessions.finishSession(draft.id)
        }
        compose.clickNode("Pular por enquanto")
    }

    @Test fun nativeIsEditedCountsByFactorAndReturnsToTheOriginal() {
        val original = exercise()
        library()
        openEditor()
        compose.onNodeWithText("Exercício nativo: o que você mudar aqui deixa de acompanhar o catálogo.").assertExists()
        assertTrue(compose.onAllNodesWithTag("exercise-restore").fetchSemanticsNodes().isEmpty())
        capture("01-editor-nativo")
        compose.onNodeWithTag("exercise-primary-back").performScrollTo().assertIsSelected().assertHeightIsAtLeast(48.dp)
        capture("02-participacao")
        val factor = compose.onNodeWithTag("exercise-factor-biceps").performScrollTo()
        factor.assertTextContains("0,5")
        for (bad in listOf("", "1,2", "0,555")) {
            factor.performTextReplacement(bad)
            compose.onNodeWithText("Use de 0 a 1, com até duas casas.").assertIsDisplayed()
            compose.onNodeWithText("Salvar").assertIsNotEnabled()
        }
        capture("03-fator-invalido")
        factor.performTextReplacement("0.25")
        compose.hideKeyboard()
        compose.activityRule.scenario.recreate()
        compose.awaitTag("exercise-factor-biceps")
        compose.onNodeWithTag("exercise-factor-biceps").performScrollTo().assertTextContains("0.25")
        compose.onNodeWithText("Salvar").performClick()
        compose.waitUntil(10_000) { exercise().muscles.contribution(MuscleGroup.BICEPS) == 25 }
        compose.awaitTag("exercise-library-list")
        find(PULLDOWN)
        compose.onNode(hasTestTag("exercise-row-$pulldown") and hasText("Nativo · editado", substring = true)).assertExists()
        capture("04-nativo-editado")

        // 3 × 0,25 séries e 1.500 × 0,25 kg.
        history("Bíceps", "0,75", "375 kg"); capture("05-historico-biceps")
        history("Costas", "3", "1500 kg", "1.500 kg")

        library(); find(PULLDOWN); openEditor()
        compose.onNodeWithTag("exercise-restore").performScrollTo().performClick()
        compose.waitForNode("Restaurar padrão original?"); capture("06-restaurar")
        compose.onNodeWithText("Cancelar", useUnmergedTree = false).let { compose.onAllNodesWithText("Restaurar").onFirst().performClick() }
        compose.waitUntil(10_000) { exercise() == original }
    }

    @Test fun customGroupIsCreatedUsedRenamedArchivedAndProtected() {
        library()
        val open = compose.onNodeWithTag("muscle-groups-open")
        assertTrue(open.fetchSemanticsNode().touchBoundsInRoot.height >= with(compose.density) { 48.dp.toPx() } - 1f)
        open.performClick()
        compose.awaitTag("muscle-groups-list"); capture("07-grupos-vazio")
        compose.onNodeWithContentDescription("Novo grupo").performClick()
        compose.onNodeWithTag("group-name").performTextReplacement("COSTAS")
        compose.onNodeWithText("Já existe um grupo com esse nome.").assertExists()
        compose.onNodeWithText("Salvar").assertIsNotEnabled(); capture("08-nome-repetido")
        compose.onNodeWithTag("group-name").performTextReplacement(" Lombar ")
        compose.activityRule.scenario.recreate()
        compose.awaitTag("group-name")
        compose.onNodeWithText("Salvar").performClick()
        compose.awaitTag("group-menu-Lombar"); capture("09-grupo-criado")
        val id = runBlocking { groups.observeCustom().first().single() }.also { assertEquals("Lombar", it.name) }.id
        leaveGroups()

        // Associa ao nativo pelo editor; o formulário não se perde ao visitar a tela de grupos.
        compose.awaitTag("exercise-library-list"); find(PULLDOWN); openEditor()
        compose.onNodeWithTag("exercise-group-${id.key}").performScrollTo().performClick().assertIsSelected()
        compose.onNodeWithTag("exercise-factor-${id.key}").performScrollTo().assertTextContains("0,5")
        compose.onNodeWithTag("exercise-manage-groups").performScrollTo().performClick()
        compose.awaitTag("group-menu-Lombar")
        menu("Lombar", "Renomear")
        compose.onNodeWithTag("group-name").performTextReplacement("Lombar baixa"); compose.onNodeWithText("Salvar").performClick()
        compose.awaitTag("group-menu-Lombar baixa")
        leaveGroups()
        compose.awaitTag("exercise-group-${id.key}")
        compose.onNodeWithTag("exercise-group-${id.key}").performScrollTo().assertIsSelected().assertTextContains("Lombar baixa")
        capture("10-editor-com-grupo")
        compose.onNodeWithText("Salvar").performClick()
        compose.waitUntil(10_000) { exercise().muscles.contribution(id) == 50 }
        history("Lombar baixa", "1,5", "750 kg")

        // Em uso não pode ser excluído; arquivado continua valendo para o que já o usa.
        library()
        compose.onNodeWithTag("muscle-groups-open").performClick()
        compose.awaitTag("group-menu-Lombar baixa")
        menu("Lombar baixa", "Excluir")
        compose.waitForNode("Lombar baixa está em uso"); capture("11-em-uso")
        compose.onNodeWithText("Arquivar").performClick()
        compose.waitForNode("Arquivado")
        assertTrue(runBlocking { groups.observeCustom().first().single().isArchived })
        leaveGroups()
        history("Lombar baixa (arquivado)", "1,5", "750 kg"); capture("12-historico-arquivado")

        runBlocking { exercises.restoreNative(pulldown) }
        library()
        compose.onNodeWithTag("muscle-groups-open").performClick()
        compose.awaitTag("group-menu-Lombar baixa")
        menu("Lombar baixa", "Excluir")
        // O treino guarda a classificação do dia em que foi feito, então só o cadastro citava o grupo.
        compose.waitForNode("Excluir \"Lombar baixa\"?")
        compose.onNode(hasText("Excluir") and hasClickAction()).performClick()
        compose.waitUntil(10_000) { runBlocking { groups.observeCustom().first() }.isEmpty() }
    }

    private fun exercise() = runBlocking { exercises.observeAll().first().single { it.id == pulldown } }

    /** O grupo aparece na lista antes de o diálogo e o teclado saírem: um Voltar nesse intervalo só fecharia o teclado. */
    private fun leaveGroups() {
        compose.waitUntil(10_000) { compose.onAllNodes(isDialog()).fetchSemanticsNodes().isEmpty() }
        compose.hideKeyboard()
        androidx.test.espresso.Espresso.pressBack()
    }

    private fun menu(group: String, option: String) {
        compose.onNodeWithTag("group-menu-$group").performClick()
        compose.waitForNode(option); compose.onNode(hasText(option) and hasClickAction()).performClick()
    }

    private fun library() {
        tab("plans"); compose.onNodeWithTag("plans-subtab-exercises").performClick(); compose.awaitTag("exercise-library-list")
    }

    private fun find(name: String) {
        compose.onAllNodes(hasSetTextAction()).onFirst().performTextReplacement(name)
        compose.hideKeyboard()
        compose.waitUntil(15_000) {
            runCatching { compose.onNodeWithTag("exercise-library-list").performScrollToNode(hasTestTag("exercise-row-$pulldown")) }.isSuccess
        }
    }

    private fun openEditor() {
        if (compose.onAllNodesWithTag("exercise-edit-$pulldown").fetchSemanticsNodes().isEmpty()) find(PULLDOWN)
        // O botão "Novo exercício" pode cobrir a linha em tela pequena: a ação semântica não depende da posição.
        compose.onNodeWithTag("exercise-edit-$pulldown").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        compose.awaitTag("exercise-group-back")
    }

    /** Filtra o histórico por [group] e confere séries equivalentes e volume atribuído. */
    private fun history(group: String, sets: String, vararg volume: String) {
        tab("history")
        compose.awaitTag("history-filter-group")
        compose.onNodeWithTag("history-filter-group").performScrollTo().performClick()
        compose.awaitTag("history-filter-dialog")
        val inside = hasAnyAncestor(hasTestTag("history-filter-dialog"))
        compose.onNode(hasScrollToNodeAction() and inside).performScrollToNode(hasText(group))
        compose.onNode(hasText(group) and inside).performClick()
        compose.awaitTag("history-filter-summary")
        val summary = hasTestTag("history-filter-summary")
        compose.waitUntil(10_000) {
            compose.onAllNodes(summary and hasText(sets)).fetchSemanticsNodes().isNotEmpty() &&
                volume.any { compose.onAllNodes(summary and hasText("Volume atribuído: $it")).fetchSemanticsNodes().isNotEmpty() }
        }
        compose.onNode(summary and hasText("Séries equivalentes")).assertExists()
    }

    private fun tab(name: String) {
        compose.awaitTag("tab-$name"); compose.onNodeWithTag("tab-$name").performClick(); compose.waitForIdle()
    }

    /** Capturas opcionais para conferência visual; nunca são asserções. */
    private fun capture(name: String) {
        val label = arguments.getString("evidenceTheme") ?: return
        compose.waitForIdle(); Thread.sleep(500) // só com evidência ligada: fim das animações de janela
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val config = instrumentation.targetContext.resources.configuration
        val dir = File(instrumentation.targetContext.getExternalFilesDir(null), "s21-evidence/$label-${config.screenWidthDp}-${config.fontScale}").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use {
            assertTrue(requireNotNull(instrumentation.uiAutomation.takeScreenshot()).compress(Bitmap.CompressFormat.PNG, 100, it))
        }
    }

    private companion object { const val PULLDOWN = "Puxada frontal" }
}
