package com.loggym.ui.exercises.picker

import androidx.compose.runtime.Composable
import com.loggym.domain.model.Equipment
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/** UX-FB-66: a carga e o que a mão segura ficam na cor principal; barras, colunas e chão, na secundária. Sem equipamento, guarda o lugar. */
@Composable
internal fun EquipmentSketch(equipment: Equipment?) = SketchCanvas { if (equipment != null) draw(equipment) }

private fun Sketch.draw(equipment: Equipment) { when (equipment.family) {
    Equipment.BARBELL -> { line(4, 50, 96, 50, base, thin); mirrored(50) { plate(24, 50, 56); plate(12, 50, 34, 8) } }
    Equipment.EZ_BAR -> { path(base, thin, 4, 50, 30, 50, 38, 40, 46, 56, 54, 56, 62, 40, 70, 50, 96, 50); mirrored(50) { plate(20, 50, 52) } }
    Equipment.DUMBBELL -> dumbbell(50, 46)
    Equipment.DUMBBELLS -> { dumbbell(27, 38); dumbbell(73, 38) }
    Equipment.KETTLEBELL -> { path(line, thick, 34, 46, 30, 22, 40, 12, 60, 12, 70, 22, 66, 46); dot(50, 64, 28) }
    Equipment.PLATE -> { ring(50, 50, 34, width = 14f); ring(50, 50, 10) }
    // Vista de cima: a pessoa fica dentro do hexágono.
    Equipment.TRAP_BAR -> { path(base, 7f, 24, 50, 38, 24, 62, 24, 76, 50, 62, 76, 38, 76, 24, 50); mirrored(50) { line(4, 50, 24, 50, base, thin); plate(12, 50, 46) } }
    Equipment.MULTI_GRIP_BAR -> { box(27, 34, 46, 32, base, thin, 6f); mirrored(50) { line(42, 36, 42, 64, base, thin); line(4, 50, 27, 50, base, thin); plate(14, 50, 52) } }
    Equipment.SAFETY_BAR -> { line(4, 36, 96, 36, base, thin); mirrored(50) { plate(14, 36, 48); path(base, 7f, 38, 36, 38, 62, 32, 82) }; line(38, 36, 62, 36, width = 15f) }
    Equipment.LANDMINE -> { line(5, 90, 40, 90, base, 7f); line(14, 82, 82, 26, base, 7f); dot(14, 82, 8, base); turned(-39.5f, 74, 33) { plate(74, 33, 50, 11); plate(62, 33, 34, 9) } }
    // A coluna de placas, a barra e o assento.
    Equipment.MACHINE -> {
        line(4, 92, 96, 92, base, thin); path(base, thin, 12, 92, 12, 10, 60, 10, 60, 30); line(33, 12, 33, 40, base, 5f)
        listOf(39, 51, 63, 75).forEach { box(20, it, 26, 9, radius = 2.5f) }
        line(52, 32, 68, 32, width = 8f); path(base, 8f, 64, 72, 88, 72, 88, 42); line(76, 72, 76, 92, base, thin)
    }
    Equipment.SMITH -> { line(5, 46, 95, 46, base, thin); mirrored(50) { line(20, 8, 20, 92, base, thin); line(10, 92, 30, 92, base, thin); plate(9, 46, 42, 9); dot(20, 46, 7) } }
    Equipment.CABLE -> { line(18, 6, 18, 94, base, 8f); line(8, 94, 40, 94, base, 7f); line(18, 10, 48, 10, base, 7f); ring(52, 18, 9, base); line(61, 20, 68, 56, base, 4f); path(line, 7f, 68, 58, 54, 80, 82, 80, 68, 58) }
    Equipment.CABLES -> mirrored(50) { line(9, 8, 9, 92, base, 7f); ring(20, 16, 7, base, 5f); line(25, 22, 36, 56, base, 4f); path(line, thin, 36, 57, 26, 76, 45, 76, 36, 57) }
    Equipment.BODYWEIGHT -> { dot(50, 16, 11); line(50, 38, 50, 56, width = 20f); mirrored(50) { path(line, thick, 42, 34, 24, 50, 20, 66); line(45, 58, 38, 92, width = 10f) } }
    Equipment.BAND -> band()
    Equipment.ANKLE_WEIGHT -> { path(base, 8f, 36, 6, 38, 72, 30, 90, 78, 92, 78, 84, 62, 72, 64, 6); box(26, 40, 48, 24, radius = 7f); cut(62, 45, 62, 59, 3.4f) }
    Equipment.SUSPENSION -> { line(12, 8, 88, 8, base, thin); mirrored(50) { line(28, 8, 28, 52, base, 5f); ring(28, 70, 17, width = 8f) } }
    else -> Unit
} }

private fun Sketch.dumbbell(y: Int, height: Int) { line(28, y, 72, y, base, 8f); mirrored(50) { plate(26, y, height, 12); plate(12, y, height * 2 / 3, 9) } }
/** A faixa fechada, torcida ao meio como fica solta. */
private fun Sketch.band() = turned(-12f, 50, 50) {
    path(line, thick, *(0..BAND_STEPS).flatMap { step -> (2 * PI * step / BAND_STEPS).let { listOf((50 + 41 * cos(it)).roundToInt(), (50 + 21 * sin(2 * it)).roundToInt()) } }.toIntArray())
}

private const val BAND_STEPS = 36
