package com.loggym.e2e

import androidx.compose.ui.semantics.SemanticsActions
import android.accessibilityservice.AccessibilityService
import android.os.SystemClock
import android.view.KeyEvent
import android.view.ViewTreeObserver
import android.view.accessibility.AccessibilityEvent
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.rules.ActivityScenarioRule
import androidx.test.platform.app.InstrumentationRegistry
import com.loggym.data.seed.NativeExercises
import com.loggym.domain.model.ExerciseChoice
import com.loggym.domain.model.VariationDraft
import androidx.compose.ui.semantics.getOrNull
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

internal fun textOrDescription(text: String): SemanticsMatcher =
    hasText(text) or hasContentDescription(text)

/** Rola todos os contêineres roláveis tentando tornar o alvo correspondente visível. */
internal fun ComposeTestRule.scrollToNode(text: String) {
    val matcher = textOrDescription(text)
    val scrollables = onAllNodes(hasScrollAction())
    repeat(scrollables.fetchSemanticsNodes().size) { index ->
        runCatching { scrollables[index].performScrollToNode(matcher) }
    }
}

/** Aguarda o elemento aparecer, rolando listas quando ele está fora da área visível. */
internal fun ComposeTestRule.waitForNode(text: String, timeoutMillis: Long = 15_000) {
    val matcher = textOrDescription(text)
    try {
        waitUntil(timeoutMillis) {
            onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() || run {
                scrollToNode(text)
                onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty()
            }
        }
    } catch (error: ComposeTimeoutException) {
        val roots = onAllNodes(isRoot())
        val tree = roots.fetchSemanticsNodes().indices.joinToString("\n") { roots[it].printToString() }
        throw AssertionError("Não encontrado: $text\n$tree", error)
    }
}

/**
 * S15: séries do histórico expõem uma descrição única ("Série 1, Carga: 0 kg, Repetições: 8");
 * aguarda um trecho dela, rolando listas quando necessário.
 */
internal fun ComposeTestRule.waitForDescriptionPart(part: String, timeoutMillis: Long = 15_000) {
    val matcher = hasContentDescription(part, substring = true)
    waitUntil(timeoutMillis) {
        onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() || run {
            val scrollables = onAllNodes(hasScrollAction())
            repeat(scrollables.fetchSemanticsNodes().size) { index -> runCatching { scrollables[index].performScrollToNode(matcher) } }
            onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty()
        }
    }
}

/** Aguarda o elemento clicável (excluindo campos de texto), rola até ele e realiza o toque. */
internal fun ComposeTestRule.clickNode(text: String, timeoutMillis: Long = 15_000) {
    waitForNode(text, timeoutMillis)
    val target = textOrDescription(text) and !hasSetTextAction() and hasClickAction() and isEnabled()
    waitUntil(timeoutMillis) { onAllNodes(target).fetchSemanticsNodes().isNotEmpty() }
    val node = onAllNodes(target).onFirst()
    runCatching { node.performScrollTo() }
    node.assertIsDisplayed().performClick()
    waitForIdle()
}

/** Na folha da variação: segue para a etapa da meta, que já começa com o padrão marcado. */
internal fun ComposeTestRule.defineTarget() {
    awaitTag("variation-next")
    onNodeWithTag("variation-next").assertIsEnabled().performClick()
    awaitTag("variation-confirm")
    waitForIdle()
}

/** Na meta, abre o "Outro" de [preset] e digita [value] em [field]. */
internal fun ComposeTestRule.typeTarget(preset: String, value: String, field: String = preset) {
    if (onAllNodesWithTag(field).fetchSemanticsNodes().isEmpty()) onNodeWithTag("$preset-other").performScrollTo().performClick()
    awaitTag(field)
    onNodeWithTag(field).performScrollTo().performTextReplacement(value)
    waitForIdle()
}

