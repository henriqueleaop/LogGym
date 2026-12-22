package com.loggym.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
data object OnboardingRoute

@Serializable
data object HomeRoute

@Serializable
data object PlansRoute

@Serializable
data object StatisticsRoute

@Serializable
data class PlanEditorRoute(val planId: Long, val focusWorkoutId: Long? = null)

@Serializable
data object SessionRoute

@Serializable
data object HistoryRoute

@Serializable
data class HistoryDetailRoute(val sessionId: Long)

@Serializable
data object SettingsRoute

@Serializable
data object AutoBackupRoute

@Serializable
data class ExerciseEditorRoute(val exerciseId: Long? = null)

@Serializable
data object MuscleGroupsRoute
