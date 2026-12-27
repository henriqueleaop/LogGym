package com.loggym.ui.home

import androidx.annotation.StringRes
import com.loggym.R
import com.loggym.domain.model.WorkoutOrder

/** O mesmo texto na tela inicial e em Configurações. */
@StringRes
internal fun WorkoutOrder.label(): Int = when (this) {
    WorkoutOrder.PLAN -> R.string.workout_order_plan
    WorkoutOrder.DONE_LAST -> R.string.workout_order_done_last
    WorkoutOrder.QUEUE -> R.string.workout_order_queue
    WorkoutOrder.NAME -> R.string.workout_order_name
}
