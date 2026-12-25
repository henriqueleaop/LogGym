package com.loggym.ui.components

import androidx.compose.runtime.saveable.listSaver
import java.time.LocalDate

/** Campo que recebe a próxima data. */
internal enum class DateField { START, END }

/**
 * O que está marcado no seletor, ainda sem valer como filtro: só [result], ao aplicar, chega à tela. Com data única, usa
 * apenas [start].
 */
internal data class DateSelection(val start: LocalDate? = null, val end: LocalDate? = null, val isRange: Boolean = true,
    val target: DateField = DateField.START) {
    val active: LocalDate? get() = if (target == DateField.START) start else end
    val isEmpty: Boolean get() = start == null && end == null
    /** Só as rodas chegam aqui, porque mudam dia, mês e ano um de cada vez. */
    val isInverted: Boolean get() = start != null && end != null && end.isBefore(start)

    /** Período a aplicar, com as duas pontas; sem fim escolhido, vale um dia só. Nulo quando não há o que aplicar. */
    val result: ClosedRange<LocalDate>? get() = if (start == null || isInverted) null else start..(end ?: start)

    /**
     * Toque em um dia do calendário. O início escolhido passa a vez para o fim, e um fim que ficou para trás é descartado.
     * Um fim antes do início recomeça o período nesse dia.
     */
    fun tap(day: LocalDate): DateSelection = when {
        !isRange -> copy(start = day)
        start == null || target == DateField.START -> copy(start = day, end = end?.takeUnless { it.isBefore(day) }, target = DateField.END)
        day.isBefore(start) -> copy(start = day, end = null)
        else -> copy(end = day)
    }

    /** Valor das rodas: vale só para o campo ativo, sem descartar o outro no meio do caminho. */
    fun set(day: LocalDate): DateSelection = if (target == DateField.START) copy(start = day) else copy(end = day)

    /** O fim depende de um início. */
    fun select(field: DateField): DateSelection = if (field == DateField.END && start == null) this else copy(target = field)

    fun cleared(): DateSelection = DateSelection(isRange = isRange)

    companion object {
        val Saver = listSaver<DateSelection, Any?>(
            save = { listOf(it.start?.toString(), it.end?.toString(), it.isRange, it.target.name) },
            restore = { DateSelection((it[0] as String?)?.let(LocalDate::parse), (it[1] as String?)?.let(LocalDate::parse), it[2] as Boolean,
                DateField.valueOf(it[3] as String)) },
        )
    }
}
