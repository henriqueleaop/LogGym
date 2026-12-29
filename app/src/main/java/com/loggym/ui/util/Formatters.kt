package com.loggym.ui.util

import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
private val DAY_MONTH_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM")
private val DAY_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")
private val DATE_TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")

sealed interface DraftStartDisplay {
    data class Today(val time: String) : DraftStartDisplay
    data class Yesterday(val time: String) : DraftStartDisplay
    data class OnDate(val date: String, val time: String) : DraftStartDisplay
}

/**
 * Classifica o horário de início de um rascunho em relação ao dia local de [now]:
 * - mesmo dia: apenas `HH:mm`
 * - dia anterior: "ontem" + `HH:mm`
 * - demais dias: `dd/MM` (mesmo ano) ou `dd/MM/yyyy` (outro ano) + `HH:mm`.
 */
fun Instant.draftStartDisplay(
    now: Instant,
    zone: ZoneId = ZoneId.systemDefault(),
): DraftStartDisplay {
    val startedLocal = atZone(zone)
    val today = now.atZone(zone).toLocalDate()
    val startedDate = startedLocal.toLocalDate()
    val time = TIME_FORMATTER.format(startedLocal)
    return when (startedDate) {
        today -> DraftStartDisplay.Today(time)
        today.minusDays(1) -> DraftStartDisplay.Yesterday(time)
        else -> {
            val dateFormatter = if (startedDate.year == today.year) DAY_MONTH_FORMATTER else DAY_FORMATTER
            DraftStartDisplay.OnDate(dateFormatter.format(startedLocal), time)
        }
    }
}

fun Instant.formatDay(zone: ZoneId = ZoneId.systemDefault()): String =
    DAY_FORMATTER.withZone(zone).format(this)

fun Instant.formatSessionDate(zone: ZoneId = ZoneId.systemDefault()): String =
    DATE_TIME_FORMATTER.withZone(zone).format(this)

/** S15: "16/12". */
fun Instant.formatDayMonth(zone: ZoneId = ZoneId.systemDefault()): String =
    DAY_MONTH_FORMATTER.withZone(zone).format(this)

private val WEEKDAY_DAY_FORMATTER: DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEE, d MMM yyyy", java.util.Locale.forLanguageTag("pt-BR"))

/** S15: "Ter, 16 dez 2026 · 18:02–18:54" (fim omitido quando ausente). */
fun sessionWhen(startedAt: Instant, finishedAt: Instant?, zone: ZoneId = ZoneId.systemDefault()): String {
    val start = startedAt.atZone(zone)
    val day = WEEKDAY_DAY_FORMATTER.format(start).replace(".", "").replaceFirstChar { it.titlecase() }
    val end = finishedAt?.atZone(zone)?.let { "–" + TIME_FORMATTER.format(it) }.orEmpty()
    return "$day · ${TIME_FORMATTER.format(start)}$end"
}

fun sessionDurationSeconds(startedAt: Instant, finishedAt: Instant?): Long? =
    finishedAt?.let { Duration.between(startedAt, it).takeUnless { duration -> duration.isNegative }?.seconds }

/**
 * S15: valor compacto de uma série no histórico: "60 kg × 10", "— × 8" (carga ausente), "45 s".
 * Ausente vira "—" e nunca é confundido com zero.
 */
/**
 * S16: série com lados — "20 kg × 10/lado" (unilateral sem divisão) ou "E 20 kg × 10 · D 18 kg × 8" (com divisão);
 * tempo: "0:30/lado" ou "E 0:30 · D 0:25" (carga de referência ao final).
 */
fun historySetValue(set: com.loggym.domain.model.SessionSet, type: com.loggym.domain.model.TrackingType, unilateral: Boolean,
    mode: com.loggym.domain.model.LoadMode? = null): String {
    val suffix = if (unilateral) "/lado" else ""
    if (!set.sidesSplit) return if (type == com.loggym.domain.model.TrackingType.TIME) {
        (set.durationSeconds?.let(::formatSetDuration) ?: "—") + suffix +
            (set.weightKg?.let { " · " + formatLoad(it, mode) } ?: "")
    } else historySetValue(set.weightKg, set.reps, null, type, mode) + suffix
    return if (type == com.loggym.domain.model.TrackingType.TIME) {
        "E " + (set.durationSeconds?.let(::formatSetDuration) ?: "—") + " · D " +
            (set.durationSecondsRight?.let(::formatSetDuration) ?: "—") +
            (set.weightKg?.let { " · " + formatLoad(it, mode) } ?: "")
    } else "E " + historySetValue(set.weightKg, set.reps, null, type, mode) + " · D " + historySetValue(set.weightKgRight, set.repsRight, null, type, mode)
}

fun historySetValue(weightKg: Double?, reps: Int?, durationSeconds: Int?, type: com.loggym.domain.model.TrackingType,
    mode: com.loggym.domain.model.LoadMode? = null): String =
    if (type == com.loggym.domain.model.TrackingType.TIME) {
        // S16: "0:45", com a carga opcional de referência: "0:45 · 20 kg".
        (durationSeconds?.let(::formatSetDuration) ?: "—") +
            (weightKg?.let { " · " + formatLoad(it, mode) } ?: "")
    } else {
        val weight = weightKg?.let { formatLoad(it, mode) } ?: "—"
        "$weight × ${reps ?: "—"}"
    }

/** "20 kg" ou, para placas e níveis sem quilos (UX-FB-60), "nível 8". */
fun formatLoad(weight: Double, mode: com.loggym.domain.model.LoadMode?): String = formatLoad(com.loggym.domain.logic.WeightFormat.format(weight), mode)
fun formatLoad(text: String, mode: com.loggym.domain.model.LoadMode?): String =
    if (mode == com.loggym.domain.model.LoadMode.NOT_KG) "nível $text" else "$text kg"

/** S16: duração de série sempre em `m:ss` ("0:45", "1:30", "12:05"). */
fun formatSetDuration(seconds: Int): String = "%d:%02d".format(java.util.Locale.ROOT, seconds / 60, seconds % 60)

/** S16: texto digitado em segundos exibido como `m:ss`; texto não numérico volta como está. */
fun formatSetDurationText(text: String): String = text.toIntOrNull()?.takeIf { it >= 0 }?.let(::formatSetDuration) ?: text

/** UX-FB-35: "25 kg × 10" ou "1:30"; ausente vira "—". */
fun recordValue(mark: com.loggym.domain.logic.SetMark?, durationSeconds: Int?): String =
    mark?.let { historySetValue(it.weightKg, it.reps, null, com.loggym.domain.model.TrackingType.WEIGHT_REPS) }
        ?: durationSeconds?.let(::formatSetDuration) ?: "—"
