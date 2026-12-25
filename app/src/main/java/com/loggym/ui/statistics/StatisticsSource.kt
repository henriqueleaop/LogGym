package com.loggym.ui.statistics

import com.loggym.domain.model.MuscleHierarchy
import com.loggym.domain.model.PerformedExercise
import com.loggym.domain.model.Plan
import com.loggym.domain.model.SessionPlannedExercise
import com.loggym.domain.model.SessionSummary
import com.loggym.domain.model.WeekStart
import com.loggym.domain.repository.MuscleGroupRepository
import com.loggym.domain.repository.PlanRepository
import com.loggym.domain.repository.SessionRepository
import com.loggym.domain.repository.UserPreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/** Tudo de que as telas de estatísticas partem; nenhuma conta aqui. */
data class StatisticsData(
    val sessions: List<SessionSummary>,
    val performed: List<PerformedExercise>,
    val planned: List<SessionPlannedExercise>,
    val plan: Plan?,
    val weekStart: WeekStart,
    val hierarchy: MuscleHierarchy,
)

class StatisticsSource @Inject constructor(
    private val sessions: SessionRepository,
    private val plans: PlanRepository,
    private val preferences: UserPreferencesRepository,
    private val muscleGroups: MuscleGroupRepository,
) {
    private val history = combine(sessions.observeHistory(), sessions.observePerformedExercises(), sessions.observePlannedExercises(), ::Triple)
    private val rules = combine(preferences.settings.map { it.weekStart }.distinctUntilChanged(),
        muscleGroups.observeCustom().map(::MuscleHierarchy), ::Pair)

    fun observe(): Flow<StatisticsData> = combine(history, plans.observeActivePlan(), rules) { (sessions, performed, planned), plan, (weekStart, hierarchy) ->
        StatisticsData(sessions, performed, planned, plan, weekStart, hierarchy)
    }
}
