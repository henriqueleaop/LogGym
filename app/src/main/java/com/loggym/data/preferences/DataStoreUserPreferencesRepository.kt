package com.loggym.data.preferences

import android.content.Context
import com.loggym.domain.backup.PersistenceCoordinator
import com.loggym.domain.repository.PersistedPreferences
import kotlinx.coroutines.flow.first
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.loggym.domain.model.MuscleClassification
import com.loggym.domain.model.ThemeMode
import com.loggym.domain.model.UserSettings
import com.loggym.domain.model.WeekStart
import com.loggym.domain.model.WorkoutOrder
import androidx.datastore.preferences.preferencesDataStore
import com.loggym.domain.repository.UserPreferencesRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_preferences")

class DataStoreUserPreferencesRepository(
    private val store: DataStore<Preferences>,
    private val coordinator: PersistenceCoordinator = PersistenceCoordinator(),
) : UserPreferencesRepository {
    @Inject constructor(@ApplicationContext context: Context, coordinator: PersistenceCoordinator = PersistenceCoordinator()) : this(context.dataStore, coordinator)

    private val onboardingCompletedKey = booleanPreferencesKey("onboarding_completed")
    private val themeKey = stringPreferencesKey("theme_mode")
    private val prefillKey = booleanPreferencesKey("prefill_enabled")
    private val restSoundKey = booleanPreferencesKey("rest_sound_enabled")
    private val weekStartKey = stringPreferencesKey("week_start")
    private val workoutOrderKey = stringPreferencesKey("workout_order")
    private val muscleClassificationKey = stringPreferencesKey("muscle_classification")
    private val mirrorSidesKey = booleanPreferencesKey("mirror_sides_enabled")

    override suspend fun snapshot(): PersistedPreferences {
        val data = store.data.first()
        return PersistedPreferences(
            UserSettings(
                themeMode = ThemeMode.fromKey(data[themeKey]),
                prefillEnabled = data[prefillKey] ?: true,
                restSoundEnabled = data[restSoundKey] ?: true,
                weekStart = WeekStart.fromKey(data[weekStartKey]),
                workoutOrder = WorkoutOrder.fromKey(data[workoutOrderKey]),
                muscleClassification = MuscleClassification.fromKey(data[muscleClassificationKey]),
                mirrorSidesEnabled = data[mirrorSidesKey] ?: true,
            ),
            data[onboardingCompletedKey] ?: false,
        )
    }
    override suspend fun replace(snapshot: PersistedPreferences) = coordinator.write {
        store.edit {
            it.clear()
            it[themeKey] = snapshot.settings.themeMode.key
            it[prefillKey] = snapshot.settings.prefillEnabled
            it[restSoundKey] = snapshot.settings.restSoundEnabled
            it[weekStartKey] = snapshot.settings.weekStart.key
            it[workoutOrderKey] = snapshot.settings.workoutOrder.key
            it[muscleClassificationKey] = snapshot.settings.muscleClassification.key
            it[mirrorSidesKey] = snapshot.settings.mirrorSidesEnabled
            it[onboardingCompletedKey] = snapshot.onboardingCompleted
        }
        Unit
    }
    override val settings: Flow<UserSettings> = store.data.map {
        UserSettings(
            themeMode = ThemeMode.fromKey(it[themeKey]),
            prefillEnabled = it[prefillKey] ?: true,
            restSoundEnabled = it[restSoundKey] ?: true,
            weekStart = WeekStart.fromKey(it[weekStartKey]),
            workoutOrder = WorkoutOrder.fromKey(it[workoutOrderKey]),
            muscleClassification = MuscleClassification.fromKey(it[muscleClassificationKey]),
            mirrorSidesEnabled = it[mirrorSidesKey] ?: true,
        )
    }
    override suspend fun setThemeMode(mode: ThemeMode) = coordinator.write {
        store.edit { it[themeKey] = mode.key }; Unit
    }
    override suspend fun setPrefillEnabled(enabled: Boolean) = coordinator.write {
        store.edit { it[prefillKey] = enabled }; Unit
    }
    override suspend fun setRestSoundEnabled(enabled: Boolean) = coordinator.write {
        store.edit { it[restSoundKey] = enabled }; Unit
    }
    override suspend fun setWeekStart(weekStart: WeekStart) = coordinator.write {
        store.edit { it[weekStartKey] = weekStart.key }; Unit
    }
    override suspend fun setWorkoutOrder(order: WorkoutOrder) = coordinator.write {
        store.edit { it[workoutOrderKey] = order.key }; Unit
    }
    override suspend fun setMuscleClassification(classification: MuscleClassification) = coordinator.write {
        store.edit { it[muscleClassificationKey] = classification.key }; Unit
    }
    override suspend fun setMirrorSidesEnabled(enabled: Boolean) = coordinator.write {
        store.edit { it[mirrorSidesKey] = enabled }; Unit
    }

    override val onboardingCompleted: Flow<Boolean> =
        store.data.map { preferences -> preferences[onboardingCompletedKey] ?: false }

    override suspend fun setOnboardingCompleted() = coordinator.write {
        store.edit { preferences -> preferences[onboardingCompletedKey] = true }; Unit
    }
}
