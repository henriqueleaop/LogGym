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

/** UX-FB-35: detalhe de um músculo; [period] é a chave do período escolhido na lista. */
@Serializable
data class StatisticsMuscleRoute(val groupKey: String, val period: String)

/** Histórico já filtrado por um grupo e um período (datas ISO), aberto por cima de quem pediu, com Voltar. A aba Histórico não muda. */
@Serializable
data class MuscleHistoryRoute(val groupKey: String, val from: String, val to: String)

/**
 * Treinos, evolução e recordes de um exercício. Leva nome e tipo porque ele pode não existir mais no cadastro; [type] é o nome
 * do tipo de registro, porque um enum na rota depende do nome da classe, que a minificação troca.
 */
@Serializable
data class ExerciseHistoryRoute(val exerciseId: Long, val name: String, val type: String, val tab: Int)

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
