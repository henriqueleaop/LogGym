package com.loggym.e2e

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.loggym.MainActivity
import com.loggym.data.rest.RestTimerNotifications
import com.loggym.domain.model.ExerciseTarget
import com.loggym.domain.repository.ExerciseRepository
import com.loggym.domain.repository.PlanRepository
import com.loggym.domain.repository.UserPreferencesRepository
import com.loggym.domain.rest.ActiveRestTimer
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Duration
import javax.inject.Inject

@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class RestFeedbackAndNavbarTest {

    @get:Rule(order = 0)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    @Inject lateinit var plans: PlanRepository
    @Inject lateinit var exercises: ExerciseRepository
    @Inject lateinit var preferences: UserPreferencesRepository
    @Inject lateinit var restBridge: RecordingRestNotificationBridge
    @Inject lateinit var restSound: RecordingRestSoundPlayer

    @Before
    fun setUp() {
        hilt.inject()
        compose.waitUntil(15_000) {
            if (compose.onAllNodesWithText("Pular por enquanto").fetchSemanticsNodes().isEmpty()) {
                val lists = compose.onAllNodes(hasScrollAction())
                repeat(lists.fetchSemanticsNodes().size) { index ->
                    runCatching { lists[index].performScrollToNode(hasText("Pular por enquanto")) }
                }
            }
            compose.onAllNodesWithText("Pular por enquanto").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Pular por enquanto").performScrollTo().assertIsDisplayed().performClick()
        compose.waitUntil(10_000) { compose.onAllNodesWithTag("tab-home").fetchSemanticsNodes().isNotEmpty() }
    }

    private fun seedActivePlanWithRest(): String = runBlocking {
        val planId = plans.createPlan("Plano Feedback")
        plans.setActivePlan(planId)
        val workoutId = plans.addWorkout(planId, "Treino A")
        plans.addExerciseToWorkout(
            workoutId = workoutId,
            choice = nativeChoice("Supino reto com barra"),
            // S16: concluir a última série não inicia descanso; a segunda série mantém o cenário.
            target = ExerciseTarget.Repetitions(2, 8, 12, Duration.ofSeconds(45)),
        )
        "Supino reto com barra"
    }

    @Test
    fun settingsRestSoundTogglePersistsInPreferences() {
        compose.onNodeWithTag("tab-settings").performClick()
        compose.waitUntil(10_000) {
            compose.onAllNodesWithTag("settings-rest-sound").fetchSemanticsNodes().isNotEmpty()
        }
        val toggle = compose.onNodeWithTag("settings-rest-sound").performScrollTo()
        toggle.assertIsOn()

        toggle.performClick()
        compose.waitUntil(5_000) { runBlocking { !preferences.settings.first().restSoundEnabled } }
        toggle.assertIsOff()

        toggle.performClick()
        compose.waitUntil(5_000) { runBlocking { preferences.settings.first().restSoundEnabled } }
        toggle.assertIsOn()
    }

    @Test
    fun sessionSkipRestFinishAndDiscardShowDeduplicatedFeedbacks() {
        val exerciseName = seedActivePlanWithRest()
        compose.waitUntil(10_000) {
            compose.onAllNodesWithText("Iniciar").fetchSemanticsNodes().isNotEmpty()
        }

        // 1. Iniciar treino, concluir série (inicia descanso com nome do exercício), pular descanso e finalizar.
        compose.onNodeWithText("Iniciar").performClick()
        compose.waitUntil(10_000) {
            compose.onAllNodesWithText(exerciseName).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithContentDescription("Concluir série 1 de $exerciseName").performClick()
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText("Concluir série").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Concluir série").performClick()
        compose.waitUntil(10_000) {
            compose.onAllNodesWithText("Pular").fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(restBridge.startedOngoing.any { it.exerciseName == exerciseName })

        compose.onNodeWithText("Pular").performClick()
        compose.waitUntil(10_000) {
            compose.onAllNodesWithText("Descanso pulado.").fetchSemanticsNodes().isNotEmpty()
        }
        assertEquals(0, restSound.playCount.get())

        compose.onNodeWithText("Finalizar").performClick()
        compose.waitUntil(10_000) {
            compose.onAllNodesWithText("1 série será salva com campos vazios.").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNode(androidx.compose.ui.test.isEnabled() and hasText("Finalizar")).performClick()
        // UX-FB-42: a confirmação é a tela de resumo; Voltar dela leva ao Início, e não ao treino que acabou.
        compose.waitUntil(10_000) {
            compose.onAllNodesWithTag("summary-close").fetchSemanticsNodes().isNotEmpty()
        }
        androidx.test.espresso.Espresso.pressBack()
        compose.waitUntil(10_000) { compose.onAllNodesWithTag("tab-home").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("tab-home").assertIsDisplayed()

        // 2. Iniciar novo treino e descartar pela tela de sessão -> feedback na Home.
        compose.waitUntil(10_000) {
            compose.onAllNodesWithText("Iniciar").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Iniciar").performClick()
        compose.waitUntil(10_000) {
            compose.onAllNodesWithContentDescription("Mais opções do treino").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithContentDescription("Mais opções do treino").performClick()
        compose.onNodeWithText("Descartar treino").performClick()
        compose.onNodeWithText("Descartar").performClick()
        compose.waitUntil(10_000) {
            compose.onAllNodesWithText("Treino descartado.").fetchSemanticsNodes().isNotEmpty()
        }

        // 3. Iniciar novo treino, voltar para a Home e descartar pelo card de rascunho -> feedback na Home.
        compose.waitUntil(10_000) {
            compose.onAllNodesWithText("Iniciar").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Iniciar").performClick()
        compose.waitUntil(10_000) {
            compose.onAllNodesWithContentDescription("Voltar e salvar").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithContentDescription("Voltar e salvar").performClick()
        compose.waitUntil(10_000) {
            compose.onAllNodesWithTag("home-draft-discard").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag("home-draft-discard").performClick()
        compose.waitUntil(10_000) {
            compose.onAllNodesWithText("Descartar treino?").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNode(
            androidx.compose.ui.test.isDialog().let { hasText("Descartar") and androidx.compose.ui.test.hasAnyAncestor(it) },
        ).performClick()
        compose.waitUntil(10_000) {
            compose.onAllNodesWithText("Treino descartado.").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun notificationChannelsAndBuildersConfigureCountdownAndFinishedContent() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        RestTimerNotifications.ensureChannels(context)

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val ongoingChannel = manager.getNotificationChannel(RestTimerNotifications.CHANNEL_ONGOING_ID)
        val finishedChannel = manager.getNotificationChannel(RestTimerNotifications.CHANNEL_FINISHED_ID)
        assertNotNull(ongoingChannel)
        assertNotNull(finishedChannel)
        assertEquals(NotificationManager.IMPORTANCE_LOW, ongoingChannel.importance)
        assertEquals(NotificationManager.IMPORTANCE_HIGH, finishedChannel.importance)
        assertNull(finishedChannel.sound)

        val now = System.currentTimeMillis()
        val rest = ActiveRestTimer(
            sessionId = 42L,
            workoutName = "Push",
            exerciseName = "Supino reto",
            startedAtMillis = now,
            endsAtMillis = now + 60_000L,
        )
        val ongoing = RestTimerNotifications.buildOngoingNotification(context, rest, nowMillis = now)
        assertTrue((ongoing.flags and Notification.FLAG_ONGOING_EVENT) != 0)
        assertTrue(ongoing.extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER))
        assertTrue(ongoing.extras.getBoolean(Notification.EXTRA_CHRONOMETER_COUNT_DOWN))
        assertEquals(
            now + 60_000L + RestTimerNotifications.chronometerCeilAlignmentMillis(),
            ongoing.`when`,
        )
        assertEquals(60_000L, ongoing.timeoutAfter)
        assertEquals("Supino reto · Push", ongoing.extras.getCharSequence(Notification.EXTRA_TEXT)?.toString())
        assertEquals(1, ongoing.actions?.size)
        assertEquals("Pular", ongoing.actions?.first()?.title?.toString())

        // Valida com o widget real android.widget.Chronometer da plataforma que o texto exibido
        // na notificação coincide com o rodapé (30s -> 00:30 e 60s -> 01:00, nunca 00:29 ou 00:31).
        compose.runOnIdle {
            for (durationSeconds in listOf(30L, 60L)) {
                val wallNow = System.currentTimeMillis()
                val elapsedNow = android.os.SystemClock.elapsedRealtime()
                val sampleRest = rest.copy(
                    startedAtMillis = wallNow,
                    endsAtMillis = wallNow + durationSeconds * 1_000L,
                )
                val built = RestTimerNotifications.buildOngoingNotification(context, sampleRest, nowMillis = wallNow)
                val chronometer = android.widget.Chronometer(context).apply {
                    isCountDown = true
                    // Fórmula usada internamente por android.app.Notification.makeNotificationHeader/StandardTemplate.
                    base = built.`when` + (elapsedNow - wallNow)
                }
                val expectedSeconds = com.loggym.domain.logic.RestTimer.displayRemainingSeconds(
                    endsAtMillis = sampleRest.endsAtMillis,
                    nowMillis = wallNow,
                )
                assertEquals(
                    android.text.format.DateUtils.formatElapsedTime(expectedSeconds),
                    chronometer.text.toString(),
                )
            }
        }

        // Descanso já vencido nunca ativa chronometer regressivo (evita exibir -00:01).
        val expiredOngoing = RestTimerNotifications.buildOngoingNotification(
            context = context,
            rest = rest.copy(endsAtMillis = now - 5_000L),
            nowMillis = now,
        )
        assertTrue(!expiredOngoing.extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER))
        assertTrue(expiredOngoing.timeoutAfter > 0L)

        val finished = RestTimerNotifications.buildFinishedNotification(context, rest)
        assertEquals("Descanso concluído", finished.extras.getCharSequence(Notification.EXTRA_TITLE)?.toString())
        assertEquals(
            "Pronto para a próxima série.",
            finished.extras.getCharSequence(Notification.EXTRA_TEXT)?.toString(),
        )
        assertNotNull(finished.contentIntent)

        // Atributos de áudio de mídia e pedido de foco temporário com ducking.
        val audioAttributes = com.loggym.data.rest.AndroidRestSoundPlayer.createRestAudioAttributes()
        assertEquals(android.media.AudioAttributes.USAGE_MEDIA, audioAttributes.usage)
        assertEquals(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION, audioAttributes.contentType)
        val focusRequest = com.loggym.data.rest.AndroidRestSoundPlayer.createRestAudioFocusRequest(audioAttributes) {}
        assertEquals(android.media.AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK, focusRequest.focusGain)
    }
}
