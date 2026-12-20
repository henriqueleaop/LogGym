package com.loggym

import android.app.Application
import com.loggym.data.backup.auto.AutoBackupManager
import com.loggym.data.rest.AppForegroundTracker
import com.loggym.data.rest.RestTimerNotifications
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class LogGymApplication : Application() {

    @Inject lateinit var foregroundTracker: AppForegroundTracker
    @Inject lateinit var autoBackup: AutoBackupManager

    override fun onCreate() {
        super.onCreate()
        registerActivityLifecycleCallbacks(foregroundTracker)
        RestTimerNotifications.ensureChannels(this)
        autoBackup.start()
    }
}
