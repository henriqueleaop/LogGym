package com.loggym.e2e

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.loggym.domain.model.*
import com.loggym.ui.session.SetEntry
import com.loggym.ui.session.SetTilesRow
import com.loggym.ui.session.TileWidth
import com.loggym.ui.theme.LogGymTheme
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import java.time.Duration
import kotlin.math.abs

/** S11: blocos de série com alvos de 48 dp, estados acessíveis e ações separadas. */
@RunWith(AndroidJUnit4::class)
class SessionSetTilesTest {
    @get:Rule val compose = createComposeRule()

    /** Sem o recorte da rolagem, que existe em telas pequenas. */
    private fun androidx.compose.ui.semantics.SemanticsNode.fullBounds() =
        androidx.compose.ui.geometry.Rect(positionInRoot, androidx.compose.ui.geometry.Size(size.width.toFloat(), size.height.toFloat()))

    @Test fun tilesExposeSeparateActionsStatesAndTargetsAtLargeFont() {
        val scale = mutableStateOf(1f)
        val events = mutableListOf<String>()
        val sets = listOf(SessionSet(11, 0, 22.5, 8, true), SessionSet(12, 1, 22.5, null, false), SessionSet(13, 2, null, null, false))
        val exercise = SessionExercise(1, 2, "Supino", MuscleParticipations.NONE, 0,
            ExerciseTarget.Repetitions(3, 8, 12, Duration.ofSeconds(37)), sets)
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, scale.value)) {
                LogGymTheme {
                    Column(Modifier.width(320.dp)) {
                        SetTilesRow(exercise, sets.associate { it.id to SetEntry.from(it) }, busy = false,
                            onPrimary = { events += "primary-${it.set.id}" }, onEdit = { events += "edit-${it.set.id}" },
                            onRemove = { events += "remove-${it.id}" }, onAdd = { events += "add" })
                    }
                }
            }
        }
        for (factor in listOf(1f, 2f)) {
            compose.runOnIdle { scale.value = factor }
            compose.onNodeWithContentDescription("Concluir série 2 de Supino")
                .assertHeightIsAtLeast(48.dp).assertWidthIsAtLeast(48.dp).assertIsNotSelected()
            compose.onAllNodesWithContentDescription("Editar série 1 de Supino").onFirst().assertIsSelected()
            compose.onNodeWithContentDescription("Adicionar série").assertHeightIsAtLeast(48.dp)
        }
        compose.onNodeWithContentDescription("Concluir série 2 de Supino").performClick()
        compose.onAllNodesWithContentDescription("Editar série 2 de Supino").onLast().performClick()
        compose.onNodeWithContentDescription("Adicionar série").performClick()
        val remove = compose.onNodeWithTag("set-row-13").fetchSemanticsNode().config[SemanticsActions.CustomActions]
            .first { it.label == "Remover série 3" }
        compose.runOnIdle { remove.action() }
        compose.onNodeWithText("8/8–12", substring = false).assertExists()
        compose.onAllNodesWithText("22,5 kg").assertCountEquals(2)
        compose.runOnIdle { assertEquals(listOf("primary-12", "edit-12", "add", "remove-13"), events) }
    }

    /** UX-FB-71: no claro, os tons de container somem no fundo da tela; o contorno é que separa cada bloco. */
    @Test fun everyTileStandsOutFromTheBackgroundInTheLightTheme() {
        val sets = listOf(SessionSet(11, 0, 22.5, 8, true), SessionSet(12, 1, 22.5, 8, false), SessionSet(13, 2, 22.5, 8, false))
        val exercise = SessionExercise(1, 2, "Supino", MuscleParticipations.NONE, 0, ExerciseTarget.Repetitions(3, 8, 12, Duration.ofSeconds(37)), sets)
        lateinit var scheme: ColorScheme
        compose.setContent {
            LogGymTheme(darkTheme = false) {
                scheme = MaterialTheme.colorScheme
                Surface(Modifier.testTag("sample"), color = scheme.background) {
                    Column(Modifier.width(400.dp)) { SetTilesRow(exercise, sets.associate { it.id to SetEntry.from(it) }, false, {}, {}, {}, {}) }
                }
            }
        }
        val sample = compose.onNodeWithTag("sample"); val image = sample.captureToImage().toPixelMap()
        val origin = sample.fetchSemanticsNode().positionInRoot
        fun assertColor(what: String, expected: Color, x: Float, y: Float) {
            val actual = image[(x - origin.x).toInt(), (y - origin.y).toInt()]
            assertTrue("$what: esperado $expected, veio $actual", listOf(actual.red - expected.red, actual.green - expected.green, actual.blue - expected.blue).all { abs(it) < 0.02f })
        }
        fun assertTile(what: String, tag: String, outline: Color, inside: Color) {
            val at = compose.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().fullBounds()
            assertColor("$what: contorno", outline, at.left + 0.5f, at.center.y)
            assertColor("$what: fundo", inside, at.left + 8, at.center.y + at.height / 4)
        }
        assertTile("concluída, repetições", "set-11-primary", scheme.primary, scheme.primary)
        assertTile("concluída, carga", "set-11-edit", scheme.primary, scheme.primaryContainer)
        for (half in listOf("primary", "edit")) {
            assertTile("atual, $half", "set-12-$half", scheme.primary, scheme.primaryContainer)
            assertTile("pendente, $half", "set-13-$half", scheme.outlineVariant, scheme.surface)
        }
        assertTile("adicionar", "exercise-add-1", scheme.outlineVariant, scheme.background)
    }

    /** S18: cada série unilateral é uma coluna, esquerdo em cima e direito embaixo, com ações e leitura próprias. */
    @Test fun unilateralSetStacksLeftOverRightWithIndependentActions() {
        val scale = mutableStateOf(1f)
        val width = mutableStateOf(320.dp)
        val events = mutableListOf<String>()
        val sets = listOf(SessionSet(31, 0, 15.0, 10, false, sidesSplit = true, weightKgRight = 15.0, confirmedSide = SetSide.LEFT),
            SessionSet(32, 1, 15.0, null, false), SessionSet(33, 2, 12.5, 12, true), SessionSet(34, 3, 12.5, 12, false))
        val exercise = SessionExercise(1, 2, "Serrote", MuscleParticipations.NONE, 0,
            ExerciseTarget.Repetitions(4, 8, 12, Duration.ofSeconds(37), 20), sets, isUnilateral = true)
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, scale.value)) {
                LogGymTheme {
                    // Como na lista do treino: a altura não limita as linhas em telas pequenas.
                    Column(Modifier.width(width.value).verticalScroll(rememberScrollState())) {
                        SetTilesRow(exercise, sets.associate { it.id to SetEntry.from(it) }, busy = false,
                            onPrimary = { events += "primary-${it.set.id}-${it.side}" }, onEdit = { events += "edit-${it.set.id}-${it.side}" },
                            onRemove = { events += "remove-${it.id}" }, onAdd = { events += "add" })
                    }
                }
            }
        }
        val shapes = mutableSetOf<Boolean>()
        for (size in listOf(240.dp, 320.dp, 360.dp)) for (factor in listOf(1f, 1.5f, 2f)) {
            compose.runOnIdle { width.value = size; scale.value = factor }
            val left = compose.onNodeWithTag("set-31-left-primary").assertHeightIsAtLeast(48.dp).assertWidthIsAtLeast(48.dp).assertIsSelected()
                .fetchSemanticsNode().fullBounds()
            val right = compose.onNodeWithTag("set-31-right-primary").assertHeightIsAtLeast(48.dp).assertIsNotSelected()
                .fetchSemanticsNode().fullBounds()
            assertTrue("D abaixo de E em $size/$factor", right.top >= left.bottom)
            assertEquals(left.left, right.left, 1f)
            val next = compose.onNodeWithTag("set-32-left-primary").fetchSemanticsNode().fullBounds()
            assertTrue("Séries lado a lado em $size/$factor", next.left >= left.right || next.top >= right.bottom)
            if (factor == 1f) assertEquals(left.top, next.top, 1f)
            // UX-FB-52: ao lado de uma série, o botão de adicionar é estreito e vai do topo do bloco esquerdo ao fim do direito.
            // Sem espaço, desce como um botão pequeno.
            val add = compose.onNodeWithTag("exercise-add-1").fetchSemanticsNode().fullBounds()
            val block = compose.onNodeWithTag("set-31-right-edit").fetchSemanticsNode().fullBounds().bottom - left.top
            val beside = compose.onAllNodes(SemanticsMatcher("bloco E") { it.config.getOrElseNullable(androidx.compose.ui.semantics.SemanticsProperties.TestTag) { null }
                ?.matches(Regex("set-\\d+-left-primary")) == true }).fetchSemanticsNodes().map { it.fullBounds() }
                .filter { it.top < add.bottom && add.top < it.bottom }
            beside.forEach { assertEquals("Topo do + em $size/$factor", it.top, add.top, 1.5f) }
            shapes += beside.isEmpty()
            val density = compose.density.density
            assertEquals("Altura do + em $size/$factor", if (beside.isEmpty()) 48 * density else block, add.height, 1.5f)
            assertEquals("Largura do + em $size/$factor", (if (beside.isEmpty()) TileWidth.value else 48f) * density, add.width, 1.5f)
        }
        assertEquals("As duas formas do + precisam aparecer", setOf(true, false), shapes)
        compose.onNodeWithTag("set-31-left-primary").assertContentDescriptionEquals(
            "Série 1, lado esquerdo, 10 repetições de 8 a 12, 15 quilogramas, confirmado")
        compose.onNodeWithTag("set-31-right-primary").assertContentDescriptionEquals(
            "Série 1, lado direito, sem valor repetições de 8 a 12, 15 quilogramas, pendente")
        compose.onNodeWithTag("set-31-right-primary").performClick()
        compose.onNodeWithTag("set-31-left-edit").performClick()
        compose.onNodeWithTag("set-32-left-primary").performClick()
        val remove = compose.onNodeWithTag("set-row-32").fetchSemanticsNode().config[SemanticsActions.CustomActions]
            .single { it.label == "Remover série 2 (dois lados)" }
        compose.runOnIdle { remove.action() }
        assertFalse(SemanticsActions.CustomActions in compose.onNodeWithTag("set-row-33").fetchSemanticsNode().config)
        compose.runOnIdle { assertEquals(listOf("primary-31-RIGHT", "edit-31-LEFT", "primary-32-LEFT", "remove-32"), events) }
    }

    @Test fun longPressOnPrimaryTileOpensEditorBeforeReleaseWithoutFiringPrimaryInLightAndDark() {
        val dark = mutableStateOf(false)
        val events = mutableListOf<String>()
        val sets = listOf(SessionSet(12, 0, 24.0, 10, false))
        val exercise = SessionExercise(1, 2, "Supino", MuscleParticipations.NONE, 0,
            ExerciseTarget.Repetitions(1, 8, 12, Duration.ofSeconds(60)), sets)
        compose.setContent {
            LogGymTheme(darkTheme = dark.value) {
                Column(Modifier.width(320.dp)) {
                    SetTilesRow(exercise, sets.associate { it.id to SetEntry.from(it) }, busy = false,
                        onPrimary = { events += "primary-${it.set.id}" }, onEdit = { events += "edit-${it.set.id}" },
                        onRemove = { events += "remove-${it.id}" }, onAdd = { events += "add" })
                }
            }
        }
        for (isDark in listOf(false, true)) {
            compose.runOnIdle {
                dark.value = isDark
                events.clear()
            }
            // Deve disparar onEdit assim que atingir o tempo do long press, antes de soltar o dedo (UP).
            var timeoutMs = 500L
            compose.onNodeWithTag("set-12-primary").performTouchInput {
                timeoutMs = viewConfiguration.longPressTimeoutMillis
                down(center)
            }
            compose.mainClock.advanceTimeBy(timeoutMs + 50L)
            compose.waitUntil(2_000) { events.isNotEmpty() }
            compose.runOnIdle { assertEquals(listOf("edit-12"), events) }

            // Soltar o dedo após o long press não pode disparar o clique simples (onPrimary).
            compose.onNodeWithTag("set-12-primary").performTouchInput { up() }
            compose.runOnIdle { assertEquals(listOf("edit-12"), events) }

            compose.onNodeWithTag("set-12-primary").performClick()
            compose.runOnIdle { assertEquals(listOf("edit-12", "primary-12"), events) }

            compose.onNodeWithTag("set-12-edit").performClick()
            compose.runOnIdle { assertEquals(listOf("edit-12", "primary-12", "edit-12"), events) }
        }
    }

    @Test fun repsRangeAndLongValuesStaySingleLineWithoutOverflowAcrossWidthsAndFontScales() {
        val scale = mutableStateOf(1f)
        val widthDp = mutableStateOf(320.dp)
        val repSets = listOf(
            SessionSet(21, 0, 12.0, 14, false),
            SessionSet(22, 1, 100.5, 20, true),
        )
        val repExercise = SessionExercise(1, 2, "Elevação lateral", MuscleParticipations.NONE, 0,
            ExerciseTarget.Repetitions(2, 12, 15, Duration.ofSeconds(60)), repSets)
        val wideSets = listOf(SessionSet(23, 0, 120.0, 100, false))
        val wideExercise = SessionExercise(2, 3, "Panturrilha", MuscleParticipations.NONE, 1,
            ExerciseTarget.Repetitions(1, 99, 120, Duration.ofSeconds(45)), wideSets)
        val timedSets = listOf(SessionSet(24, 0, null, null, false, durationSeconds = 120))
        val timedExercise = SessionExercise(3, 4, "Prancha", MuscleParticipations.NONE, 2,
            ExerciseTarget.Timed(1, 120, Duration.ofSeconds(60)), timedSets)

        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, scale.value)) {
                LogGymTheme {
                    Column(Modifier.width(widthDp.value)) {
                        SetTilesRow(repExercise, repSets.associate { it.id to SetEntry.from(it) }, false, {}, {}, {}, {})
                        SetTilesRow(wideExercise, wideSets.associate { it.id to SetEntry.from(it) }, false, {}, {}, {}, {})
                        SetTilesRow(timedExercise, timedSets.associate { it.id to SetEntry.from(it) }, false, {}, {}, {}, {})
                    }
                }
            }
        }

        val expectedLabels = listOf("14/12–15", "20/12–15", "100/99–120", "2:00/2:00")
        for (width in listOf(280.dp, 320.dp, 380.dp)) {
            for (factor in listOf(1f, 1.5f, 2f)) {
                compose.runOnIdle {
                    widthDp.value = width
                    scale.value = factor
                }
                compose.waitForIdle()
                for (label in expectedLabels) {
                    val node = compose.onNodeWithText(label, substring = false).fetchSemanticsNode()
                    val layouts = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
                    node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
                    assertTrue("TextLayoutResult ausente para $label", layouts.isNotEmpty())
                    val layout = layouts.first()
                    assertEquals("Texto '$label' quebrou linha em width=$width scale=$factor", 1, layout.lineCount)
                    assertFalse("Texto '$label' excedeu largura em width=$width scale=$factor", layout.didOverflowWidth)
                    assertFalse("Texto '$label' sofreu corte visual em width=$width scale=$factor", layout.hasVisualOverflow)
                }
            }
        }
    }
}
