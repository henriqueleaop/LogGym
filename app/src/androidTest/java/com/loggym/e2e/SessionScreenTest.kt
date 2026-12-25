package com.loggym.e2e

import android.content.Context
import com.loggym.TestViewModelStore
import androidx.test.platform.app.InstrumentationRegistry
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.loggym.ui.theme.LogGymTheme
import java.io.File
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.loggym.data.local.LogGymDatabase
import com.loggym.data.repository.*
import com.loggym.domain.model.*
import com.loggym.domain.repository.*
import com.loggym.ui.session.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import java.time.*

/** Exercises the actual screen with Room; history UI belongs to Sprint 3. */
@RunWith(AndroidJUnit4::class)
class SessionScreenTest {
    private val models = TestViewModelStore()
    @get:Rule val compose = createComposeRule()
    private lateinit var db: LogGymDatabase
    private lateinit var sessions: SessionRepositoryImpl
    private lateinit var vm: SessionViewModel
    private val clock = Clock.fixed(Instant.parse("2026-10-22T12:00:00Z"), ZoneOffset.UTC)
    private var left = false
    private val dark = mutableStateOf(false)
    private val fontScale = mutableStateOf(1f)

    @Before fun setup() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, LogGymDatabase::class.java).build()
        val exercises = ExerciseRepositoryImpl(db, db.exerciseDao())
        val plans = PlanRepositoryImpl(db, db.planDao(), db.exerciseDao(), clock)
        sessions = SessionRepositoryImpl(db, db.sessionDao(), db.planDao(), clock, com.loggym.FakeUserPreferences())
        val plan = plans.createPlan("Plano misto")
        plans.setActivePlan(plan)
        val workout = plans.addWorkout(plan, "Treino A")
        val id = (exercises.createCustom(ExerciseDraft("Prancha", trackingType = TrackingType.TIME)) as SaveExerciseResult.Saved).exerciseId
        plans.addExerciseToWorkout(workout, id, ExerciseTarget.Timed(2, 30, Duration.ofSeconds(60)))
        sessions.startSession(workout)
        vm = models.retain(SessionViewModel(sessions, clock))
        val historyVm = models.retain(com.loggym.ui.history.ExerciseHistoryViewModel(sessions, java.time.Clock.systemUTC(), java.time.ZoneOffset.UTC, com.loggym.FakeUserPreferences()))
        compose.setContent {
            var open by remember { mutableStateOf(true) }
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale.value)) {
            LogGymTheme(darkTheme = dark.value) {
                if (open) SessionScreen(onBack = { left = true; open = false }, viewModel = vm, historyViewModel = historyVm)
                else Button(onClick = { vm = models.retain(SessionViewModel(sessions, clock)); open = true }) { Text("Retomar teste") }
            }
            }
        }
    }
    @After fun close() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync { models.clear() }
        db.close()
    }
    private fun waitForScreen() = compose.waitUntil(10_000) {
        compose.onAllNodesWithContentDescription("Editar série 1 de Prancha").fetchSemanticsNodes().isNotEmpty()
    }
    private fun click(text: String) { compose.onNodeWithText(text).performClick() }
    /** Com diálogo aberto, o "Finalizar" da barra fica desabilitado; só o do diálogo é clicável. */
    private fun clickEnabled(text: String) { compose.onAllNodes(hasText(text) and isEnabled()).onFirst().performClick() }
    private fun scrollToSet(index: Int) {
        // A LazyColumn pode ainda não ter composto a série fora da tela.
        compose.onNode(hasScrollAction()).performScrollToNode(
            hasContentDescription("Editar série $index de Prancha"),
        )
    }
    /** S11: abre a folha da série e digita a duração. */
    private fun typeDuration(index: Int, value: String) {
        scrollToSet(index)
        compose.onAllNodesWithContentDescription("Editar série $index de Prancha").onLast().performClick()
        compose.waitUntil(5_000) { compose.onAllNodesWithContentDescription("Duração da série $index, em segundos").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithContentDescription("Duração da série $index, em segundos").performTextInput(value)
    }
    /** S16: o toque na série de tempo inicia o cronômetro; concluir à mão passa pela folha (conclui mesmo incompleta). */
    private fun completeSet(index: Int) {
        if (compose.onAllNodesWithText("Concluir série").fetchSemanticsNodes().isEmpty()) {
            scrollToSet(index)
            compose.onAllNodesWithContentDescription("Editar série $index de Prancha").onFirst().performClick()
        }
        compose.waitForIdle()
        if (compose.onAllNodesWithText("Concluir série").fetchSemanticsNodes().isNotEmpty()) click("Concluir série")
        compose.waitUntil(10_000) {
            val state = vm.uiState.value
            !state.busy && state.session?.exercises?.single()?.sets?.get(index - 1)?.isCompleted == true
        }
    }

    /** S16: tocar na série de tempo abre o cronômetro (preparação 3-2-1); Cancelar descarta sem registrar. */
    @Test fun tappingTimedSetStartsTimerAndCancelRecordsNothing() {
        waitForScreen()
        scrollToSet(1)
        compose.onNodeWithContentDescription("Iniciar cronômetro da série 1 de Prancha").performClick()
        compose.waitUntil(10_000) { compose.onAllNodesWithTag("set-timer-banner").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("set-timer-value", useUnmergedTree = true).assertTextEquals("3")
        compose.onNodeWithTag("set-timer-stop").assertIsNotEnabled()
        assertNotNull(runBlocking { sessions.observeDraft().first()!!.setTimer })
        compose.onNodeWithTag("set-timer-cancel").performClick()
        compose.waitUntil(10_000) { compose.onAllNodesWithTag("set-timer-banner").fetchSemanticsNodes().isEmpty() }
        val draft = runBlocking { sessions.observeDraft().first()!! }
        assertNull(draft.setTimer)
        assertFalse(draft.exercises.single().sets[0].isCompleted)
    }

    @Test fun timedSetAndIncompleteSetFinishWithWarningAndNullPreserved() {
        waitForScreen()
        typeDuration(1, "45")
        completeSet(1)
        compose.onAllNodesWithContentDescription("Editar série 1 de Prancha").onFirst().assertIsSelected()
        completeSet(2)
        val warning = hasText("Série 2: Série marcada com campos incompletos.") and hasAnyAncestor(hasScrollAction())
        compose.onNode(hasScrollAction()).performScrollToNode(warning)
        compose.onNode(warning).assertIsDisplayed()
        click("Finalizar")
        compose.onNodeWithText("1 série será salva com campos vazios.").assertIsDisplayed()
        clickEnabled("Finalizar")
        compose.waitUntil(10_000) { left }
        runBlocking {
            val history = sessions.observeHistory().first()
            assertEquals(1, history.size)
            val sets = sessions.observeSession(history.single().id).first()!!.exercises.single().sets
            assertEquals(45, sets[0].durationSeconds)
            assertNull(sets[1].durationSeconds)
            assertNull(sessions.observeDraft().first())
        }
    }
    @Test fun backFlushesAndResumeRestoresDraftThenDiscardRequiresConfirmation() {
        waitForScreen()
        typeDuration(1, "60")
        // O teclado ainda sobe e move o botão: o toque por posição às vezes caía fora dele e a folha seguia aberta.
        compose.onNodeWithText("Salvar").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        assertEquals("60", compose.runOnIdle { vm.uiState.value.entries.values.first().duration })
        compose.onNodeWithContentDescription("Voltar e salvar").performClick()
        compose.waitUntil(10_000) { left }
        assertEquals(60, runBlocking { sessions.observeDraft().first()!!.exercises.single().sets[0].durationSeconds })
        click("Retomar teste")
        waitForScreen()
        compose.onNodeWithText("1:00/0:30").assertExists()
        compose.onNodeWithContentDescription("Mais opções do treino").performClick()
        click("Descartar treino")
        click("Cancelar")
        assertNotNull(runBlocking { sessions.observeDraft().first() })
        compose.onNodeWithContentDescription("Mais opções do treino").performClick()
        click("Descartar treino")
        click("Descartar")
        compose.waitUntil(10_000) { runBlocking { sessions.observeDraft().first() == null } }
        assertTrue(runBlocking { sessions.observeHistory().first().isEmpty() })
    }

    @Test fun restAndCompletedStateRemainAccessibleAcrossThemesAndLargeText() {
        waitForScreen()
        completeSet(1)
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val output = File(context.getExternalFilesDir(null), "s3-preview").apply { mkdirs() }
        for (mode in listOf("light", "dark", "dark-large", "light-large")) {
            compose.runOnIdle {
                dark.value = mode.contains("dark")
                fontScale.value = if (mode.endsWith("large")) 2f else 1f
            }
            compose.onNodeWithTag("rest-banner").assertIsDisplayed()
            compose.onNodeWithText("Pular").assertIsDisplayed()
            scrollToSet(2)
            compose.onNodeWithContentDescription("Iniciar cronômetro da série 2 de Prancha").assertIsDisplayed()
                .assertHeightIsAtLeast(48.dp).assertWidthIsAtLeast(48.dp)
            compose.onNodeWithTag("rest-banner").assertIsDisplayed()
            val bounds = compose.onNodeWithText("Pular").fetchSemanticsNode().boundsInRoot
            val minimum = 48 * context.resources.displayMetrics.density - 1
            assertTrue("Pular deve ter alvo de toque de 48 dp", bounds.height >= minimum)
            File(output, "session-$mode.png").outputStream().use {
                compose.onRoot().captureToImage().asAndroidBitmap().compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
            }
        }
        click("Pular")
        compose.onNodeWithTag("rest-banner").assertDoesNotExist()
    }
}
