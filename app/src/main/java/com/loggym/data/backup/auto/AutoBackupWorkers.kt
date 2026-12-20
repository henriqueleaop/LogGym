package com.loggym.data.backup.auto

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CancellationException

@EntryPoint
@InstallIn(SingletonComponent::class)
interface AutoBackupEntryPoint {
    fun autoBackup(): AutoBackupManager
}

private fun Context.autoBackup() =
    EntryPointAccessors.fromApplication(applicationContext, AutoBackupEntryPoint::class.java).autoBackup()

/** Grava se ainda for necessário. Roda sem tela: a recuperação da S5 é feita antes da captura. */
class AutoBackupWorker(context: Context, parameters: WorkerParameters) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result = when (applicationContext.autoBackup().runScheduled(inputData.getLong(EPOCH, -1))) {
        WorkDecision.DONE -> Result.success()
        WorkDecision.RETRY -> Result.retry()
    }

    companion object { const val EPOCH = "epoch" }
}

/** Refaz agendamentos perdidos; não grava nada por conta própria. */
class AutoBackupReconcileWorker(context: Context, parameters: WorkerParameters) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result = try {
        applicationContext.autoBackup().reconcile()
        Result.success()
    } catch (error: CancellationException) { throw error } catch (_: Exception) { Result.retry() }
}
