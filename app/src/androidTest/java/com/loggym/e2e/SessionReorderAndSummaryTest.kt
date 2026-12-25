package com.loggym.e2e

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.dp
import com.loggym.TestViewModelStore
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.loggym.FakeDraftTimerStore
import com.loggym.FakeUserPreferences
import com.loggym.data.local.LogGymDatabase
import com.loggym.data.repository.ExerciseRepositoryImpl
import com.loggym.data.repository.PlanRepositoryImpl
import com.loggym.data.repository.SessionRepositoryImpl
import com.loggym.domain.logic.SetValues
import com.loggym.domain.model.ExerciseTarget
import com.loggym.domain.model.TrackingType
import com.loggym.domain.repository.ExerciseDraft
import com.loggym.domain.repository.SaveExerciseResult
import com.loggym.ui.history.ExerciseHistoryViewModel
import com.loggym.ui.session.SessionScreen
import com.loggym.ui.session.SessionViewModel
import com.loggym.ui.theme.LogGymTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.math.abs

/**
 * Verificação E2E da Etapa C (experiência de execução do treino):
 * - Frente A: início imediato do arraste pela alça sem long press, rolagem normal preservada fora
 *   da alça, altura estável ao cruzar o índice 0, autoscroll contínuo em lista longa, ações de
 *   acessibilidade e persistência da ordem.
 * - Frente B: cabeçalho simplificado apenas com o nome do treino, barra de progresso acessível,
 *   cartão de resumo ao final da lista (tempo total, séries concluídas, volume load com distinção
 *   entre nulo e zero) sem sobreposição com o RestCard flutuante.
 */
@RunWith(AndroidJUnit4::class)
class SessionReorderAndSummaryTest {

    private val models = TestViewModelStore()

    private class ControllableClock(
        var current: Instant = Instant.parse("2026-10-22T12:00:00Z"),
    ) : Clock() {
        override fun instant(): Instant = current
        override fun getZone(): ZoneId = ZoneOffset.UTC
        override fun withZone(zone: ZoneId): Clock = fixed(current, zone)
    }

    @get:Rule
    val compose = createComposeRule()

