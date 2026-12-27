package com.loggym.domain.logic

import com.loggym.domain.model.PlanVersion
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** Dias em que uma versão valeu; [to] nulo é a vigente. */
data class PlanVersionSpan(val version: PlanVersion, val from: LocalDate, val to: LocalDate?)

/**
 * UX-FB-40: a meta com que cada período é comparado. Sem [selected], vale a de cada época: a média das metas, ponderada pelos
 * dias de cada uma. Com ele, a mesma versão vale para qualquer período. Um dia sem versão registrada fica fora da média: é
 * falta de dado, e não meta zero.
 */
class PlanTargets(versions: List<PlanVersion>, zone: ZoneId, selected: Long? = null) {
    /** Da mais recente à mais antiga. No dia da mudança vale a versão do fim do dia, então uma que não chegou lá não aparece. */
    val spans: List<PlanVersionSpan> = versions.sortedWith(compareByDescending<PlanVersion> { it.startedAt }.thenByDescending { it.id }).mapNotNull { version ->
        val from = TrainingDays.dayOf(version.startedAt, zone)
        val to = version.endedAt?.let { TrainingDays.dayOf(it, zone).minusDays(1) }
        PlanVersionSpan(version, from, to).takeIf { to == null || !to.isBefore(from) }
    }

    /** Uma escolha que não existe mais volta à meta de cada época. */
    val selected: PlanVersionSpan? = spans.firstOrNull { it.version.id == selected }

    /** Primeiro dia com meta registrada. */
    val since: LocalDate? = spans.lastOrNull()?.from

    /** Versões que contam em [range], com os dias de cada uma. */
    fun within(range: ClosedRange<LocalDate>): List<Pair<PlanVersion, Long>> {
        selected?.let { return listOf(it.version to 1L) }
        return spans.mapNotNull { span ->
            val from = maxOf(span.from, range.start)
            val to = minOf(span.to ?: range.endInclusive, range.endInclusive)
            if (from.isAfter(to)) null else span.version to ChronoUnit.DAYS.between(from, to) + 1
        }
    }

    /** Média de [sets] em [range]; nula sem nenhum dia registrado. */
    fun perWeek(range: ClosedRange<LocalDate>, sets: (PlanVersion) -> BigDecimal): BigDecimal? {
        val parts = within(range)
        if (parts.isEmpty()) return null
        return parts.sumOf { (version, days) -> sets(version) * BigDecimal.valueOf(days) }
            .divide(BigDecimal.valueOf(parts.sumOf { it.second }), SCALE, RoundingMode.HALF_UP)
    }

    private companion object { const val SCALE = 4 }
}
