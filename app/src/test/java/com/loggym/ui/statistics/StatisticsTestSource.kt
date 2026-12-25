package com.loggym.ui.statistics

import com.loggym.FakeMuscleGroups
import com.loggym.domain.model.Exercise
import com.loggym.domain.model.Plan
import com.loggym.domain.repository.ExerciseRepository
import com.loggym.domain.repository.PlanRepository
import com.loggym.domain.repository.SessionRepository
import com.loggym.domain.repository.UserPreferencesRepository
import kotlinx.coroutines.flow.Flow
import java.lang.reflect.Proxy

/** Só a leitura pedida responde; qualquer outra chamada falha o teste. */
private inline fun <reified T> onlyReading(method: String, flow: Flow<*>): T =
    Proxy.newProxyInstance(T::class.java.classLoader, arrayOf(T::class.java)) { _, called, _ ->
        if (called.name == method) flow else error("Chamada inesperada: ${called.name}")
    } as T

internal fun statisticsSource(sessions: SessionRepository, preferences: UserPreferencesRepository, plan: Flow<Plan?>) =
    StatisticsSource(sessions, onlyReading<PlanRepository>("observeActivePlan", plan), preferences, FakeMuscleGroups())

internal fun exerciseLibrary(exercises: Flow<List<Exercise>>): ExerciseRepository = onlyReading("observeAll", exercises)
