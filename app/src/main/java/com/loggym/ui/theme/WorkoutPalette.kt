package com.loggym.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.loggym.domain.model.WorkoutColors

/**
 * S16: paleta das divisões, com 20 cores desde a S18 (índice gravado em `workouts.color`). Tons médios no claro e claros no escuro,
 * todos com contraste ≥ 3:1 contra a superfície do respectivo tema para as células do mapa.
 */
object WorkoutPalette {
    internal val light = listOf(
        Color(0xFF3F51B5), // índigo
        Color(0xFFE65100), // laranja
        Color(0xFF2E7D32), // verde
        Color(0xFFC2185B), // magenta
        Color(0xFF00838F), // ciano
        Color(0xFF6A1B9A), // roxo
        Color(0xFF8D6E00), // ocre
        Color(0xFFC62828), // vermelho
        // 0.6.1: oito cores a mais (os índices 0–7 continuam iguais).
        Color(0xFF1565C0), // azul
        Color(0xFF00695C), // verde-azulado
        Color(0xFF558B2F), // verde-limão
        Color(0xFFD84315), // laranja queimado
        Color(0xFF6D4C41), // marrom
        Color(0xFF4527A0), // violeta
        Color(0xFF0277BD), // azul-claro
        Color(0xFF455A64), // cinza-azulado
        // S18: quatro cores a mais (os índices 0–15 continuam iguais).
        Color(0xFF827717), // oliva
        Color(0xFF9C27B0), // fúcsia
        Color(0xFF880E4F), // vinho
        Color(0xFF212121), // grafite
    )
    internal val dark = listOf(
        Color(0xFF9FA8DA),
        Color(0xFFFFB74D),
        Color(0xFF81C784),
        Color(0xFFF48FB1),
        Color(0xFF4DD0E1),
        Color(0xFFCE93D8),
        Color(0xFFFFD54F),
        Color(0xFFEF9A9A),
        Color(0xFF64B5F6),
        Color(0xFF4DB6AC),
        Color(0xFFAED581),
        Color(0xFFFF8A65),
        Color(0xFFBCAAA4),
        Color(0xFFB39DDB),
        Color(0xFF4FC3F7),
        Color(0xFFB0BEC5),
        Color(0xFFDCE775),
        Color(0xFFEA80FC),
        Color(0xFFF06292),
        Color(0xFFECEFF1),
    )

    init { check(light.size == WorkoutColors.COUNT && dark.size == WorkoutColors.COUNT) }

    @Composable @ReadOnlyComposable
    fun color(index: Int): Color {
        val darkTheme = MaterialTheme.colorScheme.surface.luminance() < 0.5f
        return (if (darkTheme) dark else light)[Math.floorMod(index, WorkoutColors.COUNT)]
    }
}
