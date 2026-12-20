package com.loggym.domain.logic

import com.loggym.domain.model.TrackingType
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
    val maxWeightKg: Double?,
    val volumeKg: Double?,
    val maxDurationSeconds: Int?,
)

enum class ProgressMetric {
    MAX_WEIGHT, VOLUME, MAX_DURATION;

    fun of(point: ExerciseProgressPoint): Double? = when (this) {
        MAX_WEIGHT -> point.maxWeightKg
        VOLUME -> point.volumeKg
        MAX_DURATION -> point.maxDurationSeconds?.toDouble()
    }

    companion object {
        fun available(type: TrackingType): List<ProgressMetric> =
            if (type == TrackingType.TIME) listOf(MAX_DURATION) else listOf(MAX_WEIGHT, VOLUME)
    }
}

enum class ProgressPeriod(val months: Long?) { THREE_MONTHS(3), SIX_MONTHS(6), ONE_YEAR(12), ALL(null) }

data class ProgressValue(val sessionId: Long, val startedAt: Instant, val value: Double)

object ExerciseProgress {
    /** Do mais antigo ao mais recente; treinos sem valor para a métrica são omitidos, nunca tratados como zero. */
    fun series(points: List<ExerciseProgressPoint>, metric: ProgressMetric, period: ProgressPeriod, today: LocalDate, zone: ZoneId): List<ProgressValue> {
        val from = period.months?.let(today::minusMonths)
        return points.filter { from == null || !TrainingDays.dayOf(it.startedAt, zone).isBefore(from) }
            .mapNotNull { point -> metric.of(point)?.let { ProgressValue(point.sessionId, point.startedAt, it) } }
            .sortedWith(compareBy<ProgressValue> { it.startedAt }.thenBy { it.sessionId })
    }

    /** Marcas redondas (1, 2 ou 5 × 10ⁿ) que cobrem os valores; o eixo não começa em zero, mas nunca fica negativo. */
    fun ticks(min: Double, max: Double): List<Double> {
        val span = (max - min).takeIf { it > 0 } ?: (max * 0.2).coerceAtLeast(1.0)
        val low = if (max > min) min else (min - span / 2).coerceAtLeast(0.0)
        val high = if (max > min) max else low + span
        val raw = span / 3
        val power = 10.0.pow(floor(log10(raw)))
        val step = listOf(1.0, 2.0, 5.0, 10.0).first { it * power >= raw * 0.999 } * power
        val first = floor(low / step + 1e-9)
        val last = ceil(high / step - 1e-9)
        return (0..(last - first).toInt()).map { (first + it) * step }
    }
}