/** Abre um menu de período ou de ordem em [tag] e escolhe [option]; [label] confere o que passou a valer. */
internal fun ComposeTestRule.choosePeriod(tag: String, option: String, label: String? = null) {
    onNodeWithTag(tag).performClick()
    awaitTag("$tag-$option")
    onNodeWithTag("$tag-$option").performClick()
    if (label != null) awaitPeriod(tag, label)
}

/** O botão do período mostra [label]. */
internal fun ComposeTestRule.awaitPeriod(tag: String, label: String) =
    waitUntil(10_000) { onAllNodes(hasTestTag(tag) and hasContentDescription("Período: $label")).fetchSemanticsNodes().isNotEmpty() }

/** Na escolha de exercício: busca, abre o pai e adiciona com a meta padrão. [setUp] ajusta a folha da variação antes da meta. */
internal fun <A : ComponentActivity> AndroidComposeTestRule<ActivityScenarioRule<A>, A>.addExercise(query: String, base: String, withTarget: Boolean = true, setUp: () -> Unit = {}) {
    awaitTag("exercise-picker-search")
    onNodeWithTag("exercise-picker-search").performTextReplacement(query)
    hideKeyboard()
    openBase(base, "exercise-picker-list")
    awaitTag("variation-sheet")
    setUp()
    if (withTarget) defineTarget()
    onNodeWithTag("variation-confirm").assertIsEnabled().performClick()
    waitForIdle()
}

/** Abre um exercício pai na lista [list]; a ação semântica não depende de o botão flutuante cobrir a linha. */
internal fun ComposeTestRule.openBase(name: String, list: String = "exercise-library-list", timeoutMillis: Long = 15_000) {
    val row = SemanticsMatcher("linha de um exercício pai") { it.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.TestTag)?.startsWith("base-") == true } and hasText(name)
    awaitTag(list)
    waitUntil(timeoutMillis) { runCatching { onNodeWithTag(list).performScrollToNode(row) }.isSuccess }
    onAllNodes(row).onFirst().performSemanticsAction(SemanticsActions.OnClick)
    waitForIdle()
}

/** Detalhes de uma variação na tela do exercício e, a partir deles, a edição. */
internal fun ComposeTestRule.openVariation(id: Long) {
    awaitTag("exercise-row-$id"); onNodeWithTag("exercise-row-$id").performSemanticsAction(SemanticsActions.OnClick); awaitTag("exercise-details")
}

internal fun ComposeTestRule.editVariation(id: Long) {
    openVariation(id); onNodeWithTag("exercise-details-edit").performScrollTo().performClick()
}

/** Uma variação do catálogo, como a escolha guiada a entrega; o app só a grava quando ela é usada ou salva. */
/** O resumo da variação fica fixo acima do botão ou, com pouca altura, no fim da folha. */
internal fun ComposeTestRule.assertVariation(title: String, details: String?, situation: String) {
    val node = onNode(hasTestTag("variation-status-block") and hasText(title) and hasText(situation))
    runCatching { node.performScrollTo() }; node.assertIsDisplayed()
    // Cada característica está na linha dela, e não repetida no resumo.
    details?.split(" · ")?.forEach { part -> onNode(hasText(part) and hasAnyAncestor(hasTestTag("variation-sheet")) and hasClickAction() and !hasTestTag("variation-status-block") and
        SemanticsMatcher("linha da variação") { it.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.TestTag)?.startsWith("variation-") == true }).assertExists() }
}

/** Escolhe uma opção de um campo de filtro. */
internal fun ComposeTestRule.pickFilter(tag: String, label: String) {
    awaitTag(tag)
    runCatching { onNodeWithTag(tag).performScrollTo() }; onNodeWithTag(tag).performClick()
    awaitTag("history-filter-dialog")
    val option = hasText(label) and hasAnyAncestor(hasTestTag("history-filter-dialog"))
    onNode(hasScrollToNodeAction() and hasAnyAncestor(hasTestTag("history-filter-dialog"))).performScrollToNode(hasText(label))
    onNode(option).performClick()
    waitUntil(10_000) { onAllNodesWithTag("history-filter-dialog").fetchSemanticsNodes().isEmpty() }
}

