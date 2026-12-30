package com.loggym.data.preferences

import com.loggym.domain.model.WeekStart
import com.loggym.domain.model.WorkoutOrder

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class UserPreferencesTest {
    @Test fun existingLocalPreferencesAreNotReplacedWhenAutomaticKeyIsMissing() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.IO)
        val file = java.io.File(context.filesDir, "legacy-${java.util.UUID.randomUUID()}.preferences_pb")
        val store = androidx.datastore.preferences.core.PreferenceDataStoreFactory.create(scope = scope) { file }
        try {
            store.updateData { data -> data.toMutablePreferences().apply {
                this[androidx.datastore.preferences.core.stringPreferencesKey("theme_mode")] = "dark"
                this[androidx.datastore.preferences.core.booleanPreferencesKey("prefill_enabled")] = false
                this[androidx.datastore.preferences.core.booleanPreferencesKey("onboarding_completed")] = true
            } }
            val repository = DataStoreUserPreferencesRepository(store)
            assertEquals(com.loggym.domain.repository.PersistedPreferences(
                com.loggym.domain.model.UserSettings(com.loggym.domain.model.ThemeMode.DARK, false), true), repository.snapshot())
            assertFalse(store.data.first().contains(androidx.datastore.preferences.core.booleanPreferencesKey("auto_complete_enabled")))
        } finally { scope.coroutineContext[kotlinx.coroutines.Job]!!.cancel(); file.delete() }
    }
    @Test fun onboardingFlagIsPersistedAndReadByNewRepositoryInstance() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val first = DataStoreUserPreferencesRepository(context)
        assertFalse(first.onboardingCompleted.first())
        assertEquals(com.loggym.domain.model.UserSettings(), first.settings.first())
        assertTrue(first.settings.first().restSoundEnabled)
        first.setRestSoundEnabled(false)
        first.setThemeMode(com.loggym.domain.model.ThemeMode.DARK)
        first.setPrefillEnabled(false)
        assertTrue(first.settings.first().mirrorSidesEnabled); first.setMirrorSidesEnabled(false)
        first.setOnboardingCompleted()
        val reopened = DataStoreUserPreferencesRepository(context)
        assertTrue(reopened.onboardingCompleted.first())
        assertEquals(com.loggym.domain.model.ThemeMode.DARK, reopened.settings.first().themeMode)
        assertFalse(reopened.settings.first().prefillEnabled)
        assertFalse(reopened.settings.first().restSoundEnabled); assertFalse(reopened.settings.first().mirrorSidesEnabled)
        val saved = reopened.snapshot(); assertFalse(saved.settings.mirrorSidesEnabled)
        reopened.setMirrorSidesEnabled(true); reopened.replace(saved); assertFalse(reopened.settings.first().mirrorSidesEnabled)
    }

    /** UX-FB-31: sem valor ou com valor desconhecido vale segunda; a escolha volta em outra instância e na substituição. */
    @Test fun weekStartDefaultsToMondayAndPersists() = runBlocking {
        val file = java.io.File.createTempFile("week", ".preferences_pb").apply { delete() }
        val scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO + kotlinx.coroutines.SupervisorJob())
        try {
            val store = androidx.datastore.preferences.core.PreferenceDataStoreFactory.create(scope = scope) { file }
            val repository = DataStoreUserPreferencesRepository(store)
            val key = androidx.datastore.preferences.core.stringPreferencesKey("week_start")
            assertEquals(WeekStart.MONDAY, repository.settings.first().weekStart)
            store.updateData { it.toMutablePreferences().apply { set(key, "feriado") } }
            assertEquals(WeekStart.MONDAY, repository.settings.first().weekStart)
            assertEquals(WeekStart.MONDAY, repository.snapshot().settings.weekStart)
            repository.setWeekStart(WeekStart.SATURDAY)
            assertEquals("saturday", store.data.first()[key])
            assertEquals(WeekStart.SATURDAY, repository.settings.first().weekStart)
            assertEquals(WorkoutOrder.PLAN, repository.settings.first().workoutOrder)
            repository.setWorkoutOrder(WorkoutOrder.DONE_LAST); assertEquals("done_last", store.data.first()[androidx.datastore.preferences.core.stringPreferencesKey("workout_order")])
            val saved = repository.snapshot()
            repository.setWeekStart(WeekStart.SUNDAY); repository.setWorkoutOrder(WorkoutOrder.NAME)
            repository.replace(saved)
            assertEquals(WeekStart.SATURDAY to WorkoutOrder.DONE_LAST, repository.settings.first().let { it.weekStart to it.workoutOrder })
        } finally { scope.coroutineContext[kotlinx.coroutines.Job]!!.cancel(); file.delete() }
    }
}
