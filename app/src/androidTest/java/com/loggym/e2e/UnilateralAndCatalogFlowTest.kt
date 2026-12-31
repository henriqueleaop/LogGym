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
        hilt.inject(); compose.waitForNode("Escolha seu plano")
        runBlocking {
            preferences.setThemeMode(if (arguments.getString("evidenceTheme") == "dark") ThemeMode.DARK else ThemeMode.LIGHT)
            planId = plans.createPlan("Plano S18"); plans.setActivePlan(planId)
            val workout = plans.addWorkout(planId, "Costas")
            row = create(ExerciseDraft("Serrote S18", MuscleParticipations.of(MuscleGroup.BACK), isUnilateral = true, equipment = Equipment.DUMBBELL))
            plank = create(ExerciseDraft("Lateral S18", MuscleParticipations.of(MuscleGroup.ABS), trackingType = TrackingType.TIME, isUnilateral = true))
            plans.addExerciseToWorkout(workout, row, ExerciseTarget.Repetitions(3, 8, 12, Duration.ofSeconds(90), sideRestSeconds = 60))
            plans.addExerciseToWorkout(workout, plank, ExerciseTarget.Timed(1, 30, Duration.ofSeconds(60), sideRestSeconds = 40))
            plans.addExerciseToWorkout(workout, nativeChoice("Supino reto com barra"), ExerciseTarget.Repetitions(1, 8, 12, Duration.ofSeconds(90)))
            bench = exercises.observeAll().first().single { it.name == "Supino reto com barra" }.id
        }
        compose.clickNode("Pular")
    }

    private suspend fun create(draft: ExerciseDraft) = (exercises.createCustom(draft) as SaveExerciseResult.Saved).exerciseId
    private suspend fun baseOf(id: Long) = exercises.observeAll().first().single { it.id == id }.baseKey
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

    /** UX-FB-62: o toque rápido já preenche o outro lado; na folha a escolha é da série, e o que foi digitado no outro lado fica. */
    @Test fun confirmingASideFillsTheOtherWithTheSameValues() {
        runBlocking {
            sessions.startSession(plans.observePlan(planId).first()!!.workouts.single().id)
            draft().exercises[0].sets.forEachIndexed { i, set -> sessions.updateSetValues(set.id, SetValues(15.0, 10, sidesSplit = true, weightKgRight = 12.0, repsRight = 6 + i)) }
        }
        val sets = draft().exercises[0].sets.map { it.id }
        fun right(index: Int) = draft().exercises[0].sets[index].let { if (it.sidesSplit) it.weightKgRight to it.repsRight else it.weightKg to it.reps }
        tab("home"); compose.clickNode("Retomar"); waitTag("session-exercises")
        compose.onNodeWithTag("set-${sets[0]}-left-primary").performScrollTo().performClick()
        compose.waitUntil(10_000) { draft().exercises[0].sets[0].confirmedSide == SetSide.LEFT }
        assertEquals(15.0 to 10, right(0)); assertEquals(12.0 to 7, right(1))
        compose.waitForIdle(); capture("20-outro-lado-preenchido")
        // O segundo lado não tem a quem repetir.
        compose.onNodeWithTag("set-${sets[0]}-right-edit").performScrollTo().performClick(); waitTag("set-editor-${sets[0]}-right")
        compose.onNodeWithTag("set-${sets[0]}-reps").assertTextContains("10"); compose.onNodeWithTag("set-mirror").assertDoesNotExist()
        compose.onNodeWithText("Confirmar lado").performClick()
        compose.waitUntil(10_000) { draft().exercises[0].sets[0].isCompleted }

        // Digitar em um lado e salvar não preenche nada; depois disso, marcar o outro não apaga o que foi digitado.
        compose.onNodeWithTag("set-${sets[1]}-right-edit").performScrollTo().performClick(); waitTag("set-editor-${sets[1]}-right")
        compose.onNodeWithTag("set-mirror").performScrollTo().assertIsOn().assertHeightIsAtLeast(androidx.compose.ui.unit.Dp(48f)); capture("21-folha-outro-lado")
        compose.onNodeWithTag("set-${sets[1]}-reps").performTextReplacement("5")
        androidx.test.espresso.Espresso.closeSoftKeyboard()
        compose.onNodeWithText("Salvar").performClick()
        compose.waitUntil(10_000) { right(1) == (12.0 to 5) }
        assertEquals(10, draft().exercises[0].sets[1].reps)
        compose.onNodeWithTag("set-${sets[1]}-left-primary").performScrollTo().performClick()
        compose.waitUntil(10_000) { draft().exercises[0].sets[1].confirmedSide == SetSide.LEFT }
        assertEquals(12.0 to 5, right(1))

        // Desligada em Ajustes, a opção também nasce desligada na folha.
        androidx.test.espresso.Espresso.pressBack(); tab("settings"); waitTag("settings-mirror-sides")
        compose.onNodeWithTag("settings-mirror-sides").performScrollTo().assertIsOn().performClick()
        compose.waitUntil(10_000) { runBlocking { !preferences.settings.first().mirrorSidesEnabled } }
        compose.onNodeWithTag("settings-mirror-sides").assertIsOff(); capture("24-ajustes-outro-lado")
        tab("home"); compose.clickNode("Retomar"); waitTag("session-exercises")
        compose.onNodeWithTag("set-${sets[2]}-left-edit").performScrollTo().performClick(); waitTag("set-editor-${sets[2]}-left")
        compose.onNodeWithTag("set-mirror").performScrollTo().assertIsOff()
        compose.onNodeWithText("Confirmar lado").performClick()
        compose.waitUntil(10_000) { draft().exercises[0].sets[2].confirmedSide == SetSide.LEFT }
        assertEquals(12.0 to 8, right(2))
    }

    /** UX-FB-63: descanso e faixa mudam sem sair do treino, pelo menu, pelos detalhes e pelo próprio descanso. */
    @Test fun targetAndRestCanBeChangedDuringTheWorkout() {
        startWorkout()
        val row = draft().exercises[0]
        runBlocking { row.sets.forEach { sessions.updateSetValues(it.id, SetValues(15.0, 10)) } }
        fun plan() = runBlocking { plans.observePlan(planId).first()!!.workouts.single().exercises[0].target }
        compose.onNodeWithContentDescription("Mais opções de Serrote S18").performClick(); capture("22-menu")
        compose.onNodeWithTag("exercise-target-edit-${row.id}").performClick(); waitTag("target-sheet"); capture("23-meta-no-treino")
        compose.onNodeWithTag("target-update-plan").performScrollTo().assertIsOff().assertHeightIsAtLeast(48.dp)
        compose.onNodeWithTag("target-rest-120").performScrollTo().performClick(); compose.onNodeWithTag("target-save").performClick()
        compose.waitUntil(10_000) { draft().exercises[0].target.rest.seconds == 120L }
        assertEquals(90L, plan().rest.seconds)
        compose.waitUntil(10_000) { compose.onAllNodesWithTag("target-sheet").fetchSemanticsNodes().isEmpty() }

        // Pelos detalhes, e também no plano.
        compose.onNodeWithTag("exercise-title-${row.id}").performClick(); waitTag("session-details-edit-target"); capture("24-detalhes")
        compose.onNodeWithTag("session-details-edit-target").assertHeightIsAtLeast(48.dp).performClick(); waitTag("target-save")
        compose.onNodeWithTag("target-update-plan").performScrollTo().performClick().assertIsOn()
        compose.onNodeWithTag("target-reps-6-8").performScrollTo().performClick(); capture("25-meta-e-plano"); compose.onNodeWithTag("target-save").performClick()
        compose.waitUntil(10_000) { plan() == draft().exercises[0].target }
        assertEquals(listOf<Any?>(6, 8, 120L), (plan() as ExerciseTarget.Repetitions).let { listOf(it.repMin, it.repMax, it.rest.seconds) })
        compose.waitUntil(10_000) { compose.onAllNodesWithTag("target-sheet").fetchSemanticsNodes().isEmpty() }

        // Com o descanso correndo, o lápis dele leva ao mesmo exercício e o novo tempo já vale.
        compose.onNodeWithTag("set-${row.sets[0].id}-left-primary").performScrollTo().performClick(); waitTag("rest-edit"); capture("26-descanso")
        compose.onNodeWithTag("rest-edit").assertHeightIsAtLeast(48.dp).performClick(); waitTag("target-side-rest-30"); capture("27-meta-pelo-descanso")
        // Já abre na parte do descanso, sem rolar.
        compose.onNodeWithTag("target-side-rest-30").assertIsDisplayed().performClick(); compose.onNodeWithTag("target-save").performClick()
        compose.waitUntil(10_000) { draft().restTimer?.let { Duration.between(it.startedAt, it.endsAt).seconds } == 30L }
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

    /** UX-FB-30: a biblioteca só tem exercícios pai; as variações e as ações delas ficam dentro de cada um. */
    @Test fun libraryListsParentsAndEachOneHoldsItsVariations() {
        library()
        val list = compose.onNodeWithTag("exercise-library-list")
        waitTag("base-abdominal"); capture("07-biblioteca")
        assertTrue(compose.onAllNodesWithText("Supino reto com barra").fetchSemanticsNodes().isEmpty())
        list.performScrollToNode(hasTestTag("base-supino"))
        compose.onNode(hasTestTag("base-supino") and hasText("1 variação salva", substring = true)).assertExists()
        // Só o que a pessoa usa ou salvou fica gravado.
        assertEquals(setOf(bench, row, plank), runBlocking { exercises.observeAll().first() }.map { it.id }.toSet())

        compose.openBase("Supino"); waitTag("exercise-row-$bench"); capture("08-pai-aberto")
        // UX-FB-64: as comuns ficam recolhidas quando já há salvas e, abertas, juntam por tipo com os músculos uma vez.
        compose.onNodeWithTag("base-common").performClick(); compose.waitForNode("Convergente")
        compose.onAllNodesWithText("Peito, Ombros, Tríceps").assertCountEquals(1); capture("08a-variacoes-comuns")
        compose.onNodeWithTag("base-common").performClick()
        // UX-FB-21: o nativo também pode ser editado, mas nunca excluído.
        compose.activityRule.scenario.recreate(); waitTag("exercise-row-$bench")
        // Sair da biblioteca não tira do plano: a variação só muda de lugar na tela do pai.
        compose.onNodeWithTag("exercise-row-$bench").performClick()
        compose.waitForNode("Exercício nativo")
        compose.onNodeWithTag("exercise-details-edit").assertExists(); compose.onNodeWithTag("exercise-details-delete").assertDoesNotExist()
        // A observação abre por cima dos detalhes e volta a eles; o contador alinha com a borda do campo.
        compose.onNodeWithTag("exercise-details-note").performScrollTo().performClick(); waitTag("user-note-field")
        compose.onNodeWithTag("user-note-field").performTextReplacement("furo 3"); capture("08c-observacao")
        assertEquals(compose.onNodeWithTag("user-note-field").fetchSemanticsNode().boundsInRoot.left,
            compose.onNodeWithTag("user-note-field-counter").fetchSemanticsNode().boundsInRoot.left, 1f)
        compose.onNodeWithTag("user-note-save").performClick()
        compose.waitUntil(10_000) { runBlocking { exercises.observeAll().first() }.single { it.id == bench }.userNote == "furo 3" }
        compose.waitUntil(10_000) { compose.onAllNodesWithTag("user-note-field").fetchSemanticsNodes().isEmpty() }
        compose.onNodeWithTag("exercise-details-note").assert(hasText("furo 3")); capture("08d-detalhes")
        compose.onNodeWithTag("exercise-library-toggle").performScrollTo().performClick().assertIsOff(); compose.clickNode("Fechar")
        waitTag("base-others"); assertTrue(compose.onAllNodesWithTag("exercise-row-$bench").fetchSemanticsNodes().isEmpty())
        compose.onNodeWithTag("base-others").performClick(); waitTag("exercise-row-$bench"); capture("08b-fora-da-biblioteca")
        assertEquals(3, runBlocking { plans.observePlan(planId).first()!!.workouts.single().exercises.size })
        compose.onNodeWithTag("exercise-row-$bench").performClick()
        toggle("exercise-library-toggle"); compose.clickNode("Fechar")
        compose.waitUntil(10_000) { compose.onAllNodesWithTag("base-others").fetchSemanticsNodes().isEmpty() }
        androidx.test.espresso.Espresso.pressBack(); waitTag("exercise-library-list")

        compose.onAllNodes(hasSetTextAction()).onFirst().performTextReplacement("barra supino")
        compose.hideKeyboard(); waitTag("base-supino"); capture("09-busca")
        compose.onAllNodes(hasSetTextAction()).onFirst().performTextReplacement("serrote")
        compose.hideKeyboard(); compose.openBase("Serrote S18"); waitTag("exercise-row-$row")
        compose.onNodeWithTag("exercise-row-$row").assertHeightIsAtLeast(androidx.compose.ui.unit.Dp(48f)); compose.openVariation(row)
        compose.onNodeWithTag("exercise-details-delete").performScrollTo().performClick(); compose.clickNode("Cancelar")
        compose.editVariation(row)
        waitName("Serrote S18")
    }

    /** UX-FB-42: os abdominais ficam em um pai só, com os tipos em um menu; o registro segue o tipo, e cardio não aparece. */
    @Test fun absAreOneBaseWithTheirTypesInAMenu() {
        fun items() = runBlocking { plans.observePlan(planId).first()!!.workouts.single().exercises }
        tab("plans"); compose.clickNode("Plano S18"); compose.clickNode("Adicionar exercício"); waitTag("exercise-picker-list")
        compose.onNodeWithTag("exercise-picker-search").performTextReplacement("esteira"); compose.hideKeyboard()
        compose.waitUntil(10_000) { compose.onAllNodesWithTag("base-esteira").fetchSemanticsNodes().isEmpty() && compose.onAllNodesWithTag("base-supino").fetchSemanticsNodes().isEmpty() }
        compose.onNodeWithTag("exercise-picker-search").performTextReplacement("prancha lateral"); compose.hideKeyboard()
        compose.openBase("Abdominal", "exercise-picker-list"); waitTag("variation-type")
        compose.onNodeWithTag("variation-type").assert(hasText("Prancha lateral")).assertHeightIsAtLeast(androidx.compose.ui.unit.Dp(48f)).performScrollTo().performClick()
        waitTag("variation-type-prancha_lateral"); compose.onNodeWithTag("variation-type-prancha_lateral").assertIsSelected()
        compose.onNodeWithTag("variation-type-crunch").performScrollTo().performClick()
        compose.chooseOption("variation-equipment", "variation-equipment-option-cable"); status("Abdominal supra", "Polia", NEW)
        compose.chooseOption("variation-type", "variation-type-prancha"); status("Prancha", null, NEW)
        // "Nova" é a última opção do menu; sem nome não dá para seguir, e escolher outra desiste dela.
        compose.chooseOption("variation-type", "variation-type-new"); waitTag("variation-type-name")
        compose.waitForNode("Dê um nome à variação."); compose.onNodeWithTag("variation-next").assertIsNotEnabled()
        compose.chooseOption("variation-type", "variation-type-prancha"); compose.onNodeWithTag("variation-type-name").assertDoesNotExist(); status("Prancha", null, NEW)
        compose.defineTarget(); compose.onNodeWithTag("variation-confirm").performClick()
        compose.waitUntil(10_000) { items().size == 4 }
        assertEquals(listOf("Prancha", "abdominal", TrackingType.TIME), items().last().exercise.let { listOf(it.name, it.baseKey, it.trackingType) })
    }

    /** UX-FB-30: "Rosca" → Martelo → equipamento e execução, tudo na mesma folha, com a chave da biblioteca desligada. */
    @Test fun guidedChoiceBuildsVariationsWithTheirOwnHistory() {
        fun items() = runBlocking { plans.observePlan(planId).first()!!.workouts.single().exercises }
        fun picker() { compose.clickNode("Adicionar exercício"); waitTag("exercise-picker-list") }
        fun choose(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        tab("plans"); compose.clickNode("Plano S18"); picker()
        compose.onNodeWithTag("exercise-picker-search").performTextReplacement("Rosca"); compose.hideKeyboard()
        compose.openBase("Rosca", "exercise-picker-list"); waitTag("variation-type"); capture("19-folha-rosca")
        compose.chooseOption("variation-type", "variation-type-martelo"); compose.onNodeWithTag("variation-type").assert(hasText("Martelo"))
        // UX-FB-42: a lista completa abre à parte, com os sugeridos antes.
        choose("variation-equipment"); waitTag("variation-equipment-option-kettlebell"); capture("19b-todos-os-equipamentos")
        choose("variation-equipment-option-kettlebell")
        status("Rosca martelo", "Kettlebell", NEW)
        compose.onNodeWithTag("variation-save").performScrollTo().assertIsOff()
        // Rotação: a escolha continua na folha.
        compose.activityRule.scenario.recreate(); waitTag("variation-equipment")
        compose.onNodeWithTag("variation-equipment").assert(hasText("Kettlebell")); capture("20-variacao-nova")
        // A meta é outra etapa: o gesto de voltar retorna à variação, com a escolha e o que foi digitado.
        compose.defineTarget(); capture("20b-meta")
        compose.typeTarget("target-rest", "75"); compose.hideKeyboard()
        compose.activityRule.scenario.recreate(); waitTag("variation-confirm")
        androidx.test.espresso.Espresso.pressBack(); waitTag("variation-next"); compose.onNodeWithTag("variation-muscles").assertExists()
        compose.onNodeWithTag("variation-equipment").assert(hasText("Kettlebell"))
        compose.defineTarget(); compose.onNodeWithTag("target-rest").assert(hasText("75"))
        compose.typeTarget("target-sets", "")
        // Sem séries, nada é gravado e a folha rola até o motivo.
        compose.onNodeWithTag("variation-confirm").performClick()
        compose.waitForNode("Informe a quantidade de séries."); compose.onNodeWithText("Informe a quantidade de séries.").assertIsDisplayed()
        assertEquals(3, items().size)
        compose.hideKeyboard(); choose("target-sets-3")
        compose.onNodeWithTag("variation-confirm").performClick()
        compose.waitUntil(10_000) { items().size == 4 }
        val created = items().last().exercise
        assertEquals(listOf("Rosca martelo com kettlebell", "rosca_de_biceps", Equipment.KETTLEBELL, false), listOf(created.name, created.baseKey, created.equipment, created.inLibrary))

        // UX-FB-65: o jeito e a posição se combinam; a execução e o equipamento ficam nos comuns das duas coisas.
        picker(); compose.openBase("Rosca", "exercise-picker-list"); waitTag("variation-type")
        compose.chooseOption("variation-type", "variation-type-martelo"); compose.onNodeWithTag("variation-type-detail").assert(hasText("Livre"))
        choose("variation-type-detail"); waitTag("variation-detail-scott"); capture("20d-onde")
        choose("variation-detail-scott"); status("Rosca martelo Scott", "Dois halteres", NEW); capture("20e-martelo-no-scott")
        compose.onNodeWithTag("variation-type").assert(hasText("Martelo")); compose.onNodeWithTag("variation-type-detail").assert(hasText("Banco Scott"))
        compose.chooseOption("variation-type", "variation-type-direta"); status("Rosca Scott", "Dois halteres", NEW)
        androidx.test.espresso.Espresso.pressBack(); waitTag("exercise-picker-list"); androidx.test.espresso.Espresso.pressBack()

        // A mesma combinação é o mesmo exercício; outro equipamento é outro.
        picker(); compose.openBase("Rosca", "exercise-picker-list"); waitTag("variation-type")
        compose.chooseOption("variation-type", "variation-type-martelo"); compose.onNodeWithTag("variation-equipment").assert(hasText("Dois halteres"))
        toggle("variation-save")
        compose.defineTarget(); compose.onNodeWithTag("variation-confirm").performClick()
        compose.waitUntil(10_000) { items().size == 5 }
        val saved = items().last().exercise
        assertTrue(saved.inLibrary); assertNotEquals(created.id, saved.id); assertEquals(created.baseKey, saved.baseKey)

        // Na próxima vez, a salva é um atalho, e a folha avisa que ela já está no treino.
        picker(); compose.openBase("Rosca", "exercise-picker-list"); waitTag("saved-variation-${saved.id}"); capture("21-suas-variacoes")
        assertTrue(compose.onAllNodesWithTag("saved-variation-${created.id}").fetchSemanticsNodes().isEmpty())
        choose("saved-variation-${saved.id}")
        status("Rosca martelo", "Dois halteres", "Esta variação já está neste treino.")
        assertEquals(5, items().size)
    }


    /** UX-FB-43 e UX-FB-48: a pegada é uma escolha à parte, e a meta se resolve em toques, sem abrir o teclado. */
    @Test fun gripIsItsOwnChoiceAndTheTargetTakesOnlyTaps() {
        fun items() = runBlocking { plans.observePlan(planId).first()!!.workouts.single().exercises }
        fun tap(tag: String) { compose.awaitTag(tag); compose.onNodeWithTag(tag).performScrollTo().performClick(); compose.waitForIdle() }
        tab("plans"); compose.clickNode("Plano S18"); compose.clickNode("Adicionar exercício"); waitTag("exercise-picker-list")
        compose.onNodeWithTag("exercise-picker-search").performTextReplacement("remada baixa supinada"); compose.hideKeyboard()
        compose.openBase("Remada", "exercise-picker-list"); waitTag("variation-type")
        // A busca abre o movimento com a pegada já marcada.
        compose.onNodeWithTag("variation-type").assert(hasText("Baixa")); compose.onNodeWithTag("variation-trait-grip").assert(hasText("Supinada"))
        capture("23-pegada")
        // O equipamento decide o que aparece: sem polia, não há altura dela.
        tap("variation-traits-more"); compose.onNodeWithTag("variation-trait-pulley").assertExists()
        compose.chooseOption("variation-type", "variation-type-curvada"); compose.chooseOption("variation-equipment", "variation-equipment-option-barbell")
        compose.onNodeWithTag("variation-trait-pulley").assertDoesNotExist()
        compose.chooseOption("variation-trait-grip", "variation-trait-grip=supinated"); compose.chooseOption("variation-trait-width", "variation-trait-width=wide")
        status("Remada curvada", "Aberta · Supinada · Barra", NEW)
        // "Não informado" tira a característica.
        compose.chooseOption("variation-trait-width", "variation-trait-none"); status("Remada curvada", "Supinada · Barra", NEW)
        compose.defineTarget(); capture("24-meta")
        compose.onNodeWithTag("target-sets-3").assertIsSelected(); compose.onNodeWithTag("target-reps-8-12").assertIsSelected()
        tap("target-sets-4"); tap("target-reps-other"); tap("target-rep-min-less"); tap("target-rep-min-less"); tap("target-rep-max-more")
        tap("target-rest-120"); capture("25-meta-ajustada")
        compose.onNodeWithTag("variation-confirm").performClick()
        compose.waitUntil(10_000) { items().size == 4 }
        val item = items().last()
        assertEquals(listOf("Remada curvada com barra supinada", "curvada", "grip=supinated", Equipment.BARBELL),
            listOf(item.exercise.name, item.exercise.type.key, item.exercise.traits.encode(), item.exercise.equipment))
        assertEquals(ExerciseTarget.Repetitions(4, 6, 13, java.time.Duration.ofSeconds(120)), item.target)
        // No plano, o título curto e, embaixo, o que o diferencia.
        compose.waitForNode("Remada curvada"); compose.waitForNode("Supinada · Barra")
    }

    /** UX-FB-58: pés baixos e afastados ao mesmo tempo, do cadastro ao treino. */
    @Test fun legPressTakesFeetPositionAndStanceTogether() {
        fun items() = runBlocking { plans.observePlan(planId).first()!!.workouts.single().exercises }
        tab("plans"); compose.clickNode("Plano S18"); compose.clickNode("Adicionar exercício"); waitTag("exercise-picker-list")
        compose.onNodeWithTag("exercise-picker-search").performTextReplacement("leg press 45"); compose.hideKeyboard()
        compose.openBase("Leg press", "exercise-picker-list"); waitTag("variation-type")
        compose.chooseOption("variation-trait-feet", "variation-trait-feet=low"); status("Leg press 45°", "Baixos · Máquina", NEW)
        compose.chooseOption("variation-trait-stance", "variation-trait-feet=wide"); status("Leg press 45°", "Baixos · Afastados · Máquina", NEW)
        // Mudar uma não mexe na outra.
        compose.onNodeWithTag("variation-trait-feet").performScrollTo().assert(hasText("Posição dos pés")).assert(hasText("Baixos"))
        compose.onNodeWithTag("variation-trait-stance").performScrollTo().assert(hasText("Abertura dos pés")).assert(hasText("Afastados")); capture("27-pes")
        compose.defineTarget(); compose.onNodeWithTag("variation-confirm").performClick()
        compose.waitUntil(10_000) { items().size == 4 }
        val item = items().last()
        assertEquals("feet=low,feet=wide", item.exercise.traits.encode())
        compose.waitForNode("Pés baixos · Afastados · Máquina"); capture("28-pes-no-plano")
        runBlocking { sessions.startSession(plans.observePlan(planId).first()!!.workouts.single().id) }
        assertEquals("Leg press 45° com pés baixos e afastados na máquina", draft().exercises.last().name)
    }

    /** UX-FB-60: sem o cotovelo, a remada pergunta; a resposta muda a participação, que diz o porquê e volta a ser a sugerida. */
    @Test fun rowAsksForTheElbowAndExplainsTheSuggestion() {
        tab("plans"); compose.clickNode("Plano S18"); compose.clickNode("Adicionar exercício"); waitTag("exercise-picker-list")
        compose.onNodeWithTag("exercise-picker-search").performTextReplacement("remada baixa"); compose.hideKeyboard()
        compose.openBase("Remada", "exercise-picker-list"); waitTag("variation-type")
        // UX-FB-67: o triângulo já diz por onde passa o cotovelo, então não há o que perguntar.
        compose.onNodeWithTag("variation-trait-elbow").performScrollTo().assert(hasText("Rente ao corpo, pela pegada")); capture("29-cotovelo-pela-pegada")
        compose.onNodeWithTag("participation-question").assertDoesNotExist()
        compose.chooseOption("variation-trait-handle", "variation-trait-handle=straight_bar"); compose.waitForIdle()
        compose.onNodeWithTag("variation-trait-elbow").performScrollTo().assert(hasText("Não informado"))
        compose.onNodeWithTag("participation-question").performScrollTo().assertIsDisplayed(); capture("29-pergunta")
        compose.onNodeWithTag("variation-muscle-lats").assert(hasText("Grupo principal"))
        // Os desenhos das opções, à vista ao abrir cada menu.
        for (kind in listOf("elbow", "grip", "handle")) {
            compose.onNodeWithTag("variation-trait-$kind").performScrollTo().performClick(); compose.waitForIdle(); capture("31-desenhos-$kind")
            InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK); compose.waitForIdle()
        }
        compose.onNodeWithTag("variation-equipment").performScrollTo().performClick(); compose.awaitTag("variation-equipment-option-cable"); capture("31-desenhos-equipamento")
        compose.onNodeWithTag("variation-equipment-option-safety_bar").performScrollTo(); compose.waitForIdle(); capture("31-desenhos-equipamento-meio")
        compose.onNodeWithTag("variation-equipment-option-dumbbell").performScrollTo(); compose.waitForIdle(); capture("31-desenhos-equipamento-fim")
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK); compose.waitForIdle()
        compose.onNodeWithTag("participation-answer-elbow=flared").performScrollTo().performClick()
        compose.waitUntil(10_000) { compose.onAllNodesWithTag("participation-question").fetchSemanticsNodes().isEmpty() }
        compose.onNodeWithTag("variation-trait-elbow").performScrollTo().assert(hasText("Aberto"))
        compose.onNodeWithTag("variation-muscle-rhomboids").performScrollTo().assert(hasText("Grupo principal")); compose.onNodeWithTag("variation-muscle-lats").assert(hasText("0,5"))
        compose.onNodeWithTag("participation-why").performScrollTo().performClick(); compose.onNodeWithTag("participation-evidence").performScrollTo().assertIsDisplayed(); capture("30-porque")
        // UX-FB-78: a mesma linha recolhe e volta a abrir.
        compose.onNodeWithTag("participation-why").performScrollTo().performClick(); compose.onNodeWithTag("participation-reasons").assertDoesNotExist()
        compose.onNodeWithTag("participation-why").performClick(); compose.onNodeWithTag("participation-reasons").assertExists()
        compose.onNodeWithTag("participation-why").performScrollTo().performClick(); compose.onNodeWithTag("participation-reasons").assertDoesNotExist()
        // Ajustada pela pessoa, a participação oferece a volta.
        compose.onNodeWithTag("variation-muscles-edit").performScrollTo().performClick()
        compose.onNodeWithTag("exercise-factor-lats").performScrollTo().performTextReplacement("0,75"); compose.hideKeyboard()
        compose.onNodeWithTag("variation-muscles-done").performScrollTo().performClick()
        compose.onNodeWithTag("variation-muscle-lats").performScrollTo().assert(hasText("0,75"))
        compose.onNodeWithTag("variation-muscles-suggested").performScrollTo().performClick()
        compose.waitUntil(10_000) { compose.onAllNodes(hasTestTag("variation-muscle-lats") and hasText("0,5")).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("variation-muscles-suggested").assertDoesNotExist()
    }

    /** UX-FB-59: o caso central da revisão, da escolha ao treino. */
    @Test fun oneArmRowTakesHandleElbowAndSupportTogether() {
        fun items() = runBlocking { plans.observePlan(planId).first()!!.workouts.single().exercises }
        tab("plans"); compose.clickNode("Plano S18"); compose.clickNode("Adicionar exercício"); waitTag("exercise-picker-list")
        compose.onNodeWithTag("exercise-picker-search").performTextReplacement("remada baixa unilateral"); compose.hideKeyboard()
        compose.openBase("Remada", "exercise-picker-list"); waitTag("variation-type"); capture("31-remada-unilateral")
        compose.onNodeWithTag("variation-trait-width").assertDoesNotExist()
        compose.onNodeWithTag("variation-trait-handle").performScrollTo().assert(hasText("Não informado")).performClick()
        waitTag("variation-trait-handle=single"); compose.onNodeWithTag("variation-trait-handle=triangle").assertDoesNotExist(); capture("32-pegadores")
        compose.onNodeWithTag("variation-trait-handle=single").performClick(); compose.waitForIdle()
        compose.chooseOption("variation-trait-grip", "variation-trait-grip=neutral")
        compose.chooseOption("variation-trait-elbow", "variation-trait-elbow=tucked")
        compose.chooseOption("variation-trait-support", "variation-trait-position=chest_supported")
        compose.onNodeWithTag("variation-trait-elbow").performScrollTo().assert(hasText("Caminho do cotovelo")).assert(hasText("Rente ao corpo"))
        compose.onNodeWithTag("variation-trait-support").performScrollTo().assert(hasText("Apoio do corpo")).assert(hasText("Peito apoiado")); capture("33-cotovelo-e-apoio")
        compose.defineTarget(); compose.onNodeWithTag("variation-confirm").performClick()
        compose.waitUntil(10_000) { items().size == 4 }
        val added = items().last().exercise
        assertEquals("elbow=tucked,grip=neutral,handle=single,position=chest_supported", added.traits.encode())
        assertTrue(added.isUnilateral); assertEquals(100 to 50, added.muscles.factors[MuscleGroup.LATS] to added.muscles.factors[MuscleGroup.RHOMBOIDS])
        compose.waitForNode("Neutra · Manopla individual · Cotovelo rente · Peito apoiado · Polia · Unilateral"); capture("34-remada-no-plano")
    }

    /**
     * UX-FB-48: a remada cavalinho com apoio aberta e pronada e a semipronada são variações diferentes. Trocar abre na atual, mostra a
     * última carga e não deixa trocar por ela mesma.
     */
    @Test fun gripAndWidthSplitTheSupportedRowIntoTwoVariations() {
        fun tap(tag: String) { compose.awaitTag(tag); compose.onNodeWithTag(tag).performScrollTo().performClick(); compose.waitForIdle() }
        val (workout, pronated) = runBlocking {
            val workout = plans.observePlan(planId).first()!!.workouts.single().id
            val native = com.loggym.data.seed.NativeExercises.byKey.getValue("remada_cavalinho_com_apoio_de_peito")
            plans.addExerciseToWorkout(workout, ExerciseChoice.New(VariationDraft("remada", native.catalog.type, Equipment.MACHINE_PLATES, muscles = native.muscles,
                traits = VariationTraits.of(VariationTrait.WIDE, VariationTrait.PRONATED)), saveToLibrary = true), ExerciseTarget.Repetitions(1, 8, 12, Duration.ofSeconds(90)))
            val item = plans.observePlan(planId).first()!!.workouts.single().exercises.last()
            sessions.startSession(workout)
            draft().exercises.last().sets.first().let { sessions.saveSetAndSetCompleted(it.id, SetValues(40.0, 10), true) }
            sessions.finishSession(draft().id); item to item.exercise.id
        }
        tab("plans"); compose.clickNode("Plano S18"); waitTag("plan-exercise-menu-${workout.id}")
        compose.waitForNode("Aberta · Pronada · Máquina de anilhas")
        compose.onNodeWithTag("plan-exercise-menu-${workout.id}").performScrollTo().performClick(); compose.clickNode("Trocar variação")
        waitTag("saved-variation-$pronated"); capture("26-trocar-variacao")
        compose.onNodeWithTag("saved-variation-$pronated").assertIsSelected().assert(hasText("Atual · 40 kg × 10", substring = true))
        compose.onNodeWithTag("variation-confirm").assertIsNotEnabled()
        compose.chooseOption("variation-trait-grip", "variation-trait-grip=semi_pronated"); status("Remada cavalinho com apoio de peito", "Aberta · Semipronada · Máquina", NEW)
        compose.onNodeWithTag("variation-confirm").assertIsEnabled().performClick()
        fun current() = runBlocking { plans.observePlan(planId).first()!!.workouts.single().exercises.last().exercise }
        compose.waitUntil(10_000) { current().id != pronated }
        assertEquals("grip=semi_pronated,width=wide", current().traits.encode())
        // O treino já feito continua na pronada.
        assertEquals(listOf(pronated), runBlocking { sessions.observeSession(sessions.observeHistory().first().single().id).first()!!.exercises.map { it.exerciseId }.takeLast(1) })
        compose.waitForNode("Aberta · Semipronada · Máquina de anilhas")
    }

    /**
     * UX-FB-51: a participação está sempre à vista. Na variação atual, mudar só ela não mexe no exercício nem na meta; numa nova,
     * aparece o que muda em relação à que sai.
     */
    @Test fun swapShowsAndEditsTheParticipation() {
        fun tap(tag: String) { compose.awaitTag(tag); compose.onNodeWithTag(tag).performScrollTo().performClick(); compose.waitForIdle() }
        fun item() = runBlocking { plans.observePlan(planId).first()!!.workouts.single().exercises.last() }
        fun swap() {
            compose.awaitTag("plan-exercise-menu-${item().id}")
            compose.onNodeWithTag("plan-exercise-menu-${item().id}").performScrollTo().performClick(); compose.clickNode("Trocar variação"); waitTag("variation-muscles")
        }
        val before = runBlocking {
            val workout = plans.observePlan(planId).first()!!.workouts.single().id
            plans.addExerciseToWorkout(workout, nativeChoice("Remada curvada com barra"), ExerciseTarget.Repetitions(4, 6, 9, Duration.ofSeconds(90))); item()
        }
        tab("plans"); compose.clickNode("Plano S18"); swap(); capture("28-participacao")
        compose.onNodeWithTag("variation-muscle-lats").assert(hasText("1")); compose.onNodeWithTag("variation-muscle-biceps").assert(hasText("0,5"))
        compose.onNodeWithTag("variation-confirm").assertIsNotEnabled()
        tap("variation-muscles-edit")
        compose.onNodeWithTag("exercise-factor-biceps").performScrollTo().performTextReplacement("9"); compose.hideKeyboard()
        compose.waitForNode("A participação vai de 0 a 1."); compose.onNodeWithTag("variation-confirm").assertIsNotEnabled(); capture("29-participacao-invalida")
        compose.onNodeWithTag("exercise-factor-biceps").performScrollTo().performTextReplacement("0,8"); compose.hideKeyboard()
        compose.waitForNode("Só a participação muscular vai mudar.")
        // Rotação: o que foi digitado continua.
        compose.activityRule.scenario.recreate(); waitTag("variation-confirm"); compose.onNodeWithTag("exercise-factor-biceps").assert(hasText("0,8"))
        compose.onNodeWithTag("variation-confirm").assert(hasText("Salvar participação")).performClick()
        compose.waitUntil(10_000) { item().exercise.muscles.contribution(MuscleGroup.BICEPS) == 80 }
        assertEquals(listOf(before.id, before.exercise.id, before.target), listOf(item().id, item().exercise.id, item().target))
        assertFalse("Continua nativo", item().exercise.isCustom)

        swap(); compose.chooseOption("variation-equipment", "variation-equipment-option-kettlebell")
        tap("variation-muscles-edit"); compose.onNodeWithTag("exercise-factor-lats").performScrollTo().performTextReplacement("0,5"); compose.hideKeyboard()
        tap("variation-muscles-done"); compose.onNodeWithTag("variation-muscle-lats").performScrollTo().assert(hasText("0,5")).assert(hasText("Antes: 1")); capture("30-participacao-antes")
        compose.onNodeWithTag("variation-confirm").performClick()
        compose.waitUntil(10_000) { item().exercise.id != before.exercise.id }
        assertEquals(50, item().exercise.muscles.contribution(MuscleGroup.LATS)); assertEquals(before.target, item().target)
    }

    /** UX-FB-49: filtrar, limpar e salvar uma combinação comum sem passar por um treino. */
    @Test fun libraryFiltersAndSavesACommonVariation() {
        library()
        // Por variação: o pai como título e, embaixo dele, as da pessoa. O toque abre os detalhes da variação.
        fun show(option: String) {
            compose.onNodeWithTag("library-show").performScrollTo().performClick(); waitTag(option); compose.onNodeWithTag(option).performClick()
            compose.onNodeWithTag("library-show-done").performClick(); compose.waitUntil(10_000) { compose.onAllNodesWithTag(option).fetchSemanticsNodes().isEmpty() }
        }
        show("library-by-variation"); compose.waitForNode("3 variações em 3 exercícios")
        compose.onNodeWithTag("exercise-library-list").performScrollToNode(hasTestTag("group-supino"))
        compose.onNodeWithTag("exercise-library-list").performScrollToNode(hasTestTag("variation-row-$bench"))
        // Em tela pequena, a linha pode estar embaixo do botão flutuante; a lista rola além dele.
        compose.onNodeWithTag("exercise-library-list").performTouchInput { swipeUp() }; compose.waitForIdle(); capture("27-por-variacao")
        compose.onNodeWithTag("variation-row-$bench").assert(hasText("Reto · Pronada · Barra")).performClick(); waitTag("exercise-details")
        compose.clickNode("Fechar"); compose.pressBackWhenWindowFocused(); waitTag("exercise-library-list")
        compose.onNodeWithTag("library-show").assertIsSelected().assertContentDescriptionEquals("Mostrar: Variações")
        compose.onNodeWithTag("library-show-clear").performScrollTo().performClick(); waitTag("base-abdominal")
        show("library-use-mine")
        compose.waitUntil(10_000) { compose.onAllNodesWithTag("base-remada").fetchSemanticsNodes().isEmpty() }
        compose.onNodeWithTag("library-count").assert(hasText("2 exercícios"))
        compose.onNodeWithTag("library-show-clear").performScrollTo().performClick()
        // UX-FB-60: um exclui o outro.
        show("library-use-compound"); compose.waitUntil(10_000) { compose.onAllNodesWithTag("base-abdominal").fetchSemanticsNodes().isEmpty() }
        compose.onNodeWithTag("exercise-library-list").performScrollToNode(hasTestTag("base-supino"))
        show("library-use-isolated"); compose.waitUntil(10_000) { compose.onAllNodesWithTag("base-supino").fetchSemanticsNodes().isEmpty() }
        compose.onNodeWithTag("exercise-library-list").performScrollToNode(hasTestTag("base-rosca_de_biceps"))
        compose.onNodeWithTag("library-show-clear").performScrollTo().performClick()
        compose.onNodeWithTag("exercise-library-search").performTextReplacement("remada supinada polia"); compose.hideKeyboard()
        compose.openBase("Remada"); waitTag("base-common")
        compose.onNodeWithTag("exercise-base-list").performScrollToNode(hasTestTag("common-remada_baixa_supinada_na_polia"))
        compose.onNodeWithContentDescription("Salvar Baixa · Supinada · Polia").performClick()
        compose.waitUntil(10_000) { runBlocking { exercises.observeAll().first().any { it.name == "Remada baixa supinada na polia" && it.inLibrary } } }
        compose.waitUntil(10_000) { compose.onAllNodesWithTag("common-remada_baixa_supinada_na_polia").fetchSemanticsNodes().isEmpty() }
    }

    /** UX-FB-42: placas, anilhas e lados independentes fazem outra variação, com a observação dela e a do exercício no treino. */
    @Test fun machineDetailsAndNotesFollowTheExerciseIntoTheWorkout() {
        fun items() = runBlocking { plans.observePlan(planId).first()!!.workouts.single().exercises }
        fun choose(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        library()
        compose.onAllNodes(hasSetTextAction()).onFirst().performTextReplacement("Leg press"); compose.hideKeyboard(); compose.openBase("Leg press")
        waitTag("base-note"); compose.onNodeWithTag("base-note").performClick(); waitTag("user-note-field")
        compose.onNodeWithTag("user-note-save").assertIsNotEnabled()
        compose.onNodeWithTag("user-note-field").performTextReplacement("pés no alto"); compose.onNodeWithTag("user-note-save").performClick()
        compose.waitForNode("pés no alto"); compose.hideKeyboard(); capture("22-observacao-do-pai")
        // Editar abre com o cursor no fim, e Apagar só existe para o que já foi gravado.
        compose.onNodeWithTag("base-note").performClick(); waitTag("user-note-delete"); compose.waitForNode("Editar observação")
        compose.onNodeWithTag("user-note-field").performTextInput(" e juntos"); compose.onNodeWithTag("user-note-field").assert(hasText("pés no alto e juntos"))
        compose.clickNode("Cancelar"); compose.waitUntil(10_000) { compose.onAllNodesWithTag("user-note-field").fetchSemanticsNodes().isEmpty() }
        compose.pressBackWhenWindowFocused(); waitTag("exercise-library-list")

        tab("plans"); compose.onNodeWithTag("plans-subtab-plans").performClick(); compose.clickNode("Plano S18")
        compose.clickNode("Adicionar exercício"); waitTag("exercise-picker-list")
        compose.onNodeWithTag("exercise-picker-search").performTextReplacement("Leg press"); compose.hideKeyboard()
        compose.openBase("Leg press", "exercise-picker-list"); waitTag("variation-equipment")
        compose.onNodeWithTag("variation-equipment").assert(hasText("Máquina")); choose("variation-equipment-load-plates")
        compose.onNodeWithTag("variation-equipment-load-plates").assertIsSelected(); toggle("variation-equipment-independent")
        compose.onNodeWithTag("info-Lados independentes", useUnmergedTree = true).performClick(); waitTag("tooltip")
        compose.onNode(hasText("anote a carga de um lado: o volume conta os dois.", substring = true)).assertExists(); capture("23-detalhes-da-maquina")
        compose.onNodeWithTag("info-Lados independentes", useUnmergedTree = true).performClick()
        compose.waitUntil(10_000) { compose.onAllNodesWithTag("tooltip").fetchSemanticsNodes().isEmpty() }
        choose("variation-note-add"); compose.onNodeWithTag("variation-note").performScrollTo().performTextReplacement("furo 3"); compose.hideKeyboard()
        compose.defineTarget(); compose.onNodeWithTag("variation-confirm").performClick()
        compose.waitUntil(10_000) { items().size == 4 }
        val added = items().last().exercise
        assertEquals(listOf(Equipment.MACHINE_PLATES_INDEPENDENT, "furo 3"), listOf(added.equipment, added.userNote))

        androidx.test.espresso.Espresso.pressBack(); startWorkout()
        val row = draft().exercises.single { it.exerciseId == added.id }.id
        compose.waitUntil(15_000) { runCatching { compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("exercise-title-$row")) }.isSuccess }
        // A observação não ocupa o treino: um ponto no caderninho avisa, e o texto está dentro dele.
        assertTrue(compose.onAllNodesWithText("pés no alto · furo 3").fetchSemanticsNodes().isEmpty()); capture("24-treino-sem-observacao")
        compose.onNodeWithTag("exercise-notebook-$row").assert(hasStateDescription("Tem observação do exercício")).performClick(); waitTag("exercise-notebook")
        compose.onNodeWithText("pés no alto · furo 3").assertIsDisplayed(); capture("24b-observacao-no-treino")
        compose.onNodeWithContentDescription("Fechar anotações").performClick()
        compose.waitUntil(10_000) { compose.onAllNodesWithTag("exercise-notebook").fetchSemanticsNodes().isEmpty() }

        // UX-FB-52: o cabeçalho só diz "Máquina"; o tipo dela está na folha, aberta pelo nome ou pelo menu.
        fun sheetGone() = compose.waitUntil(10_000) { compose.onAllNodesWithTag("session-exercise-details").fetchSemanticsNodes().isEmpty() }
        val details = compose.onNodeWithTag("exercise-short-details-$row", useUnmergedTree = true)
        val shown = details.fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.Text].single().text
        assertTrue(shown, shown.endsWith("Máquina"))
        val title = compose.onNodeWithTag("exercise-title-$row").assertHeightIsAtLeast(48.dp)
        val spoken = title.fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.ContentDescription].single()
        assertTrue(spoken, "Máquina de anilhas, lados independentes" in spoken)
        title.performClick(); waitTag("session-exercise-details")
        for (label in listOf("Equipamento: Máquina de anilhas", "Equipamento: Lados independentes")) compose.onNodeWithContentDescription(label).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("pés no alto · furo 3").performScrollTo().assertIsDisplayed(); capture("24c-detalhes-no-treino")
        compose.activityRule.scenario.recreate(); waitTag("session-exercise-details")
        compose.onNodeWithTag("session-exercise-details").assertExists(); compose.clickNode("Fechar"); sheetGone()
        compose.waitUntil(15_000) { runCatching { compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("exercise-title-$row")) }.isSuccess }
        // UX-FB-76: os detalhes abrem pelo nome, e não se repetem no menu.
        compose.onNodeWithContentDescription("Mais opções de ${added.name}").performClick(); waitTag("exercise-target-edit-$row")
        compose.onNodeWithText("Ver detalhes").assertDoesNotExist()
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK); compose.waitForIdle()
        compose.onNodeWithTag("exercise-title-$row").performClick(); waitTag("session-exercise-details")
        compose.onNodeWithTag("session-details-history").performScrollTo().performClick(); sheetGone()
        // Exercício nunca treinado: a folha de histórico abre no estado vazio.
        compose.waitForNode("Nenhum treino anterior para este exercício.")
    }

    /** UX-FB-33: a mesma busca na biblioteca, no plano e no treino, sem tradução literal e com o exato primeiro. */
    @Test fun searchFindsRealNamesAndPutsTheExactOneFirst() {
        fun top(tag: String) = compose.onNodeWithTag(tag).fetchSemanticsNode().positionInRoot.y
        fun type(text: String) { compose.onAllNodes(hasSetTextAction()).onLast().performTextReplacement(text); compose.hideKeyboard() }
        val other = runBlocking { baseOf(create(ExerciseDraft("Leg press da casa", MuscleParticipations.of(MuscleGroup.ABS)))) }
        library()
        for (text in listOf("Leg Press", "legpress")) {
            type(text); waitTag("base-leg_press"); waitTag("base-$other")
            assertTrue(text, top("base-leg_press") < top("base-$other"))
        }
        capture("15-busca-leg-press")
        type("inseto"); compose.waitForNode("Nenhum exercício encontrado."); capture("16-busca-sem-traducao")
        type(""); compose.waitForNode("Serrote S18")

        tab("plans"); compose.onNodeWithTag("plans-subtab-plans").performClick()
        compose.clickNode("Plano S18"); compose.clickNode("Adicionar exercício"); waitTag("exercise-picker-list")
        type("inseto"); compose.waitForNode("Nenhum exercício encontrado.")
        type("puxada alta neutra"); compose.waitForNode("Puxada"); compose.onNode(hasTestTag("base-puxada_vertical") and hasText("Neutra", substring = true)).assertExists(); capture("17-busca-no-plano")
        androidx.test.espresso.Espresso.pressBack(); compose.waitUntil(5_000) { compose.onAllNodesWithTag("exercise-picker-list").fetchSemanticsNodes().isEmpty() }; androidx.test.espresso.Espresso.pressBack()

        startWorkout()
        compose.clickNode("Adicionar exercício"); waitTag("exercise-picker-list")
        type("legpress"); waitTag("base-leg_press")
        type("inseto"); compose.waitForNode("Nenhum exercício encontrado.")
    }

    /** RF-220: o crossover aparece como "Duas polias", e um personalizado pode ser marcado assim, com a dica da carga. */
    @Test fun pairedCablesAreShownAndCanBeChosenForCustomExercises() {
        val custom = runBlocking { create(ExerciseDraft("Puxador S20", MuscleParticipations.of(MuscleGroup.CHEST), equipment = Equipment.CABLE)) }
        library()
        val list = compose.onNodeWithTag("exercise-library-list")
        fun search(text: String, base: String) {
            compose.onAllNodes(hasSetTextAction()).onFirst().performTextReplacement(text)
            compose.hideKeyboard()
            compose.waitUntil(15_000) { runCatching { list.performScrollToNode(hasTestTag("base-$base")) }.isSuccess }
        }
        search("crossover", "crucifixo"); capture("12-crossover")
        compose.onNode(hasTestTag("base-crucifixo") and hasText("Duas polias", substring = true)).assertExists()

        search("Puxador S20", runBlocking { baseOf(custom) })
        compose.openBase("Puxador S20")
        compose.editVariation(custom)
        waitName("Puxador S20")
        val equipment = compose.onNodeWithTag("exercise-equipment")
        equipment.performScrollTo().assertTextContains("Polia").performClick(); waitTag("exercise-equipment-option-cables")
        compose.onNodeWithTag("exercise-equipment-option-cable").performScrollTo().assertIsSelected()
        compose.onNodeWithTag("exercise-equipment-option-cables").performScrollTo().performClick()
        equipment.performScrollTo().assertTextContains("Duas polias")
        // Equipamento não é obrigatório: "Não informado" o retira.
        compose.chooseOption("exercise-equipment", "exercise-equipment-option-none")
        equipment.performScrollTo().assertTextContains("Não informado"); capture("13b-sem-equipamento")
        compose.chooseOption("exercise-equipment", "exercise-equipment-option-cables")
        equipment.assertTextContains("Duas polias")
        compose.onNodeWithText("Anote a carga de uma polia: o volume conta as duas.").performScrollTo().assertIsDisplayed()
        capture("13-duas-polias")
        compose.onNodeWithText("Salvar").performClick()
        compose.waitUntil(10_000) { runBlocking { exercises.observeAll().first().single { it.id == custom }.equipment } == Equipment.CABLES }
        waitTag("exercise-row-$custom")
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
        // 60 s não é uma das opções: o ajuste já vem aberto com ele.
        compose.awaitTag("target-side-rest")
        val field = compose.onNodeWithTag("target-side-rest").performScrollTo()
        field.assertTextContains("60")
        capture("12-meta-entre-lados")
        for (bad in listOf("abc", "-1", "1,5", "601")) {
            field.performTextReplacement(bad)
            compose.onNodeWithText("Use segundos inteiros, de 0 a 600.").assertExists()
            compose.onNodeWithText("Salvar").assertIsNotEnabled()
        }
        capture("13-meta-invalida")
        field.performTextReplacement("")
        compose.onNodeWithTag("info-Descanso entre lados", useUnmergedTree = true).assertExists()
        compose.clickNode("Salvar")
        compose.waitUntil(10_000) {
            runBlocking { plans.observePlan(planId).first()!!.workouts.single().exercises[0].target.sideRestSeconds } == 0
        }
        // Bilateral não mostra o campo.
        compose.clickNode("Supino reto")
        compose.awaitTag("target-rest-other")
        assertTrue(compose.onAllNodesWithTag("target-side-rest-other").fetchSemanticsNodes().isEmpty())
    }

    @Test fun pickerOpensTheVariationAndSelectsTheExerciseJustCreated() {
        tab("plans"); compose.clickNode("Plano S18"); compose.clickNode("Adicionar exercício")
        waitTag("exercise-picker-list")
        compose.openBase("Agachamento", "exercise-picker-list")
        // Tocar no pai só abre a folha da variação: nada é escolhido até confirmar.
        waitTag("variation-sheet"); capture("14-seletor")
        assertEquals(3, runBlocking { plans.observePlan(planId).first()!!.workouts.single().exercises.size })
        compose.clickNode("Voltar à lista")
        compose.clickNode("Cadastrar exercício")
        compose.onNodeWithText("Nome").performTextInput("Criado pelo seletor S18")
        compose.clickNode("Salvar")
        waitTag("variation-next")
        status("Criado pelo seletor S18", null, "Ainda sem treinos")
        compose.defineTarget(); compose.onNodeWithTag("variation-confirm").performClick()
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

    /** Nome e situação são lidos juntos, como um só anúncio. */
    /** Toca na chave, no fim da linha: no meio dela pode estar o "i". */
    private fun toggle(tag: String) {
        compose.onNodeWithTag(tag).performScrollTo().performTouchInput { click(androidx.compose.ui.geometry.Offset(width - 40f, height / 2f)) }.assertIsOn()
    }
    private fun status(title: String, details: String?, situation: String) = compose.assertVariation(title, details, situation)
    private fun isSelected(tag: String) = compose.onNodeWithTag(tag).fetchSemanticsNode().config.getOrElse(androidx.compose.ui.semantics.SemanticsProperties.Selected) { false }
    private fun startWorkout() {
        tab("home"); compose.clickNode("Iniciar")
        compose.waitUntil(10_000) { runBlocking { sessions.observeDraft().first() } != null }
        waitTag("session-exercises")
    }
    private fun library() {
        tab("plans"); compose.onNodeWithTag("plans-subtab-exercises").performClick(); waitTag("exercise-library-list")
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

    private companion object { const val NEW = "Variação nova, com histórico próprio" }
}
