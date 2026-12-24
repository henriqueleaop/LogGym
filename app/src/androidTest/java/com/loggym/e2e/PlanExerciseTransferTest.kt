package com.loggym.e2e

import android.content.Context
import android.graphics.Bitmap
import android.os.SystemClock
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.loggym.TestViewModelStore
import com.loggym.data.local.LogGymDatabase
import com.loggym.data.repository.ExerciseRepositoryImpl
import com.loggym.data.repository.PlanRepositoryImpl
import com.loggym.domain.model.InputRules
import com.loggym.domain.repository.ExerciseDraft
import com.loggym.domain.repository.SaveExerciseResult
import com.loggym.ui.plans.PlanEditorScreen
import com.loggym.ui.plans.PlanEditorViewModel
import com.loggym.ui.theme.LogGymTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import java.io.File
import java.time.*

/** UX-FB-32: levar um exercício para outra divisão, pelo arraste e pelo menu, e o efeito ao segurar a alça. */
@RunWith(AndroidJUnit4::class)
class PlanExerciseTransferTest {
    private val models = TestViewModelStore()
    @get:Rule val compose = createComposeRule()
    private lateinit var db: LogGymDatabase
    private lateinit var plans: PlanRepositoryImpl
    private lateinit var exercises: ExerciseRepositoryImpl
    private var planId = 0L

