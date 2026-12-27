package com.loggym.rest

import android.app.ActivityManager
import android.content.Context
import android.os.SystemClock
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.loggym.MainActivity
import com.loggym.data.rest.AndroidRestNotificationBridge
import com.loggym.domain.rest.ActiveRestTimer
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.Clock

/** O Android encerra o app quando um serviço em primeiro plano é parado antes de se apresentar. */
@HiltAndroidTest
class RestServiceStartStopTest {
    @get:Rule val hilt = HiltAndroidRule(this)
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Before fun inject() = hilt.inject()

    @Suppress("DEPRECATION")
    private fun running() = (context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).getRunningServices(100)
        .any { it.service.className.endsWith("RestTimerService") }

    @Test fun stoppingRightAfterStartingKeepsTheAppAliveAndLeavesNoService() {
        val bridge = AndroidRestNotificationBridge(context, Clock.systemUTC())
        ActivityScenario.launch(MainActivity::class.java).use {
            repeat(25) { round ->
                val now = System.currentTimeMillis()
                bridge.startOrUpdateOngoing(ActiveRestTimer(1L, "Push", "Supino", now, now + 60_000))
                if (round % 3 == 1) SystemClock.sleep(15)
                bridge.stopOngoing()
                if (round % 5 == 4) SystemClock.sleep(150)
            }
            val limit = SystemClock.elapsedRealtime() + 10_000
            while (running() && SystemClock.elapsedRealtime() < limit) SystemClock.sleep(100)
            assertFalse("O serviço de descanso continuou ativo", running())
        }
    }
}
