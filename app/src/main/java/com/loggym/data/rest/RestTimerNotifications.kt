package com.loggym.data.rest

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.loggym.MainActivity
import com.loggym.R
import com.loggym.domain.logic.RestTimer
import com.loggym.domain.rest.ActiveRestTimer
import com.loggym.domain.rest.TimerKind

internal object RestTimerNotifications {
    const val CHANNEL_ONGOING_ID = "rest_timer_ongoing"
    const val CHANNEL_FINISHED_ID = "rest_timer_finished"

    const val NOTIFICATION_ONGOING_ID = 4101
    const val NOTIFICATION_FINISHED_ID = 4102

    const val REQUEST_OPEN_SESSION_ONGOING = 4201
    const val REQUEST_OPEN_SESSION_FINISHED = 4202
    const val REQUEST_SKIP_REST = 4203
    const val REQUEST_ALARM_DUE = 4204

    /**
     * Compensa o arredondamento para baixo do `android.widget.Chronometer` regressivo:
     * - API 26–33: `seconds = (mBase - now) / 1000` -> compensação exata `+999 ms`
     * - API 34–37: `seconds = Math.round((mBase - now - 499) / 1000f)` -> compensação exata `+998 ms`
     *
     * Assim o `Chronometer` coincide em todos os milissegundos com [RestTimer.displayRemainingSeconds]
     * (política de teto): 30s inicia em `00:30`, vira `00:29` em 1,000 s, nunca exibe `00:31` e
     * mantém `00:00` caso haja pequena latência na remoção ao atingir o término real (`endsAtMillis`).
     */
    internal const val CHRONOMETER_CEIL_ALIGNMENT_API34_MILLIS = 998L
    internal const val CHRONOMETER_CEIL_ALIGNMENT_LEGACY_MILLIS = 999L

    private const val EXPIRED_FALLBACK_TIMEOUT_MILLIS = 1_000L

    internal fun chronometerCeilAlignmentMillis(sdkInt: Int = Build.VERSION.SDK_INT): Long =
        if (sdkInt >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            CHRONOMETER_CEIL_ALIGNMENT_API34_MILLIS
        } else {
            CHRONOMETER_CEIL_ALIGNMENT_LEGACY_MILLIS
        }

    internal fun chronometerWhenMillis(
        nowMillis: Long,
        remainingMillis: Long,
        sdkInt: Int = Build.VERSION.SDK_INT,
    ): Long = nowMillis + remainingMillis + chronometerCeilAlignmentMillis(sdkInt)

    /** Simula o cálculo do `Chronometer` regressivo na API 34–37 (AOSP `Chronometer.updateText`). */
    internal fun simulateChronometerCountdownSecondsApi34(whenMillis: Long, nowMillis: Long): Long =
        Math.round((whenMillis - nowMillis - 499L) / 1_000f).toLong()

    /** Simula o cálculo do `Chronometer` regressivo nas APIs 26–33 (`(mBase - now) / 1000`). */
    internal fun simulateChronometerCountdownSecondsLegacy(whenMillis: Long, nowMillis: Long): Long =
        (whenMillis - nowMillis) / 1_000L

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val ongoingChannel = NotificationChannel(
            CHANNEL_ONGOING_ID,
            context.getString(R.string.rest_channel_ongoing_name),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = context.getString(R.string.rest_channel_ongoing_description)
            setSound(null, null)
            enableVibration(false)
            setShowBadge(false)
        }

        // Canal silencioso: o aviso sonoro é controlado centralmente pelo RestSoundPlayer
        // em fluxo de mídia para respeitar a preferência do usuário sem duplicação.
        val finishedChannel = NotificationChannel(
            CHANNEL_FINISHED_ID,
            context.getString(R.string.rest_channel_finished_name),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = context.getString(R.string.rest_channel_finished_description)
            setSound(null, null)
            enableVibration(true)
            setShowBadge(true)
        }