internal fun nativeChoice(name: String): ExerciseChoice = NativeExercises.available.single { it.name == name }.let {
    ExerciseChoice.New(VariationDraft(it.catalog.parentKey, it.catalog.type, it.equipment, it.isUnilateral, it.isAlternating, it.trackingType, it.muscles, traits = it.traits), saveToLibrary = true)
}

/** Na lista do Histórico, rola até o treino e o abre: em tela pequena ele fica abaixo do calendário e da legenda. */
internal fun ComposeTestRule.openHistorySession(title: String, timeoutMillis: Long = 15_000) {
    val target = textOrDescription(title) and hasClickAction()
    waitUntil(timeoutMillis) { runCatching { onNodeWithTag("history-list").performScrollToNode(target) }.isSuccess }
    clickNode(title, timeoutMillis)
}

/** Aguarda a tag; se ela não aparecer, a falha mostra o que estava na tela. */
internal fun ComposeTestRule.awaitTag(tag: String, timeoutMillis: Long = 15_000) {
    try {
        waitUntil(timeoutMillis) { onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }
    } catch (error: ComposeTimeoutException) {
        val roots = onAllNodes(isRoot())
        val tree = roots.fetchSemanticsNodes().indices.joinToString("\n") { roots[it].printToString() }
        throw AssertionError("Tag não encontrada: $tag\n$tree", error)
    }
}

/** Fecha o teclado e espera ele sair: em tela pequena ele esconde a lista ou muda a posição dos itens. */
internal fun <A : ComponentActivity> AndroidComposeTestRule<ActivityScenarioRule<A>, A>.hideKeyboard() {
    waitForIdle()
    Espresso.closeSoftKeyboard()
    waitUntil(10_000) {
        ViewCompat.getRootWindowInsets(activity.window.decorView)?.isVisible(WindowInsetsCompat.Type.ime()) != true
    }
    waitForIdle()
}

/** Abre a folha de edição da série a partir do bloco na tela de execução (S11+). */
internal fun ComposeTestRule.openSetTile(index: Int, exercise: String) {
    val label = "Editar série $index de $exercise"
    val target = hasContentDescription(label) and hasClickAction()
    waitUntil(15_000) {
        onAllNodes(target).fetchSemanticsNodes().isNotEmpty() || run {
            scrollToNode(label)
            onAllNodes(target).fetchSemanticsNodes().isNotEmpty()
        }
    }
    runCatching {
        onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasContentDescription(label))
    }
    onAllNodes(target).onLast().performScrollTo().performClick()
    waitForIdle()
}

/** Aguarda um campo identificado por contentDescription e insere o valor informado. */
internal fun ComposeTestRule.typeInField(description: String, value: String) {
    waitUntil(5_000) { onAllNodesWithContentDescription(description).fetchSemanticsNodes().isNotEmpty() }
    onNodeWithContentDescription(description).performTextInput(value)
    waitForIdle()
}

private fun isResumedAndFocused(activity: ComponentActivity): Boolean {
    var ready = false
    InstrumentationRegistry.getInstrumentation().runOnMainSync {
        ready = activity.lifecycle.currentState == Lifecycle.State.RESUMED && activity.hasWindowFocus()
    }
    return ready
}

