package com.loggym.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.loggym.domain.model.LegacyWorkoutColors
import com.loggym.domain.model.WorkoutColors

/**
 * UX-FB-25: cor da divisão a partir do RGB gravado. Paleta e cores personalizadas aparecem iguais nos dois temas;
 * as cores anteriores à S20 mantêm a variante escura que tinham.
 */
object WorkoutPalette {
    fun color(rgb: Int, darkTheme: Boolean): Color =
        Color(0xFF000000.toInt() or ((if (darkTheme) LegacyWorkoutColors.darkOf(rgb) else null) ?: rgb and WorkoutColors.MAX_RGB))

    @Composable @ReadOnlyComposable
    fun color(rgb: Int): Color = color(rgb, MaterialTheme.colorScheme.surface.luminance() < 0.5f)
}
