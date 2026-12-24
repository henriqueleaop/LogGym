package com.loggym.ui.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.awaitVerticalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned

/**
 * Gesto vertical da alça de reordenação.
 *
 * O movimento é medido nas coordenadas da tela, não nas da alça: ela anda e é ampliada junto com o item, e medir por
 * ela faria o item se afastar do dedo aos poucos em trajetos longos.
 *
 * @param longPress exige manter o dedo parado pelo tempo de toque longo do sistema antes de [onStart]; se o dedo se
 * mover antes, o gesto fica com a rolagem da lista. Sem ele, o arraste começa assim que o dedo se move na vertical.
 * @param onHoldChange com [longPress], true do toque até o arraste começar ou o dedo desistir.
 */
@Composable
internal fun Modifier.exerciseDragHandle(
    key: Any,
    enabled: Boolean,
    longPress: Boolean,
    onStart: () -> Unit,
    onDrag: (Float) -> Unit,
    onEnd: () -> Unit,
    onCancel: () -> Unit,
    onHoldChange: (Boolean) -> Unit = {},
): Modifier {
    // O gesto sobrevive a recomposições: lê sempre os callbacks mais recentes.
    val currentStart by rememberUpdatedState(onStart)
    val currentDrag by rememberUpdatedState(onDrag)
    val currentEnd by rememberUpdatedState(onEnd)
    val currentCancel by rememberUpdatedState(onCancel)
    val currentHoldChange by rememberUpdatedState(onHoldChange)
    val handle = remember { mutableStateOf<LayoutCoordinates?>(null) }
    return onGloballyPositioned { handle.value = it }.pointerInput(key, enabled, longPress) {
        if (!enabled) return@pointerInput
        fun screenDelta(change: PointerInputChange): Float {
            val coordinates = handle.value?.takeIf { it.isAttached } ?: return change.position.y - change.previousPosition.y
            return coordinates.localToRoot(change.position).y - coordinates.localToRoot(change.previousPosition).y
        }
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            var initial = 0f
            val pointer = if (longPress) {
                currentHoldChange(true)
                try { awaitLongPressOrCancellation(down.id) } finally { currentHoldChange(false) }
            } else {
                awaitVerticalTouchSlopOrCancellation(down.id) { change, overSlop -> change.consume(); initial = overSlop }
            } ?: return@awaitEachGesture
            var finished = false
            currentStart()
            try {
                if (initial != 0f) currentDrag(initial)
                val released = drag(pointer.id) { change ->
                    currentDrag(screenDelta(change))
                    change.consume()
                }
                finished = true
                if (released) currentEnd() else currentCancel()
            } finally {
                // Gesto interrompido por fora (tela saiu, alça desabilitada): nada fica selecionado.
                if (!finished) currentCancel()
            }
        }
    }
}
