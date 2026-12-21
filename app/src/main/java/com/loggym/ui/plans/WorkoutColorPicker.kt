package com.loggym.ui.plans

import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.loggym.R
import com.loggym.domain.model.WorkoutColors
import com.loggym.ui.theme.WorkoutPalette
import kotlin.math.roundToInt

private const val COLUMNS = 5

/**
 * UX-FB-25: grade da cor da divisão. A paleta vem primeiro; depois as cores do plano fora dela (personalizadas ou de
 * versões anteriores) e, por último, o "+" para escolher outra. A selecionada leva contorno e marca na própria amostra.
 */
@Composable
internal fun WorkoutColorGrid(current: Int, planColors: List<Int>, onPick: (Int) -> Unit, onCustom: () -> Unit) {
    val names = stringArrayResource(R.array.workout_palette_names)
    val extra = (planColors + current).filter { it !in WorkoutColors.palette }.distinct()
    val cells: List<Int?> = WorkoutColors.palette + extra + null
    Column(Modifier.testTag("workout-color-grid")) {
        cells.chunked(COLUMNS).forEach { row ->
            Row(Modifier.fillMaxWidth()) {
                row.forEach { rgb ->
                    if (rgb == null) CustomColorCell(onCustom, Modifier.weight(1f))
                    else {
                        val index = WorkoutColors.palette.indexOf(rgb)
                        val label = if (index >= 0) names[index] else stringResource(R.string.workout_color_custom_option, WorkoutColors.toHex(rgb))
                        ColorCell(rgb, label, selected = rgb == current, onClick = { onPick(rgb) }, Modifier.weight(1f))
                    }
                }
                repeat(COLUMNS - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun ColorCell(rgb: Int, label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val color = WorkoutPalette.color(rgb)
    Box(modifier.height(48.dp).clip(CircleShape)
        .clickable(role = Role.RadioButton, onClickLabel = label, onClick = onClick)
        .testTag("workout-color-${WorkoutColors.toHex(rgb).drop(1)}")
        .semantics { contentDescription = label; this.selected = selected },
        contentAlignment = Alignment.Center) {
        Box(Modifier.size(44.dp).then(if (selected) Modifier.border(2.dp, MaterialTheme.colorScheme.onSurface, CircleShape) else Modifier),
            contentAlignment = Alignment.Center) {
            Box(Modifier.size(if (selected) 36.dp else 40.dp).background(color, CircleShape), contentAlignment = Alignment.Center) {
                if (selected) Icon(Icons.Filled.Check, null, tint = if (color.luminance() > 0.4f) Color.Black else Color.White)
            }
        }
    }
}

@Composable
private fun CustomColorCell(onClick: () -> Unit, modifier: Modifier) {
    val label = stringResource(R.string.workout_color_custom_add)
    Box(modifier.height(48.dp).clip(CircleShape).clickable(role = Role.Button, onClickLabel = label, onClick = onClick)
        .testTag("workout-color-custom").semantics { contentDescription = label }, contentAlignment = Alignment.Center) {
        Box(Modifier.size(40.dp).border(1.dp, MaterialTheme.colorScheme.outline, CircleShape), contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.Add, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/**
 * UX-FB-25: cor personalizada por saturação e brilho, matiz e código hexadecimal. O campo hexadecimal é a via
 * principal pelo leitor de tela. Cancelar não muda nada; Salvar devolve a cor para a edição da divisão.
 */
@Composable
internal fun CustomColorDialog(initial: Int, onSave: (Int) -> Unit, onDismiss: () -> Unit) {
    val start = remember(initial) { FloatArray(3).also { android.graphics.Color.colorToHSV(0xFF000000.toInt() or initial, it) } }
    var hue by rememberSaveable { mutableFloatStateOf(start[0]) }
    var saturation by rememberSaveable { mutableFloatStateOf(start[1]) }
    var brightness by rememberSaveable { mutableFloatStateOf(start[2]) }
    var hex by rememberSaveable { mutableStateOf(WorkoutColors.toHex(initial)) }
    fun rgb() = android.graphics.Color.HSVToColor(floatArrayOf(hue, saturation, brightness)) and WorkoutColors.MAX_RGB
    fun syncHex() { hex = WorkoutColors.toHex(rgb()) }
    val parsed = WorkoutColors.parseHex(hex)
    val preview = parsed ?: rgb()
    AlertDialog(
        onDismissRequest = onDismiss,
        // A janela respeita as barras do sistema e o teclado: título e Salvar continuam à vista ao digitar o código.
        modifier = Modifier.safeDrawingPadding().testTag("custom-color-dialog"),
        properties = DialogProperties(decorFitsSystemWindows = false),
        title = { Text(stringResource(R.string.workout_color_custom_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val svLabel = stringResource(R.string.workout_color_sv)
                val svState = stringResource(R.string.workout_color_sv_state, (saturation * 100).roundToInt(), (brightness * 100).roundToInt())
                val hueColor = Color.hsv(hue, 1f, 1f)
                val hueLabel = stringResource(R.string.workout_color_hue)
                Canvas(Modifier.fillMaxWidth().aspectRatio(1.6f).clip(RoundedCornerShape(12.dp)).testTag("custom-color-sv")
                    .semantics { contentDescription = svLabel; stateDescription = svState }
                    .pointerInput(Unit) {
                        fun update(position: Offset) {
                            saturation = (position.x / size.width).coerceIn(0f, 1f)
                            brightness = 1f - (position.y / size.height).coerceIn(0f, 1f)
                            syncHex()
                        }
                        detectTapGestures { update(it) }
                    }
                    .pointerInput(Unit) {
                        detectDragGestures(onDragStart = { start ->
                            saturation = (start.x / size.width).coerceIn(0f, 1f)
                            brightness = 1f - (start.y / size.height).coerceIn(0f, 1f); syncHex()
                        }) { change, _ ->
                            change.consume()
                            saturation = (change.position.x / size.width).coerceIn(0f, 1f)
                            brightness = 1f - (change.position.y / size.height).coerceIn(0f, 1f); syncHex()
                        }
                    }) {
                    drawRect(Brush.horizontalGradient(listOf(Color.White, hueColor)))
                    drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
                    val center = Offset(saturation * size.width, (1f - brightness) * size.height)
                    drawCircle(Color.White, 10.dp.toPx(), center, style = Stroke(3.dp.toPx()))
                    drawCircle(Color.Black.copy(alpha = 0.4f), 11.5f.dp.toPx(), center, style = Stroke(1.dp.toPx()))
                }
                Box(Modifier.fillMaxWidth().heightIn(min = 48.dp), contentAlignment = Alignment.Center) {
                    Box(Modifier.fillMaxWidth().padding(horizontal = 10.dp).height(12.dp).clip(CircleShape)
                        .background(Brush.horizontalGradient((0..6).map { Color.hsv(it * 60f % 360f, 1f, 1f) })))
                    Slider(value = hue, onValueChange = { hue = it; syncHex() }, valueRange = 0f..359f,
                        colors = SliderDefaults.colors(thumbColor = hueColor, activeTrackColor = Color.Transparent,
                            inactiveTrackColor = Color.Transparent),
                        modifier = Modifier.fillMaxWidth().testTag("custom-color-hue").semantics { contentDescription = hueLabel })
                }
                // O campo do código volta à vista quando recebe foco e quando o teclado muda a altura do diálogo.
                val hexInView = remember { BringIntoViewRequester() }
                var hexFocused by remember { mutableStateOf(false) }
                val imeBottom = WindowInsets.ime.getBottom(LocalDensity.current)
                LaunchedEffect(hexFocused, imeBottom) { if (hexFocused) hexInView.bringIntoView() }
                Row(Modifier.bringIntoViewRequester(hexInView), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.size(48.dp).background(WorkoutPalette.color(preview), CircleShape)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape).testTag("custom-color-preview"))
                    OutlinedTextField(
                        value = hex,
                        onValueChange = { text ->
                            hex = text.filter { it == '#' || it.isLetterOrDigit() }.take(7).uppercase()
                            WorkoutColors.parseHex(hex)?.let { value ->
                                val hsv = FloatArray(3).also { android.graphics.Color.colorToHSV(0xFF000000.toInt() or value, it) }
                                hue = hsv[0]; saturation = hsv[1]; brightness = hsv[2]
                            }
                        },
                        label = { Text(stringResource(R.string.workout_color_hex)) },
                        singleLine = true,
                        isError = parsed == null,
                        supportingText = if (parsed == null) ({ Text(stringResource(R.string.workout_color_hex_invalid)) }) else null,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters,
                            keyboardType = KeyboardType.Ascii, imeAction = ImeAction.Done),
                        modifier = Modifier.weight(1f).onFocusChanged { hexFocused = it.isFocused }.testTag("custom-color-hex"),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { parsed?.let(onSave) }, enabled = parsed != null, modifier = Modifier.testTag("custom-color-save")) {
                Text(stringResource(R.string.ui_salvar))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, modifier = Modifier.testTag("custom-color-cancel")) { Text(stringResource(R.string.ui_cancelar)) } },
    )
}
