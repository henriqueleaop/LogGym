package com.loggym.e2e

import android.graphics.Bitmap
import androidx.compose.ui.semantics.SemanticsActions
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

/** S18: execução por lado, catálogo por exercício pai e ações diretas na biblioteca e no plano. */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class UnilateralAndCatalogFlowTest {
    @get:Rule(order = 0) val hilt = HiltAndroidRule(this)
    @get:Rule(order = 1) val compose = createAndroidComposeRule<MainActivity>()
    @Inject lateinit var plans: PlanRepository
    @Inject lateinit var exercises: ExerciseRepository
    @Inject lateinit var sessions: SessionRepository
    @Inject lateinit var preferences: UserPreferencesRepository
    private val arguments get() = InstrumentationRegistry.getArguments()
    private var planId = 0L
    private var bench = 0L
    private var row = 0L
    private var plank = 0L

    @Before fun setup() {
        hilt.inject(); compose.waitForNode("Bem-vindo ao LogGym")
        runBlocking {
            preferences.setThemeMode(if (arguments.getString("evidenceTheme") == "dark") ThemeMode.DARK else ThemeMode.LIGHT)
            planId = plans.createPlan("Plano S18"); plans.setActivePlan(planId)
            val workout = plans.addWorkout(planId, "Costas")
            bench = exercises.observeAll().first().single { it.name == "Supino reto com barra" }.id
            row = create(ExerciseDraft("Serrote S18", MuscleParticipations.of(MuscleGroup.BACK), isUnilateral = true, equipment = Equipment.DUMBBELL))
            plank = create(ExerciseDraft("Lateral S18", MuscleParticipations.of(MuscleGroup.ABS), trackingType = TrackingType.TIME, isUnilateral = true))
            plans.addExerciseToWorkout(workout, row, ExerciseTarget.Repetitions(3, 8, 12, Duration.ofSeconds(90), sideRestSeconds = 60))
            plans.addExerciseToWorkout(workout, plank, ExerciseTarget.Timed(1, 30, Duration.ofSeconds(60), sideRestSeconds = 40))
            plans.addExerciseToWorkout(workout, bench, ExerciseTarget.Repetitions(1, 8, 12, Duration.ofSeconds(90)))
        }
        compose.clickNode("Pular por enquanto")
    }

    private suspend fun create(draft: ExerciseDraft) = (exercises.createCustom(draft) as SaveExerciseResult.Saved).exerciseId
    private fun draft() = runBlocking { sessions.observeDraft().first()!! }

    @Test fun eachSideIsConfirmedAloneAndRestsStartByThemselves() {
        runBlocking {
            sessions.startSession(plans.observePlan(planId).first()!!.workouts.single().id)
            draft().exercises[0].sets.forEach { sessions.updateSetValues(it.id, SetValues(15.0, 10)) }
        }
        val sets = draft().exercises[0].sets.map { it.id }
        tab("home"); compose.clickNode("Retomar"); waitTag("session-exercises")
        compose.onAllNodesWithText("15 kg").assertCountEquals(6)
        capture("01-blocos")
        compose.onNodeWithTag("set-${sets[0]}-left-primary").performClick()
        waitTag("rest-banner")
        compose.onNodeWithText("Descanso entre lados").assertExists()
        // O próximo lado só é falado; na tela, o bloco já está destacado.
        assertTrue(compose.onAllNodesWithText("A seguir", substring = true).fetchSemanticsNodes().isEmpty())
        compose.onNode(hasContentDescription("A seguir: lado direito", substring = true)).assertExists()
        capture("02-descanso-entre-lados")
        draft().let {
            assertEquals(listOf(SetSide.LEFT, false), it.exercises[0].sets[0].let { set -> listOf(set.confirmedSide, set.isCompleted) })
            assertTrue(it.restBetweenSides)
        }
        compose.onNodeWithTag("set-${sets[0]}-left-primary").assertIsSelected()
        compose.onNodeWithTag("set-${sets[0]}-right-primary").assertIsNotSelected()

        // Segundo lado pela folha, com valores próprios; a carga vai só ao lado direito das próximas.
        compose.onNodeWithTag("set-${sets[0]}-right-edit").performClick()
        waitTag("set-editor-${sets[0]}-right")
        compose.onNodeWithText("Série 1 · lado direito").assertExists()
        capture("03-folha-do-lado")
        compose.onNodeWithTag("set-${sets[0]}-weight").performTextReplacement("12")
        compose.onNodeWithTag("set-${sets[0]}-reps").performTextReplacement("8")
        androidx.test.espresso.Espresso.closeSoftKeyboard()
        if (runCatching { compose.onNodeWithTag("set-apply-next").assertIsOff() }.isSuccess) compose.onNodeWithTag("set-apply-next").performClick()
        compose.onNodeWithText("Confirmar lado").performClick()
        compose.waitUntil(10_000) { draft().exercises[0].sets[0].isCompleted }
        draft().let {
            assertFalse(it.restBetweenSides)
            assertEquals(90, Duration.between(it.restTimer!!.startedAt, it.restTimer.endsAt).seconds)
            it.exercises[0].sets[0].let { set -> assertEquals(listOf(15.0, 10, 12.0, 8), listOf(set.weightKg, set.reps, set.weightKgRight, set.repsRight)) }
            it.exercises[0].sets[1].let { set -> assertEquals(listOf(15.0, 10, 12.0, 10), listOf(set.weightKg, set.reps, set.weightKgRight, set.repsRight)) }
        }
        compose.waitUntil(10_000) { compose.onAllNodesWithText("Descanso").fetchSemanticsNodes().isNotEmpty() }
        capture("04-descanso-entre-series")

        // Corrigir o esquerdo mantém o direito confirmado e encerra o descanso daquela série.
        compose.onNodeWithTag("set-${sets[0]}-left-primary").performClick()
        compose.onNodeWithText("Desmarcar lado esquerdo").performClick()
        compose.waitUntil(10_000) { draft().exercises[0].sets[0].confirmedSide == SetSide.RIGHT }
        assertNull(draft().restTimer)
        androidx.test.espresso.Espresso.pressBack()
        compose.waitForIdle()

        // Recriação da tela no meio da série: o lado confirmado continua.
        compose.activityRule.scenario.recreate()
        waitTag("set-${sets[0]}-right-primary")
        compose.onNodeWithTag("set-${sets[0]}-right-primary").assertIsSelected()
        compose.onNodeWithTag("set-${sets[0]}-left-primary").assertIsNotSelected()
    }

    /** UX-FB-29: a opção vem ligada só com o outro lado vazio, some no segundo lado e só vale ao confirmar. */
    @Test fun confirmingASideCanFillTheRepsOfTheOther() {
        runBlocking {
            sessions.startSession(plans.observePlan(planId).first()!!.workouts.single().id)
            draft().exercises[0].sets.forEachIndexed { i, set -> sessions.updateSetValues(set.id, SetValues(15.0, if (i == 0) null else 10)) }
        }
        val sets = draft().exercises[0].sets.map { it.id }
        fun reps(index: Int) = draft().exercises[0].sets[index].let { it.reps to if (it.sidesSplit) it.repsRight else it.reps }
        tab("home"); compose.clickNode("Retomar"); waitTag("session-exercises")
        compose.onNodeWithTag("set-${sets[0]}-left-edit").performScrollTo().performClick(); waitTag("set-editor-${sets[0]}-left")
        compose.onNodeWithTag("set-${sets[0]}-reps").performTextReplacement("9")
        androidx.test.espresso.Espresso.closeSoftKeyboard()
        compose.onNodeWithTag("set-copy-reps").performScrollTo().assertIsOn().assertHeightIsAtLeast(androidx.compose.ui.unit.Dp(48f))
        capture("20-repeticoes-outro-lado")
        compose.onNodeWithText("Confirmar lado").performClick()
        compose.waitUntil(10_000) { draft().exercises[0].sets[0].confirmedSide == SetSide.LEFT }
        assertEquals(9 to 9, reps(0)); assertEquals(10 to 10, reps(1))
        compose.waitForIdle(); capture("21-outro-lado-preenchido")
        // O segundo lado não tem a quem copiar.
        compose.onNodeWithTag("set-${sets[0]}-right-edit").performScrollTo().performClick(); waitTag("set-editor-${sets[0]}-right")
        compose.onNodeWithTag("set-${sets[0]}-reps").assertTextContains("9")
        compose.onNodeWithTag("set-copy-reps").assertDoesNotExist()
        compose.onNodeWithText("Confirmar lado").performClick()
        compose.waitUntil(10_000) { draft().exercises[0].sets[0].isCompleted }

        // Com repetições no outro lado, a opção vem desligada; salvar não copia, confirmar com ela ligada substitui.
        compose.onNodeWithTag("set-${sets[1]}-left-edit").performScrollTo().performClick(); waitTag("set-editor-${sets[1]}-left")
        compose.onNodeWithTag("set-${sets[1]}-reps").performTextReplacement("7")
        androidx.test.espresso.Espresso.closeSoftKeyboard()
        compose.onNodeWithTag("set-copy-reps").performScrollTo().assertIsOff().performClick().assertIsOn()
        compose.onNodeWithText("Salvar").performClick()
        compose.waitUntil(10_000) { reps(1) == (7 to 10) }
        compose.onNodeWithTag("set-${sets[1]}-left-edit").performScrollTo().performClick(); waitTag("set-editor-${sets[1]}-left")
        compose.onNodeWithTag("set-copy-reps").performScrollTo().assertIsOff().performClick()
        compose.onNodeWithText("Confirmar lado").performClick()
        compose.waitUntil(10_000) { reps(1) == (7 to 7) }
    }

    @Test fun timedSideStopsIntoTheSideRestAndFinishingWarnsAboutHalfSets() {
        startWorkout()
        val plankSet = draft().exercises[1].sets.single().id
        compose.onNodeWithTag("session-exercises").performScrollToNode(hasTestTag("set-$plankSet-left-primary"))
        compose.onNodeWithTag("set-$plankSet-left-primary").performClick()
        waitTag("set-timer-banner"); capture("05-cronometro-do-lado")
        val timer = draft().setTimer!!
        assertEquals(2, timer.sides)
        compose.waitUntil(15_000) { java.time.Instant.now().isAfter(timer.startedAt.plusMillis(1_100)) }
        compose.onNodeWithTag("set-timer-stop").performClick()
        compose.waitUntil(10_000) { draft().exercises[1].sets.single().confirmedSide == SetSide.LEFT }
        assertTrue(draft().restBetweenSides)
        compose.waitUntil(10_000) { compose.onAllNodesWithText("Descanso entre lados").fetchSemanticsNodes().isNotEmpty() }
        val other = draft().exercises[0].sets[0].id
        runBlocking { for (side in SetSide.entries) sessions.confirmSide(other, side, com.loggym.domain.logic.SideValues(10.0, 10)) }
        // A tela só oferece finalizar depois de receber a série concluída.
        compose.waitUntil(10_000) { compose.onAllNodesWithContentDescription("1 de 5 séries concluídas").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Finalizar").performClick()
        compose.waitForNode("1 série tem só um lado confirmado e não será registrada.")
        capture("06-finalizar-com-um-lado")
    }

    @Test fun libraryGroupsByParentAndCustomExercisesHaveDirectActions() {
        library()
        waitTag("exercise-edit-$row"); capture("07-biblioteca")
        compose.onNodeWithTag("exercise-edit-$row").assertContentDescriptionEquals("Editar Serrote S18").assertHeightIsAtLeast(androidx.compose.ui.unit.Dp(48f))
        compose.onNodeWithTag("exercise-delete-$row").assertContentDescriptionEquals("Excluir Serrote S18").assertWidthIsAtLeast(androidx.compose.ui.unit.Dp(48f))
        assertTrue(compose.onAllNodesWithText("Personalizado").fetchSemanticsNodes().isEmpty())

        val list = compose.onNodeWithTag("exercise-library-list")
        list.performScrollToNode(hasTestTag("family-supino")); clearOfNewButton(list, "family-supino")
        compose.onNodeWithTag("family-supino").performClick()
        // Aberta, a família sobe e já mostra variações.
        val firstVariant = runBlocking { exercises.observeAll().first().filter { it.catalog?.parentKey == "supino" }.minBy { it.name }.id }
        waitTag("exercise-row-$firstVariant"); capture("08-familia-aberta")
        compose.onNodeWithTag("family-supino").assertIsDisplayed()
        list.performScrollToNode(hasTestTag("exercise-row-$bench"))
        // UX-FB-21: o nativo também pode ser editado, mas nunca excluído.
        compose.onNodeWithTag("exercise-edit-$bench").assertExists()
        assertTrue(compose.onAllNodesWithTag("exercise-delete-$bench").fetchSemanticsNodes().isEmpty())
        // Trocar de aba e recriar a tela preservam a família; Voltar recolhe antes de sair da biblioteca.
        compose.activityRule.scenario.recreate()
        waitTag("exercise-row-$bench")
        androidx.test.espresso.Espresso.pressBack()
        compose.waitUntil(10_000) { compose.onAllNodesWithTag("exercise-row-$bench").fetchSemanticsNodes().isEmpty() }
        compose.onNodeWithTag("exercise-library-list").assertExists()

        compose.onAllNodes(hasSetTextAction()).onFirst().performTextReplacement("barra supino")
        compose.hideKeyboard()
        // Em tela pequena o resultado pode ficar abaixo do visível.
        compose.waitUntil(15_000) { runCatching { list.performScrollToNode(hasTestTag("exercise-row-$bench")) }.isSuccess }
        capture("09-busca"); clearOfNewButton(list, "exercise-row-$bench")
        compose.onNodeWithTag("exercise-row-$bench").performClick()
        compose.waitForNode("Variação de Supino")
        compose.clickNode("Fechar")
        compose.onAllNodes(hasSetTextAction()).onFirst().performTextReplacement("")
        compose.hideKeyboard()
        waitTag("exercise-delete-$row")
        compose.onNodeWithTag("exercise-delete-$row").performClick()
        compose.clickNode("Cancelar")
        compose.onNodeWithTag("exercise-edit-$row").performClick()
        waitName("Serrote S18")
    }

    /** UX-FB-33: a mesma busca na biblioteca, no plano e no treino, sem tradução literal e com o exato primeiro. */
    @Test fun searchFindsRealNamesAndPutsTheExactOneFirst() {
        fun top(tag: String) = compose.onNodeWithTag(tag).fetchSemanticsNode().positionInRoot.y
        fun type(text: String) { compose.onAllNodes(hasSetTextAction()).onLast().performTextReplacement(text); compose.hideKeyboard() }
        val (bug, weighted) = runBlocking { exercises.observeAll().first().let { all -> listOf("Dead bug", "Dead bug com halter").map { name -> all.single { it.name == name }.id } } }
        library()
        for (text in listOf("Dead Bug", "deadbug")) {
            type(text); waitTag("exercise-row-$bug"); waitTag("exercise-row-$weighted")
            assertTrue(text, top("exercise-row-$bug") < top("exercise-row-$weighted"))
        }
        capture("15-busca-dead-bug")
        type("inseto"); compose.waitForNode("Nenhum exercício encontrado."); capture("16-busca-sem-traducao")
        type(""); compose.waitForNode("Serrote S18")

        tab("plans"); compose.onNodeWithTag("plans-subtab-plans").performClick()
        compose.clickNode("Plano S18"); compose.clickNode("Adicionar exercício"); waitTag("exercise-picker-list")
        type("inseto"); compose.waitForNode("Nenhum exercício encontrado.")
        type("puxada alta neutra"); compose.waitForNode("Puxada frontal com pegada neutra média"); capture("17-busca-no-plano")
        compose.clickNode("Cancelar"); androidx.test.espresso.Espresso.pressBack()

        startWorkout()
        compose.clickNode("Adicionar exercício"); waitTag("exercise-picker-list")
        type("deadbug"); compose.waitForNode("Dead bug")
        type("inseto"); compose.waitForNode("Nenhum exercício encontrado.")
    }

    /** RF-220: o crossover aparece como "Duas polias", e um personalizado pode ser marcado assim, com a dica da carga. */
    @Test fun pairedCablesAreShownAndCanBeChosenForCustomExercises() {
        val custom = runBlocking { create(ExerciseDraft("Puxador S20", MuscleParticipations.of(MuscleGroup.CHEST), equipment = Equipment.CABLE)) }
        val native = runBlocking { exercises.observeAll().first().single { it.name == "Crossover na polia" }.id }
        library()
        val list = compose.onNodeWithTag("exercise-library-list")
        fun search(text: String, id: Long) {
            compose.onAllNodes(hasSetTextAction()).onFirst().performTextReplacement(text)
            compose.hideKeyboard()
            compose.waitUntil(15_000) { runCatching { list.performScrollToNode(hasTestTag("exercise-row-$id")) }.isSuccess }
        }
        search("crossover", native); capture("12-crossover")
        compose.onNode(hasTestTag("exercise-row-$native") and hasText("Duas polias", substring = true)).assertExists()

        search("Puxador S20", custom)
        waitTag("exercise-edit-$custom"); compose.onNodeWithTag("exercise-edit-$custom").performClick()
        waitName("Puxador S20")
        compose.onNodeWithTag("exercise-equipment-cable").performScrollTo().assertIsSelected()
        compose.onNodeWithTag("exercise-equipment-cables").performScrollTo().performClick().assertIsSelected()
        compose.onNodeWithTag("exercise-equipment-cable").assertIsNotSelected()
        // Equipamento não é obrigatório: tocar no escolhido desmarca.
        compose.onNodeWithTag("exercise-equipment-cables").performClick().assertIsNotSelected(); capture("13b-sem-equipamento")
        compose.onNodeWithTag("exercise-equipment-cables").performClick().assertIsSelected()
        compose.onNodeWithText("Anote a carga de uma polia: o volume conta as duas.").performScrollTo().assertIsDisplayed()
        capture("13-duas-polias")
        compose.onNodeWithText("Salvar").performClick()
        compose.waitUntil(10_000) { runBlocking { exercises.observeAll().first().single { it.id == custom }.equipment } == Equipment.CABLES }
        waitTag("exercise-library-list")
    }

    /** O tempo mostrado ao concluir a última série fica parado e é o que vai para o histórico. */
    @Test fun completionDialogFreezesTheTimeThatIsSaved() {
        val last = runBlocking {
            sessions.startSession(plans.observePlan(planId).first()!!.workouts.single().id)
            val (weighted, timed, single) = draft().exercises
            weighted.sets.forEach { sessions.saveSetAndSetCompleted(it.id, SetValues(15.0, 10), true) }
            timed.sets.forEach { sessions.saveSetAndSetCompleted(it.id, SetValues(durationSeconds = 30), true) }
            single.sets.single().id.also { sessions.updateSetValues(it, SetValues(40.0, 10)) }
        }
        val id = draft().id
        tab("home"); compose.clickNode("Retomar"); waitTag("session-exercises")
        compose.onNodeWithTag("session-exercises").performScrollToNode(hasTestTag("set-$last-primary"))
        Thread.sleep(2_500)
        compose.onNodeWithTag("set-$last-primary").performClick()
        waitTag("all-done-dialog")
        val time = Regex("(\\d\\d):(\\d\\d) · 5 séries")
        fun shown() = compose.onNode(SemanticsMatcher("tempo") { node ->
            node.config.getOrElse(androidx.compose.ui.semantics.SemanticsProperties.Text) { emptyList() }.any { time.containsMatchIn(it.text) }
        }, useUnmergedTree = true).fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.Text]
            .firstNotNullOf { time.find(it.text) }.destructured.let { (m, s) -> m.toLong() * 60 + s.toLong() }
        val frozen = shown()
        assertTrue("O cronômetro contou antes de congelar", frozen >= 2)
        Thread.sleep(3_500); compose.waitForIdle()
        assertEquals(frozen, shown())
        capture("18-tempo-congelado")
        compose.onNodeWithTag("all-done-finish").performClick()
        compose.waitUntil(10_000) { runBlocking { sessions.observeDraft().first() } == null }
        val saved = runBlocking { sessions.observeSession(id).first()!! }
        assertEquals(frozen, Duration.between(saved.startedAt, saved.finishedAt!!).seconds)
    }

    /** Nome e cor são editados juntos, pelo lápis ou pelo círculo da cor. */
    @Test fun pencilEditsWorkoutNameAndColorTogether() {
        val workout = runBlocking { plans.observePlan(planId).first()!!.workouts.single() }
        tab("plans"); compose.clickNode("Plano S18")
        waitTag("plan-workout-color-edit-${workout.id}")
        val dot = compose.onNodeWithTag("plan-workout-color-${workout.id}", useUnmergedTree = true).fetchSemanticsNode()
        assertTrue(dot.boundsInRoot.right <= compose.onNodeWithText("Costas").fetchSemanticsNode().boundsInRoot.left)
        capture("16-divisao")
        // O círculo abre a mesma edição do lápis, com alvo de 48 dp.
        compose.onNodeWithTag("plan-workout-color-edit-${workout.id}").assertContentDescriptionEquals("Cor de Costas")
            .assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp).performClick()
        compose.onNodeWithTag("workout-edit-dialog").assertExists()
        compose.onNode(hasSetTextAction()).assertTextContains("Costas")
        compose.onNodeWithText("Cancelar").performClick()
        compose.waitUntil(5_000) { compose.onAllNodesWithTag("workout-edit-dialog").fetchSemanticsNodes().isEmpty() }
        compose.onNodeWithContentDescription("Editar Costas").performClick()
        compose.onNodeWithTag("workout-edit-dialog").assertExists()
        // UX-FB-25: 24 cores e o "+" em 5 colunas, sem "Automática"; a atual vem marcada na própria amostra.
        val tags = WorkoutColors.palette.map { "workout-color-" + WorkoutColors.toHex(it).drop(1) } + "workout-color-custom"
        val cells = tags.map { compose.onNodeWithTag(it).fetchSemanticsNode().boundsInRoot }
        assertEquals(List(5) { 5 }, cells.groupBy { it.top }.values.map { it.size })
        assertTrue(compose.onAllNodesWithText("Automática").fetchSemanticsNodes().isEmpty())
        compose.onNodeWithTag("workout-color-" + WorkoutColors.toHex(workout.color).drop(1)).assertIsSelected()
        capture("17-editar-divisao")
        compose.onNode(hasSetTextAction()).performTextReplacement("")
        compose.onNodeWithText("Nome da divisão").assertExists()
        compose.onNode(hasSetTextAction()).performTextReplacement("Dorsal")
        compose.onNodeWithTag("workout-color-0781B3").performScrollTo().performClick().assertIsSelected()

        // "+": cancelar não muda nada; salvar seleciona a cor personalizada na grade.
        compose.onNodeWithTag("workout-color-custom").performScrollTo().performClick()
        compose.onNodeWithTag("custom-color-dialog").assertExists()
        compose.onNodeWithTag("custom-color-hex").assertTextContains("Hexadecimal").performTextReplacement("#12345")
        compose.onNodeWithTag("custom-color-save").assertIsNotEnabled()
        compose.onNodeWithText("Use 6 dígitos de 0–9 e A–F, como #3F51B5.").assertExists()
        compose.onNodeWithTag("custom-color-cancel").performClick()
        compose.waitUntil(5_000) { compose.onAllNodesWithTag("custom-color-dialog").fetchSemanticsNodes().isEmpty() }
        compose.onNodeWithTag("workout-color-0781B3").assertIsSelected()
        compose.onNodeWithTag("workout-color-custom").performScrollTo().performClick()
        compose.onNodeWithTag("custom-color-hex").performTextReplacement("#123456")
        capture("17b-cor-personalizada")
        // Recriar a atividade (rotação) mantém o seletor por cima de "Editar divisão" e o código digitado.
        compose.activityRule.scenario.recreate()
        compose.waitUntil(10_000) { compose.onAllNodesWithTag("custom-color-dialog").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("custom-color-hex").assertTextContains("#123456")
        compose.onNodeWithTag("custom-color-save").assertIsEnabled().performClick()
        compose.waitUntil(5_000) { compose.onAllNodesWithTag("custom-color-dialog").fetchSemanticsNodes().isEmpty() }
        compose.onNodeWithTag("workout-color-123456").performScrollTo().assertIsSelected()
        compose.onNodeWithContentDescription("Cor personalizada #123456").assertExists()
        compose.onNodeWithText("Salvar").performClick()
        compose.waitForNode("Dorsal")
        assertEquals("Dorsal" to 0x123456, runBlocking { plans.observePlan(planId).first()!!.workouts.single() }.let { it.name to it.color })
        // Ao reabrir, a cor personalizada continua na grade e selecionada.
        compose.onNodeWithContentDescription("Editar Dorsal").performClick()
        compose.onNodeWithTag("workout-color-123456").performScrollTo().assertIsSelected()
    }

    @Test fun planMenuEditsTheCustomExerciseAndTheRowEditsTheTarget() {
        val items = runBlocking { plans.observePlan(planId).first()!!.workouts.single().exercises }
        tab("plans"); compose.clickNode("Plano S18")
        waitTag("plan-exercise-menu-${items[0].id}")
        compose.onNodeWithTag("plan-exercise-menu-${items[0].id}").performClick()
        compose.onNodeWithText("Editar exercício").assertIsEnabled()
        compose.onNodeWithText("Trocar exercício").assertExists()
        assertTrue(compose.onAllNodesWithText("Editar meta").fetchSemanticsNodes().isEmpty())
        assertTrue(compose.onAllNodesWithText("Ver exercício").fetchSemanticsNodes().isEmpty())
        capture("10-menu-do-plano")
        compose.onNodeWithText("Editar exercício").performClick()
        waitName("Serrote S18")
        compose.onNodeWithText("Nome").performTextReplacement("Serrote editado S18")
        compose.clickNode("Salvar")
        // O nome novo também está no campo do editor: a volta ao plano é confirmada pelo menu do exercício.
        waitTag("plan-exercise-menu-${items[2].id}")
        compose.waitForNode("Serrote editado S18")
        compose.onNodeWithTag("plan-exercise-menu-${items[2].id}").performScrollTo().performClick()
        compose.onNode(hasText("Editar exercício") and hasClickAction()).assertIsEnabled()
        capture("11-menu-nativo")
        androidx.test.espresso.Espresso.pressBack()

        compose.clickNode("Serrote editado S18")
        val field = compose.onNodeWithTag("target-side-rest").performScrollTo()
        field.assertTextContains("Entre lados (s)").assertTextContains("60")
        capture("12-meta-entre-lados")
        for (bad in listOf("abc", "-1", "1,5", "601")) {
            field.performTextReplacement(bad)
            compose.onNodeWithText("Use segundos inteiros, de 0 a 600.").assertExists()
            compose.onNodeWithText("Salvar").assertIsNotEnabled()
        }
        capture("13-meta-invalida")
        field.performTextReplacement("")
        compose.onNodeWithText("0 = sem descanso entre lados").assertExists()
        compose.clickNode("Salvar")
        compose.waitUntil(10_000) {
            runBlocking { plans.observePlan(planId).first()!!.workouts.single().exercises[0].target.sideRestSeconds } == 0
        }
        // Bilateral não mostra o campo.
        compose.clickNode("Supino reto com barra")
        compose.waitForNode("Descanso")
        assertTrue(compose.onAllNodesWithTag("target-side-rest").fetchSemanticsNodes().isEmpty())
    }

    @Test fun pickerUsesTheSameTreeAndSelectsTheExerciseJustCreated() {
        tab("plans"); compose.clickNode("Plano S18"); compose.clickNode("Adicionar exercício")
        waitTag("exercise-picker-list")
        compose.onNodeWithTag("exercise-picker-list").performScrollToNode(hasTestTag("family-agachamento"))
        compose.onNodeWithTag("family-agachamento").performClick()
        // Tocar no pai só abre as variações: nada é escolhido.
        compose.waitForNode("Agachamento livre"); capture("14-seletor")
        assertEquals(3, runBlocking { plans.observePlan(planId).first()!!.workouts.single().exercises.size })
        compose.clickNode("Cadastrar exercício")
        compose.onNodeWithText("Nome").performTextInput("Criado pelo seletor S18")
        compose.clickNode("Salvar")
        compose.clickNode("Criado pelo seletor S18")
        compose.clickNode("Usar padrão (3 × 8–12, 1:30)"); compose.clickNode("Salvar")
        compose.waitUntil(10_000) {
            runBlocking { plans.observePlan(planId).first()!!.workouts.single().exercises.last().exercise.name } == "Criado pelo seletor S18"
        }
    }

    /** O destaque só aparece depois que a nova ordem foi gravada, some sozinho e não muda a altura do bloco. */
    @Test fun movedExerciseIsHighlightedForAMomentWithoutChangingItsHeight() {
        startWorkout()
        val id = draft().exercises[0].id
        fun height() = compose.onNodeWithTag("exercise-header-$id").fetchSemanticsNode().boundsInRoot.height
        waitTag("exercise-drag-$id")
        val before = height()
        val action = compose.onNodeWithTag("exercise-drag-$id").fetchSemanticsNode().config[SemanticsActions.CustomActions]
            .first { "para baixo" in it.label }
        compose.runOnIdle { assertTrue(action.action()) }
        waitTag("exercise-focus-$id")
        assertEquals(1, draft().exercises.indexOfFirst { it.id == id })
        assertEquals(before, height(), 1f)
        capture("15-destaque")
        compose.onNodeWithTag("exercise-header-$id").assertIsDisplayed()
        compose.waitUntil(6_000) { compose.onAllNodesWithTag("exercise-focus-$id").fetchSemanticsNodes().isEmpty() }
    }

    private fun startWorkout() {
        tab("home"); compose.clickNode("Iniciar")
        compose.waitUntil(10_000) { runBlocking { sessions.observeDraft().first() } != null }
        waitTag("session-exercises")
    }
    private fun library() {
        tab("plans"); compose.onNodeWithTag("plans-subtab-exercises").performClick(); waitTag("exercise-library-list")
    }
    /** Rolar até um item o deixa na borda de baixo, sob o botão "Novo exercício". */
    private fun clearOfNewButton(list: SemanticsNodeInteraction, tag: String) {
        val button = compose.onNode(hasClickAction() and hasAnyDescendant(hasText("Novo exercício")), useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val hidden = compose.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot.bottom - button.top
        // Só o necessário: em tela pequena, rolar demais tira o item da lista.
        if (hidden > 0) list.performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, hidden) }
        compose.waitForIdle()
    }
    /** O cadastro é lido do banco depois de a tela abrir. */
    private fun waitName(name: String) = compose.waitUntil(10_000) {
        compose.onAllNodes(hasText("Nome") and hasText(name, substring = true)).fetchSemanticsNodes().isNotEmpty()
    }
    private fun waitTag(tag: String) = compose.awaitTag(tag)
    private fun tab(name: String) { waitTag("tab-$name"); compose.onNodeWithTag("tab-$name").performClick(); compose.waitForIdle() }

    /** Capturas opcionais para conferência visual; nunca são asserções. */
    private fun capture(name: String) {
        val label = arguments.getString("evidenceTheme") ?: return
        compose.waitForIdle()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.uiAutomation.waitForIdle(300, 5_000)
        val config = instrumentation.targetContext.resources.configuration
        val dir = File(instrumentation.targetContext.getExternalFilesDir(null), "s18-evidence/$label-${config.fontScale}-${config.screenWidthDp}dp").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use {
            assertTrue(requireNotNull(instrumentation.uiAutomation.takeScreenshot()).compress(Bitmap.CompressFormat.PNG, 100, it))
        }
    }
}
