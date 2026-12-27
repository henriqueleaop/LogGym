package com.loggym.data.rest

import android.app.AlarmManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import androidx.core.app.ServiceCompat
import com.loggym.domain.logic.RestTimer
import com.loggym.domain.repository.SessionRepository
import com.loggym.domain.rest.ActiveRestTimer
import com.loggym.domain.rest.TimerKind
import com.loggym.domain.rest.RestTimerController
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Clock
import javax.inject.Inject

/**
 * Serviço em primeiro plano que mantém o acompanhamento do descanso ativo enquanto o app
 * está em uso ou em segundo plano, encerrando imediatamente se o usuário remover o app dos Recentes.
 *
 * Agenda um despertar exato via `AlarmManager.setExact(..., OnAlarmListener)` (que dispensa
 * `SCHEDULE_EXACT_ALARM` em todas as versões suportadas) para o instante exato `endsAtMillis`
 * e remove a notificação de foreground imediatamente no encerramento.
 */
@AndroidEntryPoint
class RestTimerService : Service() {

    @Inject lateinit var controller: RestTimerController
    @Inject lateinit var sessionRepository: SessionRepository
    @Inject lateinit var clock: Clock

    private val mainHandler = Handler(Looper.getMainLooper())
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var countdownJob: Job? = null
    private var exactAlarmListener: AlarmManager.OnAlarmListener? = null
    private var lastStartId = 0

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        activeInstance = this
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        activeInstance = this
        lastStartId = startId
        when (intent?.action) {
            ACTION_SKIP -> {
                val sessionId = intent.getLongExtra(EXTRA_SESSION_ID, -1L)
                val kind = runCatching { TimerKind.valueOf(intent.getStringExtra(EXTRA_KIND) ?: "") }.getOrDefault(TimerKind.REST)
                cancelScheduledWakeups()
                serviceScope.launch {
                    if (sessionId > 0L) {
                        runCatching {
                            if (kind == TimerKind.SET) sessionRepository.stopSetTimer(sessionId)
                            else sessionRepository.skipRest(sessionId)
                        }
                    } else {
                        controller.onRestCleared(null)
                    }
                    stopSelfSafely(startId)
                }
                return START_NOT_STICKY
            }

            ACTION_START_OR_UPDATE -> {
                val rest = intent.toActiveRestTimer() ?: controller.activeRest.value
                handleStartOrUpdate(rest)
                return START_NOT_STICKY
            }

            else -> {
                handleStartOrUpdate(controller.activeRest.value)
                return START_NOT_STICKY
            }
        }
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        cancelScheduledWakeups()
        controller.onTaskRemoved()
        stopSelfSafely()
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        cancelScheduledWakeups()
        if (activeInstance === this) {
            activeInstance = null
        }
        runCatching {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        }
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun handleStartOrUpdate(rest: ActiveRestTimer?) {
        if (rest == null) {
            cancelScheduledWakeups()
            stopSelfSafely()
            return
        }
        val nowMillis = clock.millis()
        // Sempre promove para foreground ao receber startForegroundService para cumprir o contrato
        // do Android 8+; quando já venceu, a notificação nasce sem chronometer regressivo.
        promoteToForeground(rest, nowMillis)
        // Encerrado entre o pedido e o início do serviço.
        if (controller.activeRest.value == null) {
            cancelScheduledWakeups()
            stopSelfSafely()
            return
        }
        val remainingMillis = RestTimer.remainingMillis(rest.endsAtMillis, nowMillis)
        if (remainingMillis == 0L) {
            dispatchDue(rest)
        } else {
            scheduleCountdown(rest, nowMillis)
        }
    }

    private fun promoteToForeground(rest: ActiveRestTimer, nowMillis: Long) {
        val notification = RestTimerNotifications.buildOngoingNotification(this, rest, nowMillis)
        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        ServiceCompat.startForeground(
            this,
            RestTimerNotifications.NOTIFICATION_ONGOING_ID,
            notification,
            fgsType,
        )
    }

    private fun scheduleCountdown(rest: ActiveRestTimer, nowMillis: Long) {
        cancelScheduledWakeups()

        val remainingMillis = RestTimer.remainingMillis(rest.endsAtMillis, nowMillis)
        scheduleExactWakeupListener(rest, remainingMillis)

        countdownJob = serviceScope.launch {
            while (true) {
                val remaining = RestTimer.remainingMillis(rest.endsAtMillis, clock.millis())
                if (remaining == 0L) break
                delay(remaining.coerceAtMost(MAX_DELAY_STEP_MILLIS))
            }
            dispatchDue(rest)
        }
    }

    private fun scheduleExactWakeupListener(rest: ActiveRestTimer, delayMillis: Long) {
        val alarmManager = getSystemService(ALARM_SERVICE) as? AlarmManager ?: return
        val listener = AlarmManager.OnAlarmListener {
            dispatchDue(rest)
        }
        exactAlarmListener = listener
        val triggerAtElapsed = SystemClock.elapsedRealtime() + delayMillis
        runCatching {
            alarmManager.setExact(
                AlarmManager.ELAPSED_REALTIME_WAKEUP,
                triggerAtElapsed,
                EXACT_ALARM_TAG,
                listener,
                mainHandler,
            )
        }.onFailure { error ->
            Log.w(TAG, "Falha ao agendar despertar exato no serviço de descanso", error)
            if (exactAlarmListener === listener) {
                exactAlarmListener = null
            }
        }
    }

