package com.loggym.domain.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import com.loggym.domain.model.MuscleClassification
import com.loggym.domain.model.ThemeMode
import com.loggym.domain.model.UserSettings
import com.loggym.domain.model.WeekStart
import com.loggym.domain.model.WorkoutOrder

interface UserPreferencesRepository {
    suspend fun snapshot(): PersistedPreferences = PersistedPreferences(settings.first(), onboardingCompleted.first())
    suspend fun replace(snapshot: PersistedPreferences) { error("Substituição de preferências não implementada") }
    val settings: Flow<UserSettings>
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setPrefillEnabled(enabled: Boolean)
    suspend fun setRestSoundEnabled(enabled: Boolean) = Unit
    suspend fun setWeekStart(weekStart: WeekStart) = Unit
    suspend fun setWorkoutOrder(order: WorkoutOrder) = Unit
    suspend fun setMuscleClassification(classification: MuscleClassification)
    suspend fun setMirrorSidesEnabled(enabled: Boolean)
    /** RF-08: o onboarding só aparece até ser concluído. */
    val onboardingCompleted: Flow<Boolean>

    suspend fun setOnboardingCompleted()
}

data class PersistedPreferences(val settings: UserSettings, val onboardingCompleted: Boolean)
