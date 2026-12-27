package com.loggym.ui.util

import com.loggym.domain.model.Equipment
import java.text.Collator
import java.util.Locale

/** Ordem alfabética do português, em que acentos e maiúsculas não deslocam o nome. */
internal fun <T> Iterable<T>.sortedByLabel(label: (T) -> String): List<T> =
    map { it to label(it) }.sortedWith(compareBy(Collator.getInstance(Locale.forLanguageTag("pt-BR"))) { it.second }).map { it.first }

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