private fun awaitResumedAndWindowFocused(activity: ComponentActivity, timeoutMillis: Long): Boolean {
    val latch = CountDownLatch(1)
    fun checkNow() {
        if (activity.lifecycle.currentState == Lifecycle.State.RESUMED && activity.hasWindowFocus()) {
            latch.countDown()
        }
    }
    val lifecycleObserver = LifecycleEventObserver { _, _ -> checkNow() }
    val focusListener = ViewTreeObserver.OnWindowFocusChangeListener { hasFocus ->
        if (hasFocus) checkNow()
    }
    val instrumentation = InstrumentationRegistry.getInstrumentation()
    instrumentation.runOnMainSync {
        checkNow()
        if (latch.count > 0) {
            activity.lifecycle.addObserver(lifecycleObserver)
            activity.window.decorView.viewTreeObserver.addOnWindowFocusChangeListener(focusListener)
        }
    }
    return try {
        latch.await(timeoutMillis.coerceAtLeast(1L), TimeUnit.MILLISECONDS)
    } finally {
        instrumentation.runOnMainSync {
            activity.lifecycle.removeObserver(lifecycleObserver)
            val vto = activity.window.decorView.viewTreeObserver
            if (vto.isAlive) vto.removeOnWindowFocusChangeListener(focusListener)
        }
    }
}

/**
 * Aguarda o fechamento de diálogos Compose e a devolução efetiva do foco de janela à Activity
 * antes de despachar eventos de tecla via Instrumentation (evitando descarte pelo InputDispatcher).
 */
internal fun <A : ComponentActivity> AndroidComposeTestRule<ActivityScenarioRule<A>, A>.awaitDialogsClosedAndWindowFocused(
    timeoutMillis: Long = 15_000,
) {
    val deadline = SystemClock.uptimeMillis() + timeoutMillis
    waitForIdle()
    waitUntil(timeoutMillis) {
        onAllNodes(isDialog()).fetchSemanticsNodes().isEmpty()
    }
    val remaining = (deadline - SystemClock.uptimeMillis()).coerceAtLeast(1L)
    if (!awaitResumedAndWindowFocused(activity, remaining)) {
        throw AssertionError("Activity não retomou o foco de janela em ${timeoutMillis}ms após fechar diálogo.")
    }
    waitForIdle()
}

/**
 * Envia o evento real de sistema KEYCODE_BACK somente após qualquer diálogo em fechamento
 * devolver o foco de janela à Activity hospedeira.
 */
internal fun <A : ComponentActivity> AndroidComposeTestRule<ActivityScenarioRule<A>, A>.pressBackWhenWindowFocused(
    timeoutMillis: Long = 15_000,
) {
    awaitDialogsClosedAndWindowFocused(timeoutMillis)
    InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
    waitForIdle()
}

/**
 * Aguarda uma Activity externa (como o seletor SAF DocumentsUI) assumir o primeiro plano,
 * cancela-a com a ação global Voltar do sistema e aguarda a Activity hospedeira retornar a
 * RESUMED com foco efetivo de janela.
 */
