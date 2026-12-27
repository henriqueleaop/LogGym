package com.loggym.ui.util

import java.text.Collator
import java.util.Locale

/** Ordem alfabética do português, em que acentos e maiúsculas não deslocam o nome. */
internal fun <T> Iterable<T>.sortedByLabel(label: (T) -> String): List<T> =
    map { it to label(it) }.sortedWith(compareBy(Collator.getInstance(Locale.forLanguageTag("pt-BR"))) { it.second }).map { it.first }
