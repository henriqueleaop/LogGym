package com.loggym.e2e

import android.graphics.Bitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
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
import java.time.LocalDate
import javax.inject.Inject

/** UX-FB-31/37: escolha nas Configurações refletida no calendário do Histórico. */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class WeekStartFlowTest {
    @get:Rule(order = 0) val hilt = HiltAndroidRule(this)
    @get:Rule(order = 1) val compose = createAndroidComposeRule<MainActivity>()
    @Inject lateinit var preferences: UserPreferencesRepository
    @Inject lateinit var plans: PlanRepository
    @Inject lateinit var exercises: ExerciseRepository
    @Inject lateinit var sessions: SessionRepository

    @Before fun setup() {
        hilt.inject(); compose.waitForNode("Bem-vindo ao LogGym")
        runBlocking {
            // Sem treinos o Histórico mostra só o estado vazio, sem calendário.
            val plan = plans.createPlan("Plano"); plans.setActivePlan(plan)
            val workout = plans.addWorkout(plan, "A")
            plans.addExerciseToWorkout(workout, exercises.observeAll().first().first { it.trackingType == TrackingType.WEIGHT_REPS }.id, InputRules.DEFAULT_TARGET)
            sessions.startSession(workout)
            val draft = sessions.observeDraft().first()!!
            sessions.saveSetAndSetCompleted(draft.exercises[0].sets[0].id, SetValues(20.0, 10), true)
            sessions.finishSession(draft.id)
            if (InstrumentationRegistry.getArguments().getString("evidenceTheme") == "dark") preferences.setThemeMode(ThemeMode.DARK)
        }
        compose.clickNode("Pular por enquanto")
        waitTag("tab-settings")
    }

    @Test fun mondayIsTheDefaultAndTheChoiceMovesTheCalendarAndSurvivesRecreation() {
        assertColumn(WeekStart.MONDAY); var current = WeekStart.MONDAY
        for (start in WeekStart.entries - WeekStart.MONDAY) {
            tab("settings"); openMenu()
            WeekStart.entries.forEach { compose.onNodeWithTag("settings-week-${it.key}").performScrollTo().assert(isSelectable(it == current)) }
            compose.onNodeWithTag("settings-week-${start.key}").performScrollTo().performClick()
            compose.waitUntil(10_000) { runBlocking { preferences.settings.first().weekStart == start } }
            compose.waitUntil(10_000) { compose.onAllNodes(hasTestTag("settings-week") and hasText(start.label())).fetchSemanticsNodes().isNotEmpty() }
            current = start; capture("semana-config-${start.key}")
            assertColumn(start); capture("semana-calendario-${start.key}")
        }
        compose.activityRule.scenario.recreate()
        waitTag("tab-settings"); assertColumn(WeekStart.SATURDAY)
        tab("settings"); waitTag("settings-week"); compose.onNodeWithTag("settings-week").performScrollTo().assert(hasText("Sábado"))
    }

    private fun openMenu() { waitTag("settings-week"); compose.onNodeWithTag("settings-week").performScrollTo().performClick(); waitTag("settings-week-monday") }
    private fun isSelectable(selected: Boolean) = if (selected) isSelected() else isNotSelected()
    private fun WeekStart.label() = listOf("Domingo", "Segunda-feira", "Terça-feira", "Quarta-feira", "Quinta-feira", "Sexta-feira", "Sábado")[ordinal]

    /** Cada dia do mês fica na coluna do seu dia da semana, contada a partir do início escolhido. */
    private fun assertColumn(start: WeekStart) {
        tab("history"); waitTag("history-calendar")
        compose.waitForIdle()
        val grid = compose.onNodeWithTag("history-calendar").getUnclippedBoundsInRoot()
        val today = LocalDate.now()
        for (day in listOf(1, 2, 7, 8)) {
            val date = today.withDayOfMonth(day)
            val cell = compose.onNodeWithTag("calendar-day-$date").getUnclippedBoundsInRoot()
            val column = ((cell.left + cell.right) / 2 - grid.left) / ((grid.right - grid.left) / 7)
            assertEquals("$date com início ${start.key}", start.days.indexOf(date.dayOfWeek), column.toInt())
        }
    }

    private fun tab(name: String) { waitTag("tab-$name"); compose.onNodeWithTag("tab-$name").performClick() }
    private fun waitTag(tag: String) = compose.waitUntil(15_000) { compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }

    private fun capture(name: String) {
        val label = InstrumentationRegistry.getArguments().getString("evidenceTheme") ?: return
        compose.waitForIdle()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val configuration = instrumentation.targetContext.resources.configuration
        val dir = File(instrumentation.targetContext.getExternalFilesDir(null), "semana-evidence").apply { mkdirs() }
        File(dir, "$name-$label-${configuration.screenWidthDp}-${configuration.fontScale}.png").outputStream().use {
            assertTrue(requireNotNull(instrumentation.uiAutomation.takeScreenshot()).compress(Bitmap.CompressFormat.PNG, 100, it))
        }
    }
}