    @Before fun setup() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), LogGymDatabase::class.java).build()
        exercises = ExerciseRepositoryImpl(db, db.exerciseDao())
        plans = PlanRepositoryImpl(db, db.planDao(), db.exerciseDao(), Clock.fixed(Instant.parse("2026-12-24T12:00:00Z"), ZoneOffset.UTC))
        planId = runBlocking { plans.createPlan("Plano") }
    }

    @After fun close() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync { models.clear() }
        db.close()
    }

    /** Cria as divisões; o mesmo nome em duas delas é o mesmo exercício. */
    private fun open(vararg divisions: List<String>): List<Long> {
        val ids = runBlocking {
            val created = mutableMapOf<String, Long>()
            divisions.mapIndexed { index, names ->
                val workout = plans.addWorkout(planId, "Treino ${'A' + index}")
                names.forEach { name ->
                    val exercise = created.getOrPut(name) { (exercises.createCustom(ExerciseDraft(name)) as SaveExerciseResult.Saved).exerciseId }
                    plans.addExerciseToWorkout(workout, exercise, InputRules.DEFAULT_TARGET)
                }
                workout
            }
        }
        val vm = models.retain(PlanEditorViewModel(SavedStateHandle(mapOf("planId" to planId)), plans, exercises))
        compose.setContent { LogGymTheme(darkTheme = dark) { PlanEditorScreen(onBack = {}, onCreateExercise = {}, viewModel = vm) } }
        compose.awaitTag("plan-editor-workout-${ids[0]}")
        return ids
    }

    private fun workouts() = runBlocking { plans.observePlan(planId).first()!!.workouts }
    private fun names(workout: Long) = workouts().first { it.id == workout }.exercises.map { it.exercise.name }
    private fun id(name: String, workout: Long? = null) =
        workouts().filter { workout == null || it.id == workout }.flatMap { it.exercises }.first { it.exercise.name == name }.id
    private fun bounds(tag: String): Rect = compose.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot
    private fun exists(tag: String) = compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
    private fun touch(block: TouchInjectionScope.() -> Unit) = compose.onAllNodes(isRoot()).onFirst().performTouchInput(block)

    private fun grab(item: Long) {
        val handle = bounds("plan-exercise-drag-$item").center
        touch { down(handle); advanceEventTime(viewConfiguration.longPressTimeoutMillis + 50L); moveBy(Offset(0f, 1f)) }
        compose.waitForIdle()
        assertTrue(exists("plan-exercise-drag-placeholder-$item"))
    }
    private fun drag(dy: Float, steps: Int = 8) { touch { repeat(steps) { moveBy(Offset(0f, dy / steps)) } }; compose.waitForIdle() }
    private fun drop() { touch { up() }; compose.waitForIdle() }
    private fun awaitNames(workout: Long, vararg expected: String) = compose.waitUntil(10_000) { names(workout) == expected.toList() }
    private fun assertNothingFloats() = compose.waitUntil(5_000) { !exists("plan-exercise-floating") }

    @Test fun draggingToAnotherDivisionShowsTheLineAndInsertsThere() {
        val (a, b) = open(listOf("Supino"), listOf("Remada", "Puxada"), listOf("Agachamento", "Extensora", "Flexora"))
        // Em tela pequena o destino ficaria na faixa que rola a lista: começa com a primeira divisão no topo.
        compose.onNode(hasScrollAction()).performScrollToIndex(1)
        val item = id("Supino"); val target = workouts()[0].exercises[0].target
        val before = bounds("plan-editor-workout-$b"); val source = bounds("plan-editor-workout-$a")
        grab(item)
        val row = bounds("plan-exercise-${id("Remada")}")
        // Metade de baixo de Remada: entra depois dela.
        drag(row.top + row.height * 0.75f - bounds("plan-exercise-$item").center.y)
        assertTrue(exists("plan-exercise-floating")); assertTrue(exists("plan-exercise-drop-line-$b"))
        assertEquals(row.bottom, bounds("plan-exercise-drop-line-$b").center.y, 6f)
        // O exercício fica por cima da linha: as pontas dela aparecem dos dois lados.
        val line = bounds("plan-exercise-drop-line-$b"); val floating = bounds("plan-exercise-floating")
        assertTrue("$line $floating", floating.left - line.left >= line.height * 0.8f && line.right - floating.right >= line.height * 0.8f)
        assertEquals("o card de destino não muda de tamanho", before, bounds("plan-editor-workout-$b"))
        assertEquals("o card de origem não muda de tamanho", source, bounds("plan-editor-workout-$a"))
        capture("arraste-destino")
        drop()
        awaitNames(b, "Remada", "Supino", "Puxada"); awaitNames(a)
        assertNothingFloats()
        assertEquals(item, id("Supino")); assertEquals(target, workouts()[1].exercises[1].target)
        compose.waitUntil(5_000) { bounds("plan-exercise-${id("Remada")}").top < bounds("plan-exercise-$item").top }
        assertFalse(exists("plan-exercise-drop-line-$b"))
    }

    @Test fun loneExerciseGoesToAnEmptyDivision() {
        val (a, b) = open(listOf("Supino"), emptyList())
        val item = id("Supino")
        grab(item)
        drag(bounds("plan-editor-workout-$b").center.y - bounds("plan-exercise-$item").center.y)
        assertTrue(exists("plan-exercise-drop-line-$b"))
        capture("arraste-vazia")
        drop()
        awaitNames(b, "Supino"); awaitNames(a)
        assertNothingFloats()
    }

    @Test fun divisionThatAlreadyHasItRefusesWithNotice() {
        val (a, b) = open(listOf("Supino", "Crucifixo"), listOf("Supino", "Remada"))
        val item = id("Supino", a)
        grab(item)
        drag(bounds("plan-editor-workout-$b").center.y - bounds("plan-exercise-$item").center.y)
        assertTrue(exists("plan-exercise-floating")); assertFalse(exists("plan-exercise-drop-line-$b"))
        capture("arraste-repetido")
        touch { up() }
        compose.waitUntil(5_000) { compose.onAllNodesWithText("Treino B já tem Supino. O exercício continua onde estava.").fetchSemanticsNodes().isNotEmpty() }
        capture("aviso-repetido")
        assertNothingFloats()
        assertEquals(listOf("Supino", "Crucifixo"), names(a)); assertEquals(listOf("Supino", "Remada"), names(b))
    }

    @Test fun droppingOutsideAnyDivisionReturnsToTheOriginalOrder() {
        val (a, b) = open(listOf("Supino", "Crucifixo"), listOf("Remada"))
        val item = id("Crucifixo")
        grab(item)
        // Acima da primeira divisão fica só o estado do plano; no caminho a ordem chega a trocar.
        drag(bounds("plan-editor-workout-$a").top - 12f - bounds("plan-exercise-$item").center.y, steps = 14)
        assertTrue(exists("plan-exercise-floating"))
        drop(); assertNothingFloats()
        assertEquals(listOf("Supino", "Crucifixo"), names(a)); assertEquals(listOf("Remada"), names(b))
        // Um novo arraste dentro da divisão continua reordenando.
        grab(id("Supino")); drag(bounds("plan-exercise-$item").height * 1.2f)
        assertFalse(exists("plan-exercise-floating"))
        drop(); awaitNames(a, "Crucifixo", "Supino")
    }

    @Test fun listScrollsToADivisionOutOfTheScreen() {
        fun seven(prefix: String) = (1..7).map { "$prefix$it" }
        val (a, b, c) = open(seven("A"), seven("B"), seven("C"))
        val item = id("A1")
        assertFalse(exists("plan-editor-workout-$c"))
        grab(item)
        val bottom = compose.onNode(hasScrollAction()).fetchSemanticsNode().boundsInRoot.bottom
        // Para perto da borda inferior: a lista segue sozinha, com o card de origem já fora da tela.
        drag(bottom - 40f - bounds("plan-exercise-$item").center.y, steps = 12)
        compose.waitUntil(20_000) { exists("plan-editor-workout-$c") }
        // O card de origem saiu da tela, mas continua recebendo o gesto; no fim da lista o dedo está no botão de nova divisão.
        assertFalse(compose.onNodeWithTag("plan-exercise-$item").isDisplayed())
        assertFalse(exists("plan-exercise-drop-line-$c"))
        drag(-bottom * 0.35f)
        assertTrue(exists("plan-exercise-drop-line-$c"))
        drop()
        compose.waitUntil(10_000) { "A1" in names(c) }
        assertEquals((2..7).map { "A$it" }, names(a)); assertEquals(seven("B"), names(b)); assertNothingFloats()
    }

    @Test fun menuMovesToTheEndAndOffersOnlyDivisionsWithoutTheExercise() {
        val (a, b, c) = open(listOf("Supino"), listOf("Supino", "Remada"), listOf("Agachamento"))
        val item = id("Supino", a)
        compose.onNodeWithTag("plan-exercise-menu-$item").performClick()
        compose.clickNode("Mover para outra divisão")
        compose.onNodeWithTag("move-exercise-to-$a").assertDoesNotExist()
        compose.onNodeWithTag("move-exercise-to-$b").assertIsNotEnabled().assert(hasText("Já tem este exercício"))
        capture("menu-divisoes")
        compose.onNodeWithTag("move-exercise-to-$c").assertIsEnabled().performClick()
        awaitNames(c, "Agachamento", "Supino"); awaitNames(a)
        compose.waitUntil(5_000) { compose.onAllNodesWithText("Supino movido para Treino C.").fetchSemanticsNodes().isNotEmpty() }
    }

    @Test fun planWithOneDivisionHasNoWhereToMove() {
        val (a) = open(listOf("Supino"))
        compose.onNodeWithTag("plan-exercise-menu-${id("Supino")}").performClick()
        compose.waitForNode("Trocar exercício")
        compose.onNodeWithText("Mover para outra divisão").assertDoesNotExist()
        assertEquals(listOf("Supino"), names(a))
    }

    /** A cor entra aos poucos e o exercício cresce antes de o arraste ser liberado; desistir desfaz sem reordenar. */
    @Test fun holdingTheHandleAnnouncesTheDragAndGivingUpUndoesIt() {
        val (a) = open(listOf("Supino", "Crucifixo"), (1..12).map { "B$it" })
        val item = id("Supino")
        val row = "plan-exercise-$item"; val placeholder = "plan-exercise-drag-placeholder-$item"
        val handle = bounds("plan-exercise-drag-$item").center
        val resting = bounds(row)
        // Com o relógio do teste parado, captureToImage não termina: a cor é lida da tela.
        val point = compose.onNodeWithTag(row).fetchSemanticsNode().let { it.positionOnScreen + Offset(it.size.width / 2f, 8f) }
        fun pixel(): Int = screen().getPixel(point.x.toInt(), point.y.toInt())
        fun awaitColor(message: String, done: (Int) -> Boolean) {
            val end = SystemClock.uptimeMillis() + 3_000
            while (!done(pixel())) { assertTrue(message, SystemClock.uptimeMillis() < end); SystemClock.sleep(50) }
        }
        // Espera a janela terminar de aparecer: a cor de repouso é a primeira que se mantém.
        var restingColor = pixel()
        var stableSince = SystemClock.uptimeMillis()
        while (SystemClock.uptimeMillis() - stableSince < 700) {
            SystemClock.sleep(100)
            pixel().let { if (it != restingColor) { restingColor = it; stableSince = SystemClock.uptimeMillis() } }
        }
        compose.mainClock.autoAdvance = false
        var timeout = 0L
        touch { timeout = viewConfiguration.longPressTimeoutMillis; down(handle) }

        compose.mainClock.advanceTimeBy(timeout / 5)
        val early = bounds(row).width - resting.width
        compose.mainClock.advanceTimeBy(timeout * 3 / 5)
        val late = bounds(row).width - resting.width
        assertTrue("cresce de forma progressiva: $early, $late", late > early && late > 0f)
        awaitColor("a cor precisa mudar enquanto segura") { it != restingColor }
        assertFalse("ainda não liberou o arraste", exists(placeholder))
        capture("segurando")
        // Solta antes do fim.
        touch { up() }
        compose.mainClock.advanceTimeBy(600)
        assertEquals(resting, bounds(row)); assertFalse(exists(placeholder))
        awaitColor("a cor precisa voltar") { it == restingColor }

        // Rolar antes do fim também desiste.
        touch { down(handle) }
        compose.mainClock.advanceTimeBy(timeout / 2)
        assertTrue(bounds(row).width > resting.width)
        // Para cima, onde há o que rolar: puxar além do topo com o dedo na tela nunca fica ocioso.
        touch { repeat(4) { moveBy(Offset(0f, -30f)) } }
        compose.mainClock.advanceTimeBy(timeout * 2)
        assertEquals(resting.width, bounds(row).width, 0.5f); assertFalse(exists(placeholder))
        touch { up() }
        compose.mainClock.advanceTimeBy(1_000)

        // Até o fim: o tamanho chega ao do arraste sem salto.
        val again = bounds("plan-exercise-drag-$item").center
        touch { down(again) }
        var previous = bounds(row).width; var biggest = 0f
        repeat((timeout / 16).toInt() + 4) {
            compose.mainClock.advanceTimeByFrame()
            val width = bounds(row).width
            biggest = maxOf(biggest, kotlin.math.abs(width - previous)); previous = width
        }
        assertTrue(exists(placeholder))
        assertTrue("maior passo entre quadros: $biggest", biggest <= resting.width * 0.003f + 1f)
        touch { up() }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        assertEquals(listOf("Supino", "Crucifixo"), names(a))
    }

    private val dark get() = InstrumentationRegistry.getArguments().getString("evidenceTheme") == "dark"
    private fun screen() = requireNotNull(InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot())
    private fun capture(name: String) {
        InstrumentationRegistry.getArguments().getString("evidenceTheme") ?: return
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val configuration = instrumentation.targetContext.resources.configuration
        val dir = File(instrumentation.targetContext.getExternalFilesDir(null), "mover-evidence").apply { mkdirs() }
        SystemClock.sleep(200)
        val bitmap = screen()
        File(dir, "$name-${if (dark) "dark" else "light"}-${configuration.screenWidthDp}-${configuration.fontScale}.png").outputStream()
            .use { assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
    }
}
