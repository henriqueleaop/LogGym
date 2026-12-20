package com.loggym.e2e

import android.graphics.Bitmap
import android.view.KeyEvent
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.loggym.MainActivity
import com.loggym.data.local.LogGymDatabase
import com.loggym.domain.logic.SetValues
import com.loggym.domain.model.ExerciseTarget
import com.loggym.domain.model.ThemeMode
import com.loggym.domain.model.TrackingType
import com.loggym.domain.repository.*
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.Duration
import javax.inject.Inject

/**
 * Verificação E2E da Etapa B (reformulação da Home): cards com exercícios ordenados por position
 * e prescrições compactas, expansão de divisões longas, atalho de edição à esquerda de Iniciar com
 * foco/rolagem/destaque no editor, DraftCard destacado com progresso e descarte confirmado, e
 * preservação das regras de rascunho único e snapshots.
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class HomeScreenTest {

    @get:Rule(order = 0)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    @Inject lateinit var plans: PlanRepository
    @Inject lateinit var exercises: ExerciseRepository
    @Inject lateinit var sessions: SessionRepository
    @Inject lateinit var preferences: UserPreferencesRepository
    @Inject lateinit var database: LogGymDatabase

    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()

    @Before
    fun setup() {
        hilt.inject()
        waitFor("Bem-vindo ao LogGym")
    }

    @Test
    fun workoutCardsOrderByPositionShowPrescriptionsExpandLongListsAndPlaceEditLeftOfStart() {
        val workoutId = runBlocking {
            val planId = plans.createPlan("Hipertrofia B")
            plans.setActivePlan(planId)
            val wId = plans.addWorkout(planId, "Upper Completo")
            val names = listOf(
                "Exercicio 1 Supino",
                "Exercicio 2 Remada",
                "Exercicio 3 Desenvolvimento",
                "Exercicio 4 Puxada",
                "Exercicio 5 Elevacao",
                "Exercicio 6 Rosca",
                "Exercicio 7 Prancha",
            )
            val ids = names.mapIndexed { idx, name ->
                val type = if (idx == 6) TrackingType.TIME else TrackingType.WEIGHT_REPS
                (exercises.createCustom(ExerciseDraft(name, trackingType = type)) as SaveExerciseResult.Saved).exerciseId
            }
            val we0 = plans.addExerciseToWorkout(wId, ids[0], ExerciseTarget.Repetitions(3, 8, 12, Duration.ofSeconds(90)))
            val we1 = plans.addExerciseToWorkout(wId, ids[1], ExerciseTarget.Repetitions(4, 10, 10, Duration.ofSeconds(75)))
            val we2 = plans.addExerciseToWorkout(wId, ids[2], ExerciseTarget.Repetitions(3, 6, 10, Duration.ofSeconds(90)))
            val we3 = plans.addExerciseToWorkout(wId, ids[3], ExerciseTarget.Repetitions(3, 8, 12, Duration.ofSeconds(90)))
            val we4 = plans.addExerciseToWorkout(wId, ids[4], ExerciseTarget.Repetitions(3, 12, 15, Duration.ofSeconds(60)))
            val we5 = plans.addExerciseToWorkout(wId, ids[5], ExerciseTarget.Repetitions(3, 10, 12, Duration.ofSeconds(60)))
            val we6 = plans.addExerciseToWorkout(wId, ids[6], ExerciseTarget.Timed(3, 60, Duration.ofSeconds(45)))
            // Reordena para que a ordem de position difira da ordem de inserção (Prancha vai para posição 0).
            plans.reorderWorkoutExercises(listOf(we6, we0, we1, we2, we3, we4, we5))
            wId
        }

        click("Pular por enquanto")
        waitFor("Hipertrofia B")
        waitFor("Upper Completo")

        // Verifica prescrições compactas (tempo, faixa e fixa) e ordem por position (Prancha acima de Supino e Remada).
        waitFor("Exercicio 7 Prancha")
        waitFor("3 × 1:00")
        waitFor("3 × 8–12")
        waitFor("4 × 10")
        val yPrancha = compose.onNodeWithText("Exercicio 7 Prancha").getUnclippedBoundsInRoot().top
        val ySupino = compose.onNodeWithText("Exercicio 1 Supino").getUnclippedBoundsInRoot().top
        val yRemada = compose.onNodeWithText("Exercicio 2 Remada").getUnclippedBoundsInRoot().top
        assertTrue("Prancha (position 0) deve aparecer acima de Supino (position 1)", yPrancha < ySupino)
        assertTrue("Supino (position 1) deve aparecer acima de Remada (position 2)", ySupino < yRemada)

        // Divisão com 7 exercícios mostra 5 por padrão e botão para expandir os 2 restantes.
        assertEquals(0, compose.onAllNodesWithText("Exercicio 5 Elevacao").fetchSemanticsNodes().size)
        assertEquals(0, compose.onAllNodesWithText("Exercicio 6 Rosca").fetchSemanticsNodes().size)
        compose.onNodeWithTag("home-workout-toggle-$workoutId").performScrollTo().assertIsDisplayed().performClick()
        waitFor("Exercicio 5 Elevacao")
        waitFor("Exercicio 6 Rosca")
        waitFor("Mostrar menos")
        compose.onNodeWithTag("home-workout-toggle-$workoutId").performScrollTo().performClick()
        compose.waitUntil(5_000) { compose.onAllNodesWithText("Exercicio 6 Rosca").fetchSemanticsNodes().isEmpty() }

        // Lápis de edição deve estar imediatamente à esquerda do botão Iniciar.
        val editBounds = compose.onNodeWithTag("home-workout-edit-$workoutId").performScrollTo().getUnclippedBoundsInRoot()
        val startBounds = compose.onNodeWithTag("home-workout-action-$workoutId").performScrollTo().getUnclippedBoundsInRoot()
        assertTrue("Lápis de edição deve ficar à esquerda de Iniciar", editBounds.right <= startBounds.left)
    }

    @Test
    fun editShortcutScrollsHighlightsFocusedWorkoutReturnsHomeAndPreservesSnapshots() {
        val (w1, w4, completedSessionId) = runBlocking {
            val planId = plans.createPlan("PPL 4 Dias")
            plans.setActivePlan(planId)
            val exIds = (1..12).map { i ->
                (exercises.createCustom(ExerciseDraft("Movimento Foco $i")) as SaveExerciseResult.Saved).exerciseId
            }
            val workouts = listOf("Push A", "Pull B", "Legs C", "Core D").mapIndexed { wIdx, name ->
                val wId = plans.addWorkout(planId, name)
                repeat(3) { offset ->
                    plans.addExerciseToWorkout(
                        wId,
                        exIds[wIdx * 3 + offset],
                        ExerciseTarget.Repetitions(3, 8, 12, Duration.ofSeconds(90)),
                    )
                }
                wId
            }
            // Cria uma sessão finalizada (histórico) e um rascunho ativo da 1ª divisão.
            sessions.startSession(workouts[0])
            val old = sessions.observeDraft().first()!!
            sessions.saveSetAndSetCompleted(old.exercises.first().sets.first().id, SetValues(50.0, 10), true)
            sessions.finishSession(old.id)

            sessions.startSession(workouts[0])
            val draft = sessions.observeDraft().first()!!
            sessions.saveSetAndSetCompleted(draft.exercises.first().sets.first().id, SetValues(55.0, 9), true)
            Triple(workouts[0], workouts[3], old.id)
        }

        val draftBefore = runBlocking { sessions.observeDraft().first()!! }
        val historyBefore = runBlocking { sessions.observeSession(completedSessionId).first()!! }

        click("Pular por enquanto")
        waitFor("PPL 4 Dias")

        // Rola até a 4ª divisão na Home e toca no lápis de edição.
        scrollToTag("home-workout-edit-$w4")
        compose.onNodeWithTag("home-workout-edit-$w4").assertIsDisplayed().performClick()

        // Editor deve abrir, rolar automaticamente até a 4ª divisão e destacá-la.
        compose.waitUntil(10_000) {
            compose.onAllNodesWithTag("plan-editor-workout-$w4").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag("plan-editor-workout-$w4").assertIsDisplayed()
        compose.onNodeWithTag("plan-editor-workout-highlighted-$w4").assertExists()

        // Edita a 4ª divisão no editor para confirmar fluxo normal de edição.
        compose.onNodeWithContentDescription("Editar Core D").performClick()
        waitFor("Editar divisão")
        compose.onNode(hasSetTextAction()).performTextReplacement("Core D Editado")
        click("Salvar")
        waitFor("Core D Editado")

        // Ao voltar, retorna diretamente à Home com a divisão atualizada.
        back()
        waitFor("PPL 4 Dias")
        waitFor("Core D Editado")

        // Editar o plano não altera o rascunho ativo nem o histórico concluído (RF-61/62/127).
        val draftAfter = runBlocking { sessions.observeDraft().first()!! }
        val historyAfter = runBlocking { sessions.observeSession(completedSessionId).first()!! }
        assertEquals(draftBefore, draftAfter)
        assertEquals(w1, draftAfter.sourceWorkoutId)
        assertEquals(historyBefore, historyAfter)
    }

    @Test
    fun draftCardResumesEnforcesSingleDraftAndRequiresDiscardConfirmation() {
        val (pushId, pullId) = runBlocking {
            val planId = plans.createPlan("Push Pull B")
            plans.setActivePlan(planId)
            val push = plans.addWorkout(planId, "Push B")
            val pull = plans.addWorkout(planId, "Pull B")
            val ex1 = (exercises.createCustom(ExerciseDraft("Supino Inclinado B")) as SaveExerciseResult.Saved).exerciseId
            val ex2 = (exercises.createCustom(ExerciseDraft("Remada Curvada B")) as SaveExerciseResult.Saved).exerciseId
            plans.addExerciseToWorkout(push, ex1, ExerciseTarget.Repetitions(3, 8, 12, Duration.ofSeconds(90)))
            plans.addExerciseToWorkout(pull, ex2, ExerciseTarget.Repetitions(3, 8, 12, Duration.ofSeconds(90)))
            push to pull
        }

        click("Pular por enquanto")
        waitFor("Push B")

        // Inicia Push B pela Home.
        compose.onNodeWithTag("home-workout-action-$pushId").performScrollTo().performClick()
        waitFor("Voltar e salvar")
        val draft = runBlocking { sessions.observeDraft().first()!! }
        runBlocking {
            sessions.saveSetAndSetCompleted(draft.exercises.single().sets.first().id, SetValues(40.0, 10), true)
        }
        click("Voltar e salvar")

        // DraftCard exibe nome, resumo de exercício, progresso e ações; Push mostra Em andamento/Retomar; Pull desabilita Iniciar.
        compose.waitUntil(10_000) { compose.onAllNodesWithTag("home-draft-card").fetchSemanticsNodes().isNotEmpty() }
        waitFor("Treino em andamento")
        waitFor("1/3")
        compose.onNodeWithTag("home-workout-action-$pushId").performScrollTo().assertIsEnabled()
        compose.onNodeWithTag("home-workout-action-$pullId").performScrollTo().assertIsNotEnabled()

        // Retomar pelo DraftCard abre a sessão real em andamento.
        scrollToTag("home-draft-resume")
        compose.onNodeWithTag("home-draft-resume").performClick()
        waitFor("Voltar e salvar")
        click("Voltar e salvar")
        compose.waitUntil(10_000) { compose.onAllNodesWithTag("home-draft-discard").fetchSemanticsNodes().isNotEmpty() }

        // Descartar exige confirmação explícita: cancelar mantém o rascunho.
        compose.onNodeWithTag("home-draft-discard").performClick()
        waitFor("Descartar treino?")
        click("Cancelar")
        assertNotNull(runBlocking { sessions.observeDraft().first() })
        compose.onNodeWithTag("home-draft-card").assertExists()

        // Confirmar descarte remove o rascunho e reabilita Iniciar na outra divisão.
        compose.onNodeWithTag("home-draft-discard").performClick()
        waitFor("Descartar treino?")
        compose.onAllNodes(hasText("Descartar") and hasClickAction()).onLast().performClick()
        compose.waitUntil(10_000) { runBlocking { sessions.observeDraft().first() } == null }
        compose.waitUntil(10_000) { compose.onAllNodesWithTag("home-draft-card").fetchSemanticsNodes().isEmpty() }
        compose.onNodeWithTag("home-workout-action-$pullId").performScrollTo().assertIsEnabled()
    }

    @Test
    fun draftCardHighlightsOnlyFullyCompletedExercisesIncludingTimedAndUpdatesLive() {
        val draft = runBlocking {
            val planId = plans.createPlan("Status Exercicios B")
            plans.setActivePlan(planId)
            val workoutId = plans.addWorkout(planId, "Treino Misto")
            val exDoneId = (exercises.createCustom(ExerciseDraft("Supino Concluido B")) as SaveExerciseResult.Saved).exerciseId
            val exPartialId = (exercises.createCustom(ExerciseDraft("Remada Parcial B")) as SaveExerciseResult.Saved).exerciseId
            val exNotStartedId = (exercises.createCustom(ExerciseDraft("Rosca Nao Iniciada B")) as SaveExerciseResult.Saved).exerciseId
            val exTimedId = (exercises.createCustom(ExerciseDraft("Prancha Tempo B", trackingType = TrackingType.TIME)) as SaveExerciseResult.Saved).exerciseId

            plans.addExerciseToWorkout(workoutId, exDoneId, ExerciseTarget.Repetitions(2, 8, 12, Duration.ofSeconds(90)))
            plans.addExerciseToWorkout(workoutId, exPartialId, ExerciseTarget.Repetitions(2, 8, 12, Duration.ofSeconds(90)))
            plans.addExerciseToWorkout(workoutId, exNotStartedId, ExerciseTarget.Repetitions(2, 10, 12, Duration.ofSeconds(60)))
            plans.addExerciseToWorkout(workoutId, exTimedId, ExerciseTarget.Timed(2, 45, Duration.ofSeconds(45)))

            sessions.startSession(workoutId)
            val initial = sessions.observeDraft().first()!!
            // Supino: 2/2 (concluído); Remada: 1/2 (parcial); Rosca: 0/2 (não iniciado); Prancha: 0/2 (tempo não iniciado).
            sessions.saveSetAndSetCompleted(initial.exercises[0].sets[0].id, SetValues(60.0, 10), true)
            sessions.saveSetAndSetCompleted(initial.exercises[0].sets[1].id, SetValues(60.0, 10), true)
            sessions.saveSetAndSetCompleted(initial.exercises[1].sets[0].id, SetValues(45.0, 10), true)
            sessions.observeDraft().first()!!
        }

        val doneEx = draft.exercises[0]
        val partialEx = draft.exercises[1]
        val notStartedEx = draft.exercises[2]
        val timedEx = draft.exercises[3]

        click("Pular por enquanto")
        compose.waitUntil(10_000) { compose.onAllNodesWithTag("home-draft-card").fetchSemanticsNodes().isNotEmpty() }

        // Apenas Supino (2/2) recebe check e descrição acessível de concluído.
        compose.onNodeWithTag("home-draft-exercise-check-${doneEx.id}", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("home-draft-exercise-${doneEx.id}")
            .assertContentDescriptionContains("concluído", substring = true)

        // Remada (1/2), Rosca (0/2) e Prancha (0/2) permanecem sem indicador de conclusão.
        compose.onNodeWithTag("home-draft-exercise-check-${partialEx.id}", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithTag("home-draft-exercise-${partialEx.id}")
            .assert(hasContentDescription("Remada Parcial B: 1 de 2 séries concluídas"))
        compose.onNodeWithTag("home-draft-exercise-check-${notStartedEx.id}", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithTag("home-draft-exercise-${notStartedEx.id}")
            .assert(hasContentDescription("Rosca Nao Iniciada B: 0 de 2 séries concluídas"))
        compose.onNodeWithTag("home-draft-exercise-check-${timedEx.id}", useUnmergedTree = true).assertDoesNotExist()

        // Ao concluir a 2ª série de Remada (2/2), o destaque aparece imediatamente no DraftCard.
        runBlocking {
            sessions.saveSetAndSetCompleted(partialEx.sets[1].id, SetValues(45.0, 10), true)
        }
        compose.waitUntil(10_000) {
            compose.onAllNodesWithTag("home-draft-exercise-check-${partialEx.id}", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag("home-draft-exercise-${partialEx.id}")
            .assertContentDescriptionContains("concluído", substring = true)

        // Exercício por tempo: 1/2 segue neutro; 2/2 recebe o destaque de conclusão.
        runBlocking {
            sessions.saveSetAndSetCompleted(timedEx.sets[0].id, SetValues(durationSeconds = 45), true)
        }
        compose.waitUntil(10_000) {
            compose.onAllNodes(hasContentDescription("Prancha Tempo B: 1 de 2 séries concluídas"))
                .fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag("home-draft-exercise-check-${timedEx.id}", useUnmergedTree = true).assertDoesNotExist()

        runBlocking {
            sessions.saveSetAndSetCompleted(timedEx.sets[1].id, SetValues(durationSeconds = 45), true)
        }
        compose.waitUntil(10_000) {
            compose.onAllNodesWithTag("home-draft-exercise-check-${timedEx.id}", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag("home-draft-exercise-${timedEx.id}")
            .assertContentDescriptionContains("concluído", substring = true)
        // Rosca (0/2) continua sem check.
        compose.onNodeWithTag("home-draft-exercise-check-${notStartedEx.id}", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun captureHomeVisualEvidenceWhenRequested() {
        val captureEnabled = InstrumentationRegistry.getArguments().getString("homeEvidence") == "true"
        if (!captureEnabled) return

        val (wLong, wSecond) = runBlocking {
            val planId = plans.createPlan("Upper / Lower A5")
            plans.setActivePlan(planId)
            val upper = plans.addWorkout(planId, "Upper Força")
            val lower = plans.addWorkout(planId, "Lower Completo")
            val mobility = plans.addWorkout(planId, "Core e Mobilidade")

            val existingByName = exercises.observeAll().first().associateTo(mutableMapOf()) { it.name.lowercase() to it.id }
            suspend fun resolveExerciseId(name: String, type: TrackingType = TrackingType.WEIGHT_REPS): Long =
                existingByName[name.lowercase()]
                    ?: (exercises.createCustom(ExerciseDraft(name, trackingType = type)) as SaveExerciseResult.Saved)
                        .exerciseId
                        .also { existingByName[name.lowercase()] = it }

            val upperNames = listOf(
                "Supino inclinado com halteres",
                "Remada curvada com barra",
                "Desenvolvimento militar",
                "Puxada aberta na polia",
                "Elevação lateral",
                "Tríceps corda na polia",
                "Prancha abdominal",
            )
            upperNames.forEachIndexed { i, name ->
                val type = if (i == 6) TrackingType.TIME else TrackingType.WEIGHT_REPS
                val id = resolveExerciseId(name, type)
                val target = when (i) {
                    6 -> ExerciseTarget.Timed(3, 60, Duration.ofSeconds(45))
                    1 -> ExerciseTarget.Repetitions(4, 10, 10, Duration.ofSeconds(90))
                    else -> ExerciseTarget.Repetitions(3, 8, 12, Duration.ofSeconds(90))
                }
                plans.addExerciseToWorkout(upper, id, target)
            }
            listOf("Agachamento livre", "Stiff com barra", "Leg press 45°").forEach { name ->
                val id = resolveExerciseId(name)
                plans.addExerciseToWorkout(lower, id, ExerciseTarget.Repetitions(4, 8, 10, Duration.ofSeconds(120)))
            }
            val lowerPlankId = resolveExerciseId("Prancha abdominal", TrackingType.TIME)
            plans.addExerciseToWorkout(lower, lowerPlankId, ExerciseTarget.Timed(3, 60, Duration.ofSeconds(45)))
            val coreId = resolveExerciseId("Prancha lateral", TrackingType.TIME)
            plans.addExerciseToWorkout(mobility, coreId, ExerciseTarget.Timed(3, 45, Duration.ofSeconds(45)))
            upper to lower
        }

        click("Pular por enquanto")
        waitFor("Upper / Lower A5")

        for ((themeName, mode) in listOf("light" to ThemeMode.LIGHT, "dark" to ThemeMode.DARK)) {
            runBlocking { preferences.setThemeMode(mode) }
            compose.waitForIdle()
            capture(themeName, "01-home-multi-divisions")

            compose.onNodeWithTag("home-workout-toggle-$wLong").performScrollTo().performClick()
            waitFor("Prancha abdominal")
            capture(themeName, "02-home-expanded-card")
            compose.onNodeWithTag("home-workout-toggle-$wLong").performScrollTo().performClick()
            compose.waitForIdle()

            // Inicia rascunho na 2ª divisão evidenciando concluído (carga), parcial, não iniciado e concluído (tempo).
            runBlocking {
                sessions.startSession(wSecond)
                val draft = sessions.observeDraft().first()!!
                draft.exercises[0].sets.forEach { set ->
                    sessions.saveSetAndSetCompleted(set.id, SetValues(80.0, 8), true)
                }
                sessions.saveSetAndSetCompleted(draft.exercises[1].sets[0].id, SetValues(60.0, 10), true)
                draft.exercises[3].sets.forEach { set ->
                    sessions.saveSetAndSetCompleted(set.id, SetValues(durationSeconds = 60), true)
                }
                database.openHelper.writableDatabase.execSQL("UPDATE sessions SET started_at = 1793102400000 WHERE status = 'DRAFT'")
            }
            compose.waitUntil(10_000) { compose.onAllNodesWithTag("home-draft-card").fetchSemanticsNodes().isNotEmpty() }
            scrollToTag("home-draft-card")
            capture(themeName, "03-home-draft-active")

            // Abre edição da 2ª divisão pelo lápis para evidenciar rolagem e destaque.
            scrollToTag("home-workout-edit-$wSecond")
            compose.onNodeWithTag("home-workout-edit-$wSecond").performClick()
            compose.waitUntil(10_000) { compose.onAllNodesWithTag("plan-editor-workout-$wSecond").fetchSemanticsNodes().isNotEmpty() }
            capture(themeName, "04-plan-editor-focused")
            back()
            waitFor("Upper / Lower A5")

            // Limpa o rascunho antes da próxima iteração de tema.
            runBlocking {
                sessions.observeDraft().first()?.let { sessions.discardSession(it.id) }
            }
            compose.waitUntil(10_000) { compose.onAllNodesWithTag("home-draft-card").fetchSemanticsNodes().isEmpty() }
        }
    }

    private fun capture(theme: String, name: String) {
        compose.waitForIdle()
        val dir = File(instrumentation.targetContext.getExternalFilesDir(null), "s13-home-evidence/$theme").apply { mkdirs() }
        val bitmap = requireNotNull(instrumentation.uiAutomation.takeScreenshot())
        File(dir, "$name.png").outputStream().use { assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
        bitmap.recycle()
    }

    private fun back() {
        instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
        compose.waitForIdle()
    }

    private fun scrollToTag(tag: String) {
        val lists = compose.onAllNodes(hasScrollAction())
        repeat(lists.fetchSemanticsNodes().size) { i -> runCatching { lists[i].performScrollToNode(hasTestTag(tag)) } }
    }

    private fun waitFor(text: String) = compose.waitForNode(text)

    private fun click(text: String) = compose.clickNode(text)
}
