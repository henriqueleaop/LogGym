package com.loggym.ui.settings

import com.loggym.FakeUserPreferences
import com.loggym.MainDispatcherRule
import com.loggym.awaitFirst
import com.loggym.domain.model.ThemeMode
import kotlinx.coroutines.test.runTest
import org.junit.*
import org.junit.Assert.*

class SettingsViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    @Test fun failedWritePreservesConfirmedThemeAndAllowsRetry() = runTest {
        var fail = true
        val preferences = object : FakeUserPreferences() {
            override suspend fun setThemeMode(mode: ThemeMode) {
                if (fail) throw java.io.IOException()
                super.setThemeMode(mode)
            }
        }
        val vm = SettingsViewModel(preferences)
        vm.setTheme(ThemeMode.DARK)
        vm.operationFailed.awaitFirst { it }
        vm.busy.awaitFirst { !it }
        assertEquals(ThemeMode.SYSTEM, vm.uiState.awaitFirst { it.settings != null }.settings!!.themeMode)
        fail = false
        vm.setTheme(ThemeMode.DARK)
        assertEquals(ThemeMode.DARK, vm.uiState.awaitFirst { it.settings?.themeMode == ThemeMode.DARK }.settings!!.themeMode)
    }
    @Test fun themeModesResolveAgainstSystemAndUnknownKeysUseSystem() {
        assertTrue(ThemeMode.SYSTEM.isDark(true))
        assertFalse(ThemeMode.SYSTEM.isDark(false))
        assertTrue(ThemeMode.DARK.isDark(false))
        assertFalse(ThemeMode.LIGHT.isDark(true))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromKey("future-mode"))
    }

    @Test fun restSoundPreferenceDefaultsEnabledAndRetriesAfterFailure() = runTest {
        var fail = true
        val preferences = object : FakeUserPreferences() {
            override suspend fun setRestSoundEnabled(enabled: Boolean) {
                if (fail) throw java.io.IOException()
                super.setRestSoundEnabled(enabled)
            }
        }
        val vm = SettingsViewModel(preferences)
        assertTrue(vm.uiState.awaitFirst { it.settings != null }.settings!!.restSoundEnabled)
        vm.setRestSound(false)
        vm.operationFailed.awaitFirst { it }
        vm.busy.awaitFirst { !it }
        assertTrue(vm.uiState.awaitFirst { it.settings != null }.settings!!.restSoundEnabled)
        fail = false
        vm.setRestSound(false)
        assertFalse(vm.uiState.awaitFirst { it.settings?.restSoundEnabled == false }.settings!!.restSoundEnabled)
        vm.setRestSound(true)
        assertTrue(vm.uiState.awaitFirst { it.settings?.restSoundEnabled == true }.settings!!.restSoundEnabled)
    }

    @Test fun prefillPreferenceIsPersisted() = runTest {
        val preferences = FakeUserPreferences()
        val vm = SettingsViewModel(preferences)
        assertTrue(vm.uiState.awaitFirst { it.settings != null }.settings!!.prefillEnabled)
        vm.setPrefill(false)
        assertFalse(vm.uiState.awaitFirst { it.settings?.prefillEnabled == false }.settings!!.prefillEnabled)
        assertFalse(preferences.settings.value.prefillEnabled)
    }

    @Test fun loadFailureIsReportedWithoutInventingDefaultsAndCanRetry() = runTest {
        var fail = true
        val stored = FakeUserPreferences()
        val preferences = object : com.loggym.domain.repository.UserPreferencesRepository by stored {
            override val settings = kotlinx.coroutines.flow.flow {
                if (fail) throw java.io.IOException()
                emit(stored.settings.value.copy(themeMode = ThemeMode.DARK))
            }
        }
        val vm = SettingsViewModel(preferences)
        assertNull(vm.uiState.awaitFirst { it.failed }.settings)
        fail = false; vm.retry()
        assertEquals(ThemeMode.DARK, vm.uiState.awaitFirst { it.settings != null }.settings!!.themeMode)
    }

    @Test fun clearHistoryReportsWhatWasErasedAndSurvivesAFailure() = runTest {
        var fail = true
        val first = java.time.Instant.parse("2026-01-05T10:00:00Z"); val last = java.time.Instant.parse("2026-03-09T10:00:00Z")
        val rows = kotlinx.coroutines.flow.MutableStateFlow(listOf(last, first).mapIndexed { i, at ->
            com.loggym.domain.model.SessionSummary(i + 1L, "Plano", "A", at, at) })
        val sessions = object : com.loggym.StubSessionRepository() {
            override fun observeHistory() = rows
            override suspend fun clearHistory(): Int { if (fail) throw java.io.IOException(); return rows.value.size.also { rows.value = emptyList() } }
        }
        val vm = SettingsViewModel(FakeUserPreferences(), sessions = sessions)
        assertEquals(HistoryTotals(2, first, last), vm.history.awaitFirst { it != null })
        vm.clearHistory(); vm.operationFailed.awaitFirst { it }; vm.busy.awaitFirst { !it }
        assertNull(vm.clearedWorkouts.value); assertEquals(2, vm.history.value!!.workouts)
        fail = false; vm.clearHistory()
        assertEquals(2, vm.clearedWorkouts.awaitFirst { it != null }); assertEquals(HistoryTotals(), vm.history.awaitFirst { it?.workouts == 0 })
    }
}
