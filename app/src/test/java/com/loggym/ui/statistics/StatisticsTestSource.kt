package com.loggym.ui.statistics

import com.loggym.FakeMuscleGroups
import com.loggym.domain.model.Exercise
import com.loggym.domain.model.PlanSummary
import com.loggym.domain.model.PlanVersion
import com.loggym.domain.repository.ExerciseRepository
import com.loggym.domain.repository.PlanRepository
import com.loggym.domain.repository.SessionRepository
import com.loggym.domain.repository.UserPreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import java.lang.reflect.Proxy

/** Só a leitura pedida responde; qualquer outra chamada falha o teste. */
private inline fun <reified T> onlyReading(vararg reads: Pair<String, Flow<*>>): T =
    Proxy.newProxyInstance(T::class.java.classLoader, arrayOf(T::class.java)) { _, called, _ ->
        reads.toMap()[called.name] ?: error("Chamada inesperada: ${called.name}")
    } as T

internal fun statisticsSource(sessions: SessionRepository, preferences: UserPreferencesRepository, versions: Flow<List<PlanVersion>>,
    all: Flow<List<PlanSummary>> = flowOf(emptyList())) =
    StatisticsSource(sessions, onlyReading<PlanRepository>("observePlanVersions" to versions, "observePlans" to all), preferences, FakeMuscleGroups())

internal fun exerciseLibrary(exercises: Flow<List<Exercise>>): ExerciseRepository = onlyReading("observeAll" to exercises)
