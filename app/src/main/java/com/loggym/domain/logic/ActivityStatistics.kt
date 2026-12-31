package com.loggym.domain.logic

import com.loggym.domain.model.WeekStart
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Célula do mapa de frequência; [status] nulo = sem treino, [future] = dia ainda não chegou. */
data class ActivityCell(val date: LocalDate, val status: TrainingDayStatus?, val future: Boolean,
    /** S16: divisão principal do dia (nulo sem treino). */
    val day: TrainingDay? = null)

/** Resumo de frequência exibido nas Estatísticas. */
data class ActivitySummary(
    /** Colunas = semanas, desde o dia de início escolhido, da mais antiga à atual. */
    val weeks: List<List<ActivityCell>>,
    val thisWeekDays: Int,
    /** Semanas consecutivas com ao menos um dia treinado; a semana atual vazia não quebra a sequência. */
    val weekStreak: Int,
    /**
     * Dias treinados por semana nas semanas completas desde a do primeiro treino, no máximo as [AVERAGE_WEEKS]
     * anteriores à atual. Sem semana completa ainda, são os dias da semana atual.
     */
    val averageDaysPerWeek: Double,
    val trainedDaysInGrid: Int,
    /** S16: divisões presentes no mapa (cor e nome), da mais frequente para a menos. */
    val workouts: List<Pair<Int, String>> = emptyList(),
) {
    /** UX-FB-57: se algum dia desenhado no mapa é parcial. Dias futuros não são desenhados. */
    val hasPartial: Boolean get() = weeks.any { week -> week.any { !it.future && it.status == TrainingDayStatus.PARTIAL } }
}

/** Regras puras de frequência sobre os dias treinados (já agrupados no fuso local por [TrainingDays]). */
object ActivityStatistics {
    const val GRID_WEEKS = 17
    const val AVERAGE_WEEKS = 4

    /** Primeiro dia exibido no mapa (início da semana mais antiga). */
    fun gridStart(today: LocalDate, gridWeeks: Int = GRID_WEEKS, weekStart: WeekStart = WeekStart.DEFAULT): LocalDate =
        weekStart.weekOf(today).minusWeeks((gridWeeks - 1).toLong())

    fun summary(days: Map<LocalDate, TrainingDayStatus>, today: LocalDate, gridWeeks: Int = GRID_WEEKS,
        details: Map<LocalDate, TrainingDay> = emptyMap(), weekStart: WeekStart = WeekStart.DEFAULT): ActivitySummary {
        val currentWeek = weekStart.weekOf(today)
        val firstWeek = gridStart(today, gridWeeks, weekStart)
        val weeks = (0 until gridWeeks).map { w ->
            val start = firstWeek.plusWeeks(w.toLong())
            (0 until 7).map { d ->
                val date = start.plusDays(d.toLong())
                ActivityCell(date, days[date], date.isAfter(today), details[date]?.takeIf { days[date] != null })
            }
        }
        val trainedWeeks = days.keys.filter { !it.isAfter(today) }.map(weekStart::weekOf).toSet()
        var cursor = if (currentWeek in trainedWeeks) currentWeek else currentWeek.minusWeeks(1)
        var streak = 0
        while (cursor in trainedWeeks) { streak++; cursor = cursor.minusWeeks(1) }
        val thisWeekDays = days.keys.count { !it.isBefore(currentWeek) && !it.isAfter(today) }
        val completeWeeks = trainedWeeks.minOrNull()?.let { ChronoUnit.WEEKS.between(it, currentWeek).toInt() } ?: 0
        val averageWeeks = completeWeeks.coerceAtMost(AVERAGE_WEEKS)
        val averageFrom = currentWeek.minusWeeks(averageWeeks.toLong())
        val averageDays = days.keys.count { !it.isBefore(averageFrom) && it.isBefore(currentWeek) }
        return ActivitySummary(
            weeks = weeks,
            thisWeekDays = thisWeekDays,
            weekStreak = streak,
            averageDaysPerWeek = if (averageWeeks == 0) thisWeekDays.toDouble() else averageDays.toDouble() / averageWeeks,
            trainedDaysInGrid = weeks.sumOf { week -> week.count { it.status != null } },
            workouts = TrainingDays.legend(weeks.flatten().mapNotNull { it.day }),
        )
    }
}
