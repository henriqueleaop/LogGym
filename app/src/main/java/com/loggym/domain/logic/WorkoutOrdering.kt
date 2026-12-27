package com.loggym.domain.logic

import com.loggym.domain.model.WeekStart
import com.loggym.domain.model.Workout
import com.loggym.domain.model.WorkoutOrder
import java.text.Collator
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

/** UX-FB-41: ordem em que a tela inicial mostra as divisões. Só exibição: as posições do plano não mudam. */
object WorkoutOrdering {
    /** Divisões já feitas na semana de [today]. [lastCompleted] traz só treinos completos, então a feita em parcial continua pendente. */
    fun doneThisWeek(lastCompleted: Map<Long, Instant>, today: LocalDate, zone: ZoneId, weekStart: WeekStart): Set<Long> {
        val start = weekStart.weekOf(today)
        return lastCompleted.filterValues { !TrainingDays.dayOf(it, zone).isBefore(start) }.keys
    }

    /** Os empates mantêm a ordem do plano. Na fila, quem nunca foi concluído vem antes de todos. */
    fun sort(workouts: List<Workout>, order: WorkoutOrder, done: Set<Long>, lastCompleted: Map<Long, Instant>): List<Workout> = when (order) {
        WorkoutOrder.PLAN -> workouts
        WorkoutOrder.DONE_LAST -> workouts.sortedBy { it.id in done }
        WorkoutOrder.QUEUE -> workouts.sortedBy { lastCompleted[it.id] ?: Instant.MIN }
        WorkoutOrder.NAME -> Collator.getInstance(Locale.forLanguageTag("pt-BR")).let { collator -> workouts.sortedWith(compareBy(collator) { it.name.trim() }) }
    }
}
