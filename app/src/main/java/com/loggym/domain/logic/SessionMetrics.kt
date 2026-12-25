package com.loggym.domain.logic

import com.loggym.domain.model.Session
import com.loggym.domain.model.TrackingType
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/** Resumo derivado da sessão em andamento para exibição na tela de execução. */
data class SessionSummaryMetrics(
    val completedSets: Int,
    val totalSets: Int,
    /**
     * Volume Load (Σ carga × repetições) das séries concluídas de exercícios [TrackingType.WEIGHT_REPS].
     * Retorna `null` quando nenhuma série concluída válida contribuiu (distinto de `0.0`).
     */
    val totalVolumeKg: Double?,
)

object SessionMetrics {
    private val ptBrLocale = Locale.forLanguageTag("pt-BR")

    /**
     * Calcula o Volume Load (Σ carga × repetições) exclusivamente sobre séries concluídas
     * de exercícios [TrackingType.WEIGHT_REPS] com carga e repetições válidas (não nulas).
     * Séries pendentes e exercícios [TrackingType.TIME] são ignorados.
     *
     * Distinção obrigatória entre nulo e zero:
     * - `null`: nenhuma série concluída válida de carga/repetições contribuiu.
     * - `0.0`: ao menos uma série concluída válida contribuiu com produto total zero (ex.: 0 kg × 10 ou 20 kg × 0).
     */
    fun totalVolumeKg(session: Session): Double? {
        var hasContribution = false
        var sum = BigDecimal.ZERO
        for (exercise in session.exercises) {
            for (set in exercise.sets) {
                // S16: regra por série (unilateral/divisão por lado) em SetVolume.
                val volume = SetVolume.of(set, exercise) ?: continue
                hasContribution = true
                sum = sum.add(volume)
            }
        }
        return if (hasContribution) {
            val result = sum.setScale(2, RoundingMode.HALF_UP).toDouble()
            if (result == 0.0) 0.0 else result
        } else {
            null
        }
    }

    fun summarize(session: Session): SessionSummaryMetrics = SessionSummaryMetrics(
        completedSets = session.completedSetCount,
        totalSets = session.completedSetCount + session.pendingSetCount,
        totalVolumeKg = totalVolumeKg(session),
    )

    /**
     * Formata o tempo ativo acumulado da sessão:
     * - `mm:ss` abaixo de 1 hora (ex.: `00:00`, `05:42`, `59:59`);
     * - `H:mm:ss` a partir de 1 hora (ex.: `1:00:00`, `1:12:05`).
     * Valores negativos são limitados a `00:00`.
     */
    fun formatElapsedDuration(elapsedSeconds: Long): String {
        val safe = elapsedSeconds.coerceAtLeast(0L)
        val hours = safe / 3600L
        val minutes = (safe % 3600L) / 60L
        val seconds = safe % 60L
        return if (hours > 0L) {
            String.format(Locale.ROOT, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.ROOT, "%02d:%02d", minutes, seconds)
        }
    }

    /**
     * Formata o Volume Load em pt-BR:
     * - `null` → `"—"` (indisponível / sem séries concluídas válidas de carga/repetições)
     * - `0.0` → `"0 kg"`
     * - Positivos → separador de milhar `.` e vírgula decimal sem zeros à direita (ex.: `"1.250 kg"`, `"225,5 kg"`).
     */
    fun formatVolumeKg(volumeKg: Double?): String {
        if (volumeKg == null || !volumeKg.isFinite()) return "—"
        val safe = if (volumeKg == 0.0) 0.0 else volumeKg
        val normalized = BigDecimal.valueOf(safe)
            .setScale(2, RoundingMode.HALF_UP)
            .stripTrailingZeros()
        val formatted = DecimalFormat("#,##0.##", DecimalFormatSymbols(ptBrLocale)).format(normalized)
        return "$formatted kg"
    }

    /** Média por semana: uma casa ("11,4"). */
    fun formatAverage(value: BigDecimal): String =
        DecimalFormat("#,##0.#", DecimalFormatSymbols(ptBrLocale)).format(value.setScale(1, RoundingMode.HALF_UP))

    /** Séries equivalentes: até duas casas, sem arredondar para inteiro ("1,5"). */
    fun formatSets(sets: BigDecimal): String =
        DecimalFormat("#,##0.##", DecimalFormatSymbols(ptBrLocale)).format(sets.setScale(2, RoundingMode.HALF_UP))
}
