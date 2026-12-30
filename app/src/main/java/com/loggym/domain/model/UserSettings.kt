package com.loggym.domain.model

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

enum class ThemeMode(val key: String) {
    SYSTEM("system"), LIGHT("light"), DARK("dark");
    fun isDark(systemDark: Boolean): Boolean = when (this) {
        SYSTEM -> systemDark
        LIGHT -> false
        DARK -> true
    }
    companion object {
        fun fromKey(key: String?) = entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

/** UX-FB-31/37: primeiro dia da semana em todo o app, qualquer um dos sete. Sem valor informado vale [DEFAULT], a regra anterior à opção. */
enum class WeekStart(val key: String, val day: DayOfWeek) {
    SUNDAY("sunday", DayOfWeek.SUNDAY), MONDAY("monday", DayOfWeek.MONDAY), TUESDAY("tuesday", DayOfWeek.TUESDAY),
    WEDNESDAY("wednesday", DayOfWeek.WEDNESDAY), THURSDAY("thursday", DayOfWeek.THURSDAY), FRIDAY("friday", DayOfWeek.FRIDAY),
    SATURDAY("saturday", DayOfWeek.SATURDAY);

    /** Primeiro dia da semana que contém [date]. */
    fun weekOf(date: LocalDate): LocalDate = date.with(TemporalAdjusters.previousOrSame(day))

    /** Os sete dias, na ordem em que a semana é mostrada. */
    val days: List<DayOfWeek> get() = List(7) { day.plus(it.toLong()) }

    companion object {
        val DEFAULT = MONDAY
        fun fromKey(key: String?) = entries.firstOrNull { it.key == key } ?: DEFAULT
    }
}

/** UX-FB-41: como a tela inicial mostra as divisões do plano ativo. Vale só para a exibição. */
enum class WorkoutOrder(val key: String) {
    PLAN("plan"), DONE_LAST("done_last"),
    /** Fila contínua, sem olhar a semana: quem foi concluído há mais tempo vem primeiro. */
    QUEUE("queue"),
    NAME("name");
    companion object {
        val DEFAULT = PLAN
        fun fromKey(key: String?) = entries.firstOrNull { it.key == key } ?: DEFAULT
    }
}

data class UserSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val prefillEnabled: Boolean = true,
    val restSoundEnabled: Boolean = true,
    val weekStart: WeekStart = WeekStart.DEFAULT,
    val workoutOrder: WorkoutOrder = WorkoutOrder.DEFAULT,
    val muscleClassification: MuscleClassification = MuscleClassification.DEFAULT,
    /** UX-FB-62: ao marcar um lado, o outro já vem com a mesma carga e as mesmas repetições. */
    val mirrorSidesEnabled: Boolean = true,
)