    private fun dispatchDue(rest: ActiveRestTimer) {
        cancelScheduledWakeups()
        serviceScope.launch {
            // Garante que uma leve antecipação de milissegundos do AlarmManager não conclua
            // o descanso antes do instante exato endsAtMillis.
            while (true) {
                val remaining = RestTimer.remainingMillis(rest.endsAtMillis, clock.millis())
                if (remaining == 0L) break
                delay(remaining.coerceAtMost(MAX_DELAY_STEP_MILLIS))
            }
            controller.onTimerDueSuspend(rest.sessionId, rest.endsAtMillis)
            if (controller.activeRest.value?.key != rest.key) {
                stopSelfSafely()
            }
        }
    }

    private fun cancelScheduledWakeups() {
        countdownJob?.cancel()
        countdownJob = null
        val listener = exactAlarmListener ?: return
        exactAlarmListener = null
        val alarmManager = getSystemService(ALARM_SERVICE) as? AlarmManager ?: return
        runCatching { alarmManager.cancel(listener) }
    }

    /** O Android ignora a parada se já houver um início depois de [startId]: ele ainda vai se apresentar e decide de novo. */
    private fun stopSelfSafely(startId: Int = lastStartId) {
        if (startId == lastStartId) runCatching {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        }
        stopSelf(startId)
    }

    private fun stopIfNoActiveRest() {
        if (controller.activeRest.value == null) {
            cancelScheduledWakeups()
            stopSelfSafely()
        }
    }

    private fun Intent.toActiveRestTimer(): ActiveRestTimer? {
        val sessionId = getLongExtra(EXTRA_SESSION_ID, -1L)
        val startedAt = getLongExtra(EXTRA_STARTED_AT, -1L)
        val endsAt = getLongExtra(EXTRA_ENDS_AT, -1L)
        val workoutName = getStringExtra(EXTRA_WORKOUT_NAME) ?: return null
        if (sessionId <= 0L || startedAt < 0L || endsAt <= 0L) return null
        return ActiveRestTimer(
            sessionId = sessionId,
            workoutName = workoutName,
            exerciseName = getStringExtra(EXTRA_EXERCISE_NAME),
            startedAtMillis = startedAt,
            endsAtMillis = endsAt,
            kind = runCatching { TimerKind.valueOf(getStringExtra(EXTRA_KIND) ?: "") }.getOrDefault(TimerKind.REST),
        )
    }

    companion object {
        private const val TAG = "RestTimerService"
        private const val EXACT_ALARM_TAG = "loggym_rest_timer_due"

        private const val ACTION_START_OR_UPDATE = "com.loggym.action.REST_START_OR_UPDATE"
        private const val ACTION_SKIP = "com.loggym.action.REST_SKIP"

        private const val EXTRA_SESSION_ID = "session_id"
        private const val EXTRA_WORKOUT_NAME = "workout_name"
        private const val EXTRA_EXERCISE_NAME = "exercise_name"
        private const val EXTRA_STARTED_AT = "started_at"
        private const val EXTRA_ENDS_AT = "ends_at"
        private const val EXTRA_KIND = "timer_kind"

        private const val MAX_DELAY_STEP_MILLIS = 5_000L

        @Volatile
        private var activeInstance: RestTimerService? = null

        /**
         * Remove imediatamente a notificação de primeiro plano (4101) quando o descanso termina
         * ou é cancelado por qualquer gatilho (serviço, alarme ou UI), sem aguardar o ciclo
         * assíncrono completo do serviço.
         */
        fun stopForegroundImmediately() {
            val service = activeInstance ?: return
            if (Looper.myLooper() == Looper.getMainLooper()) {
                service.stopIfNoActiveRest()
            } else {
                service.mainHandler.postAtFrontOfQueue {
                    service.stopIfNoActiveRest()
                }
            }
        }

        fun startOrUpdateIntent(context: Context, rest: ActiveRestTimer): Intent =
            Intent(context, RestTimerService::class.java).apply {
                action = ACTION_START_OR_UPDATE
                putExtra(EXTRA_SESSION_ID, rest.sessionId)
                putExtra(EXTRA_WORKOUT_NAME, rest.workoutName)
                putExtra(EXTRA_EXERCISE_NAME, rest.exerciseName)
                putExtra(EXTRA_STARTED_AT, rest.startedAtMillis)
                putExtra(EXTRA_ENDS_AT, rest.endsAtMillis)
                putExtra(EXTRA_KIND, rest.kind.name)
            }

        /** Descanso: pular. Série de tempo (S16): parar e registrar o tempo real. */
        fun skipIntent(context: Context, sessionId: Long, kind: TimerKind = TimerKind.REST): Intent =
            Intent(context, RestTimerService::class.java).apply {
                action = ACTION_SKIP
                putExtra(EXTRA_SESSION_ID, sessionId)
                putExtra(EXTRA_KIND, kind.name)
            }
    }
}
