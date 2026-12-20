package com.loggym.data.backup.auto

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.loggym.domain.backup.auto.AutoBackupState
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit
import javax.inject.Inject

/** Como um novo pedido convive com o que já está na fila. */
enum class ScheduleMode {
    /** Não mexe no que já está agendado, inclusive na espera crescente após uma falha. */
    KEEP,
    REPLACE,
    /** Há uma gravação em andamento: o pedido vem depois dela. */
    AFTER_CURRENT,
}

interface AutoBackupScheduler {
    fun publish(state: AutoBackupState, delayMillis: Long, mode: ScheduleMode)
    fun cancelPublish()
    /** Grava no intervalo escolhido. Só recomeça a contagem se a configuração mudou. */
    suspend fun periodic(state: AutoBackupState)
    fun cancelPeriodic()
    /** Verificação periódica, mesmo com o app fechado, de mudanças cujo agendamento se perdeu. */
    fun reconcile()
    fun cancelReconcile()
}

class WorkManagerAutoBackupScheduler @Inject constructor(@ApplicationContext private val context: Context) : AutoBackupScheduler {
    private val manager get() = WorkManager.getInstance(context)

    override fun publish(state: AutoBackupState, delayMillis: Long, mode: ScheduleMode) {
        val request = OneTimeWorkRequestBuilder<AutoBackupWorker>()
            .setInputData(workDataOf(AutoBackupWorker.EPOCH to state.epoch))
            .setConstraints(constraints(state))
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 1, TimeUnit.MINUTES)
            .build()
        manager.enqueueUniqueWork(PUBLISH, when (mode) {
            ScheduleMode.KEEP -> ExistingWorkPolicy.KEEP
            ScheduleMode.REPLACE -> ExistingWorkPolicy.REPLACE
            ScheduleMode.AFTER_CURRENT -> ExistingWorkPolicy.APPEND_OR_REPLACE
        }, request)
    }

    override fun cancelPublish() { manager.cancelUniqueWork(PUBLISH) }

    override suspend fun periodic(state: AutoBackupState) {
        val config = state.config
        val signature = "auto-backup-${state.epoch}-${config.intervalHours}-${config.unmeteredOnly}-${config.chargingOnly}"
        val scheduled = manager.getWorkInfosForUniqueWorkFlow(PERIODIC).first().any { !it.state.isFinished && signature in it.tags }
        if (scheduled) return
        val request = PeriodicWorkRequestBuilder<AutoBackupWorker>(config.intervalHours.toLong(), TimeUnit.HOURS)
            .setInputData(workDataOf(AutoBackupWorker.EPOCH to state.epoch))
            .setConstraints(constraints(state))
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 1, TimeUnit.MINUTES)
            .addTag(signature)
            .build()
        manager.enqueueUniquePeriodicWork(PERIODIC, ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE, request)
    }

    override fun cancelPeriodic() { manager.cancelUniqueWork(PERIODIC) }

    override fun reconcile() {
        val request = PeriodicWorkRequestBuilder<AutoBackupReconcileWorker>(RECONCILE_HOURS, TimeUnit.HOURS)
            .setInitialDelay(RECONCILE_HOURS, TimeUnit.HOURS).build()
        manager.enqueueUniquePeriodicWork(RECONCILE, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    override fun cancelReconcile() { manager.cancelUniqueWork(RECONCILE) }

    private fun constraints(state: AutoBackupState): Constraints {
        val remote = state.config.destination?.remote == true
        return Constraints.Builder()
            .setRequiredNetworkType(if (!remote) NetworkType.NOT_REQUIRED
                else if (state.config.unmeteredOnly) NetworkType.UNMETERED else NetworkType.CONNECTED)
            .setRequiresCharging(state.config.chargingOnly)
            .build()
    }

    companion object {
        const val PUBLISH = "auto-backup-publish"
        const val PERIODIC = "auto-backup-periodic"
        const val RECONCILE = "auto-backup-reconcile"
        const val RECONCILE_HOURS = 6L
    }
}
