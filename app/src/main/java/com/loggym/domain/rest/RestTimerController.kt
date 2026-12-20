package com.loggym.domain.rest

import com.loggym.domain.logic.RestTimer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class RestTimerKey(
    val sessionId: Long,
    val endsAtMillis: Long,
)

/** S16: o mesmo pipeline (alarme exato, serviço, som, notificação) atende descanso e cronômetro de série de tempo. */
enum class TimerKind { REST, SET, /** UX-FB-15: descanso entre os lados de uma série. */ SIDES }

data class ActiveRestTimer(
    val sessionId: Long,
    val workoutName: String,
    val exerciseName: String?,
    val startedAtMillis: Long,
    /** Para [TimerKind.SET]: instante em que a meta é atingida (o extra continua só no app). */
    val endsAtMillis: Long,
    val kind: TimerKind = TimerKind.REST,
) {
    val key: RestTimerKey get() = RestTimerKey(sessionId, endsAtMillis)
}

/**
 * Coordena o ciclo de vida do temporizador de descanso entre UI, serviço em segundo plano,
 * notificações e aviso sonoro, garantindo disparo único por descanso concluído.
 */
interface RestTimerController {
    val activeRest: StateFlow<ActiveRestTimer?>

    fun onRestStarted(
        sessionId: Long,
        workoutName: String,
        exerciseName: String?,
        restTimer: RestTimer,
        kind: TimerKind = TimerKind.REST,
    )

    fun onRestObserved(
        sessionId: Long,
        workoutName: String,
        restTimer: RestTimer?,
        kind: TimerKind = TimerKind.REST,
        exerciseName: String? = null,
    )

    fun onRestCleared(sessionId: Long? = null)

    fun onSessionScreenVisibilityChanged(visible: Boolean)

    fun onTimerDue(sessionId: Long, endsAtMillis: Long)

    suspend fun onTimerDueSuspend(sessionId: Long, endsAtMillis: Long)

    fun onTaskRemoved()

    fun shouldRequestNotificationPermission(): Boolean

    fun onNotificationPermissionRequested()
}

object NoOpRestTimerController : RestTimerController {
    override val activeRest: StateFlow<ActiveRestTimer?> = MutableStateFlow(null)

    override fun onRestStarted(sessionId: Long, workoutName: String, exerciseName: String?, restTimer: RestTimer, kind: TimerKind) = Unit
    override fun onRestObserved(sessionId: Long, workoutName: String, restTimer: RestTimer?, kind: TimerKind, exerciseName: String?) = Unit
    override fun onRestCleared(sessionId: Long?) = Unit
    override fun onSessionScreenVisibilityChanged(visible: Boolean) = Unit
    override fun onTimerDue(sessionId: Long, endsAtMillis: Long) = Unit
    override suspend fun onTimerDueSuspend(sessionId: Long, endsAtMillis: Long) = Unit
    override fun onTaskRemoved() = Unit
    override fun shouldRequestNotificationPermission(): Boolean = false
    override fun onNotificationPermissionRequested() = Unit
}
