package com.loggym.ui.util

import com.loggym.domain.logic.sortedByLabel
import com.loggym.domain.model.Equipment

/** Ordem alfabética dos equipamentos. O par fica junto, um antes de dois, na posição do nome comum: "Dois halteres" não se separa de "Um halter". */
internal fun Iterable<Equipment>.sortedByEquipment(label: (Equipment) -> String): List<Equipment> = sortedByLabel {
    when (it) {
        Equipment.DUMBBELL -> "Halter 1"
        Equipment.DUMBBELLS -> "Halter 2"
        Equipment.CABLE -> "Polia 1"
        Equipment.CABLES -> "Polia 2"
        else -> label(it)
    }
}
