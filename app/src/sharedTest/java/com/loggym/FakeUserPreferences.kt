package com.loggym

import com.loggym.domain.model.MuscleClassification
import com.loggym.domain.model.ThemeMode
import com.loggym.domain.model.UserSettings
import com.loggym.domain.model.WeekStart
import com.loggym.domain.model.WorkoutOrder
import com.loggym.domain.repository.UserPreferencesRepository
import kotlinx.coroutines.flow.MutableStateFlow

open class FakeUserPreferences : UserPreferencesRepository {
    override suspend fun replace(snapshot: com.loggym.domain.repository.PersistedPreferences) {
        settings.value = snapshot.settings
        onboardingCompleted.value = snapshot.onboardingCompleted
    }
    override val settings = MutableStateFlow(UserSettings())
    override val onboardingCompleted = MutableStateFlow(false)
    override suspend fun setThemeMode(mode: ThemeMode) { settings.value = settings.value.copy(themeMode = mode) }
    override suspend fun setPrefillEnabled(enabled: Boolean) { settings.value = settings.value.copy(prefillEnabled = enabled) }
    override suspend fun setRestSoundEnabled(enabled: Boolean) { settings.value = settings.value.copy(restSoundEnabled = enabled) }
    override suspend fun setWeekStart(weekStart: WeekStart) { settings.value = settings.value.copy(weekStart = weekStart) }
    override suspend fun setWorkoutOrder(order: WorkoutOrder) { settings.value = settings.value.copy(workoutOrder = order) }
    override suspend fun setMuscleClassification(classification: MuscleClassification) { settings.value = settings.value.copy(muscleClassification = classification) }
    override suspend fun setMirrorSidesEnabled(enabled: Boolean) { settings.value = settings.value.copy(mirrorSidesEnabled = enabled) }
    override suspend fun setOnboardingCompleted() { onboardingCompleted.value = true }
}
