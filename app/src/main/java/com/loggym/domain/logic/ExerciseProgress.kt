package com.loggym.domain.logic

import com.loggym.domain.model.LoadMode
import com.loggym.domain.model.TrackingType
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

/** UX-FB-08: um treino completo (não parcial) do exercício. Na série por lado vale o lado de maior valor. */
data class ExerciseProgressPoint(
    val sessionId: Long,
    val startedAt: Instant,
    /** A carga mais difícil do treino: a maior ou, com ajuda da máquina, a menor (UX-FB-73). */
    val maxWeightKg: Double?,
    val volumeKg: Double?,
    val maxDurationSeconds: Int?,
)

enum class ProgressMetric {
    MAX_WEIGHT,
    /** UX-FB-73: no lugar de [MAX_WEIGHT] quando a carga anotada é a ajuda da máquina. */
    MIN_ASSISTANCE,
    /** Repetições na mesma carga: depende da carga escolhida e vem de [ExerciseRecords.repsAt]. */
    REPS_AT_LOAD,
    VOLUME, MAX_DURATION;

    fun of(point: ExerciseProgressPoint): Double? = when (this) {
        MAX_WEIGHT, MIN_ASSISTANCE -> point.maxWeightKg
        REPS_AT_LOAD -> null
        VOLUME -> point.volumeKg
        MAX_DURATION -> point.maxDurationSeconds?.toDouble()
    }

    /** Cair é evoluir. */
    val lessIsBetter: Boolean get() = this == MIN_ASSISTANCE

    companion object {
        /** A ajuda da máquina não entra no volume, então não há o que mostrar dele. */
        fun available(type: TrackingType, mode: LoadMode? = null): List<ProgressMetric> = when {
            type == TrackingType.TIME -> listOf(MAX_DURATION)
            mode?.lessIsHarder == true -> listOf(MIN_ASSISTANCE, REPS_AT_LOAD)
            else -> listOf(MAX_WEIGHT, REPS_AT_LOAD, VOLUME)
        }
    }
}

/** Período da evolução: uma janela pronta ([ProgressPeriod]) ou as datas escolhidas ([CustomPeriod]). */
sealed interface ProgressRange {
    fun includes(day: LocalDate, today: LocalDate): Boolean

    /** Texto para o estado salvo; [parse] lê de volta. */
    val key: String

    companion object {
        val DEFAULT: ProgressRange = ProgressPeriod.SIX_MONTHS

        fun parse(key: String?): ProgressRange = ProgressPeriod.entries.firstOrNull { it.name == key } ?: CustomPeriod.parse(key) ?: DEFAULT
    }
}

enum class ProgressPeriod(val months: Long?) : ProgressRange {
    THREE_MONTHS(3), SIX_MONTHS(6), ONE_YEAR(12), ALL(null);

    override fun includes(day: LocalDate, today: LocalDate) = months == null || !day.isBefore(today.minusMonths(months))
    override val key: String get() = name
}

data class ProgressValue(val sessionId: Long, val startedAt: Instant, val value: Double)

/** Diferença do treino mais recente do período para dois outros, na unidade da métrica; nula quando não há com o que comparar. */
data class ProgressComparison(val sinceFirst: Double?, val sincePrevious: Double?)

object ExerciseProgress {
    /** Do mais antigo ao mais recente; treinos sem valor para a métrica são omitidos, nunca tratados como zero. */
    fun series(points: List<ExerciseProgressPoint>, metric: ProgressMetric, period: ProgressRange, today: LocalDate, zone: ZoneId): List<ProgressValue> {
        return inPeriod(points.mapNotNull { point -> metric.of(point)?.let { ProgressValue(point.sessionId, point.startedAt, it) } }, period, today, zone)
    }

    /** Só os treinos do período, do mais antigo ao mais recente. */
    fun inPeriod(values: List<ProgressValue>, period: ProgressRange, today: LocalDate, zone: ZoneId): List<ProgressValue> {
        return values.filter { period.includes(TrainingDays.dayOf(it.startedAt, zone), today) }
            .sortedWith(compareBy<ProgressValue> { it.startedAt }.thenBy { it.sessionId })
    }

    /**
     * [all] tem todo o histórico da métrica; [shown], só o período. O primeiro treino é o do período, e o anterior é o
     * imediatamente anterior, mesmo que fique fora dele.
     */
    fun compare(all: List<ProgressValue>, shown: List<ProgressValue>): ProgressComparison {
        val latest = shown.lastOrNull() ?: return ProgressComparison(null, null)
        fun since(other: ProgressValue?) = other?.takeIf { it.sessionId != latest.sessionId }?.let {
            (BigDecimal.valueOf(latest.value) - BigDecimal.valueOf(it.value)).setScale(2, RoundingMode.HALF_UP).toDouble()
        }
        return ProgressComparison(since(shown.first()), since(all.getOrNull(all.indexOfFirst { it.sessionId == latest.sessionId } - 1)))
    }

    /** Altura no gráfico, de 0 (embaixo) a 1. Para cima é sempre evoluir: com a ajuda da máquina, o eixo fica ao contrário (UX-FB-73). */
    fun height(value: Double, ticks: List<Double>, metric: ProgressMetric): Double =
        ((value - ticks.first()) / (ticks.last() - ticks.first())).let { if (metric.lessIsBetter) 1 - it else it }

    /** Marcas redondas (1, 2 ou 5 × 10ⁿ) que cobrem os valores; o eixo não começa em zero, mas nunca fica negativo. [minStep] evita frações onde não existem. */
    fun ticks(min: Double, max: Double, minStep: Double = 0.0): List<Double> {
        val span = (max - min).takeIf { it > 0 } ?: (max * 0.2).coerceAtLeast(1.0)
        val low = if (max > min) min else (min - span / 2).coerceAtLeast(0.0)
        val high = if (max > min) max else low + span
        val raw = span / 3
        val power = 10.0.pow(floor(log10(raw)))
        val step = listOf(1.0, 2.0, 5.0, 10.0).first { it * power >= raw * 0.999 }.times(power).coerceAtLeast(minStep)
        val first = floor(low / step + 1e-9)
        val last = ceil(high / step - 1e-9)
        return (0..(last - first).toInt()).map { (first + it) * step }
    }
}