internal fun <A : ComponentActivity> AndroidComposeTestRule<ActivityScenarioRule<A>, A>.cancelExternalActivityAndAwaitReturn(
    host: ComponentActivity = activity,
    timeoutMillis: Long = 20_000,
) {
    val instrumentation = InstrumentationRegistry.getInstrumentation()
    val uiAutomation = instrumentation.uiAutomation
    val appPackage = instrumentation.targetContext.packageName
    val deadline = SystemClock.uptimeMillis() + timeoutMillis

    fun remainingMillis(): Long = (deadline - SystemClock.uptimeMillis()).coerceAtLeast(0L)
    fun activePackage(): String? =
        runCatching { uiAutomation.rootInActiveWindow?.packageName?.toString() }.getOrNull()

    fun isExternalWindowActive(): Boolean {
        val pkg = activePackage()
        return pkg != null && pkg != appPackage
    }

    // 1. Aguarda a Activity externa assumir a janela ativa via eventos de acessibilidade do sistema.
    // Enquanto a Activity hospedeira ainda está RESUMED, bombeia o Compose para que LaunchedEffects
    // pendentes (como o lançamento do seletor SAF) executem.
    while (!isExternalWindowActive() && remainingMillis() > 0L) {
        if (host.lifecycle.currentState == Lifecycle.State.RESUMED) {
            runCatching { waitForIdle() }
            if (isExternalWindowActive()) break
        }
        runCatching {
            uiAutomation.executeAndWaitForEvent(
                {},
                { event ->
                    val pkg = event.packageName?.toString() ?: activePackage()
                    pkg != null && pkg != appPackage &&
                        (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED ||
                            event.eventType == AccessibilityEvent.TYPE_WINDOWS_CHANGED)
                },
                minOf(remainingMillis(), 1_000L),
            )
        }
    }
    if (!isExternalWindowActive()) {
        throw AssertionError(
            "Activity externa não assumiu o primeiro plano em ${timeoutMillis}ms " +
                "(pkg=${activePackage()}, state=${host.lifecycle.currentState}).",
        )
    }

    // 2. Aguarda a janela externa estabilizar antes de acionar Voltar.
    runCatching { uiAutomation.waitForIdle(250, minOf(remainingMillis(), 2_000L).coerceAtLeast(250L)) }

    // 3. Cancela a Activity externa via GLOBAL_ACTION_BACK (até 3 tentativas caso haja IME ou subpainel).
    var attempts = 0
    while (attempts < 3 && !isResumedAndFocused(host) && remainingMillis() > 0L) {
        attempts++
        uiAutomation.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)
        val stepTimeout = minOf(remainingMillis(), 4_000L)
        if (stepTimeout > 0L && awaitResumedAndWindowFocused(host, stepTimeout)) {
            break
        }
        runCatching { uiAutomation.waitForIdle(150, minOf(remainingMillis(), 1_000L).coerceAtLeast(150L)) }
    }

    if (!isResumedAndFocused(host)) {
        throw AssertionError(
            "Activity do aplicativo não retomou o foco após cancelar a Activity externa " +
                "(attempts=$attempts, pkg=${activePackage()}, state=${host.lifecycle.currentState}).",
        )
    }
    waitForIdle()
}

/** Com a tela deitada, partes do seletor de datas ficam fixas e não há o que rolar. */
internal fun SemanticsNodeInteraction.scrollIfNeeded(): SemanticsNodeInteraction = apply { runCatching { performScrollTo() } }

/** Leva uma roda do seletor de datas a [value], pela ação que o leitor de tela usa. */
internal fun ComposeTestRule.spinWheel(tag: String, value: Int) {
    onNodeWithTag(tag).scrollIfNeeded().performSemanticsAction(SemanticsActions.SetProgress) { it(value.toFloat()) }
    waitForIdle()
}

/** Escolhe uma data, ou o início e o fim, pelas rodas do seletor aberto e aplica. */
internal fun ComposeTestRule.pickDates(vararg dates: java.time.LocalDate) {
    val inDialog = hasAnyAncestor(hasTestTag("date-dialog"))
    onNode(hasTestTag("calendar-title") and inDialog).scrollIfNeeded().performClick()
    dates.forEachIndexed { index, date ->
        if (dates.size > 1) onNodeWithTag(if (index == 0) "date-start" else "date-end").scrollIfNeeded().performClick()
        awaitTag("wheel-year")
        spinWheel("wheel-year", date.year); spinWheel("wheel-month", date.monthValue); spinWheel("wheel-day", date.dayOfMonth)
    }
    onNodeWithTag("date-apply").assertIsEnabled().performClick(); waitForIdle()
}

/** Abre a linha [row] e toca em [option], no menu ou na janela que ela abre. */
internal fun ComposeTestRule.chooseOption(row: String, option: String) {
    onNodeWithTag(row).performScrollTo().performClick()
    awaitTag(option)
    onNodeWithTag(option).performScrollTo().performClick()
    waitUntil(10_000) { onAllNodesWithTag(option).fetchSemanticsNodes().isEmpty() }
}
