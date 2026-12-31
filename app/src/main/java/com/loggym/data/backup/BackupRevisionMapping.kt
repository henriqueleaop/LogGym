package com.loggym.data.backup

import com.loggym.data.local.entity.BackupRevisionEntity
import com.loggym.domain.backup.auto.BackupRevision
import com.loggym.domain.model.UserSettings

/** Só as preferências que vão para o arquivo: as demais não tornam o backup desatualizado. */
internal fun BackupRevisionEntity.toRevision(settings: UserSettings) = BackupRevision(catalog, history, finished,
    listOf(settings.themeMode.key, settings.prefillEnabled, settings.restSoundEnabled, settings.weekStart.key, settings.workoutOrder.key,
        settings.muscleClassification.key, settings.mirrorSidesEnabled).joinToString("|"))