        manager.createNotificationChannel(ongoingChannel)
        manager.createNotificationChannel(finishedChannel)
    }

    fun buildOngoingNotification(
        context: Context,
        rest: ActiveRestTimer,
        nowMillis: Long = System.currentTimeMillis(),
    ): Notification {
        ensureChannels(context)
        val isSet = rest.kind == TimerKind.SET
        val contentText = if (!rest.exerciseName.isNullOrBlank()) {
            context.getString(R.string.rest_notification_ongoing_exercise, rest.exerciseName, rest.workoutName)
        } else {
            rest.workoutName
        }

        val skipIntent = RestTimerService.skipIntent(context, rest.sessionId, rest.kind)
        val skipPendingIntent = PendingIntent.getService(
            context,
            REQUEST_SKIP_REST,
            skipIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val remainingMillis = RestTimer.remainingMillis(rest.endsAtMillis, nowMillis)
        val builder = NotificationCompat.Builder(context, CHANNEL_ONGOING_ID)
            .setSmallIcon(R.drawable.ic_notification_loggym)
            .setContentTitle(context.getString(when (rest.kind) {
                TimerKind.SET -> R.string.set_timer_notification_title
                TimerKind.SIDES -> R.string.side_rest_title
                TimerKind.REST -> R.string.rest_notification_ongoing_title
            }))
            .setContentText(contentText)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setContentIntent(openSessionPendingIntent(context, REQUEST_OPEN_SESSION_ONGOING))
            .addAction(
                0,
                context.getString(if (isSet) R.string.set_timer_stop else R.string.rest_notification_ongoing_skip),
                skipPendingIntent,
            )

        if (remainingMillis > 0L) {
            // Alinha o chronometer à política de teto do rodapé e mantém o timeout de segurança
            // exatamente no término real (remainingMillis).
            builder
                .setWhen(chronometerWhenMillis(nowMillis, remainingMillis))
                .setShowWhen(true)
                .setUsesChronometer(true)
                .setChronometerCountDown(true)
                .setTimeoutAfter(remainingMillis)
        } else {
            // Nunca inicia um chronometer regressivo com instante vencido (evita exibir -00:01).
            builder
                .setShowWhen(false)
                .setUsesChronometer(false)
                .setTimeoutAfter(EXPIRED_FALLBACK_TIMEOUT_MILLIS)
        }

        return builder.build()
    }

    fun buildFinishedNotification(context: Context, rest: ActiveRestTimer): Notification {
        ensureChannels(context)
        if (rest.kind == TimerKind.SET) {
            // S16: meta atingida; a contagem extra continua no app até o usuário tocar em Parar.
            return NotificationCompat.Builder(context, CHANNEL_FINISHED_ID)
                .setSmallIcon(R.drawable.ic_notification_loggym)
                .setContentTitle(context.getString(R.string.set_timer_notification_done_title))
                .setContentText(context.getString(R.string.set_timer_notification_done_text, rest.exerciseName ?: rest.workoutName))
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setAutoCancel(true)
                .setContentIntent(openSessionPendingIntent(context, REQUEST_OPEN_SESSION_FINISHED))
                .addAction(0, context.getString(R.string.set_timer_stop), PendingIntent.getService(context, REQUEST_SKIP_REST,
                    RestTimerService.skipIntent(context, rest.sessionId, TimerKind.SET),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
                .build()
        }
        val contentText = if (rest.kind == TimerKind.SIDES) {
            context.getString(R.string.side_rest_finished_exercise, rest.exerciseName ?: rest.workoutName)
        } else if (!rest.exerciseName.isNullOrBlank()) {
            context.getString(R.string.rest_notification_finished_exercise, rest.exerciseName)
        } else {
            context.getString(R.string.rest_notification_finished_generic)
        }

        return NotificationCompat.Builder(context, CHANNEL_FINISHED_ID)
            .setSmallIcon(R.drawable.ic_notification_loggym)
            .setContentTitle(context.getString(R.string.rest_notification_finished_title))
            .setContentText(contentText)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(openSessionPendingIntent(context, REQUEST_OPEN_SESSION_FINISHED))
            .build()
    }

    private fun openSessionPendingIntent(context: Context, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_OPEN_SESSION, true)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
