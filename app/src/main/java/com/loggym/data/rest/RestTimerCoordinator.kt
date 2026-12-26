package com.loggym.data.rest

import com.loggym.domain.logic.RestTimer
import com.loggym.domain.repository.UserPreferencesRepository
import com.loggym.domain.rest.ActiveRestTimer
import com.loggym.domain.rest.RestSoundPlayer
import com.loggym.domain.rest.RestTimerController
import com.loggym.domain.rest.RestTimerKey
import com.loggym.domain.rest.TimerKind
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Clock
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Coordenador central e idempotente do descanso em primeiro e segundo plano.
 *
 * Cada descanso é identificado de forma única por [RestTimerKey] (`sessionId`, `endsAtMillis`).
 * Independentemente de quantos gatilhos disparem (serviço em primeiro plano, alarme em tela
 * bloqueada ou tick da tela de sessão), a conclusão executa no máximo uma vez: reproduz o som
 * (se habilitado, enquanto o serviço em primeiro plano ainda está ativo para cumprir o foco de
 * áudio do Android 15+), encerra imediatamente a notificação em andamento e posta a notificação
 * de conclusão quando o usuário não está vendo ativamente a sessão.
 */
@Singleton
class RestTimerCoordinator(
    private val clock: Clock,
    private val preferences: UserPreferencesRepository,
    private val soundPlayer: RestSoundPlayer,
    private val bridge: RestNotificationBridge,
    private val visibility: AppVisibilityState,
    private val scope: CoroutineScope,
) : RestTimerController {

    @Inject
    constructor(
        clock: Clock,
        preferences: UserPreferencesRepository,
        soundPlayer: RestSoundPlayer,
        bridge: RestNotificationBridge,
        visibility: AppVisibilityState,
    ) : this(
        clock = clock,
        preferences = preferences,
        soundPlayer = soundPlayer,
        bridge = bridge,
        visibility = visibility,
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
    )

    private val lock = Any()
    private val _activeRest = MutableStateFlow<ActiveRestTimer?>(null)
    override val activeRest: StateFlow<ActiveRestTimer?> = _activeRest.asStateFlow()

    private val handledKeys = LinkedHashSet<RestTimerKey>()
    /** Último descanso que a tela chegou a ver. */
    private var observedKey: RestTimerKey? = null
    private val notificationPermissionPrompted = AtomicBoolean(false)
    @Volatile private var sessionScreenVisible: Boolean = false
    @Volatile private var cachedSoundEnabled: Boolean? = null

    init {
        scope.launch {
            runCatching {
                preferences.settings.collect { settings ->
                    cachedSoundEnabled = settings.restSoundEnabled
                }
            }
        }
    }

    override fun onRestStarted(
        sessionId: Long,
        workoutName: String,
        exerciseName: String?,
        restTimer: RestTimer,
        kind: TimerKind,
    ) {
        val endsAtMillis = restTimer.endsAt.toEpochMilli()
        val nowMillis = clock.millis()
        if (endsAtMillis <= nowMillis) {
            onRestCleared(sessionId)
            return
        }
        val active = ActiveRestTimer(
            sessionId = sessionId,
            workoutName = workoutName,
            exerciseName = exerciseName?.takeIf { it.isNotBlank() },
            startedAtMillis = restTimer.startedAt.toEpochMilli(),
            endsAtMillis = endsAtMillis,
            kind = kind,
        )
        synchronized(lock) {
            handledKeys.remove(active.key)
            _activeRest.value = active
        }
        bridge.cancelCompletedNotification()
        bridge.startOrUpdateOngoing(active)
    }

    override fun onRestObserved(
        sessionId: Long,
        workoutName: String,
        restTimer: RestTimer?,
        kind: TimerKind,
        exerciseName: String?,
    ) {
        if (restTimer == null) {
            // A tela pode conferir com o estado de antes da gravação que iniciou o descanso: só encerra o que ela já viu.
            val ended = synchronized(lock) { _activeRest.value?.let { it.sessionId == sessionId && it.key == observedKey } == true }
            if (ended) onRestCleared(sessionId)
            return
        }

        val endsAtMillis = restTimer.endsAt.toEpochMilli()
        val key = RestTimerKey(sessionId, endsAtMillis)
        val nowMillis = clock.millis()

        val tracked = synchronized(lock) {
            observedKey = key
            val current = _activeRest.value
            when {
                current != null && current.key == key -> current
                key in handledKeys -> null
                endsAtMillis > nowMillis -> {
                    val adopted = ActiveRestTimer(
                        sessionId = sessionId,
                        workoutName = workoutName,
                        exerciseName = exerciseName ?: current?.takeIf { it.sessionId == sessionId }?.exerciseName,
                        startedAtMillis = restTimer.startedAt.toEpochMilli(),
                        endsAtMillis = endsAtMillis,
                        kind = kind,
                    )
                    _activeRest.value = adopted
                    bridge.startOrUpdateOngoing(adopted)
                    adopted
                }
                else -> null
            }
        }

        if (tracked != null && nowMillis >= endsAtMillis) {
            onTimerDue(sessionId, endsAtMillis)
        }
    }

    override fun onRestCleared(sessionId: Long?) {
        val cleared = synchronized(lock) {
            val current = _activeRest.value
            val matches = sessionId == null || current == null || current.sessionId == sessionId
            if (matches) {
                current?.let { rememberHandledLocked(it.key) }
                _activeRest.value = null
                true
            } else {
                false
            }
        }
        if (cleared) {
            bridge.stopOngoing()
            bridge.cancelCompletedNotification()
        }
    }

    override fun onSessionScreenVisibilityChanged(visible: Boolean) {
        sessionScreenVisible = visible
        if (visible) {
            bridge.cancelCompletedNotification()
        }
    }

    override fun onTimerDue(sessionId: Long, endsAtMillis: Long) {
        scope.launch {
            onTimerDueSuspend(sessionId, endsAtMillis)
        }
    }

    override suspend fun onTimerDueSuspend(sessionId: Long, endsAtMillis: Long) {
        val key = RestTimerKey(sessionId, endsAtMillis)
        val nowMillis = clock.millis()

        val completed = synchronized(lock) {
            val current = _activeRest.value
            if (current == null || current.key != key) {
                return
            }
            if (key in handledKeys) {
                return
            }
            if (nowMillis < endsAtMillis) {
                // Acordou antes do instante exato de término (ex.: alarme inexato antecipado):
                // não antecipa a conclusão e reagenda para o horário real.
                bridge.startOrUpdateOngoing(current)
                return
            }
            rememberHandledLocked(key)
            _activeRest.value = null
            current
        }

        // Solicita foco de áudio e inicia o som enquanto o serviço em primeiro plano ainda está
        // ativo (requisito de audio focus em segundo plano no Android 15+ / targetSdk 35+).
        val soundEnabled = cachedSoundEnabled
            ?: runCatching { preferences.settings.first().restSoundEnabled }.getOrDefault(true)
        if (soundEnabled) {
            soundPlayer.playRestComplete()
        }

        bridge.stopOngoing()

        val userActivelyViewingSession =
            visibility.isAppInForeground() && visibility.isScreenInteractive() && sessionScreenVisible

        if (!userActivelyViewingSession) {
            bridge.showCompletedNotification(completed)
        }
    }

    override fun onTaskRemoved() {
        synchronized(lock) {
            _activeRest.value?.let { rememberHandledLocked(it.key) }
            _activeRest.value = null
        }
        bridge.stopOngoing()
        bridge.cancelCompletedNotification()
    }

    override fun shouldRequestNotificationPermission(): Boolean =
        bridge.canPromptNotificationPermission() && !notificationPermissionPrompted.get()

    override fun onNotificationPermissionRequested() {
        notificationPermissionPrompted.set(true)
    }

    private fun rememberHandledLocked(key: RestTimerKey) {
        handledKeys.add(key)
        while (handledKeys.size > MAX_HANDLED_KEYS) {
            val iterator = handledKeys.iterator()
            if (iterator.hasNext()) {
                iterator.next()
                iterator.remove()
            }
        }
    }

    private companion object {
        const val MAX_HANDLED_KEYS = 32
    }
}
