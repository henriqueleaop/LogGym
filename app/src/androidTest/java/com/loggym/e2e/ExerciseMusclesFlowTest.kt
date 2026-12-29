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
        hilt.inject(); compose.waitForNode("Escolha seu plano")
        runBlocking {
            preferences.setThemeMode(if (arguments.getString("evidenceTheme") == "dark") ThemeMode.DARK else ThemeMode.LIGHT)
            val plan = plans.createPlan("Plano S21"); plans.setActivePlan(plan)
            val workout = plans.addWorkout(plan, "Costas S21")
            plans.addExerciseToWorkout(workout, nativeChoice(PULLDOWN), ExerciseTarget.Repetitions(3, 8, 12, Duration.ofSeconds(60)))
            pulldown = exercises.observeAll().first().single { it.name == PULLDOWN }.id
            sessions.startSession(workout)
            val draft = sessions.observeDraft().first()!!
            draft.exercises.single().sets.forEach { sessions.saveSetAndSetCompleted(it.id, SetValues(50.0, 10), true) }
            sessions.finishSession(draft.id)
        }
        compose.clickNode("Pular")
    }

    @Test fun nativeIsEditedCountsByFactorAndReturnsToTheOriginal() {
        val original = exercise()
        library()
        openEditor()
        compose.onNodeWithText("Exercício nativo: o que você mudar aqui deixa de acompanhar o catálogo.").assertExists()
        assertTrue(compose.onAllNodesWithTag("exercise-restore").fetchSemanticsNodes().isEmpty())
        capture("01-editor-nativo")
        compose.onNodeWithTag("exercise-primary-lats").performScrollTo().assertIsSelected().assertHeightIsAtLeast(48.dp)
        capture("02-participacao")
        val factor = compose.onNodeWithTag("exercise-factor-biceps").performScrollTo()
        factor.assertTextContains("0,5")
        for (bad in listOf("", "1,2", "0,555")) {
            factor.performTextReplacement(bad)
            // Em tela pequena, o teclado pode cobrir o aviso abaixo do campo.
            compose.onNodeWithText("Use de 0 a 1, com até duas casas.").performScrollTo().assertIsDisplayed()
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
        compose.awaitTag("exercise-row-$pulldown")
        compose.onNode(hasTestTag("exercise-row-$pulldown") and hasText("Nativo · editado", substring = true)).assertExists()
        capture("04-nativo-editado")

        // 3 × 0,25 séries e 1.500 × 0,25 kg.
        history("Bíceps", "0,75", "375 kg"); capture("05-historico-biceps")
        history("Costas", "3", "1500 kg", "1.500 kg")
        // UX-FB-34: o detalhe por subgrupo; 3 × 0,5 séries nos romboides.
        history("Dorsais", "3", "1500 kg", "1.500 kg", parent = "back")
        history("Romboides", "1,5", "750 kg", parent = "back"); capture("05b-historico-subgrupo")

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
        // Só quem tem subgrupos abre. A linha vai ao topo da lista, longe do botão "Novo grupo".
        val groupsList = compose.onNodeWithTag("muscle-groups-list")
        groupsList.performScrollToKey("Costas")
        compose.onNodeWithText("Dorsais").assertDoesNotExist()
        groupsList.performScrollToKey("Serrátil anterior"); compose.onNodeWithText("Serrátil anterior").assertExists(); compose.onNodeWithTag("native-group-Serrátil anterior").assertDoesNotExist()
        groupsList.performScrollToKey("Costas")
        compose.onNodeWithTag("native-group-Costas").performClick()
        compose.waitForNode("Dorsais"); capture("07b-grupo-aberto")
        groupsList.performScrollToKey("Costas"); compose.onNodeWithTag("native-group-Costas").performClick()
        compose.waitUntil(10_000) { compose.onAllNodesWithText("Dorsais").fetchSemanticsNodes().isEmpty() }; groupsList.performScrollToIndex(0)
        compose.onNodeWithContentDescription("Novo grupo").performClick()
        compose.onNodeWithTag("group-name").performTextReplacement("COSTAS")
        compose.onNodeWithText("Já existe um grupo com esse nome.").assertExists()
        compose.onNodeWithText("Salvar").assertIsNotEnabled(); capture("08-nome-repetido")
        compose.onNodeWithTag("group-name").performTextReplacement(" Core ")
        compose.activityRule.scenario.recreate()
        compose.awaitTag("group-name")
        compose.onNodeWithText("Salvar").performClick()
        compose.awaitTag("group-menu-Core"); capture("09-grupo-criado")
        val id = runBlocking { groups.observeCustom().first().single() }.also { assertEquals("Core", it.name) }.id
        leaveGroups()

        // Associa ao nativo pelo editor; o formulário não se perde ao visitar a tela de grupos.
        compose.awaitTag("exercise-library-list"); find(PULLDOWN); openEditor()
        openMuscles()
        compose.onNodeWithTag("exercise-group-${id.key}").performScrollTo().performClick().assertIsOn()
        closeMuscles()
        compose.onNodeWithTag("exercise-factor-${id.key}").performScrollTo().assertTextContains("0,5")
        openMuscles(); capture("09b-gerenciar-grupos")
        compose.onNodeWithTag("exercise-manage-groups").performClick()
        compose.awaitTag("group-menu-Core")
        menu("Core", "Editar")
        compose.onNodeWithTag("group-name").performTextReplacement("Core baixa"); compose.onNodeWithText("Salvar").performClick()
        compose.awaitTag("group-menu-Core baixa")
        leaveGroups()
        compose.awaitTag("exercise-group-${id.key}")
        compose.onNodeWithTag("exercise-group-${id.key}").performScrollTo().assertIsOn().assertTextContains("Core baixa")
        capture("10-editor-com-grupo"); closeMuscles()
        compose.onNodeWithText("Salvar").performClick()
        compose.waitUntil(10_000) { exercise().muscles.contribution(id) == 50 }
        history("Core baixa", "1,5", "750 kg")

        // Arquivado continua valendo para o que já o usa.
        library()
        compose.onNodeWithTag("muscle-groups-open").performClick()
        compose.awaitTag("group-menu-Core baixa")
        menu("Core baixa", "Arquivar")
        compose.waitForNode("Arquivar Core baixa?")
        compose.onNode(hasText("Arquivar") and hasClickAction()).performClick()
        compose.waitForNode("Arquivado")
        assertTrue(runBlocking { groups.observeCustom().first().single().isArchived })
        leaveGroups()
        history("Core baixa (arquivado)", "1,5", "750 kg"); capture("12-historico-arquivado")

        runBlocking { exercises.restoreNative(pulldown) }
        library()
        compose.onNodeWithTag("muscle-groups-open").performClick()
        compose.awaitTag("group-menu-Core baixa")
        menu("Core baixa", "Excluir")
        // O treino guarda a classificação do dia em que foi feito, então só o cadastro citava o grupo.
        compose.waitForNode("Excluir \"Core baixa\"?")
        compose.onNode(hasText("Excluir") and hasClickAction()).performClick()
        compose.waitUntil(10_000) { runBlocking { groups.observeCustom().first() }.isEmpty() }
    }

    /** UX-FB-34: subgrupo próprio dentro de Costas, usado no exercício, no filtro da biblioteca e no histórico. */
    @Test fun customSubgroupCountsInItsGroupAndFiltersOnItsOwn() {
        library()
        compose.onNodeWithTag("muscle-groups-open").performClick()
        compose.awaitTag("muscle-groups-list")
        compose.onNodeWithContentDescription("Novo grupo").performClick()
        compose.onNodeWithTag("group-name").performTextReplacement("Redondo maior")
        compose.hideKeyboard()
        compose.onNodeWithTag("group-parent").performScrollTo().performClick()
        compose.onNodeWithTag("group-parent-back").performScrollTo().performClick()
        compose.waitUntil(10_000) { compose.onAllNodes(hasTestTag("group-parent") and hasText("Costas")).fetchSemanticsNodes().isNotEmpty() }
        capture("13-novo-subgrupo")
        compose.onNodeWithText("Salvar").performClick()
        compose.awaitTag("group-menu-Redondo maior"); capture("14-lista-com-subgrupo")
        val created = runBlocking { groups.observeCustom().first().single() }
        assertEquals(MuscleGroup.BACK, created.parent)
        leaveGroups()

        // No cadastro, o subgrupo fica com os outros de Costas e entra ao lado deles.
        compose.awaitTag("exercise-library-list"); find(PULLDOWN); openEditor()
        openMuscles()
        compose.onNodeWithTag("exercise-group-lats").performScrollTo().assertIsOn()
        compose.onNodeWithTag("exercise-group-rhomboids").performScrollTo().assertIsOn().performClick().assertIsOff()
        compose.onNodeWithTag("exercise-group-${created.id.key}").performScrollTo().performClick().assertIsOn().assertHeightIsAtLeast(48.dp)
        capture("14b-escolher-musculos"); closeMuscles()
        compose.onNodeWithTag("exercise-factor-${created.id.key}").performScrollTo().performTextReplacement("0,8")
        compose.hideKeyboard(); capture("15-editor-subgrupos")
        compose.onNodeWithText("Salvar").performClick()
        compose.waitUntil(10_000) { exercise().muscles.contribution(created.id) == 80 }

        // Costas continua com 3 séries: vale a maior participação, não a soma.
        history("Costas", "3", "1500 kg", "1.500 kg")
        history("Redondo maior", "2,4", "1200 kg", "1.200 kg", parent = "back"); capture("16-historico-subgrupo-proprio")

        library()
        compose.onAllNodes(hasSetTextAction()).onFirst().performTextReplacement(PULLDOWN); compose.hideKeyboard()
        // O subgrupo só aparece depois do grupo.
        compose.onNodeWithTag("library-subgroup").assertDoesNotExist()
        compose.pickFilter("library-group", "Costas"); compose.awaitTag("library-subgroup"); capture("17-filtro-subgrupos")
        compose.pickFilter("library-subgroup", "Dorsais"); compose.onNodeWithTag("library-subgroup").assertIsSelected()
        compose.onNodeWithTag("exercise-library-list").performScrollToNode(hasTestTag(PULLDOWN_BASE))
        compose.pickFilter("library-subgroup", "Romboides"); compose.onNodeWithTag("library-subgroup").assertIsSelected()
        compose.waitUntil(10_000) { compose.onAllNodesWithTag(PULLDOWN_BASE).fetchSemanticsNodes().isEmpty() }
    }

    /** UX-FB-56: Abdutores saiu das escolhas, mas quem já o marcou continua vendo e podendo desmarcar. */
    @Test fun abductorsIsOnlyOfferedWhereItIsAlreadyMarked() {
        library(); find(PULLDOWN); openEditor(); openMuscles()
        compose.onNodeWithTag("exercise-group-brachialis").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("exercise-group-tibialis").assertExists(); compose.onNodeWithTag("exercise-group-abductors").assertDoesNotExist()
        capture("21-escolha-sem-abdutores")
        closeMuscles(); compose.onNodeWithText("Cancelar").performClick(); compose.awaitTag("exercise-row-$pulldown")
        runBlocking {
            val row = exercise()
            exercises.update(row.id, ExerciseDraft(row.name, MuscleParticipations(mapOf(MuscleGroup.ABDUCTORS to 100, MuscleGroup.GLUTES to 50), MuscleGroup.ABDUCTORS),
                row.description, row.trackingType, row.isUnilateral, row.equipment, row.isAlternating))
        }
        openEditor(); compose.onNodeWithTag("exercise-factor-abductors").performScrollTo().assertTextContains("1")
        openMuscles(); compose.onNodeWithTag("exercise-group-abductors").performScrollTo().assertIsOn(); capture("22-abdutores-ja-marcado")
    }

    /** Excluir um subgrupo em uso, a partir do formulário do exercício: o aviso mostra o impacto e o total de Costas não muda. */
    @Test fun deletingASubgroupInUseShowsTheImpactAndKeepsTheGroupTotal() {
        val teres = runBlocking {
            val id = (groups.create("Redondo maior", MuscleGroup.BACK) as SaveMuscleGroupResult.Saved).id
            val row = exercise()
            exercises.update(row.id, ExerciseDraft(row.name, MuscleParticipations(mapOf(id to 100, MuscleGroup.LATS to 40, MuscleGroup.BICEPS to 50), id),
                row.description, row.trackingType, row.isUnilateral, row.equipment, row.isAlternating))
            id
        }
        history("Costas", "3", "1500 kg", "1.500 kg")
        library(); find(PULLDOWN); openEditor()
        compose.onNodeWithTag("exercise-factor-${teres.key}").performScrollTo().assertTextContains("1")
        openMuscles(); compose.onNodeWithTag("exercise-manage-groups").performClick()
        compose.awaitTag("group-menu-Redondo maior")
        menu("Redondo maior", "Excluir")
        compose.waitForNode("Excluir \"Redondo maior\"?"); capture("18-excluir-subgrupo-em-uso")
        impact("1 exercício afetado"); impact(PULLDOWN); impact("Plano: Plano S21 · 1 treino feito")
        impact("Fica com: Costas (sem subgrupo) 1 · Bíceps (sem subgrupo) 0,5 · Dorsais 0,4")
        compose.onNodeWithText("Cancelar").performClick()
        assertEquals(100, exercise().muscles.contribution(teres))
        menu("Redondo maior", "Excluir")
        compose.waitForNode("Excluir \"Redondo maior\"?")
        compose.onNode(hasText("Excluir") and hasClickAction()).performClick()
        compose.waitUntil(10_000) { runBlocking { groups.observeCustom().first() }.isEmpty() }
        leaveGroups()

        // O formulário que ficou aberto acompanha, e não acusa alteração não salva.
        compose.awaitTag("exercise-muscles-done"); closeMuscles()
        compose.awaitTag("exercise-factor-back")
        compose.onNodeWithTag("exercise-factor-back").performScrollTo().assertTextContains("1"); capture("19-editor-depois")
        compose.onNodeWithTag("exercise-factor-lats").performScrollTo().assertTextContains("0,4")
        compose.onNodeWithText("Cancelar").performClick()
        compose.awaitTag("exercise-row-$pulldown")
        history("Costas", "3", "1500 kg", "1.500 kg")
        history("Dorsais", "1,2", "600 kg", parent = "back")
    }

    /** Grupo com subgrupos e vários exercícios: a lista rola, muda se algo mudar e nada além do grupo é perdido. */
    @Test fun deletingAGroupInUseTakesItsSubgroupsAndLeavesExercisesUngrouped() {
        val names = listOf("Vácuo", "Giro", "Canoa minha", "Prancha minha", "Infra", "Remador")
        val core = runBlocking {
            val core = (groups.create("Core") as SaveMuscleGroupResult.Saved).id
            val deep = (groups.create("Abdômen profundo", core) as SaveMuscleGroupResult.Saved).id
            names.forEach { exercises.createCustom(ExerciseDraft(it, MuscleParticipations.of(deep))) }
            core
        }
        library()
        compose.onNodeWithTag("muscle-groups-open").performClick()
        compose.awaitTag("group-menu-Core")
        menu("Core", "Excluir")
        compose.waitForNode("6 exercícios afetados"); capture("20-excluir-grupo-em-uso")
        impact("Os subgrupos deste grupo também serão excluídos:"); impact("• Abdômen profundo")
        names.forEach { impact(it) }
        impact("Vale também para os treinos já feitos. A exclusão não pode ser desfeita."); capture("21-fim-da-lista")
        runBlocking { groups.create("Oblíquos da casa", core) }
        compose.onNode(hasText("Excluir") and hasClickAction()).performClick()
        compose.waitForNode("Os dados mudaram com este aviso aberto, e nada foi excluído. Confira de novo."); capture("22-aviso-refeito")
        impact("• Oblíquos da casa")
        assertEquals(3, runBlocking { groups.observeCustom().first() }.size)
        compose.onNode(hasText("Excluir") and hasClickAction()).performClick()
        compose.waitUntil(10_000) { runBlocking { groups.observeCustom().first() }.isEmpty() }
        val left = runBlocking { exercises.observeAll().first() }.filter { it.name in names }
        assertEquals(6, left.size); assertTrue(left.all { it.muscles == MuscleParticipations.NONE })
    }

    /** UX-FB-60: mudar o jeito de anotar a carga pergunta o que fazer com o treino feito; só recalcula quando a pessoa pede. */
    @Test fun changingTheLoadAsksBeforeTouchingPastWorkouts() {
        fun change(option: String) { library(); openEditor(); compose.chooseOption("exercise-load", "exercise-load-$option"); compose.onNodeWithText("Salvar").performClick(); compose.waitForNode("Mudar também os treinos feitos?") }
        history("Costas", "3", "1500 kg", "1.500 kg")
        library(); openEditor(); compose.onNodeWithTag("exercise-load").performScrollTo().assert(hasText("O padrão do equipamento")).assertHeightIsAtLeast(48.dp); capture("23-carga")
        compose.onNodeWithText("Cancelar").performClick(); compose.awaitTag("exercise-row-$pulldown")
        change("per_side")
        // Só a carga mudou: não é outra variação.
        compose.onNodeWithTag("history-change-create").assertDoesNotExist(); compose.onNodeWithTag("history-change-recalculate").assertHeightIsAtLeast(48.dp); capture("24-mudar-treinos-feitos")
        compose.activityRule.scenario.recreate()
        compose.waitForNode("Mudar também os treinos feitos?"); assertEquals(null, exercise().loadMode)
        compose.awaitTag("history-change-forward"); compose.onNodeWithTag("history-change-forward").performClick()
        compose.waitUntil(10_000) { exercise().loadMode == LoadMode.PER_SIDE }; compose.awaitTag("exercise-row-$pulldown")
        history("Costas", "3", "1500 kg", "1.500 kg")
        change("not_kg"); compose.onNodeWithTag("history-change-recalculate").performClick()
        compose.waitUntil(10_000) { exercise().loadMode == LoadMode.NOT_KG }; compose.awaitTag("exercise-row-$pulldown")
        val done = runBlocking { sessions.observeSession(sessions.observeHistory().first().single().id).first()!! }
        assertEquals(LoadMode.NOT_KG, done.exercises.single().loadMode); assertEquals(listOf(50.0, 50.0, 50.0), done.exercises.single().sets.map { it.weightKg })
        assertEquals(null, runBlocking { sessions.observeHistory().first().single().volumeKg })
    }

    /** UX-FB-60: as funções aparecem à parte dos grupos, e a participação do dia continua disponível depois de um ajuste. */
    @Test fun functionViewsAndTheClassificationOfTheDay() {
        runBlocking { val current = exercise()
            exercises.update(pulldown, ExerciseDraft(current.name, MuscleParticipations(mapOf(MuscleGroup.LATS to 100), MuscleGroup.LATS), current.description.orEmpty(), current.trackingType, current.isUnilateral, current.equipment,
                baseKey = current.baseKey, type = current.type, traits = current.traits)) }
        tab("statistics"); compose.awaitTag("statistics-tab-MUSCLES"); compose.onNodeWithTag("statistics-tab-MUSCLES").performScrollTo().performClick(); compose.awaitTag("muscles-card")
        val list = compose.onNodeWithTag("statistics-list")
        list.performScrollToNode(hasTestTag("muscles-classification-card"))
        compose.onNodeWithTag("muscles-classification-current").assertIsSelected(); compose.onNodeWithTag("muscle-view-elbow_flexors").assertDoesNotExist()
        compose.onNodeWithTag("muscles-classification-recorded").performScrollTo().assertHeightIsAtLeast(48.dp); capture("25a-escolha")
        compose.onNodeWithTag("muscles-classification-recorded").performClick()
        compose.waitUntil(10_000) { runBlocking { preferences.settings.first().muscleClassification } == MuscleClassification.RECORDED }
        compose.waitUntil(20_000) { runCatching { list.performScrollToNode(hasTestTag("muscle-view-elbow_flexors")) }.isSuccess }
        compose.onNodeWithTag("muscle-view-elbow_flexors").assert(hasText("Bíceps, braquial e braquiorradial")); capture("25-por-funcao")
        list.performScrollToNode(hasTestTag("muscles-classification-card")); compose.onNodeWithTag("muscles-classification-recorded").assertIsSelected(); capture("26-participacao-usada")
    }

    private fun impact(text: String) {
        compose.onNodeWithTag("group-deletion").performScrollToNode(hasText(text, substring = false))
        compose.onNode(hasText(text) and hasAnyAncestor(hasTestTag("group-deletion"))).assertIsDisplayed()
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
            runCatching { compose.onNodeWithTag("exercise-library-list").performScrollToNode(hasTestTag(PULLDOWN_BASE)) }.isSuccess
        }
        compose.openBase("Puxada"); compose.awaitTag("exercise-row-$pulldown")
    }

    private fun openEditor() {
        if (compose.onAllNodesWithTag("exercise-edit-$pulldown").fetchSemanticsNodes().isEmpty()) find(PULLDOWN)
        compose.onNodeWithTag("exercise-edit-$pulldown").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        compose.awaitTag("exercise-muscles-choose")
    }

    private fun openMuscles() {
        compose.onNodeWithTag("exercise-muscles-choose").performScrollTo().performClick(); compose.awaitTag("exercise-muscles-done")
    }

    private fun closeMuscles() {
        compose.onNodeWithTag("exercise-muscles-done").performClick()
        compose.waitUntil(10_000) { compose.onAllNodesWithTag("exercise-muscles-done").fetchSemanticsNodes().isEmpty() }
    }

    /** Filtra o histórico por [group] e confere séries equivalentes e volume atribuído. */
    private fun history(group: String, sets: String, vararg volume: String, parent: String? = null) {
        tab("history")
        compose.awaitTag("history-filter-group")
        compose.onNodeWithTag("history-filter-group").performScrollTo().performClick()
        compose.awaitTag("history-filter-dialog")
        val inside = hasAnyAncestor(hasTestTag("history-filter-dialog"))
        parent?.let { key ->
            val expand = hasTestTag("history-group-expand-$key")
            compose.onNode(hasScrollToNodeAction() and inside).performScrollToNode(expand)
            // Com um subgrupo já escolhido, o diálogo abre com o grupo dele expandido.
            val closed = compose.onAllNodes(expand and hasContentDescription("Mostrar", substring = true)).fetchSemanticsNodes().isNotEmpty()
            if (closed) compose.onNode(expand).assertHeightIsAtLeast(48.dp).performClick()
            compose.waitForIdle()
        }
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

    /** O exercício pai cobre a navegação principal: volta à biblioteca antes de trocar de aba. */
    private fun leaveBase() {
        if (compose.onAllNodesWithTag("exercise-base-list").fetchSemanticsNodes().isEmpty()) return
        compose.onNodeWithContentDescription("Voltar").performClick()
        compose.awaitTag("exercise-library-list")
    }
    private fun tab(name: String) { leaveBase(); 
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

    private companion object { const val PULLDOWN = "Puxada frontal"; const val PULLDOWN_BASE = "base-puxada_vertical" }
}
