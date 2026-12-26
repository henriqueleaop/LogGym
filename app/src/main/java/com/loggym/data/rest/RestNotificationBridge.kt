package com.loggym.data.rest

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.loggym.domain.rest.ActiveRestTimer
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton

/** Ponte isolada com o sistema Android (FGS, AlarmManager e NotificationManager). */
interface RestNotificationBridge {
    fun startOrUpdateOngoing(rest: ActiveRestTimer)
    fun stopOngoing()
    fun showCompletedNotification(rest: ActiveRestTimer)
    fun cancelCompletedNotification()
    fun hasNotificationPermission(): Boolean
    fun canPromptNotificationPermission(): Boolean
}

@Singleton
class AndroidRestNotificationBridge @Inject constructor(
    @ApplicationContext private val context: Context,
    private val clock: Clock,
) : RestNotificationBridge {

    override fun startOrUpdateOngoing(rest: ActiveRestTimer) {
        RestTimerNotifications.ensureChannels(context)
        scheduleWakeupAlarm(rest)
        val intent = RestTimerService.startOrUpdateIntent(context, rest)
        runCatching {
            ContextCompat.startForegroundService(context, intent)
        }.onFailure { error ->
            Log.w(TAG, "Não foi possível iniciar o serviço em primeiro plano de descanso", error)
        }
    }

    override fun stopOngoing() {
        cancelWakeupAlarm()
        // Sem `stopService`: parar antes de o serviço se apresentar derruba o app. Um início ainda a caminho encerra a si mesmo.
        RestTimerService.stopForegroundImmediately()
        runCatching {
            NotificationManagerCompat.from(context).cancel(RestTimerNotifications.NOTIFICATION_ONGOING_ID)
        }
    }

    @SuppressLint("MissingPermission")
    override fun showCompletedNotification(rest: ActiveRestTimer) {
        if (!hasNotificationPermission()) return
        val notification = RestTimerNotifications.buildFinishedNotification(context, rest)
        runCatching {
            NotificationManagerCompat.from(context).notify(
                RestTimerNotifications.NOTIFICATION_FINISHED_ID,
                notification,
            )
        }.onFailure { error ->
            Log.w(TAG, "Falha ao exibir notificação de conclusão de descanso", error)
        }
    }

    override fun cancelCompletedNotification() {
        runCatching {
            NotificationManagerCompat.from(context).cancel(RestTimerNotifications.NOTIFICATION_FINISHED_ID)
        }
    }

    override fun hasNotificationPermission(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    }

    override fun canPromptNotificationPermission(): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission()

    @SuppressLint("ScheduleExactAlarm")
    private fun scheduleWakeupAlarm(rest: ActiveRestTimer) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val remainingMillis = com.loggym.domain.logic.RestTimer.remainingMillis(rest.endsAtMillis, clock.millis())
        val triggerAtElapsed = SystemClock.elapsedRealtime() + remainingMillis
        val pendingIntent = alarmPendingIntent(rest.sessionId, rest.endsAtMillis)
        runCatching {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.ELAPSED_REALTIME_WAKEUP,
                    triggerAtElapsed,
                    pendingIntent,
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.ELAPSED_REALTIME_WAKEUP,
                    triggerAtElapsed,
                    pendingIntent,
                )
            }
        }.onFailure { error ->
            Log.w(TAG, "Falha ao agendar alarme de descanso", error)
        }
    }

    private fun cancelWakeupAlarm() {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = RestTimerAlarmReceiver.alarmIntent(context, sessionId = -1L, endsAtMillis = -1L)
        val existing = PendingIntent.getBroadcast(
            context,
            RestTimerNotifications.REQUEST_ALARM_DUE,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        ) ?: return
        alarmManager.cancel(existing)
        existing.cancel()
    }

    private fun alarmPendingIntent(sessionId: Long, endsAtMillis: Long): PendingIntent {
        val intent = RestTimerAlarmReceiver.alarmIntent(context, sessionId, endsAtMillis)
        return PendingIntent.getBroadcast(
            context,
            RestTimerNotifications.REQUEST_ALARM_DUE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private companion object {
        const val TAG = "RestNotificationBridge"
    }
}