    private lateinit var db: LogGymDatabase
    private lateinit var exercisesRepo: ExerciseRepositoryImpl
    private lateinit var plans: PlanRepositoryImpl
    private lateinit var sessions: SessionRepositoryImpl
    private lateinit var preferences: FakeUserPreferences
    private lateinit var draftTimerStore: FakeDraftTimerStore
    private lateinit var clock: ControllableClock
    private lateinit var vm: SessionViewModel
    private val dark = mutableStateOf(false)

    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, LogGymDatabase::class.java).build()
        clock = ControllableClock()
        preferences = FakeUserPreferences()
        draftTimerStore = FakeDraftTimerStore()
        exercisesRepo = ExerciseRepositoryImpl(db, db.exerciseDao())
        plans = PlanRepositoryImpl(db, db.planDao(), db.exerciseDao(), clock)
        sessions = SessionRepositoryImpl(db, db.sessionDao(), db.planDao(), clock, preferences, draftTimerStore = draftTimerStore)
    }

    @After
    fun close() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync { models.clear() }
        db.close()
    }

    private fun mountSession() {
        vm = models.retain(SessionViewModel(sessions, clock, draftTimerStore = draftTimerStore))
        val historyVm = models.retain(ExerciseHistoryViewModel(sessions, java.time.Clock.systemUTC(), java.time.ZoneOffset.UTC, com.loggym.FakeUserPreferences()))
        compose.setContent {
            var open by remember { mutableStateOf(true) }
            LogGymTheme(darkTheme = dark.value) {
                if (open) {
                    SessionScreen(onBack = { open = false }, viewModel = vm, historyViewModel = historyVm)
                } else {
                    Button(onClick = {
                        vm = models.retain(SessionViewModel(sessions, clock, draftTimerStore = draftTimerStore))
                        open = true
                    }) { Text("Retomar sessao") }
                }
            }
        }
    }

    private fun createWorkoutAndStart(
        planName: String,
        workoutName: String,
        specs: List<Triple<String, TrackingType, Int>>,
    ): List<Long> = runBlocking {
        val planId = plans.createPlan(planName)
        plans.setActivePlan(planId)
        val workoutId = plans.addWorkout(planId, workoutName)
        specs.forEach { (name, type, setCount) ->
            val exId = (exercisesRepo.createCustom(ExerciseDraft(name, trackingType = type)) as SaveExerciseResult.Saved).exerciseId
            val target = if (type == TrackingType.TIME) {
                ExerciseTarget.Timed(setCount, 45, Duration.ofSeconds(45))
            } else {
                ExerciseTarget.Repetitions(setCount, 8, 12, Duration.ofSeconds(60))
            }
            plans.addExerciseToWorkout(workoutId, exId, target)
        }
        sessions.startSession(workoutId)
        sessions.observeDraft().first()!!.exercises.map { it.id }
    }

    private fun waitForExercise(id: Long) {
        compose.waitUntil(10_000) {
            compose.onAllNodesWithTag("exercise-header-$id").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun immediateDragStartsWithoutLongPressPreservesNormalScrollAndKeepsIndexZeroHeightStable() {
        val ids = createWorkoutAndStart(
            planName = "Plano Forca",
            workoutName = "Upper A",
            specs = listOf(
                Triple("Supino reto", TrackingType.WEIGHT_REPS, 2),
                Triple("Remada curvada", TrackingType.WEIGHT_REPS, 2),
                Triple("Desenvolvimento", TrackingType.WEIGHT_REPS, 2),
                Triple("Puxada alta", TrackingType.WEIGHT_REPS, 2),
                Triple("Rosca direta", TrackingType.WEIGHT_REPS, 2),
            ),
        )
        mountSession()
        waitForExercise(ids[0])

        // Mede altura do bloco do 1º exercício (índice 0) antes do arraste para validar estabilidade.
        val ex1HeightAtZero = compose.onNodeWithTag("exercise-footer-${ids[0]}").fetchSemanticsNode().boundsInRoot.bottom -
            compose.onNodeWithTag("exercise-header-${ids[0]}").fetchSemanticsNode().boundsInRoot.top

        // Rolagem normal fora da alça (na lista) não dispara reordenação.
        compose.onNode(hasScrollAction()).performTouchInput {
            swipeUp(startY = bottom * 0.75f, endY = top + (bottom - top) * 0.25f, durationMillis = 180L)
        }
        compose.waitForIdle()
        runBlocking {
            assertEquals(ids, sessions.observeDraft().first()!!.exercises.map { it.id })
        }
        compose.onNode(hasScrollAction()).performScrollToIndex(0)
        compose.waitForIdle()

        // Arraste IMEDIATO pela alça SEM esperar longPressTimeoutMillis!
        // A altura do vizinho atravessa exatamente um lugar: a troca acontece na metade dele.
        val distanceY = compose.onNodeWithTag("exercise-block-${ids[1]}").fetchSemanticsNode().size.height.toFloat()

        compose.onNodeWithTag("exercise-drag-${ids[0]}").performTouchInput {
            down(center)
            // Move imediatamente (apenas 16 ms, muito abaixo do longPressTimeoutMillis ~400 ms).
            val steps = 10
            val stepY = distanceY / steps
            repeat(steps) {
                advanceEventTime(16L)
                moveBy(Offset(0f, stepY))
            }
            advanceEventTime(16L)
            up()
        }

        val expectedAfterDrag = listOf(ids[1], ids[0], ids[2], ids[3], ids[4])
        compose.waitUntil(10_000) {
            runBlocking { sessions.observeDraft().first()?.exercises?.map { it.id } == expectedAfterDrag }
        }
        compose.waitForIdle()

        // Altura do item ao sair do índice 0 permanece idêntica (sem salto de divisor condicional).
        val ex1HeightAtOne = compose.onNodeWithTag("exercise-footer-${ids[0]}").fetchSemanticsNode().boundsInRoot.bottom -
            compose.onNodeWithTag("exercise-header-${ids[0]}").fetchSemanticsNode().boundsInRoot.top
        assertTrue(
            "Altura do exercício deve permanecer estável ao cruzar o índice 0 (antes=$ex1HeightAtZero, depois=$ex1HeightAtOne)",
            abs(ex1HeightAtZero - ex1HeightAtOne) <= 2f,
        )

        // Ação de acessibilidade customizada continua funcionando na alça.
        compose.onNodeWithTag("exercise-drag-${ids[1]}")
            .assert(hasContentDescription("Reordenar Remada curvada. Arraste para mover"))
        val customActions = compose.onNodeWithTag("exercise-drag-${ids[0]}")
            .fetchSemanticsNode()
            .config[androidx.compose.ui.semantics.SemanticsActions.CustomActions]
        val moveUp = customActions.first { it.label == "Mover Supino reto para cima" }
        compose.runOnIdle { assertTrue(moveUp.action()) }
        compose.waitUntil(10_000) {
            runBlocking { sessions.observeDraft().first()?.exercises?.map { it.id } == ids }
        }
    }

    @Test
    fun continuousAutoscrollReordersAcrossLongListEvenWhenFingerHoldsSteadyAtEdge() {
        val ids = createWorkoutAndStart(
            planName = "Plano Longo",
            workoutName = "Full Body Extenso",
            specs = listOf(
                Triple("Exercicio 1 Supino", TrackingType.WEIGHT_REPS, 3),
                Triple("Exercicio 2 Remada", TrackingType.WEIGHT_REPS, 2),
                Triple("Exercicio 3 Agachamento", TrackingType.WEIGHT_REPS, 4),
                Triple("Exercicio 4 Desenvolvimento", TrackingType.WEIGHT_REPS, 2),
                Triple("Exercicio 5 Puxada", TrackingType.WEIGHT_REPS, 3),
                Triple("Exercicio 6 Stiff", TrackingType.WEIGHT_REPS, 2),
                Triple("Exercicio 7 Panturrilha", TrackingType.WEIGHT_REPS, 2),
            ),
        )
        mountSession()
        waitForExercise(ids[0])

        val listBounds = compose.onNode(hasScrollAction()).fetchSemanticsNode().boundsInRoot
        val handleCenterY = compose.onNodeWithTag("exercise-drag-${ids[0]}").fetchSemanticsNode().boundsInRoot.center.y
        // Leva o dedo para a borda inferior da viewport e mantém o dedo PARADO para acionar autoscroll contínuo.
        val edgeInsetPx = with(compose.density) { 16.dp.toPx() }
        val targetDeltaY = (listBounds.bottom - edgeInsetPx) - handleCenterY
        assertTrue("Viewport precisa comportar arraste até a borda inferior", targetDeltaY > 100f)

        val dragNode = compose.onNodeWithTag("exercise-drag-${ids[0]}")
        dragNode.performTouchInput {
            down(center)
            val steps = 12
            val stepY = targetDeltaY / steps
            repeat(steps) {
                advanceEventTime(16L)
                moveBy(Offset(0f, stepY))
            }
        }
        // Mantém o dedo imóvel na borda inferior enquanto quadros reais rodam o Job contínuo de autoscroll
        // até alcançar o fim da lista (último exercício visível ou cartão de resumo ao final).
        compose.waitUntil(6_000) {
            compose.onAllNodesWithTag("exercise-header-${ids[6]}").fetchSemanticsNodes().isNotEmpty() ||
                compose.onAllNodesWithTag("session-summary-card").fetchSemanticsNodes().isNotEmpty()
        }
        dragNode.performTouchInput { up() }

        compose.waitUntil(10_000) {
            val currentOrder = runBlocking { sessions.observeDraft().first()?.exercises?.map { it.id }.orEmpty() }
            currentOrder.indexOf(ids[0]) >= 3
        }
        val finalOrder = runBlocking { sessions.observeDraft().first()!!.exercises.map { it.id } }
        assertTrue(
            "Autoscroll contínuo deve levar o 1º exercício além da 3ª posição (ordem final: $finalOrder)",
            finalOrder.indexOf(ids[0]) >= 3,
        )
        assertEquals("Nenhum exercício pode ser perdido ou duplicado", ids.toSet(), finalOrder.toSet())
    }

    /** O exercício acompanha o dedo do último ao primeiro lugar, inclusive enquanto a lista rola, e nada recolhe. */
    @Test
    fun exerciseStaysUnderFingerFromTheEndToTheStartOfTheList() {
        val ids = createWorkoutAndStart("Plano Longo", "Treino Longo",
            (1..20).map { Triple("Exercicio $it", TrackingType.WEIGHT_REPS, 4) })
        mountSession()
        waitForExercise(ids[0])
        val last = ids.last()
        compose.onNode(hasScrollAction()).performScrollToNode(hasTestTag("exercise-header-$last"))
        compose.waitForIdle()
        fun handle() = compose.onNodeWithTag("exercise-drag-$last").fetchSemanticsNode().let { it.positionInRoot + Offset(it.size.width / 2f, it.size.height / 2f) }
        val viewport = compose.onNode(hasScrollAction()).fetchSemanticsNode().boundsInRoot
        val grab = handle()
        assertTrue("A alça precisa estar à vista: $grab em $viewport", grab.y in viewport.top..viewport.bottom)
        // O dedo é medido na tela; o arraste só começa depois da folga de toque, que fica constante até o fim.
        val slack = with(compose.density) { 24.dp.toPx() }
        val neighbor = ids[ids.lastIndex - 1]
        fun block(id: Long) = compose.onNodeWithTag("exercise-block-$id").fetchSemanticsNode().let { it.positionInRoot.y to it.size.height }
        val neighborBefore = block(neighbor); val ownBefore = block(last)
        var finger = grab
        compose.onRoot().performTouchInput { down(finger) }
        fun moveTo(y: Float) {
            finger = Offset(finger.x, y)
            compose.onRoot().performTouchInput { advanceEventTime(16L); moveTo(finger) }
        }
        moveTo(grab.y - slack)
        val offset = handle().y - finger.y
        assertTrue("No início a diferença é só a folga de toque: $offset", abs(offset) <= slack)
        // Parado: a lista não muda de tamanho nem de lugar, então não sobra vazio, e o exercício segue no dedo.
        compose.waitForIdle()
        assertEquals("parado", offset, handle().y - finger.y, 3f)
        assertEquals("vizinho inteiro no lugar", neighborBefore, block(neighbor))
        assertEquals("lugar do exercício preservado", ownBefore, block(last))
        val edge = viewport.top + with(compose.density) { 20.dp.toPx() }
        // No topo da lista o exercício para no limite da área, e o dedo pode seguir além dele.
        val rest = grab.y - ownBefore.first + with(compose.density) { 12.dp.toPx() }
        fun expected() = maxOf(finger.y + offset, compose.onNodeWithTag("session-exercises").fetchSemanticsNode().positionInRoot.y + rest)
        // Quadro a quadro daqui em diante: a rolagem automática começa perto da borda, e um salto dura um quadro só.
        compose.mainClock.autoAdvance = false
        while (finger.y > edge) {
            moveTo(maxOf(edge, finger.y - with(compose.density) { 14.dp.toPx() }))
            compose.mainClock.advanceTimeByFrame()
            assertEquals("com o dedo em ${finger.y}", expected(), handle().y, 4f)
        }
        // Dedo parado na borda: a lista rola sob ele até o primeiro lugar, sem o item saltar em nenhum quadro.
        fun top(id: Long) = compose.onNodeWithTag("exercise-header-$id").fetchSemanticsNode().positionInRoot.y
        var frames = 0
        while (top(last) > top(ids[0]) && frames++ < 600) {
            compose.mainClock.advanceTimeByFrame()
            assertEquals("quadro $frames da rolagem", expected(), handle().y, 4f)
        }
        assertTrue("A lista precisa rolar com o dedo parado", frames > 5)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        assertEquals("depois da rolagem", expected(), handle().y, 4f)
        // De volta: o excesso além do limite não desalinha.
        moveTo(edge + with(compose.density) { 60.dp.toPx() })
        assertEquals("na volta", offset, handle().y - finger.y, 4f)
        moveTo(edge)
        val before = top(last)
        compose.mainClock.autoAdvance = false
        compose.onRoot().performTouchInput { up() }
        compose.mainClock.advanceTimeByFrame()
        assertEquals("soltar não pode saltar", before, top(last), with(compose.density) { 24.dp.toPx() })
        compose.mainClock.autoAdvance = true
        compose.waitUntil(10_000) { runBlocking { sessions.observeDraft().first()!!.exercises.map { it.id } } == listOf(last) + ids.dropLast(1) }
        compose.waitForIdle()
        assertTrue("O exercício solto fica à vista", top(last) in viewport.top..viewport.center.y)
        compose.onNodeWithTag("exercise-footer-$last").assertIsDisplayed()
    }

    /** Com "Adicionar exercício" e o resumo à vista, o exercício arrastado para no fim da área e não passa por baixo deles. */
    @Test
    fun draggedExerciseStopsAboveTheAddButtonAndTheSummary() {
        val ids = createWorkoutAndStart("Plano Limite", "Treino Limite",
            (1..5).map { Triple("Exercicio $it", TrackingType.WEIGHT_REPS, 2) })
        mountSession()
        waitForExercise(ids[0])
        val id = ids.last()
        compose.onNode(hasScrollAction()).performScrollToNode(hasTestTag("session-summary-card"))
        compose.waitForIdle()
        fun node(tag: String) = compose.onNodeWithTag(tag).fetchSemanticsNode()
        fun bottom(tag: String) = node(tag).let { it.positionInRoot.y + it.size.height }
        fun handle() = node("exercise-drag-$id").let { it.positionInRoot + Offset(it.size.width / 2f, it.size.height / 2f) }
        val viewport = compose.onNode(hasScrollAction()).fetchSemanticsNode().boundsInRoot
        val button = node("session-add-exercise").positionInRoot.y
        assertTrue("O botão precisa estar à vista", button < viewport.bottom)
        var finger = handle()
        assertTrue("A alça precisa estar à vista: $finger", finger.y in viewport.top..viewport.bottom)
        compose.mainClock.autoAdvance = false
        compose.onRoot().performTouchInput { down(finger) }
        val step = with(compose.density) { 14.dp.toPx() }
        fun move(delta: Float) {
            finger = Offset(finger.x, finger.y + delta)
            compose.onRoot().performTouchInput { advanceEventTime(16L); moveTo(finger) }
            compose.mainClock.advanceTimeByFrame()
        }
        repeat(2) { move(step) }
        val offset = handle().y - finger.y
        while (finger.y + step < viewport.bottom) {
            move(step)
            assertTrue("com o dedo em ${finger.y}: ${bottom("exercise-header-$id")} passou de $button",
                bottom("exercise-header-$id") < node("session-add-exercise").positionInRoot.y)
        }
        repeat(30) { compose.mainClock.advanceTimeByFrame() }
        assertEquals("a lista não rola além do fim", button, node("session-add-exercise").positionInRoot.y, 1f)
        assertTrue("o dedo passou do limite", handle().y < finger.y + offset - step)
        // De volta à área, o exercício retoma a mesma posição sob o dedo.
        while (finger.y + offset > handle().y + 1f) move(-step)
        repeat(3) { move(-step) }
        assertEquals("na volta", offset, handle().y - finger.y, 4f)
        compose.onRoot().performTouchInput { up() }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        assertEquals("cabeçalho de volta às séries", node("exercise-block-$id").positionInRoot.y, node("exercise-header-$id").positionInRoot.y, 1f)
        assertEquals(ids, runBlocking { sessions.observeDraft().first()!!.exercises.map { it.id } })
    }

    /** O lugar de destino pode estar acima da tela ao soltar: a lista rola até o exercício ficar à vista. */
    @Test
    fun droppingWithTheDestinationAboveTheViewportBringsItIntoView() {
        val ids = createWorkoutAndStart("Plano Destino", "Treino Destino",
            (1..12).map { Triple("Exercicio $it", TrackingType.WEIGHT_REPS, 4) })
        mountSession()
        waitForExercise(ids[0])
        val id = ids[8]
        compose.onNode(hasScrollAction()).performScrollToNode(hasTestTag("exercise-header-$id"))
        compose.waitForIdle()
        val viewport = compose.onNode(hasScrollAction()).fetchSemanticsNode().boundsInRoot
        fun top(tag: String) = compose.onNodeWithTag("$tag-$id").fetchSemanticsNode().positionInRoot.y
        var finger = compose.onNodeWithTag("exercise-drag-$id").fetchSemanticsNode().let { it.positionInRoot + Offset(it.size.width / 2f, it.size.height / 2f) }
        compose.mainClock.autoAdvance = false
        compose.onRoot().performTouchInput { down(finger) }
        val step = with(compose.density) { 14.dp.toPx() }
        val edge = viewport.top + with(compose.density) { 30.dp.toPx() }
        var frames = 0
        while (top("exercise-block") >= viewport.top && frames++ < 600) {
            if (finger.y > edge) {
                finger = Offset(finger.x, maxOf(edge, finger.y - step))
                compose.onRoot().performTouchInput { advanceEventTime(16L); moveTo(finger) }
            }
            compose.mainClock.advanceTimeByFrame()
        }
        assertTrue("O destino precisa sair da tela", top("exercise-block") < viewport.top)
        compose.onRoot().performTouchInput { up() }
        compose.mainClock.autoAdvance = true
        compose.waitUntil(10_000) { runBlocking { sessions.observeDraft().first()!!.exercises.indexOfFirst { it.id == id } } < 8 }
        compose.waitForIdle()
        assertTrue("À vista: ${top("exercise-header")} em $viewport", top("exercise-header") in viewport.top..viewport.center.y)
        assertEquals("cabeçalho junto das séries", top("exercise-block"), top("exercise-header"), 1f)
    }

    /** UX-FB-18: com a lista rolada, soltar um exercício o mantém à vista em vez de levar a lista ao início. */
    @Test
    fun reorderedExerciseStaysInViewAndIsHighlighted() {
        val ids = createWorkoutAndStart("Plano Foco", "Treino Foco",
            (1..7).map { Triple("Exercicio $it", TrackingType.WEIGHT_REPS, 4) })
        mountSession()
        waitForExercise(ids[0])
        compose.onNodeWithTag("exercise-header-${ids[5]}").performScrollTo()
        compose.waitForIdle()
        compose.onNodeWithTag("exercise-drag-${ids[5]}").performTouchInput {
            down(center)
            repeat(3) { advanceEventTime(16L); moveBy(Offset(0f, -with(compose.density) { 8.dp.toPx() })) }
        }
        compose.waitForIdle()
        compose.onNodeWithTag("exercise-drag-${ids[5]}").performTouchInput {
            repeat(6) { advanceEventTime(16L); moveBy(Offset(0f, -with(compose.density) { 32.dp.toPx() })) }
            advanceEventTime(16L)
            up()
        }
        compose.waitUntil(10_000) {
            runBlocking { sessions.observeDraft().first()!!.exercises.indexOfFirst { it.id == ids[5] } } < 5
        }
        compose.waitUntil(3_000) { compose.onAllNodesWithTag("exercise-focus-${ids[5]}").fetchSemanticsNodes().isNotEmpty() }
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
        fun top(id: Long) = compose.onNodeWithTag("exercise-header-$id").fetchSemanticsNode().positionInRoot.y
        val viewport = compose.onNode(hasScrollAction()).fetchSemanticsNode().boundsInRoot
        assertTrue("O exercício solto deve ficar à vista: ${top(ids[5])} em $viewport", top(ids[5]) in viewport.top..viewport.center.y)

        // Mover pelo leitor de tela também mantém o exercício à vista.
        val actions = compose.onNodeWithTag("exercise-drag-${ids[5]}").fetchSemanticsNode()
            .config[androidx.compose.ui.semantics.SemanticsActions.CustomActions]
        val before = runBlocking { sessions.observeDraft().first()!!.exercises.indexOfFirst { it.id == ids[5] } }
        compose.runOnIdle { assertTrue(actions.first { "para baixo" in it.label }.action()) }
        compose.waitUntil(10_000) {
            runBlocking { sessions.observeDraft().first()!!.exercises.indexOfFirst { it.id == ids[5] } } == before + 1
        }
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
        assertTrue("O exercício movido deve ficar à vista: ${top(ids[5])} em $viewport", top(ids[5]) in viewport.top..viewport.center.y)
    }

    @Test
    fun simplifiedHeaderAccessibleProgressAndLiveSummaryMetricsWithoutRestOverlap() {
        val ids = createWorkoutAndStart(
            planName = "Plano Oculto No Header",
            workoutName = "Treino Push A",
            specs = listOf(
                Triple("Supino inclinado", TrackingType.WEIGHT_REPS, 2),
                Triple("Elevacao lateral", TrackingType.WEIGHT_REPS, 2),
                Triple("Prancha isometrica", TrackingType.TIME, 1),
            ),
        )
        val draft = runBlocking { sessions.observeDraft().first()!! }
        val supinoSet1 = draft.exercises[0].sets[0].id
        val supinoSet2 = draft.exercises[0].sets[1].id
        val elevSet1 = draft.exercises[1].sets[0].id
        val pranchaSet1 = draft.exercises[2].sets[0].id

        runBlocking {
            // Pré-preenche: série 1 com 0 kg x 10 (para validar 0 kg != —), série 2 com 60 kg x 8, elevação com 22.5 kg x 10, prancha 45 s.
            sessions.updateSetValues(supinoSet1, SetValues(0.0, 10))
            sessions.updateSetValues(supinoSet2, SetValues(60.0, 8))
            sessions.updateSetValues(elevSet1, SetValues(22.5, 10))
            sessions.updateSetValues(pranchaSet1, SetValues(durationSeconds = 45))
        }
        // Monta a sessão e aguarda inicialização do cronômetro ativo.
        mountSession()
        waitForExercise(ids[0])
        compose.waitUntil(5_000) { draftTimerStore.currentRecord()?.activeSinceMillis != null }

        // 1. Cabeçalho simplificado: exibe apenas workoutName, sem subtítulo com planName nem "0/5 séries".
        compose.onNodeWithText("Treino Push A").assertIsDisplayed()
        assertEquals(0, compose.onAllNodesWithText("Plano Oculto No Header", substring = true).fetchSemanticsNodes().size)
        assertEquals(0, compose.onAllNodesWithText("0/5 séries", substring = true).fetchSemanticsNodes().size)

        // 2. Barra de progresso permanece visível e acessível.
        compose.onNodeWithTag("session-progress-bar")
            .assertIsDisplayed()
            .assert(hasContentDescription("0 de 5 séries concluídas"))

        // 3. Cartão de resumo ao final da lista: inicia em 00:00, avança enquanto ativo para 12:05 e exibe "Volume Load".
        clock.current = clock.current.plusSeconds(12 * 60 + 5)
        compose.waitUntil(5_000) { vm.uiState.value.elapsedSeconds == 12L * 60 + 5 }
        compose.onNode(hasScrollAction()).performScrollToNode(hasTestTag("session-summary-card"))
        compose.onNodeWithTag("session-summary-card").assertIsDisplayed()
        compose.onNodeWithTag("session-summary-elapsed").assertTextContains("12:05")
        compose.onNodeWithTag("session-summary-sets").assertTextContains("0/5")
        compose.onNodeWithTag("session-summary-volume")
            .assertTextContains("Volume Load")
            .assertTextContains("—")
            .assert(hasContentDescription("Volume Load: não disponível"))

        // 3b. Simulação de segundo plano (ON_STOP/ON_START): NÃO pausa e inclui tempo em segundo plano (+15s -> 12:20).
        compose.runOnIdle { vm.setActive(false) }
        clock.current = clock.current.plusSeconds(15)
        compose.runOnIdle { vm.setActive(true) }
        compose.waitUntil(5_000) { vm.uiState.value.elapsedSeconds == 12L * 60 + 20 }
        compose.onNodeWithTag("session-summary-elapsed").assertTextContains("12:20")

        // 3c. Navegar para fora da tela de execução (Voltar) pausa, exclui 20 min em rascunho e retoma em 12:20.
        compose.onNodeWithContentDescription("Voltar e salvar").performClick()
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText("Retomar sessao").fetchSemanticsNodes().isNotEmpty()
        }
        assertNull(draftTimerStore.currentRecord()?.activeSinceMillis)
        clock.current = clock.current.plusSeconds(20 * 60)
        compose.onNodeWithText("Retomar sessao").performClick()
        waitForExercise(ids[0])
        compose.onNode(hasScrollAction()).performScrollToNode(hasTestTag("session-summary-card"))
        compose.onNodeWithTag("session-summary-elapsed").assertTextContains("12:20")

        // 4. Concluir série de TIME atualiza séries concluídas (1/5), mas volume continua "—".
        // S16: o toque inicia o cronômetro; concluir à mão passa pela folha.
        compose.onNode(hasScrollAction()).performScrollToNode(hasTestTag("set-$pranchaSet1-edit"))
        compose.onNodeWithTag("set-$pranchaSet1-edit").performClick()
        compose.waitUntil(5_000) { compose.onAllNodesWithText("Concluir série").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Concluir série").performClick()
        compose.waitUntil(10_000) {
            compose.onAllNodesWithTag("rest-banner").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag("session-progress-bar").assert(hasContentDescription("1 de 5 séries concluídas"))
        compose.onNode(hasScrollAction()).performScrollToNode(hasTestTag("session-summary-card"))
        compose.onNodeWithTag("session-summary-sets").assertTextContains("1/5")
        compose.onNodeWithTag("session-summary-volume").assertTextContains("—")

        // Verifica que o cartão de resumo NÃO fica coberto pelo RestCard flutuante.
        val summaryBounds = compose.onNodeWithTag("session-summary-card").fetchSemanticsNode().boundsInRoot
        val restBounds = compose.onNodeWithTag("rest-banner").fetchSemanticsNode().boundsInRoot
        assertTrue(
            "SessionSummaryCard (bottom=${summaryBounds.bottom}) não deve ficar coberto pelo RestCard (top=${restBounds.top})",
            summaryBounds.bottom <= restBounds.top + 1f,
        )

        // 5. Concluir série com carga 0 kg x 10 distingue 0 kg de nulo ("—").
        compose.onNode(hasScrollAction()).performScrollToNode(hasTestTag("set-$supinoSet1-primary"))
        compose.onNodeWithTag("set-$supinoSet1-primary").performClick()
        compose.waitUntil(10_000) {
            runBlocking { sessions.observeDraft().first()?.completedSetCount == 2 }
        }
        compose.onNode(hasScrollAction()).performScrollToNode(hasTestTag("session-summary-card"))
        compose.onNodeWithTag("session-summary-sets").assertTextContains("2/5")
        compose.onNodeWithTag("session-summary-volume").assertTextContains("0 kg")

        // 6. Concluir 60 kg x 8 (480) + 22,5 kg x 10 (225) atualiza Volume Load ao vivo para "705 kg".
        compose.onNode(hasScrollAction()).performScrollToNode(hasTestTag("set-$supinoSet2-primary"))
        compose.onNodeWithTag("set-$supinoSet2-primary").performClick()
        compose.onNode(hasScrollAction()).performScrollToNode(hasTestTag("set-$elevSet1-primary"))
        compose.onNodeWithTag("set-$elevSet1-primary").performClick()
        compose.waitUntil(10_000) {
            runBlocking { sessions.observeDraft().first()?.completedSetCount == 4 }
        }
        compose.onNodeWithTag("session-progress-bar").assert(hasContentDescription("4 de 5 séries concluídas"))
        compose.onNode(hasScrollAction()).performScrollToNode(hasTestTag("session-summary-card"))
        compose.onNodeWithTag("session-summary-sets").assertTextContains("4/5")
        compose.onNodeWithTag("session-summary-volume")
            .assertTextContains("Volume Load")
            .assertTextContains("705 kg")
    }

    @Test
    fun captureEtapaCVisualEvidence() {
        if (InstrumentationRegistry.getArguments().getString("sessionEvidence") != "true") return
        val ids = createWorkoutAndStart(
            planName = "Upper / Lower A5",
            workoutName = "Upper A · Força",
            specs = listOf(
                Triple("Supino inclinado", TrackingType.WEIGHT_REPS, 3),
                Triple("Remada curvada", TrackingType.WEIGHT_REPS, 3),
                Triple("Desenvolvimento halter", TrackingType.WEIGHT_REPS, 3),
                Triple("Prancha abdominal", TrackingType.TIME, 2),
            ),
        )
        val draft = runBlocking { sessions.observeDraft().first()!! }
        runBlocking {
            draft.exercises[0].sets.forEach { set ->
                sessions.saveSetAndSetCompleted(set.id, SetValues(65.0, 8), true)
            }
            sessions.saveSetAndSetCompleted(draft.exercises[1].sets[0].id, SetValues(55.0, 10), true)
            sessions.updateSetValues(draft.exercises[1].sets[1].id, SetValues(55.0, 10))
            sessions.updateSetValues(draft.exercises[1].sets[2].id, SetValues(55.0, 10))
            sessions.updateSetValues(draft.exercises[2].sets[0].id, SetValues(22.5, 10))
            sessions.saveSetAndSetCompleted(draft.exercises[3].sets[0].id, SetValues(durationSeconds = 45), true)
            // Remove descanso inicial para capturar primeiro sem RestCard.
            sessions.skipRest(draft.id)
        }

        mountSession()
        waitForExercise(ids[0])
        compose.waitUntil(5_000) { draftTimerStore.currentRecord()?.activeSinceMillis != null }
        clock.current = clock.current.plusSeconds(32 * 60 + 18)
        compose.waitUntil(5_000) { vm.uiState.value.elapsedSeconds == 32L * 60 + 18 }
        // Aguarda a animação inicial de abertura da Activity do teste antes da 1ª captura de tela.
        android.os.SystemClock.sleep(800L)

        val triggerRestSetId = draft.exercises[1].sets[1].id

        for ((themeName, isDark) in listOf("light" to false, "dark" to true)) {
            compose.runOnIdle { dark.value = isDark }
            compose.waitForIdle()

            // 1. Topo com cabeçalho simplificado e lista de exercícios.
            compose.onNode(hasScrollAction()).performScrollToIndex(0)
            compose.waitForIdle()
            capture(themeName, "01-session-header-exercises")

            // 2. Estado de arraste ativo (elevação + borda Índigo Técnico + placeholder + dimming).
            val dragNode = compose.onNodeWithTag("exercise-drag-${ids[0]}")
            dragNode.performTouchInput {
                down(center)
                repeat(5) {
                    advanceEventTime(16L)
                    moveBy(Offset(0f, 36f))
                }
            }
            compose.waitUntil(5_000) {
                compose.onAllNodesWithTag("exercise-drag-placeholder-${ids[0]}").fetchSemanticsNodes().isNotEmpty()
            }
            compose.waitForIdle()
            capture(themeName, "02-session-drag-active")
            compose.onNodeWithTag("exercise-drag-placeholder-${ids[0]}").assertIsDisplayed()
            dragNode.performTouchInput { cancel() }
            compose.waitForIdle()

            // 3. Final da lista com SessionSummaryCard sem RestCard.
            compose.onNode(hasScrollAction()).performScrollToNode(hasTestTag("session-summary-card"))
            compose.waitForIdle()
            capture(themeName, "03-session-summary-bottom")

            // 4. Final da lista com RestCard ativo provando ausência de sobreposição.
            if (!isDark) {
                compose.onNode(hasScrollAction()).performScrollToNode(hasTestTag("set-$triggerRestSetId-primary"))
                compose.onNodeWithTag("set-$triggerRestSetId-primary").performClick()
                compose.waitUntil(10_000) {
                    compose.onAllNodesWithTag("rest-banner").fetchSemanticsNodes().isNotEmpty()
                }
            } else {
                // Garante RestCard ativo também no tema escuro (desmarca e conclui para reiniciar descanso).
                runBlocking {
                    sessions.saveSetAndSetCompleted(triggerRestSetId, SetValues(55.0, 10), false)
                    sessions.saveSetAndSetCompleted(triggerRestSetId, SetValues(55.0, 10), true)
                }
                compose.waitUntil(10_000) {
                    compose.onAllNodesWithTag("rest-banner").fetchSemanticsNodes().isNotEmpty()
                }
            }
            compose.onNode(hasScrollAction()).performScrollToNode(hasTestTag("session-summary-card"))
            compose.waitForIdle()
            capture(themeName, "04-session-summary-with-rest")

            if (!isDark) {
                runBlocking { sessions.skipRest(draft.id) }
                compose.waitUntil(5_000) {
                    compose.onAllNodesWithTag("rest-banner").fetchSemanticsNodes().isEmpty()
                }
            }
        }
    }

    private fun capture(theme: String, name: String) {
        compose.waitForIdle()
        val dir = File(instrumentation.targetContext.getExternalFilesDir(null), "s14-session-evidence/$theme").apply { mkdirs() }
        val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
        File(dir, "$name.png").outputStream().use { assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
        bitmap.recycle()
    }
}
